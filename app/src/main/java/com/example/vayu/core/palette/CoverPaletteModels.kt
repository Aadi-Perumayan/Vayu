package com.example.vayu.core.palette

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Manual appearance mode selected by the user.
 * Per Section 19.4, Vayu uses the manual Appearance setting rather than
 * inferring light/dark mode from the cover's average lightness.
 */
enum class CoverAppearance {
    LIGHT,
    DARK,
}

/**
 * Configurable options for [CoverPalette.extract].
 *
 * Refinements from UI_SPEC.md Section 19.5 are ON by default via named constants
 * and can be disabled individually to test or run the strict Section 19.2–19.4 path.
 */
data class CoverPaletteOptions(
    val enableSoftFloorRetry: Boolean = DEFAULT_ENABLE_SOFT_FLOOR_RETRY,
    val enableYellowAmberRotation: Boolean = DEFAULT_ENABLE_YELLOW_AMBER_ROTATION,
) {
    companion object {
        const val STRICT_SATURATION_THRESHOLD: Float = 0.15f
        const val SOFT_FLOOR_SATURATION_THRESHOLD: Float = 0.05f
        const val MIN_VALID_LIGHTNESS: Float = 0.08f
        const val MAX_VALID_LIGHTNESS: Float = 0.92f

        const val YELLOW_HUE_MIN_DEGREES: Float = 45f
        const val YELLOW_HUE_MAX_DEGREES: Float = 65f
        const val YELLOW_AMBER_ROTATION_DEGREES: Float = -9f

        const val DEFAULT_ENABLE_SOFT_FLOOR_RETRY: Boolean = true
        const val DEFAULT_ENABLE_YELLOW_AMBER_ROTATION: Boolean = true

        val STRICT: CoverPaletteOptions = CoverPaletteOptions(
            enableSoftFloorRetry = false,
            enableYellowAmberRotation = false,
        )
    }
}

/**
 * Pure-Kotlin ARGB raster buffer used by [CoverPalette] so sampling and extraction
 * remain independent of Android framework stubs in JVM unit tests.
 */
class CoverPixels(
    val width: Int,
    val height: Int,
    val argb: IntArray,
)

/**
 * Immutable cover-derived color palette produced by [CoverPalette.extract].
 * All color properties are packed 32-bit ARGB integers (`0xAARRGGBB`).
 */
data class CoverPalette(
    val meshTopLeft: Int,
    val meshTopRight: Int,
    val meshBottomLeft: Int,
    val meshBottomRight: Int,
    val accent: Int,
    val accentText: Int,
    val accentTextMeetsContrast: Boolean,
    val accentTextContrastRatio: Float,
    val onAccent: Int,
    val foreground: Int,
    val secondaryForeground: Int,
    val isFallback: Boolean,
    val appearance: CoverAppearance,
    val validCellCount: Int = 0,
    val usedSoftFloor: Boolean = false,
    val gradientPrimary: Int = FALLBACK_BG_LIGHT_TILE,
    val gradientSecondary: Int = FALLBACK_BG_DARK_TILE,
    val gradientAccent: Int = FALLBACK_ACCENT,
) {
    val meshColors: List<Int>
        get() = listOf(meshTopLeft, meshTopRight, meshBottomLeft, meshBottomRight)

    companion object {
        const val COLOR_WHITE: Int = 0xFFFFFFFF.toInt()
        const val COLOR_DARK_INK: Int = 0xFF111111.toInt()
        const val DARK_SCRIM_COLOR: Int = 0xFF0A0A0C.toInt()
        const val LIGHT_SCRIM_COLOR: Int = COLOR_WHITE
        const val SCRIM_OPACITY: Float = 0.35f
        const val SECONDARY_FOREGROUND_ALPHA: Float = 0.72f
        const val MIN_TEXT_CONTRAST_RATIO: Float = 4.5f

        const val FALLBACK_BG_LIGHT_TILE: Int = 0xFF1C1C22.toInt()
        const val FALLBACK_BG_DARK_TILE: Int = 0xFF0E0E12.toInt()
        const val FALLBACK_ACCENT: Int = 0xFFE4E4E7.toInt()

        val FALLBACK: CoverPalette = run {
            val scrimmedTile = PaletteColorMath.blendRgb(
                baseArgb = FALLBACK_BG_LIGHT_TILE,
                overlayArgb = DARK_SCRIM_COLOR,
                overlayAlpha = SCRIM_OPACITY,
            )
            val fallbackAccentContrast = PaletteColorMath.contrastRatio(FALLBACK_ACCENT, scrimmedTile)
            CoverPalette(
                meshTopLeft = FALLBACK_BG_LIGHT_TILE,
                meshTopRight = FALLBACK_BG_DARK_TILE,
                meshBottomLeft = FALLBACK_BG_LIGHT_TILE,
                meshBottomRight = FALLBACK_BG_DARK_TILE,
                accent = FALLBACK_ACCENT,
                accentText = FALLBACK_ACCENT,
                accentTextMeetsContrast = fallbackAccentContrast >= MIN_TEXT_CONTRAST_RATIO,
                accentTextContrastRatio = fallbackAccentContrast,
                onAccent = PaletteColorMath.bestOnColor(FALLBACK_ACCENT),
                foreground = COLOR_WHITE,
                secondaryForeground = PaletteColorMath.withAlpha(COLOR_WHITE, SECONDARY_FOREGROUND_ALPHA),
                isFallback = true,
                appearance = CoverAppearance.DARK,
                validCellCount = 0,
                usedSoftFloor = false,
            )
        }

        fun extract(
            bitmap: android.graphics.Bitmap,
            appearance: CoverAppearance,
            options: CoverPaletteOptions = CoverPaletteOptions(),
        ): CoverPalette = CoverPaletteExtractorEngine.extract(bitmap, appearance, options)

        fun extract(
            pixels: CoverPixels,
            appearance: CoverAppearance,
            options: CoverPaletteOptions = CoverPaletteOptions(),
        ): CoverPalette = CoverPaletteExtractorEngine.extract(pixels, appearance, options)
    }
}

internal data class HslColor(
    val h: Float,
    val s: Float,
    val l: Float,
)

internal object PaletteColorMath {

    fun rgbToHsl(r: Float, g: Float, b: Float): HslColor {
        val rc = r.coerceIn(0f, 1f)
        val gc = g.coerceIn(0f, 1f)
        val bc = b.coerceIn(0f, 1f)

        val maxC = max(rc, max(gc, bc))
        val minC = min(rc, min(gc, bc))
        val l = (minC + maxC) * 0.5f

        if (maxC == minC) {
            return HslColor(h = 0f, s = 0f, l = l)
        }

        val delta = maxC - minC
        val s = if (l <= 0.5f) {
            delta / (maxC + minC)
        } else {
            delta / (2f - maxC - minC)
        }

        val rNorm = (maxC - rc) / delta
        val gNorm = (maxC - gc) / delta
        val bNorm = (maxC - bc) / delta

        val rawHue = when {
            rc == maxC -> bNorm - gNorm
            gc == maxC -> 2f + rNorm - bNorm
            else -> 4f + gNorm - rNorm
        }
        val hueDegrees = (((rawHue / 6f) % 1f + 1f) % 1f) * 360f
        return HslColor(h = hueDegrees, s = s.coerceIn(0f, 1f), l = l.coerceIn(0f, 1f))
    }

    fun hslToArgb(hDegrees: Float, s: Float, l: Float): Int {
        val hNorm = (((hDegrees % 360f) + 360f) % 360f) / 360f
        val sc = s.coerceIn(0f, 1f)
        val lc = l.coerceIn(0f, 1f)

        val (r, g, b) = if (sc == 0f) {
            Triple(lc, lc, lc)
        } else {
            val m2 = if (lc <= 0.5f) lc * (1f + sc) else lc + sc - lc * sc
            val m1 = 2f * lc - m2
            Triple(
                hueToChannel(m1, m2, hNorm + 1f / 3f),
                hueToChannel(m1, m2, hNorm),
                hueToChannel(m1, m2, hNorm - 1f / 3f),
            )
        }

        val rByte = (r.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        val gByte = (g.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        val bByte = (b.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (rByte shl 16) or (gByte shl 8) or bByte
    }

    private fun hueToChannel(m1: Float, m2: Float, rawHue: Float): Float {
        val hue = ((rawHue % 1f) + 1f) % 1f
        return when {
            hue < 1f / 6f -> m1 + (m2 - m1) * hue * 6f
            hue < 0.5f -> m2
            hue < 2f / 3f -> m1 + (m2 - m1) * (2f / 3f - hue) * 6f
            else -> m1
        }
    }

    fun relativeLuminance(argb: Int): Float {
        val r = linearize(((argb ushr 16) and 0xFF) / 255f)
        val g = linearize(((argb ushr 8) and 0xFF) / 255f)
        val b = linearize((argb and 0xFF) / 255f)
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    private fun linearize(channel: Float): Float =
        if (channel > 0.04045f) {
            ((channel + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
        } else {
            channel / 12.92f
        }

    fun contrastRatio(firstArgb: Int, secondArgb: Int): Float {
        val l1 = relativeLuminance(firstArgb)
        val l2 = relativeLuminance(secondArgb)
        val hi = max(l1, l2)
        val lo = min(l1, l2)
        return (hi + 0.05f) / (lo + 0.05f)
    }

    fun blendRgb(baseArgb: Int, overlayArgb: Int, overlayAlpha: Float): Int {
        val a = overlayAlpha.coerceIn(0f, 1f)
        val inv = 1f - a
        val r = (((baseArgb ushr 16) and 0xFF) * inv + ((overlayArgb ushr 16) and 0xFF) * a)
            .roundToInt().coerceIn(0, 255)
        val g = (((baseArgb ushr 8) and 0xFF) * inv + ((overlayArgb ushr 8) and 0xFF) * a)
            .roundToInt().coerceIn(0, 255)
        val b = ((baseArgb and 0xFF) * inv + (overlayArgb and 0xFF) * a)
            .roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun withAlpha(argb: Int, alphaFraction: Float): Int {
        val alphaByte = (alphaFraction.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        return (alphaByte shl 24) or (argb and 0x00FFFFFF)
    }

    fun bestOnColor(backgroundArgb: Int): Int {
        val whiteContrast = contrastRatio(CoverPalette.COLOR_WHITE, backgroundArgb)
        val darkContrast = contrastRatio(CoverPalette.COLOR_DARK_INK, backgroundArgb)
        return if (darkContrast >= whiteContrast) {
            CoverPalette.COLOR_DARK_INK
        } else {
            CoverPalette.COLOR_WHITE
        }
    }

    fun angularDistance(aDegrees: Float, bDegrees: Float): Float {
        val diff = abs(aDegrees - bDegrees)
        return min(diff, 360f - diff)
    }
}
