package com.example.vayu.core.palette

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
 * Pure-Kotlin 3x3 zone sampler adapter backed by [CoverColorSampler].
 *
 * Uses vivid hue-bucket histogram picking per zone and neutral white/grey haze fallback
 * (with zero hue-rotation or dominant-colour averaging).
 */
object CoverGradientSampler {

    const val GRID_COLUMNS: Int = CoverColorSampler.GRID_COLUMNS
    const val GRID_ROWS: Int = CoverColorSampler.GRID_ROWS

    const val MIN_STOP_OKLAB_DISTANCE: Float = CoverColorSampler.MIN_DISTINCT_ZONE_OKLAB_DISTANCE

    /**
     * Samples the 3x3 grid via [CoverColorSampler] and returns each zone's OKLab color
     * (vivid representative for chromatic zones, or `null` for neutral/near-black/near-white zones).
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
        val candidates = CoverColorSampler.sampleAllZones(argb, width, height)
        for (candidate in candidates) {
            if (candidate.saturation >= CoverColorSampler.MIN_PIXEL_SATURATION) {
                zones[candidate.position.ordinal] = candidate.oklab
            }
        }
        return zones
    }

    /**
     * Extracts three raw ARGB gradient colors (`primary`, `secondary`, `accent`) from [argb]
     * using [CoverColorSampler].
     *
     * Note: [primaryHintArgb] is kept as a deprecated optional parameter for binary/source
     * compatibility with callers, and is intentionally unused so averaged dominant colours
     * never muddy multi-colour covers.
     */
    fun extractRawGradientColors(
        argb: IntArray,
        width: Int,
        height: Int,
        @Suppress("UNUSED_PARAMETER") primaryHintArgb: Int? = null,
    ): RawCoverGradientColors {
        val sample = CoverColorSampler.sample(argb, width, height)
        val stops = sample.zoneColors
        val first = stops.firstOrNull()?.argb ?: CoverColorSampler.HAZE_BRIGHTEST_WHITE_ARGB
        val second = stops.getOrNull(1)?.argb ?: CoverColorSampler.HAZE_LIGHT_GREY_1_ARGB
        val third = stops.getOrNull(2)?.argb ?: stops.lastOrNull()?.argb ?: CoverColorSampler.HAZE_LIGHT_GREY_2_ARGB
        return RawCoverGradientColors(
            primary = (0xFF shl 24) or (first and 0x00FFFFFF),
            secondary = (0xFF shl 24) or (second and 0x00FFFFFF),
            accent = (0xFF shl 24) or (third and 0x00FFFFFF),
        )
    }
}
