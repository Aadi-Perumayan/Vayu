package com.example.vayu.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CoverThemeTokenMappingTest {

    @Test
    fun defaultLightAndDarkTokens_matchUiSpecValues() {
        // Light theme (UI_SPEC.md section 4 & 7)
        assertEquals(Color(0xFFF5F1EA), LightVayuColors.background)
        assertEquals(Color(0xFF29201B), LightVayuColors.primaryText)
        assertEquals(Color(0xFF665449), LightVayuColors.secondaryText)
        assertEquals(Color(0xFFA77C61), LightVayuColors.accent)
        assertEquals(Color(0xFF744E3A), LightVayuColors.accentText)
        assertEquals(Color(0xFFFFF9F2), LightVayuColors.primarySurface)
        assertEquals(Color(0xFFFFF9F2), LightVayuColors.glassSurface)
        assertEquals(Color(0xFFDFD0C4), LightVayuColors.divider)
        assertEquals(Color(0xFFDFD0C4), LightVayuColors.border)
        assertEquals(Color(0xFFE9D7C7), LightVayuColors.selectedFill)
        assertEquals(Color(0xFFFFFBF4), LightVayuColors.rim)
        assertEquals(0.22f, LightVayuColors.rail.alpha, 0.01f)
        assertEquals(LightVayuColors.rail, LightVayuColors.switchOff)
        assertEquals(0.73f, LightVayuColors.veil.alpha, 0.01f)
        assertEquals(0.42f, LightVayuColors.glow.alpha, 0.01f)
        assertFalse(LightVayuColors.isDynamicPalette)
        assertTrue(LightVayuColors.isLight)

        // Dark theme (UI_SPEC.md section 4 & 7)
        assertEquals(Color(0xFF171513), DarkVayuColors.background)
        assertEquals(Color(0xFFF5F1EA), DarkVayuColors.primaryText)
        assertEquals(Color(0xFFCFC1B5), DarkVayuColors.secondaryText)
        assertEquals(Color(0xFFC69A7D), DarkVayuColors.accent)
        assertEquals(Color(0xFFE2B69A), DarkVayuColors.accentText)
        assertEquals(Color(0xFF27211E), DarkVayuColors.primarySurface)
        assertEquals(Color(0xFF27211E), DarkVayuColors.glassSurface)
        assertEquals(Color(0xFF4A3B32), DarkVayuColors.divider)
        assertEquals(Color(0xFF4A3B32), DarkVayuColors.border)
        assertEquals(Color(0xFF4B362D), DarkVayuColors.selectedFill)
        assertEquals(Color(0xFFFFF5E3), DarkVayuColors.rim)
        assertEquals(0.22f, DarkVayuColors.rail.alpha, 0.01f)
        assertEquals(DarkVayuColors.rail, DarkVayuColors.switchOff)
        assertEquals(0.73f, DarkVayuColors.veil.alpha, 0.01f)
        assertEquals(0.42f, DarkVayuColors.glow.alpha, 0.01f)
        assertFalse(DarkVayuColors.isDynamicPalette)
        assertFalse(DarkVayuColors.isLight)
    }

    @Test
    fun dynamicDarkCoverPalette_mapsAllSection197Tokens() {
        val crimson = solidPixels(width = 16, height = 16, argb = 0xFFBF1A33.toInt())
        val palette = CoverPalette.extract(crimson, CoverAppearance.DARK)
        val tokens = palette.toVayuColors()

        assertTrue(tokens.isDynamicPalette)
        assertFalse(tokens.isLight)

        val expectedScrimmedBg = Color(0xFF0A0A0C).copy(alpha = 0.35f)
            .compositeOver(Color(palette.meshTopLeft))
        assertColorClose(expectedScrimmedBg, tokens.background)

        assertEquals(Color.White.copy(alpha = 0.10f), tokens.glassSurface)
        assertEquals(Color(palette.accent).copy(alpha = 0.25f), tokens.selectedFill)
        assertEquals(Color.White.copy(alpha = 0.15f), tokens.border)
        assertEquals(tokens.border, tokens.divider)
        assertEquals(0.70f, tokens.veil.alpha, 0.01f)
        assertEquals(0.42f, tokens.glow.alpha, 0.01f)
        assertEquals(Color.White, tokens.primaryText)
        assertEquals(Color(palette.secondaryForeground), tokens.secondaryText)
        assertEquals(Color(palette.accent), tokens.accent)
        assertEquals(Color(palette.accentText), tokens.accentText)
        assertEquals(Color(palette.onAccent), tokens.onAccent)
        assertEquals(Color.White.copy(alpha = 0.22f), tokens.rail)
        assertEquals(tokens.rail, tokens.switchOff)
        assertEquals(Color(palette.meshTopLeft), tokens.meshTopLeft)
        assertEquals(Color(palette.meshBottomRight), tokens.meshBottomRight)
    }

    @Test
    fun dynamicLightCoverPalette_mapsPastelGlassTokens() {
        val lilac = solidPixels(width = 16, height = 16, argb = 0xFFE6D9F2.toInt())
        val palette = CoverPalette.extract(lilac, CoverAppearance.LIGHT)
        val tokens = palette.toVayuColors()

        assertTrue(tokens.isDynamicPalette)
        assertTrue(tokens.isLight)

        val expectedScrimmedBg = Color.White.copy(alpha = 0.35f)
            .compositeOver(Color(palette.meshTopLeft))
        assertColorClose(expectedScrimmedBg, tokens.background)

        assertEquals(Color.White.copy(alpha = 0.52f), tokens.glassSurface)
        assertEquals(Color(0xFF111111).copy(alpha = 0.15f), tokens.border)
        assertEquals(Color(0xFF111111), tokens.primaryText)
        assertEquals(Color(0xFF111111).copy(alpha = 0.22f), tokens.rail)
        assertEquals(Color(palette.accent), tokens.accent)
        assertEquals(Color(palette.accentText), tokens.accentText)
    }

    @Test
    fun fallbackCoverPalette_mapsAsDarkGlassPalette() {
        val tokens = CoverPalette.FALLBACK.toVayuColors()

        assertTrue(tokens.isDynamicPalette)
        assertFalse(tokens.isLight)
        assertEquals(Color(0xFF1C1C22), tokens.meshTopLeft)
        assertEquals(Color(0xFF0E0E12), tokens.meshTopRight)
        assertEquals(Color(0xFFE4E4E7), tokens.accent)
        assertEquals(Color(0xFF111111), tokens.onAccent)
        assertEquals(Color.White, tokens.primaryText)
    }

    @Test
    fun materialColorScheme_andInPlaceStateUpdate_preserveHolderIdentity() {
        val holder = LightVayuColors.copyOf()
        val initialRef = holder
        val crimson = solidPixels(width = 16, height = 16, argb = 0xFFBF1A33.toInt())
        val dynamic = CoverPalette.extract(crimson, CoverAppearance.DARK).toVayuColors()

        holder.updateFrom(dynamic)

        assertSame(initialRef, holder)
        assertEquals(dynamic.background, holder.background)
        assertEquals(dynamic.accent, holder.accent)
        assertEquals(dynamic.accentText, holder.accentText)
        assertEquals(dynamic.rail, holder.rail)
        assertTrue(holder.isDynamicPalette)

        val scheme = holder.toMaterialColorScheme()
        assertEquals(holder.accent, scheme.primary)
        assertEquals(holder.onAccent, scheme.onPrimary)
        assertEquals(holder.background, scheme.background)
        assertEquals(holder.primaryText, scheme.onBackground)
        assertEquals(holder.primarySurface, scheme.surface)
        assertEquals(holder.border, scheme.outline)
    }

    private fun solidPixels(width: Int, height: Int, argb: Int): CoverPixels =
        CoverPixels(width, height, IntArray(width * height) { argb })

    private fun assertColorClose(expected: Color, actual: Color) {
        assertTrue("Expected $expected, got $actual", abs(expected.red - actual.red) <= 0.01f)
        assertTrue("Expected $expected, got $actual", abs(expected.green - actual.green) <= 0.01f)
        assertTrue("Expected $expected, got $actual", abs(expected.blue - actual.blue) <= 0.01f)
        assertTrue("Expected $expected, got $actual", abs(expected.alpha - actual.alpha) <= 0.01f)
    }
}
