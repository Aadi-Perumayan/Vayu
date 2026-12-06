package com.example.vayu.core.palette

import kotlin.math.abs

/**
 * Three raw ARGB colors (no strength boost applied) extracted from cover artwork for
 * multi-stop cover gradients.
 */
data class RawCoverGradientColors(
    val primary: Int,
    val secondary: Int,
    val accent: Int,
)

/**
 * Pure-Kotlin 3x3 OKLab grid sampler for multi-color cover gradient stops.
 * Operates directly on packed ARGB [IntArray] pixel data so it can be unit tested without Android.
 */
object CoverGradientSampler {

    const val GRID_COLUMNS: Int = 3
    const val GRID_ROWS: Int = 3

    const val MIN_VALID_OKLAB_L: Float = 0.14f
    const val MAX_VALID_OKLAB_L: Float = 0.94f
    const val MIN_VALID_OKLAB_CHROMA: Float = 0.025f
    const val MIN_PICK_CHROMA: Float = 0.04f
    const val MIN_STOP_OKLAB_DISTANCE: Float = 0.08f

    private const val SECONDARY_FALLBACK_HUE_DEG: Float = 22f
    private const val ACCENT_FALLBACK_HUE_DEG: Float = -24f
    private const val FALLBACK_LIGHTNESS_STEP: Float = 0.09f
    private const val NEUTRAL_FALLBACK_DARK_ARG: Int = 0xFF2B2D36.toInt()
    private const val NEUTRAL_FALLBACK_MID_ARGB: Int = 0xFF686460.toInt()
    private const val NEUTRAL_FALLBACK_LIGHT_ARGB: Int = 0xFFC7C2BA.toInt()

    /**
     * Splits [width] x [height] pixels into a 3x3 grid and computes each zone's
     * chroma-weighted average OKLab color, ignoring near-black, near-white, and
     * very low-chroma pixels. Empty zones are returned as `null`.
     */
    internal fun sample3x3Zones(
        argb: IntArray,
        width: Int,
        height: Int,
    ): Array<Oklab?> {
        val zones = arrayOfNulls<Oklab>(GRID_COLUMNS * GRID_ROWS)
        if (width <= 0 || height <= 0 || argb.size < width * height) {
            return zones
        }

        for (row in 0 until GRID_ROWS) {
            val yStart = (row * height) / GRID_ROWS
            val yEnd = ((row + 1) * height) / GRID_ROWS
            if (yEnd <= yStart) continue

            for (col in 0 until GRID_COLUMNS) {
                val xStart = (col * width) / GRID_COLUMNS
                val xEnd = ((col + 1) * width) / GRID_COLUMNS
                if (xEnd <= xStart) continue

                var sumL = 0.0
                var sumA = 0.0
                var sumB = 0.0
                var weightSum = 0.0

                for (y in yStart until yEnd) {
                    val rowOffset = y * width
                    for (x in xStart until xEnd) {
                        val lab = OklabMath.argbToOklab(argb[rowOffset + x])
                        val chroma = OklabMath.chroma(lab)
                        if (lab.l < MIN_VALID_OKLAB_L ||
                            lab.l > MAX_VALID_OKLAB_L ||
                            chroma < MIN_VALID_OKLAB_CHROMA
                        ) {
                            continue
                        }
                        val w = chroma.toDouble()
                        sumL += lab.l * w
                        sumA += lab.a * w
                        sumB += lab.b * w
                        weightSum += w
                    }
                }

                if (weightSum > 0.0) {
                    zones[row * GRID_COLUMNS + col] = Oklab(
                        l = (sumL / weightSum).toFloat(),
                        a = (sumA / weightSum).toFloat(),
                        b = (sumB / weightSum).toFloat(),
                    )
                }
            }
        }

        return zones
    }

    /**
     * Extracts three raw ARGB gradient colors (`primary`, `secondary`, `accent`) from [argb].
     *
     * When [primaryHintArgb] is provided (e.g., from [CoverPalette]'s dominant color logic),
     * it is kept as the source of truth for `primary`.
     */
    fun extractRawGradientColors(
        argb: IntArray,
        width: Int,
        height: Int,
        primaryHintArgb: Int? = null,
    ): RawCoverGradientColors {
        if (width <= 0 || height <= 0 || argb.size < width * height) {
            val fallbackPrimary = primaryHintArgb ?: NEUTRAL_FALLBACK_DARK_ARG
            val primaryLab = OklabMath.argbToOklab(fallbackPrimary)
            val secondaryLab = deriveFallbackStop(
                primary = primaryLab,
                hueDeltaDeg = SECONDARY_FALLBACK_HUE_DEG,
                preferredLightnessSign = 1f,
                existing = listOf(primaryLab),
            )
            val accentLab = deriveFallbackStop(
                primary = primaryLab,
                hueDeltaDeg = ACCENT_FALLBACK_HUE_DEG,
                preferredLightnessSign = -1f,
                existing = listOf(primaryLab, secondaryLab),
            )
            return RawCoverGradientColors(
                primary = (0xFF shl 24) or (fallbackPrimary and 0x00FFFFFF),
                secondary = OklabMath.oklabToArgb(secondaryLab),
                accent = OklabMath.oklabToArgb(accentLab),
            )
        }

        val zones = sample3x3Zones(argb, width, height)
        val nonEmptyZones = zones.filterNotNull()

        val primaryArgb = primaryHintArgb ?: computeDefaultPrimaryArgb(argb, width, height, nonEmptyZones)
        val primaryLab = OklabMath.argbToOklab(primaryArgb)

        val secondaryCandidate = nonEmptyZones
            .filter { zone ->
                OklabMath.chroma(zone) >= MIN_PICK_CHROMA &&
                    OklabMath.distance(zone, primaryLab) >= MIN_STOP_OKLAB_DISTANCE
            }
            .maxByOrNull { zone -> OklabMath.distance(zone, primaryLab) }

        val secondaryLab = secondaryCandidate ?: deriveFallbackStop(
            primary = primaryLab,
            hueDeltaDeg = SECONDARY_FALLBACK_HUE_DEG,
            preferredLightnessSign = if (primaryLab.l > 0.55f) -1f else 1f,
            existing = listOf(primaryLab),
        )

        val accentCandidate = nonEmptyZones
            .filter { zone ->
                OklabMath.chroma(zone) >= MIN_PICK_CHROMA &&
                    OklabMath.distance(zone, primaryLab) >= MIN_STOP_OKLAB_DISTANCE &&
                    OklabMath.distance(zone, secondaryLab) >= MIN_STOP_OKLAB_DISTANCE
            }
            .maxByOrNull { zone -> OklabMath.chroma(zone) }

        val accentLab = accentCandidate ?: deriveFallbackStop(
            primary = primaryLab,
            hueDeltaDeg = ACCENT_FALLBACK_HUE_DEG,
            preferredLightnessSign = if (primaryLab.l > 0.60f) -1f else 1f,
            existing = listOf(primaryLab, secondaryLab),
        )

        return RawCoverGradientColors(
            primary = (0xFF shl 24) or (primaryArgb and 0x00FFFFFF),
            secondary = OklabMath.oklabToArgb(secondaryLab),
            accent = OklabMath.oklabToArgb(accentLab),
        )
    }

    private fun computeDefaultPrimaryArgb(
        argb: IntArray,
        width: Int,
        height: Int,
        nonEmptyZones: List<Oklab>,
    ): Int {
        if (nonEmptyZones.isNotEmpty()) {
            var sumL = 0.0
            var sumA = 0.0
            var sumB = 0.0
            var weightSum = 0.0
            for (zone in nonEmptyZones) {
                val w = OklabMath.chroma(zone).toDouble().coerceAtLeast(1e-4)
                sumL += zone.l * w
                sumA += zone.a * w
                sumB += zone.b * w
                weightSum += w
            }
            if (weightSum > 0.0) {
                return OklabMath.oklabToArgb(
                    Oklab(
                        l = (sumL / weightSum).toFloat(),
                        a = (sumA / weightSum).toFloat(),
                        b = (sumB / weightSum).toFloat(),
                    ),
                )
            }
        }

        // All pixels were near-black, near-white, or neutral grey: pick a sane neutral primary
        // based on average luminance so subsequent fallbacks remain clean and bounded.
        var lSum = 0.0
        val count = width * height
        for (i in 0 until count) {
            lSum += OklabMath.argbToOklab(argb[i]).l
        }
        val avgL = (lSum / count.coerceAtLeast(1)).toFloat()
        return when {
            avgL < 0.25f -> NEUTRAL_FALLBACK_DARK_ARG
            avgL > 0.80f -> NEUTRAL_FALLBACK_LIGHT_ARGB
            else -> NEUTRAL_FALLBACK_MID_ARGB
        }
    }

    private fun deriveFallbackStop(
        primary: Oklab,
        hueDeltaDeg: Float,
        preferredLightnessSign: Float,
        existing: List<Oklab>,
    ): Oklab {
        val baseChroma = OklabMath.chroma(primary)
        val minChroma = if (baseChroma < 0.015f) 0.025f else 0f

        val candidateDirections = floatArrayOf(
            preferredLightnessSign,
            -preferredLightnessSign,
        )
        val lightnessSteps = floatArrayOf(
            FALLBACK_LIGHTNESS_STEP,
            FALLBACK_LIGHTNESS_STEP * 1.8f,
            FALLBACK_LIGHTNESS_STEP * 2.6f,
        )

        var bestCandidate: Oklab? = null
        var bestMinDistance = -1f

        for (step in lightnessSteps) {
            for (dir in candidateDirections) {
                val candidate = OklabMath.rotateAndShift(
                    base = primary,
                    hueDeltaDegrees = hueDeltaDeg,
                    lightnessDelta = dir * step,
                    minChroma = minChroma,
                )
                val minDist = existing.minOf { OklabMath.distance(candidate, it) }
                if (minDist >= MIN_STOP_OKLAB_DISTANCE) {
                    return candidate
                }
                if (minDist > bestMinDistance) {
                    bestMinDistance = minDist
                    bestCandidate = candidate
                }
            }
        }

        // Extra hue-rotation pass if lightness alone was bounded near edges
        for (hueScale in floatArrayOf(1.35f, -1.35f, 2.0f)) {
            val candidate = OklabMath.rotateAndShift(
                base = primary,
                hueDeltaDegrees = hueDeltaDeg * hueScale,
                lightnessDelta = preferredLightnessSign * FALLBACK_LIGHTNESS_STEP * 2f,
                minChroma = maxOf(minChroma, 0.04f),
            )
            val minDist = existing.minOf { OklabMath.distance(candidate, it) }
            if (minDist >= MIN_STOP_OKLAB_DISTANCE) {
                return candidate
            }
            if (abs(minDist) > bestMinDistance) {
                bestMinDistance = minDist
                bestCandidate = candidate
            }
        }

        return bestCandidate ?: primary
    }
}
