package com.example.vayu.ui.components

import androidx.compose.ui.graphics.Color
import com.example.vayu.core.designsystem.DarkVayuColors
import com.example.vayu.core.designsystem.NowPlayingDefaultDarkVayuColors
import com.example.vayu.core.designsystem.toNowPlayingDarkVayuColors
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class VayuLogoMarkTest {

    @Test
    fun resolveVayuLogoColors_defaultSetting_returnsBrandColorsEvenWhenPalettePresent() {
        val crimson = solidPixels(width = 16, height = 16, argb = 0xFFBF1A33.toInt())
        val darkTokens = CoverPalette.extract(crimson, CoverAppearance.DARK)
            .toNowPlayingDarkVayuColors(dynamicArtworkEnabled = true)

        val resolved = resolveVayuLogoColors(
            dynamicArtworkEnabled = false,
            darkPaletteTokens = darkTokens,
        )

        assertEquals(VayuBrandNavy, resolved.background)
        assertEquals(VayuBrandCream, resolved.glyph)
        assertEquals(VayuBrandGold, resolved.bar)
        assertEquals(0f, resolved.border.alpha, 0.0001f)
    }

    @Test
    fun resolveVayuLogoColors_dynamicWithoutPalette_returnsBrandColors() {
        val resolvedNull = resolveVayuLogoColors(
            dynamicArtworkEnabled = true,
            darkPaletteTokens = null,
        )
        assertEquals(DefaultVayuLogoColors, resolvedNull)

        val resolvedFallbackDefault = resolveVayuLogoColors(
            dynamicArtworkEnabled = true,
            darkPaletteTokens = NowPlayingDefaultDarkVayuColors,
        )
        assertEquals(DefaultVayuLogoColors, resolvedFallbackDefault)
    }

    @Test
    fun resolveVayuLogoColors_dynamicWithHighContrastPalette_usesDarkBackgroundAndAccent() {
        val crimson = solidPixels(width = 16, height = 16, argb = 0xFFBF1A33.toInt())
        val darkTokens = CoverPalette.extract(crimson, CoverAppearance.DARK)
            .toNowPlayingDarkVayuColors(dynamicArtworkEnabled = true)

        val resolved = resolveVayuLogoColors(
            dynamicArtworkEnabled = true,
            darkPaletteTokens = darkTokens,
        )

        assertEquals(darkTokens.background, resolved.background)
        assertEquals(VayuBrandCream, resolved.glyph)
        assertEquals(darkTokens.accent, resolved.bar)
        assertEquals(VayuBrandCream.copy(alpha = VAYU_LOGO_DYNAMIC_BORDER_ALPHA), resolved.border)
    }

    @Test
    fun resolveVayuLogoColors_dynamicWithLowContrastAccent_fallsBackBarsToGold() {
        val lowContrastTokens = DarkVayuColors.copyOf().apply {
            background = Color(0xFF282830)
            accent = Color(0xFF3E3E48) // ~1.45:1 contrast against 0xFF282830 (< 3:1)
            isDynamicPalette = true
        }

        val resolved = resolveVayuLogoColors(
            dynamicArtworkEnabled = true,
            darkPaletteTokens = lowContrastTokens,
        )

        assertEquals(Color(0xFF282830), resolved.background)
        assertEquals(VayuBrandCream, resolved.glyph)
        assertEquals(VayuBrandGold, resolved.bar)
        assertEquals(VayuBrandCream.copy(alpha = VAYU_LOGO_DYNAMIC_BORDER_ALPHA), resolved.border)
    }

    @Test
    fun adaptiveGlyphBounds_centeredAndContainedInsideSafeZoneCircle() {
        val svgBounds = VayuLogoGeometry.computeSvgGlyphBounds()
        assertEquals(VayuLogoGeometry.ADAPTIVE_PIVOT_X, svgBounds.centerX, 0.05f)
        assertEquals(VayuLogoGeometry.ADAPTIVE_PIVOT_Y, svgBounds.centerY, 0.05f)

        val adaptiveBounds = VayuLogoGeometry.transformToAdaptiveIcon(svgBounds)
        assertEquals(VayuLogoGeometry.ADAPTIVE_CENTER, adaptiveBounds.centerX, 0.05f)
        assertEquals(VayuLogoGeometry.ADAPTIVE_CENTER, adaptiveBounds.centerY, 0.05f)

        val corners = listOf(
            adaptiveBounds.minX to adaptiveBounds.minY,
            adaptiveBounds.maxX to adaptiveBounds.minY,
            adaptiveBounds.minX to adaptiveBounds.maxY,
            adaptiveBounds.maxX to adaptiveBounds.maxY,
        )
        for ((x, y) in corners) {
            val distFromCenter = hypot(
                x - VayuLogoGeometry.ADAPTIVE_CENTER,
                y - VayuLogoGeometry.ADAPTIVE_CENTER,
            )
            assertTrue(
                "Corner ($x, $y) at distance $distFromCenter exceeds 33dp safe-zone radius",
                distFromCenter < VayuLogoGeometry.ADAPTIVE_SAFE_ZONE_RADIUS,
            )
        }
    }

    private fun solidPixels(width: Int, height: Int, argb: Int): CoverPixels =
        CoverPixels(width, height, IntArray(width * height) { argb })
}
