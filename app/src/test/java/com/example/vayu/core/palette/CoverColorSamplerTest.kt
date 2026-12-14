package com.example.vayu.core.palette

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverColorSamplerTest {

    @Test
    fun redAndGoldCover_keepsVividRedAndGoldWithoutMuddyingToBrown() {
        val zoneColors = intArrayOf(
            0xFFE02020.toInt(), 0xFFE02020.toInt(), 0xFFF2B705.toInt(),
            0xFFE02020.toInt(), 0xFFD92626.toInt(), 0xFFF2B705.toInt(),
            0xFFF2B705.toInt(), 0xFFF2B705.toInt(), 0xFFE89E0C.toInt(),
        )
        val pixels = build3x3ZonePixels(width = 24, height = 24, zoneColors = zoneColors)

        val sample = CoverColorSampler.sample(pixels, width = 24, height = 24)

        assertFalse(sample.isNeutral)
        assertTrue("Expected 3..4 zone colors, got ${sample.zoneColors.size}", sample.zoneColors.size in 3..4)
        val hasRed = sample.zoneColors.any {
            val hsl = argbToHsl(it.argb)
            (hsl.h <= 20f || hsl.h >= 340f) && hsl.s >= 0.70f
        }
        val hasGold = sample.zoneColors.any {
            val hsl = argbToHsl(it.argb)
            hsl.h in 32f..55f && hsl.s >= 0.70f
        }
        assertTrue("Expected a vivid red zone color in ${sample.zoneColors}", hasRed)
        assertTrue("Expected a vivid gold zone color in ${sample.zoneColors}", hasGold)
    }

    @Test
    fun withinSingleZone_hueBucketHistogramPicksMostVividColorOverDullMajority() {
        // 3x3 image where top-left zone is 65% dull grey-brown and 35% vivid cyan;
        // remaining zones include vivid magenta and vivid amber so image is not neutral.
        val width = 24
        val height = 24
        val pixels = IntArray(width * height) { 0xFFD93092.toInt() } // magenta base

        // Bottom row vivid amber
        for (y in 16 until 24) {
            for (x in 0 until width) {
                pixels[y * width + x] = 0xFFE69010.toInt()
            }
        }
        // Top-left zone (x in 0..7, y in 0..7): 65% dull warm-grey, 35% vivid cyan
        var count = 0
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                pixels[y * width + x] = if (count < 42) {
                    0xFF6B6560.toInt() // dull warm-grey, low saturation
                } else {
                    0xFF00B4D8.toInt() // vivid cyan
                }
                count++
            }
        }

        val zones = CoverColorSampler.sampleAllZones(pixels, width, height)
        val topLeft = zones.first { it.position == CoverZonePosition.TOP_LEFT }
        val hsl = argbToHsl(topLeft.argb)
        assertTrue("Expected cyan hue ~190 deg, got ${hsl.h}", hsl.h in 175f..210f)
        assertTrue("Expected vivid saturation >= 0.75, got ${hsl.s}", hsl.s >= 0.75f)
    }

    @Test
    fun nearBlackAndNearWhitePixels_ignoredWhenZoneContainsVividPixels() {
        val width = 18
        val height = 18
        val pixels = IntArray(width * height) { 0xFF1E50C8.toInt() }
        for (y in 12 until 18) {
            for (x in 0 until width) {
                pixels[y * width + x] = 0xFFE84A27.toInt()
            }
        }
        // Top-left 6x6 zone: 24 pixels pure black/white, 12 pixels vivid emerald green
        var idx = 0
        for (y in 0 until 6) {
            for (x in 0 until 6) {
                pixels[y * width + x] = when {
                    idx < 12 -> 0xFF050505.toInt()
                    idx < 24 -> 0xFFFBFBFB.toInt()
                    else -> 0xFF18C858.toInt()
                }
                idx++
            }
        }

        val zones = CoverColorSampler.sampleAllZones(pixels, width, height)
        val topLeft = zones.first { it.position == CoverZonePosition.TOP_LEFT }
        val hsl = argbToHsl(topLeft.argb)
        assertTrue("Expected emerald hue ~142 deg, got ${hsl.h}", hsl.h in 125f..160f)
        assertTrue("Expected vivid saturation >= 0.65, got ${hsl.s}", hsl.s >= 0.65f)
    }

    @Test
    fun greyscaleAndDesaturatedCovers_flaggedNeutralWithPureNeutralHazeToBrightestCorner() {
        // Greyscale gradient brightest in BOTTOM_RIGHT
        val width = 24
        val height = 24
        val greyscale = IntArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val v = (((x + y).toFloat() / (width + height - 2)) * 240f).toInt().coerceIn(0, 255)
                greyscale[y * width + x] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
            }
        }

        val sample = CoverColorSampler.sample(greyscale, width, height)
        assertTrue(sample.isNeutral)
        assertEquals(CoverCorner.BOTTOM_RIGHT, sample.brightestCorner)
        assertEquals(4, sample.zoneColors.size)
        for (zone in sample.zoneColors) {
            val r = (zone.argb ushr 16) and 0xFF
            val g = (zone.argb ushr 8) and 0xFF
            val b = zone.argb and 0xFF
            assertEquals("Haze color must have R==G", r, g)
            assertEquals("Haze color must have G==B", g, b)
        }
        val brightestEntry = sample.zoneColors.first { it.position == CoverZonePosition.BOTTOM_RIGHT }
        assertEquals(CoverColorSampler.HAZE_BRIGHTEST_WHITE_ARGB, brightestEntry.argb)
    }

    @Test
    fun uniformOrNearSameColorCover_flaggedNeutralWithNoInventedHueRotation() {
        // Uniform coral-red and near-uniform shaded coral-red (spread < NEUTRAL_MIN_COLOR_SPREAD_OKLAB)
        val uniform = IntArray(24 * 24) { 0xFFC84A32.toInt() }
        val nearUniform = build3x3ZonePixels(
            width = 24,
            height = 24,
            zoneColors = intArrayOf(
                0xFFCC4438.toInt(), 0xFFCE463A.toInt(), 0xFFCA4236.toInt(),
                0xFFCD4539.toInt(), 0xFFCC4438.toInt(), 0xFFCF473B.toInt(),
                0xFFCB4337.toInt(), 0xFFCD4539.toInt(), 0xFFCC4438.toInt(),
            ),
        )

        for (pixels in listOf(uniform, nearUniform)) {
            val sample = CoverColorSampler.sample(pixels, 24, 24)
            assertTrue("Expected IS_NEUTRAL=true when all zones nearly same color", sample.isNeutral)
            for (zone in sample.zoneColors) {
                val r = (zone.argb ushr 16) and 0xFF
                val g = (zone.argb ushr 8) and 0xFF
                val b = zone.argb and 0xFF
                assertEquals(r, g)
                assertEquals(g, b)
            }
        }
    }

    @Test
    fun brightestCorner_identifiesBrightestQuadrantAccurately() {
        val width = 20
        val height = 20
        fun makeWithBrightCorner(corner: CoverCorner): IntArray = IntArray(width * height) { idx ->
            val x = idx % width
            val y = idx / width
            val inBright = when (corner) {
                CoverCorner.TOP_LEFT -> x < width / 2 && y < height / 2
                CoverCorner.TOP_RIGHT -> x >= width / 2 && y < height / 2
                CoverCorner.BOTTOM_LEFT -> x < width / 2 && y >= height / 2
                CoverCorner.BOTTOM_RIGHT -> x >= width / 2 && y >= height / 2
            }
            if (inBright) 0xFFF2F2F2.toInt() else 0xFF303030.toInt()
        }

        for (expectedCorner in CoverCorner.entries) {
            val sample = CoverColorSampler.sample(makeWithBrightCorner(expectedCorner), width, height)
            assertTrue(sample.isNeutral)
            assertEquals(expectedCorner, sample.brightestCorner)
            assertEquals(
                CoverColorSampler.HAZE_BRIGHTEST_WHITE_ARGB,
                sample.zoneColors.first().argb,
            )
        }
    }

    @Test
    fun cacheAndExtractor_cachePerArtworkIdentityAndAvoidRecompute() = runBlocking {
        val cache = CoverColorSampleCache(maxEntries = 2)
        val extractor = CoverColorSampleExtractor(cache = cache)
        var callsA = 0
        val redGold = CoverPixels(
            width = 12,
            height = 12,
            argb = build3x3ZonePixels(
                12,
                12,
                intArrayOf(
                    0xFFE02020.toInt(), 0xFFE02020.toInt(), 0xFFF2B705.toInt(),
                    0xFFE02020.toInt(), 0xFF2855C8.toInt(), 0xFFF2B705.toInt(),
                    0xFFF2B705.toInt(), 0xFF2855C8.toInt(), 0xFF18C858.toInt(),
                ),
            ),
        )

        val first = extractor.getOrSample("cover_a") {
            callsA++
            redGold
        }
        val second = extractor.getOrSample("cover_a") {
            callsA++
            redGold
        }
        assertEquals(1, callsA)
        assertEquals(first, second)

        // Fill LRU beyond maxEntries=2 -> cover_a evicted after cover_b & cover_c
        extractor.getOrSample("cover_b") { redGold }
        extractor.getOrSample("cover_c") { redGold }
        assertEquals(2, cache.size())
        assertEquals(null, cache.get("cover_a"))
        assertNotEquals(null, cache.get("cover_c"))
    }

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

    private fun argbToHsl(argb: Int): HslColor = PaletteColorMath.rgbToHsl(
        ((argb ushr 16) and 0xFF) / 255f,
        ((argb ushr 8) and 0xFF) / 255f,
        (argb and 0xFF) / 255f,
    )
}
