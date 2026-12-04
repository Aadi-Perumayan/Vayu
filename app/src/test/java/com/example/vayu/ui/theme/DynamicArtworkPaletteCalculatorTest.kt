package com.example.vayu.ui.theme

import com.example.vayu.core.designsystem.DarkVayuColors
import com.example.vayu.core.designsystem.LightVayuColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DynamicArtworkPaletteCalculatorTest {

    @Test
    fun nullSwatchesRestoreDefaultPalette() {
        val light = DynamicArtworkPaletteCalculator.computeTints(null, LightVayuColors)
        val dark = DynamicArtworkPaletteCalculator.computeTints(null, DarkVayuColors)

        assertEquals(LightVayuColors.accent, light.accent)
        assertEquals(LightVayuColors.primarySurface, light.miniPlayerSurface)
        assertFalse(light.hasArtworkTint)

        assertEquals(DarkVayuColors.accent, dark.accent)
        assertEquals(DarkVayuColors.primarySurface, dark.miniPlayerSurface)
        assertFalse(dark.hasArtworkTint)
    }

    @Test
    fun vibrantArtworkProducesAccessibleLightAndDarkTints() {
        val swatches = ExtractedSwatchColors(
            dominant = 0xFF2B4C7E.toInt(),
            muted = 0xFF567EBB.toInt(),
            vibrant = 0xFF3E8EDE.toInt(),
            darkMuted = 0xFF1F2A3C.toInt(),
            lightMuted = 0xFF9BB8E0.toInt(),
        )

        val light = DynamicArtworkPaletteCalculator.computeTints(swatches, LightVayuColors)
        val dark = DynamicArtworkPaletteCalculator.computeTints(swatches, DarkVayuColors)

        assertTrue(light.hasArtworkTint)
        assertTrue(dark.hasArtworkTint)

        assertTrue(
            DynamicArtworkPaletteCalculator.contrastRatio(light.onAccent, light.accent) >= 4.5f,
        )
        assertTrue(
            DynamicArtworkPaletteCalculator.contrastRatio(dark.onAccent, dark.accent) >= 4.5f,
        )
        assertTrue(
            DynamicArtworkPaletteCalculator.contrastRatio(
                LightVayuColors.primaryText,
                light.miniPlayerSurface,
            ) >= 7.0f,
        )
        assertTrue(
            DynamicArtworkPaletteCalculator.contrastRatio(
                DarkVayuColors.primaryText,
                dark.miniPlayerSurface,
            ) >= 7.0f,
        )
    }

    @Test
    fun lowContrastSwatchesFallBackToDefaultAccent() {
        // Near-white swatch in light mode and near-black swatch in dark mode
        val tooLight = ExtractedSwatchColors(
            dominant = 0xFFFFFFFF.toInt(),
            muted = 0xFFFDFBF8.toInt(),
            vibrant = 0xFFFAF7F2.toInt(),
            darkMuted = 0xFFF5F0EA.toInt(),
        )
        val tooDark = ExtractedSwatchColors(
            dominant = 0xFF050505.toInt(),
            muted = 0xFF0A0A0A.toInt(),
            vibrant = 0xFF0D0D0D.toInt(),
            darkMuted = 0xFF040404.toInt(),
        )

        val light = DynamicArtworkPaletteCalculator.computeTints(tooLight, LightVayuColors)
        val dark = DynamicArtworkPaletteCalculator.computeTints(tooDark, DarkVayuColors)

        assertEquals(LightVayuColors.accent, light.accent)
        assertEquals(LightVayuColors.onAccent, light.onAccent)

        assertEquals(DarkVayuColors.accent, dark.accent)
        assertEquals(DarkVayuColors.onAccent, dark.onAccent)
    }
}
