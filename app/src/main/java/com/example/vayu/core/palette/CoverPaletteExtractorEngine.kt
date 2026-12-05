package com.example.vayu.core.palette

import android.graphics.Bitmap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal object CoverPaletteExtractorEngine {

    private const val MAX_SAMPLE_DIMENSION = 64
    private const val GRID_SIZE = 4

    private const val DARK_BG_MIN_LIGHTNESS = 0.16f
    private const val DARK_BG_MAX_LIGHTNESS = 0.34f
    private const val LIGHT_BG_MIN_LIGHTNESS = 0.82f
    private const val LIGHT_BG_MAX_LIGHTNESS = 0.92f

    private const val BG_SATURATION_BOOST = 1.25f
    private const val BG_MIN_SATURATION = 0.30f
    private const val BG_MAX_SATURATION = 0.85f

    private const val ACCENT_MIN_SATURATION = 0.55f
    private const val ACCENT_MAX_SATURATION = 0.95f
    private const val ACCENT_MIN_LIGHTNESS = 0.55f
    private const val ACCENT_MAX_LIGHTNESS = 0.72f
    private const val ACCENT_TIE_TARGET_LIGHTNESS = 0.60f

    private const val ACCENT_TEXT_STEP = 0.01f
    private const val DARK_ACCENT_TEXT_MAX_LIGHTNESS = 0.72f
    private const val LIGHT_ACCENT_TEXT_MIN_LIGHTNESS = 0.15f
    private const val EPSILON = 1e-5f

    private val QUADRANT_NEIGHBORS = arrayOf(
        intArrayOf(1, 2, 3), // TL -> TR, BL, BR
        intArrayOf(0, 3, 2), // TR -> TL, BR, BL
        intArrayOf(3, 0, 1), // BL -> BR, TL, TR
        intArrayOf(2, 1, 0), // BR -> BL, TR, TL
    )

    private data class GridCell(
        val quadrant: Int,
        val h: Float,
        val s: Float,
        val l: Float,
    )

    fun extract(
        bitmap: Bitmap,
        appearance: CoverAppearance,
        options: CoverPaletteOptions = CoverPaletteOptions(),
    ): CoverPalette {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return CoverPalette.FALLBACK
        }
        val pixels = bitmapToCoverPixels(bitmap) ?: return CoverPalette.FALLBACK
        return extract(pixels, appearance, options)
    }

    fun extract(
        pixels: CoverPixels,
        appearance: CoverAppearance,
        options: CoverPaletteOptions = CoverPaletteOptions(),
    ): CoverPalette {
        if (pixels.width <= 0 || pixels.height <= 0 || pixels.argb.size < pixels.width * pixels.height) {
            return CoverPalette.FALLBACK
        }

        val normalizedPixels = if (max(pixels.width, pixels.height) > MAX_SAMPLE_DIMENSION) {
            downscaleBilinear(pixels)
        } else {
            pixels
        }

        val cells = sample4x4BoxAveraged(normalizedPixels)

        var usedSoftFloor = false
        var validCells = filterValidCells(cells, CoverPaletteOptions.STRICT_SATURATION_THRESHOLD)
        if (validCells.isEmpty() && options.enableSoftFloorRetry) {
            val softCells = filterValidCells(cells, CoverPaletteOptions.SOFT_FLOOR_SATURATION_THRESHOLD)
            if (softCells.isNotEmpty()) {
                validCells = softCells
                usedSoftFloor = true
            }
        }

        if (validCells.isEmpty()) {
            return CoverPalette.FALLBACK
        }

        val quadrantReps = arrayOfNulls<HslColor>(4)
        for (q in 0 until 4) {
            val inQuadrant = validCells.filter { it.quadrant == q }
            if (inQuadrant.isNotEmpty()) {
                quadrantReps[q] = saturationWeightedMean(inQuadrant)
            }
        }
        for (q in 0 until 4) {
            if (quadrantReps[q] == null) {
                val fallbackNeighbor = QUADRANT_NEIGHBORS[q].first { neighbor -> quadrantReps[neighbor] != null }
                quadrantReps[q] = quadrantReps[fallbackNeighbor]
            }
        }

        val (loLightness, hiLightness) = when (appearance) {
            CoverAppearance.DARK -> DARK_BG_MIN_LIGHTNESS to DARK_BG_MAX_LIGHTNESS
            CoverAppearance.LIGHT -> LIGHT_BG_MIN_LIGHTNESS to LIGHT_BG_MAX_LIGHTNESS
        }

        val lightnessSpan = CoverPaletteOptions.MAX_VALID_LIGHTNESS - CoverPaletteOptions.MIN_VALID_LIGHTNESS
        val bgColors = IntArray(4) { q ->
            val rep = quadrantReps[q]!!
            val sBoosted = (rep.s * BG_SATURATION_BOOST).coerceIn(BG_MIN_SATURATION, BG_MAX_SATURATION)
            val lClamped = rep.l.coerceIn(
                CoverPaletteOptions.MIN_VALID_LIGHTNESS,
                CoverPaletteOptions.MAX_VALID_LIGHTNESS,
            )
            val lMapped = loLightness +
                (lClamped - CoverPaletteOptions.MIN_VALID_LIGHTNESS) / lightnessSpan * (hiLightness - loLightness)

            val finalHue = if (
                options.enableYellowAmberRotation &&
                appearance == CoverAppearance.DARK &&
                rep.h in CoverPaletteOptions.YELLOW_HUE_MIN_DEGREES..CoverPaletteOptions.YELLOW_HUE_MAX_DEGREES
            ) {
                ((rep.h + CoverPaletteOptions.YELLOW_AMBER_ROTATION_DEGREES) % 360f + 360f) % 360f
            } else {
                rep.h
            }

            PaletteColorMath.hslToArgb(finalHue, sBoosted, lMapped)
        }

        val bestAccentCell = validCells.maxWith(
            compareBy<GridCell> { (it.s * 1000f).roundToInt() }
                .thenBy { -abs(it.l - ACCENT_TIE_TARGET_LIGHTNESS) },
        )

        val accentH = bestAccentCell.h
        val accentS = bestAccentCell.s.coerceIn(ACCENT_MIN_SATURATION, ACCENT_MAX_SATURATION)
        val accentL = bestAccentCell.l.coerceIn(ACCENT_MIN_LIGHTNESS, ACCENT_MAX_LIGHTNESS)
        val accentArgb = PaletteColorMath.hslToArgb(accentH, accentS, accentL)

        val (accentTextArgb, accentTextContrast, accentTextMeetsContrast) = computeAccentText(
            accentH = accentH,
            accentS = accentS,
            initialAccentL = accentL,
            bgColors = bgColors,
            appearance = appearance,
        )

        val foregroundArgb = when (appearance) {
            CoverAppearance.DARK -> CoverPalette.COLOR_WHITE
            CoverAppearance.LIGHT -> CoverPalette.COLOR_DARK_INK
        }

        return CoverPalette(
            meshTopLeft = bgColors[0],
            meshTopRight = bgColors[1],
            meshBottomLeft = bgColors[2],
            meshBottomRight = bgColors[3],
            accent = accentArgb,
            accentText = accentTextArgb,
            accentTextMeetsContrast = accentTextMeetsContrast,
            accentTextContrastRatio = accentTextContrast,
            onAccent = PaletteColorMath.bestOnColor(accentArgb),
            foreground = foregroundArgb,
            secondaryForeground = PaletteColorMath.withAlpha(
                foregroundArgb,
                CoverPalette.SECONDARY_FOREGROUND_ALPHA,
            ),
            isFallback = false,
            appearance = appearance,
            validCellCount = validCells.size,
            usedSoftFloor = usedSoftFloor,
        )
    }

    private fun filterValidCells(
        cells: List<GridCell>,
        minSaturation: Float,
    ): List<GridCell> = cells.filter { cell ->
        cell.s >= minSaturation &&
            cell.l >= CoverPaletteOptions.MIN_VALID_LIGHTNESS &&
            cell.l <= CoverPaletteOptions.MAX_VALID_LIGHTNESS
    }

    private fun saturationWeightedMean(cells: List<GridCell>): HslColor {
        var totalWeight = 0f
        var sumX = 0.0
        var sumY = 0.0
        var sumS = 0f
        var sumL = 0f

        for (cell in cells) {
            val w = cell.s
            val rad = cell.h.toDouble() * PI / 180.0
            sumX += cos(rad) * w
            sumY += sin(rad) * w
            sumS += cell.s * w
            sumL += cell.l * w
            totalWeight += w
        }

        if (totalWeight <= 0f) {
            val first = cells.first()
            return HslColor(first.h, first.s, first.l)
        }

        val meanHueRad = atan2(sumY / totalWeight, sumX / totalWeight)
        val meanHueDeg = (((meanHueRad * 180.0 / PI).toFloat() % 360f) + 360f) % 360f
        return HslColor(
            h = meanHueDeg,
            s = (sumS / totalWeight).coerceIn(0f, 1f),
            l = (sumL / totalWeight).coerceIn(0f, 1f),
        )
    }

    private fun computeAccentText(
        accentH: Float,
        accentS: Float,
        initialAccentL: Float,
        bgColors: IntArray,
        appearance: CoverAppearance,
    ): Triple<Int, Float, Boolean> {
        val scrimColor = when (appearance) {
            CoverAppearance.DARK -> CoverPalette.DARK_SCRIM_COLOR
            CoverAppearance.LIGHT -> CoverPalette.LIGHT_SCRIM_COLOR
        }

        val scrimmedTiles = IntArray(bgColors.size) { idx ->
            PaletteColorMath.blendRgb(
                baseArgb = bgColors[idx],
                overlayArgb = scrimColor,
                overlayAlpha = CoverPalette.SCRIM_OPACITY,
            )
        }

        val worstCaseBg = when (appearance) {
            CoverAppearance.DARK -> scrimmedTiles.maxBy { PaletteColorMath.relativeLuminance(it) }
            CoverAppearance.LIGHT -> scrimmedTiles.minBy { PaletteColorMath.relativeLuminance(it) }
        }

        var l = initialAccentL
        var candidateArgb = PaletteColorMath.hslToArgb(accentH, accentS, l)
        var contrast = PaletteColorMath.contrastRatio(candidateArgb, worstCaseBg)

        when (appearance) {
            CoverAppearance.DARK -> {
                while (
                    contrast < CoverPalette.MIN_TEXT_CONTRAST_RATIO &&
                    l < DARK_ACCENT_TEXT_MAX_LIGHTNESS - EPSILON
                ) {
                    l = min(DARK_ACCENT_TEXT_MAX_LIGHTNESS, l + ACCENT_TEXT_STEP)
                    candidateArgb = PaletteColorMath.hslToArgb(accentH, accentS, l)
                    contrast = PaletteColorMath.contrastRatio(candidateArgb, worstCaseBg)
                }
            }

            CoverAppearance.LIGHT -> {
                while (
                    contrast < CoverPalette.MIN_TEXT_CONTRAST_RATIO &&
                    l > LIGHT_ACCENT_TEXT_MIN_LIGHTNESS + EPSILON
                ) {
                    l = max(LIGHT_ACCENT_TEXT_MIN_LIGHTNESS, l - ACCENT_TEXT_STEP)
                    candidateArgb = PaletteColorMath.hslToArgb(accentH, accentS, l)
                    contrast = PaletteColorMath.contrastRatio(candidateArgb, worstCaseBg)
                }
            }
        }

        return Triple(
            candidateArgb,
            contrast,
            contrast >= CoverPalette.MIN_TEXT_CONTRAST_RATIO,
        )
    }

    private fun sample4x4BoxAveraged(pixels: CoverPixels): List<GridCell> {
        val w = pixels.width
        val h = pixels.height
        val argb = pixels.argb
        val cells = ArrayList<GridCell>(GRID_SIZE * GRID_SIZE)

        for (cy in 0 until GRID_SIZE) {
            val yStart = (cy * h) / GRID_SIZE
            val rawYEnd = ((cy + 1) * h) / GRID_SIZE
            val yEnd = max(yStart + 1, rawYEnd).coerceAtMost(h)
            val y0 = yStart.coerceAtMost(h - 1)

            for (cx in 0 until GRID_SIZE) {
                val xStart = (cx * w) / GRID_SIZE
                val rawXEnd = ((cx + 1) * w) / GRID_SIZE
                val xEnd = max(xStart + 1, rawXEnd).coerceAtMost(w)
                val x0 = xStart.coerceAtMost(w - 1)

                var sumR = 0L
                var sumG = 0L
                var sumB = 0L
                var count = 0L

                for (y in y0 until yEnd) {
                    val rowOffset = y * w
                    for (x in x0 until xEnd) {
                        val color = argb[rowOffset + x]
                        sumR += (color ushr 16) and 0xFF
                        sumG += (color ushr 8) and 0xFF
                        sumB += color and 0xFF
                        count++
                    }
                }

                val denom = count * 255f
                val r = sumR / denom
                val g = sumG / denom
                val b = sumB / denom
                val hsl = PaletteColorMath.rgbToHsl(r, g, b)
                val quadrant = (cy / 2) * 2 + (cx / 2)
                cells.add(GridCell(quadrant = quadrant, h = hsl.h, s = hsl.s, l = hsl.l))
            }
        }

        return cells
    }

    private fun targetDimensions(width: Int, height: Int): Pair<Int, Int> {
        val maxDim = max(width, height)
        if (maxDim <= MAX_SAMPLE_DIMENSION) return width to height
        val scale = MAX_SAMPLE_DIMENSION.toFloat() / maxDim.toFloat()
        val targetW = (width * scale).roundToInt().coerceIn(min(width, GRID_SIZE), MAX_SAMPLE_DIMENSION)
        val targetH = (height * scale).roundToInt().coerceIn(min(height, GRID_SIZE), MAX_SAMPLE_DIMENSION)
        return targetW to targetH
    }

    private fun downscaleBilinear(pixels: CoverPixels): CoverPixels {
        val srcW = pixels.width
        val srcH = pixels.height
        val src = pixels.argb
        val (dstW, dstH) = targetDimensions(srcW, srcH)
        val dst = IntArray(dstW * dstH)

        for (ty in 0 until dstH) {
            val sy = ((ty + 0.5f) * srcH / dstH - 0.5f).coerceIn(0f, (srcH - 1).toFloat())
            val y0 = sy.toInt()
            val y1 = min(y0 + 1, srcH - 1)
            val wy = sy - y0
            val row0 = y0 * srcW
            val row1 = y1 * srcW

            for (tx in 0 until dstW) {
                val sx = ((tx + 0.5f) * srcW / dstW - 0.5f).coerceIn(0f, (srcW - 1).toFloat())
                val x0 = sx.toInt()
                val x1 = min(x0 + 1, srcW - 1)
                val wx = sx - x0

                val c00 = src[row0 + x0]
                val c10 = src[row0 + x1]
                val c01 = src[row1 + x0]
                val c11 = src[row1 + x1]

                val w00 = (1f - wx) * (1f - wy)
                val w10 = wx * (1f - wy)
                val w01 = (1f - wx) * wy
                val w11 = wx * wy

                val r = (
                    ((c00 ushr 16) and 0xFF) * w00 +
                        ((c10 ushr 16) and 0xFF) * w10 +
                        ((c01 ushr 16) and 0xFF) * w01 +
                        ((c11 ushr 16) and 0xFF) * w11
                    ).roundToInt().coerceIn(0, 255)
                val g = (
                    ((c00 ushr 8) and 0xFF) * w00 +
                        ((c10 ushr 8) and 0xFF) * w10 +
                        ((c01 ushr 8) and 0xFF) * w01 +
                        ((c11 ushr 8) and 0xFF) * w11
                    ).roundToInt().coerceIn(0, 255)
                val b = (
                    (c00 and 0xFF) * w00 +
                        (c10 and 0xFF) * w10 +
                        (c01 and 0xFF) * w01 +
                        (c11 and 0xFF) * w11
                    ).roundToInt().coerceIn(0, 255)

                dst[ty * dstW + tx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        return CoverPixels(dstW, dstH, dst)
    }

    private fun bitmapToCoverPixels(bitmap: Bitmap): CoverPixels? {
        val (targetW, targetH) = targetDimensions(bitmap.width, bitmap.height)
        var workingBitmap = bitmap
        var createdScaled = false
        var createdCopy = false

        try {
            if (targetW != bitmap.width || targetH != bitmap.height) {
                workingBitmap = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
                createdScaled = workingBitmap !== bitmap
            }
            if (workingBitmap.config == Bitmap.Config.HARDWARE) {
                val softwareCopy = workingBitmap.copy(Bitmap.Config.ARGB_8888, false) ?: return null
                if (createdScaled) {
                    workingBitmap.recycle()
                    createdScaled = false
                }
                workingBitmap = softwareCopy
                createdCopy = true
            }

            val w = workingBitmap.width
            val h = workingBitmap.height
            val pixels = IntArray(w * h)
            workingBitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            return CoverPixels(w, h, pixels)
        } finally {
            if ((createdScaled || createdCopy) && workingBitmap !== bitmap && !workingBitmap.isRecycled) {
                workingBitmap.recycle()
            }
        }
    }
}
