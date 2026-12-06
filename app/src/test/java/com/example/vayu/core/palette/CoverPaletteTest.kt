package com.example.vayu.core.palette

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CoverPaletteTest {

    @Test
    fun solidBrightYellow_strictMatchesSpecValues() {
        val pixels = solidPixels(width = 64, height = 64, r = 255, g = 230, b = 0)
        val palette = CoverPalette.extract(
            pixels = pixels,
            appearance = CoverAppearance.DARK,
            options = CoverPaletteOptions.STRICT,
        )

        assertFalse(palette.isFallback)
        assertEquals(CoverAppearance.DARK, palette.appearance)
        assertEquals(16, palette.validCellCount)
        assertFalse(palette.usedSoftFloor)
        assertEquals(CoverPalette.COLOR_WHITE, palette.foreground)
        assertEquals(0xB8FFFFFF.toInt(), palette.secondaryForeground)

        assertColorNear(0xFF766B0A.toInt(), palette.meshTopLeft, tolerancePerChannel = 0)
        assertColorNear(0xFF766B0A.toInt(), palette.meshTopRight, tolerancePerChannel = 0)
        assertColorNear(0xFF766B0A.toInt(), palette.meshBottomLeft, tolerancePerChannel = 0)
        assertColorNear(0xFF766B0A.toInt(), palette.meshBottomRight, tolerancePerChannel = 0)
        assertColorNear(0xFFF9E41F.toInt(), palette.accent, tolerancePerChannel = 0)

        assertContrastsValid(palette)
    }

    @Test
    fun solidBrightYellow_refinementBShiftsBackgroundTowardAmber() {
        val pixels = solidPixels(width = 64, height = 64, r = 255, g = 230, b = 0)
        val strict = CoverPalette.extract(
            pixels = pixels,
            appearance = CoverAppearance.DARK,
            options = CoverPaletteOptions.STRICT,
        )
        val refined = CoverPalette.extract(
            pixels = pixels,
            appearance = CoverAppearance.DARK,
            options = CoverPaletteOptions(
                enableSoftFloorRetry = false,
                enableYellowAmberRotation = true,
            ),
        )

        val strictHsl = argbToHsl(strict.meshTopLeft)
        val refinedHsl = argbToHsl(refined.meshTopLeft)

        // Strict yellow hue (~54 deg) rotates toward amber (~45 deg) by ~9 degrees
        assertTrue(
            "Expected strict hue in 45..65, was ${strictHsl.h}",
            strictHsl.h in 45f..65f,
        )
        val hueDelta = strictHsl.h - refinedHsl.h
        assertTrue(
            "Expected amber shift of 8..10 deg, got $hueDelta (strict=${strictHsl.h}, refined=${refinedHsl.h})",
            hueDelta in 7.5f..10.5f,
        )
        // Accent remains bright yellow
        assertColorNear(0xFFF9E41F.toInt(), refined.accent, tolerancePerChannel = 0)
        assertContrastsValid(refined)
    }

    @Test
    fun solidCrimson_matchesSpecValuesAndContrast() {
        val pixels = solidPixels(width = 64, height = 64, r = 191, g = 26, b = 51)
        val palette = CoverPalette.extract(
            pixels = pixels,
            appearance = CoverAppearance.DARK,
            options = CoverPaletteOptions.STRICT,
        )

        assertFalse(palette.isFallback)
        assertColorNear(0xFF6E0918.toInt(), palette.meshTopLeft, tolerancePerChannel = 0)
        assertColorNear(0xFFE4354F.toInt(), palette.accent, tolerancePerChannel = 0)
        assertContrastsValid(palette)
    }

    @Test
    fun solidViolet_matchesSpecValuesAndContrast() {
        val pixels = solidPixels(width = 64, height = 64, r = 102, g = 51, b = 204)
        val palette = CoverPalette.extract(
            pixels = pixels,
            appearance = CoverAppearance.DARK,
            options = CoverPaletteOptions.STRICT,
        )

        assertFalse(palette.isFallback)
        assertColorNear(0xFF301070.toInt(), palette.meshTopLeft, tolerancePerChannel = 0)
        assertColorNear(0xFF7547D1.toInt(), palette.accent, tolerancePerChannel = 0)
        assertContrastsValid(palette)
    }

    @Test
    fun pureBlackAndGrayGradient_returnFallbackEvenWithDefaultRefinements() {
        val black = solidPixels(width = 64, height = 64, r = 0, g = 0, b = 0)
        val gradient = grayGradientPixels(width = 64, height = 64)

        for (pixels in listOf(black, gradient)) {
            for (options in listOf(CoverPaletteOptions.STRICT, CoverPaletteOptions())) {
                for (appearance in listOf(CoverAppearance.DARK, CoverAppearance.LIGHT)) {
                    val palette = CoverPalette.extract(pixels, appearance, options)
                    assertTrue(palette.isFallback)
                    assertEquals(0xFF1C1C22.toInt(), palette.meshTopLeft)
                    assertEquals(0xFF0E0E12.toInt(), palette.meshTopRight)
                    assertEquals(0xFF1C1C22.toInt(), palette.meshBottomLeft)
                    assertEquals(0xFF0E0E12.toInt(), palette.meshBottomRight)
                    assertEquals(0xFFE4E4E7.toInt(), palette.accent)
                    assertEquals(0xFFE4E4E7.toInt(), palette.accentText)
                    assertEquals(CoverPalette.COLOR_DARK_INK, palette.onAccent)
                    assertEquals(CoverPalette.COLOR_WHITE, palette.foreground)
                    assertEquals(0xB8FFFFFF.toInt(), palette.secondaryForeground)
                }
            }
        }
    }

    @Test
    fun veryPaleLilac_followsManualAppearanceSetting() {
        val lilac = solidPixels(width = 64, height = 64, r = 230, g = 217, b = 242)

        val lightPalette = CoverPalette.extract(lilac, CoverAppearance.LIGHT)
        assertFalse(lightPalette.isFallback)
        assertEquals(CoverAppearance.LIGHT, lightPalette.appearance)
        assertEquals(CoverPalette.COLOR_DARK_INK, lightPalette.foreground)
        assertEquals(0xB8111111.toInt(), lightPalette.secondaryForeground)
        assertColorNear(0xFFEBDDF7.toInt(), lightPalette.meshTopLeft, tolerancePerChannel = 0)
        assertColorNear(0xFFB990DF.toInt(), lightPalette.accent, tolerancePerChannel = 0)
        val lightBgHsl = argbToHsl(lightPalette.meshTopLeft)
        assertTrue("Expected pastel lightness in 0.82..0.92, was ${lightBgHsl.l}", lightBgHsl.l in 0.81f..0.93f)
        assertContrastsValid(lightPalette)

        val darkPalette = CoverPalette.extract(lilac, CoverAppearance.DARK)
        assertFalse(darkPalette.isFallback)
        assertEquals(CoverAppearance.DARK, darkPalette.appearance)
        assertEquals(CoverPalette.COLOR_WHITE, darkPalette.foreground)
        val darkBgHsl = argbToHsl(darkPalette.meshTopLeft)
        assertTrue("Expected dark lightness in 0.16..0.34, was ${darkBgHsl.l}", darkBgHsl.l in 0.15f..0.35f)
        assertContrastsValid(darkPalette)
    }

    @Test
    fun softFloorRefinement_recoversMutedCoverBeforeFallingBack() {
        // Saturation ~ 0.08 (below 0.15 strict floor, above 0.05 soft floor)
        val mutedSage = solidPixels(width = 64, height = 64, r = 110, g = 128, b = 116)

        val strict = CoverPalette.extract(
            pixels = mutedSage,
            appearance = CoverAppearance.DARK,
            options = CoverPaletteOptions.STRICT,
        )
        assertTrue(strict.isFallback)

        val soft = CoverPalette.extract(
            pixels = mutedSage,
            appearance = CoverAppearance.DARK,
            options = CoverPaletteOptions(),
        )
        assertFalse(soft.isFallback)
        assertTrue(soft.usedSoftFloor)
        assertEquals(16, soft.validCellCount)
        assertContrastsValid(soft)
    }

    @Test
    fun darkModeAccentText_respectsLightnessCapAndFallsBackToForegroundWhenUnreachable() {
        // Construct a 128x128 cover with bright yellow-green in 3 quadrants (high luminance even at L=0.34)
        // and a saturated pure blue in 1 quadrant (highest saturation -> accent hue ~240).
        val width = 128
        val height = 128
        val argb = IntArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val color = if (x < width / 2 && y < height / 2) {
                    // Pure saturated medium blue: s=1.0, l=0.50 -> chosen as accent (h=240)
                    0xFF0000FF.toInt()
                } else {
                    // High-lightness yellow-green (l ~ 0.88, s ~ 0.85) -> maps near L=0.34 in dark mode
                    0xFFDCFA96.toInt()
                }
                argb[y * width + x] = color
            }
        }
        val palette = CoverPalette.extract(
            pixels = CoverPixels(width, height, argb),
            appearance = CoverAppearance.DARK,
            options = CoverPaletteOptions.STRICT,
        )

        assertFalse(palette.isFallback)
        // Because blue cannot reach >= 4.6:1 against all bright-tile surfaces within the 0.86 cap,
        // accentText falls back to foreground (#FFFFFF).
        assertEquals(palette.foreground, palette.accentText)
        assertTrue(palette.accentTextMeetsContrast)
        assertTrue(palette.accentTextContrastRatio >= CoverPalette.MIN_TEXT_CONTRAST_RATIO)
    }

    @Test
    fun largeMultiQuadrantImage_downscalesBoxAveragesAndFillsEmptyQuadrant() {
        val width = 256
        val height = 256
        val argb = IntArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                argb[y * width + x] = when {
                    x < width / 2 && y < height / 2 -> 0xFFD03030.toInt() // TL red
                    x >= width / 2 && y < height / 2 -> 0xFF30B050.toInt() // TR green
                    x < width / 2 && y >= height / 2 -> 0xFF3060D0.toInt() // BL blue
                    else -> 0xFF808080.toInt() // BR neutral gray (filtered out)
                }
            }
        }

        val palette = CoverPalette.extract(
            pixels = CoverPixels(width, height, argb),
            appearance = CoverAppearance.DARK,
        )

        assertFalse(palette.isFallback)
        assertEquals(12, palette.validCellCount)
        // BR had no valid cells; nearest neighbor for BR is BL (blue)
        assertEquals(palette.meshBottomLeft, palette.meshBottomRight)
        assertContrastsValid(palette)
    }

    private fun solidPixels(width: Int, height: Int, r: Int, g: Int, b: Int): CoverPixels {
        val argb = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        return CoverPixels(width, height, IntArray(width * height) { argb })
    }

    private fun grayGradientPixels(width: Int, height: Int): CoverPixels {
        val argb = IntArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val v = (x * 255) / (width - 1)
                argb[y * width + x] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
            }
        }
        return CoverPixels(width, height, argb)
    }

    private fun assertColorNear(expectedArgb: Int, actualArgb: Int, tolerancePerChannel: Int) {
        val er = (expectedArgb ushr 16) and 0xFF
        val eg = (expectedArgb ushr 8) and 0xFF
        val eb = expectedArgb and 0xFF

        val ar = (actualArgb ushr 16) and 0xFF
        val ag = (actualArgb ushr 8) and 0xFF
        val ab = actualArgb and 0xFF

        assertTrue(
            "Expected #${expectedArgb.toUInt().toString(16)} within ±$tolerancePerChannel/channel, got #${actualArgb.toUInt().toString(16)}",
            abs(er - ar) <= tolerancePerChannel &&
                abs(eg - ag) <= tolerancePerChannel &&
                abs(eb - ab) <= tolerancePerChannel,
        )
    }

    private fun assertContrastsValid(palette: CoverPalette) {
        val scrimColor = when (palette.appearance) {
            CoverAppearance.DARK -> CoverPalette.DARK_SCRIM_COLOR
            CoverAppearance.LIGHT -> CoverPalette.LIGHT_SCRIM_COLOR
        }
        val scrimmedTiles = palette.meshColors.map { tile ->
            PaletteColorMath.blendRgb(tile, scrimColor, CoverPalette.SCRIM_OPACITY)
        }

        // Foreground vs worst scrimmed background tile >= 4.5:1
        val worstFgScrimmed = scrimmedTiles.minOf { tile ->
            PaletteColorMath.contrastRatio(palette.foreground, tile)
        }
        assertTrue(
            "Expected fg vs worst scrimmed bg >= 4.5, got $worstFgScrimmed",
            worstFgScrimmed >= CoverPalette.MIN_TEXT_CONTRAST_RATIO,
        )

        // Foreground vs worst raw background tile >= 4.5:1 for all standard test cases
        val worstFgRaw = palette.meshColors.minOf { tile ->
            PaletteColorMath.contrastRatio(palette.foreground, tile)
        }
        assertTrue(
            "Expected fg vs worst raw bg >= 4.5, got $worstFgRaw",
            worstFgRaw >= CoverPalette.MIN_TEXT_CONTRAST_RATIO,
        )

        // accentText vs worst-case scrimmed background tile >= 4.5:1 when reachable
        val worstAccentTextContrast = scrimmedTiles.minOf { tile ->
            PaletteColorMath.contrastRatio(palette.accentText, tile)
        }
        if (palette.accentTextMeetsContrast) {
            assertTrue(
                "Expected accentText contrast >= 4.5, got $worstAccentTextContrast",
                worstAccentTextContrast >= CoverPalette.MIN_TEXT_CONTRAST_RATIO,
            )
        }

        // onAccent picks the higher-contrast ink (#FFFFFF or #111111) and reaches 4.5:1 where achievable
        val whiteOnAccent = PaletteColorMath.contrastRatio(CoverPalette.COLOR_WHITE, palette.accent)
        val darkOnAccent = PaletteColorMath.contrastRatio(CoverPalette.COLOR_DARK_INK, palette.accent)
        val bestPossibleOnAccent = maxOf(whiteOnAccent, darkOnAccent)
        val chosenOnAccent = PaletteColorMath.contrastRatio(palette.onAccent, palette.accent)
        assertEquals(bestPossibleOnAccent, chosenOnAccent, 1e-4f)
        if (bestPossibleOnAccent >= CoverPalette.MIN_TEXT_CONTRAST_RATIO) {
            assertTrue(
                "Expected onAccent contrast >= 4.5, got $chosenOnAccent",
                chosenOnAccent >= CoverPalette.MIN_TEXT_CONTRAST_RATIO,
            )
        }
    }

    private fun argbToHsl(argb: Int): HslColor = PaletteColorMath.rgbToHsl(
        r = ((argb ushr 16) and 0xFF) / 255f,
        g = ((argb ushr 8) and 0xFF) / 255f,
        b = (argb and 0xFF) / 255f,
    )
}
