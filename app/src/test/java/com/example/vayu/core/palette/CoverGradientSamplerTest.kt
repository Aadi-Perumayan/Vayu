package com.example.vayu.core.palette

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverGradientSamplerTest {

    @Test
    fun multiColorGrid_picksDistinctVividStopsWithoutHueRotation() {
        // 3x3 grid of distinct colors (12x12 image -> 4x4 per zone)
        val zoneColors = intArrayOf(
            0xFF2855B8.toInt(), 0xFF3A6EC8.toInt(), 0xFF24499E.toInt(), // blue top row
            0xFFD96432.toInt(), 0xFF2A58B0.toInt(), 0xFFE6397A.toInt(), // orange / blue / vivid magenta-pink
            0xFF2E8B57.toInt(), 0xFF244890.toInt(), 0xFF335CA8.toInt(), // green / blue bottom
        )
        val pixels = build3x3ZonePixels(width = 12, height = 12, zoneColors = zoneColors)

        val result = CoverGradientSampler.extractRawGradientColors(
            argb = pixels,
            width = 12,
            height = 12,
        )

        assertDistinctStops(result)

        val palette = CoverPalette.extract(
            pixels = CoverPixels(12, 12, pixels),
            appearance = CoverAppearance.DARK,
        )
        assertFalse(palette.isFallback)
        assertDistinctStops(
            RawCoverGradientColors(
                primary = palette.gradientPrimary,
                secondary = palette.gradientSecondary,
                accent = palette.gradientAccent,
            ),
        )
    }

    @Test
    fun singleColorAndNeutralImages_usePureNeutralHazeWithoutHueRotation() {
        val singleColor = solidArgbArray(width = 24, height = 24, argb = 0xFFC84A32.toInt())
        val black = solidArgbArray(width = 18, height = 18, argb = 0xFF000000.toInt())
        val white = solidArgbArray(width = 18, height = 18, argb = 0xFFFFFFFF.toInt())

        for (pixels in listOf(singleColor, black, white)) {
            val result = CoverGradientSampler.extractRawGradientColors(
                argb = pixels,
                width = if (pixels.size == 24 * 24) 24 else 18,
                height = if (pixels.size == 24 * 24) 24 else 18,
            )
            for (argb in listOf(result.primary, result.secondary, result.accent)) {
                assertEquals(0xFF, (argb ushr 24) and 0xFF)
                val r = (argb ushr 16) and 0xFF
                val g = (argb ushr 8) and 0xFF
                val b = argb and 0xFF
                assertEquals("Neutral haze must not invent hue (R!=G)", r, g)
                assertEquals("Neutral haze must not invent hue (G!=B)", g, b)
            }
        }
    }

    @Test
    fun emptyZones_areMarkedNullWhileValidZonesAreSampled() {
        // Only top-left (index 0) and bottom-right (index 8) have usable color;
        // other zones are pure black, pure white, or neutral grey.
        val zoneColors = intArrayOf(
            0xFF2855C8.toInt(), 0xFF000000.toInt(), 0xFFFFFFFF.toInt(),
            0xFF808080.toInt(), 0xFF050505.toInt(), 0xFFFBFBFB.toInt(),
            0xFF7D7E80.toInt(), 0xFF000000.toInt(), 0xFFE63E62.toInt(),
        )
        val pixels = build3x3ZonePixels(width = 12, height = 12, zoneColors = zoneColors)

        val zones = CoverGradientSampler.sample3x3Zones(pixels, width = 12, height = 12)
        assertNotNull(zones[0])
        assertNull(zones[1])
        assertNull(zones[2])
        assertNull(zones[3])
        assertNull(zones[4])
        assertNull(zones[5])
        assertNull(zones[6])
        assertNull(zones[7])
        assertNotNull(zones[8])

        val result = CoverGradientSampler.extractRawGradientColors(pixels, width = 12, height = 12)
        // Two vivid zones exist (blue + crimson), so result must contain real colors (non-neutral)
        assertTrue(
            OklabMath.chroma(OklabMath.argbToOklab(result.primary)) > 0.05f,
        )
    }

    @Test
    fun nearIdenticalShades_areFlaggedNeutralWithNeutralHaze() {
        val zoneColors = intArrayOf(
            0xFFCC4438.toInt(), 0xFFCE463A.toInt(), 0xFFCA4236.toInt(),
            0xFFCD4539.toInt(), 0xFFCC4438.toInt(), 0xFFCF473B.toInt(),
            0xFFCB4337.toInt(), 0xFFCD4539.toInt(), 0xFFCC4438.toInt(),
        )
        val pixels = build3x3ZonePixels(width = 12, height = 12, zoneColors = zoneColors)

        val result = CoverGradientSampler.extractRawGradientColors(pixels, width = 12, height = 12)
        for (argb in listOf(result.primary, result.secondary, result.accent)) {
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            assertEquals(r, g)
            assertEquals(g, b)
        }
    }

    private fun assertDistinctStops(colors: RawCoverGradientColors) {
        val p = OklabMath.argbToOklab(colors.primary)
        val s = OklabMath.argbToOklab(colors.secondary)
        val a = OklabMath.argbToOklab(colors.accent)
        val minExpected = CoverGradientSampler.MIN_STOP_OKLAB_DISTANCE - 0.01f

        val dPs = OklabMath.distance(p, s)
        val dPa = OklabMath.distance(p, a)
        val dSa = OklabMath.distance(s, a)

        assertTrue("Expected distance(primary, secondary) >= $minExpected, was $dPs", dPs >= minExpected)
        assertTrue("Expected distance(primary, accent) >= $minExpected, was $dPa", dPa >= minExpected)
        assertTrue("Expected distance(secondary, accent) >= $minExpected, was $dSa", dSa >= minExpected)
    }

    private fun solidArgbArray(width: Int, height: Int, argb: Int): IntArray =
        IntArray(width * height) { argb }

    private fun build3x3ZonePixels(
        width: Int,
        height: Int,
        zoneColors: IntArray,
    ): IntArray {
        require(zoneColors.size == 9)
        val out = IntArray(width * height)
        for (y in 0 until height) {
            val row = (y * 3) / height
            for (x in 0 until width) {
                val col = (x * 3) / width
                out[y * width + x] = zoneColors[row * 3 + col]
            }
        }
        return out
    }
}
