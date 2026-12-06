package com.example.vayu.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.min

class Stage7eSurfaceAndContrastTest {

    private fun solidPixels(argb: Int): CoverPixels {
        val pixels = IntArray(16) { argb }
        return CoverPixels(width = 4, height = 4, argb = pixels)
    }

    private fun hsvToArgb(hDeg: Float, s: Float, v: Float): Int {
        val c = v * s
        val x = c * (1f - kotlin.math.abs((hDeg / 60f) % 2f - 1f))
        val m = v - c
        val (r1, g1, b1) = when {
            hDeg < 60f -> Triple(c, x, 0f)
            hDeg < 120f -> Triple(x, c, 0f)
            hDeg < 180f -> Triple(0f, c, x)
            hDeg < 240f -> Triple(0f, x, c)
            hDeg < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((r1 + m) * 255f).toInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).toInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun worstCaseSheetDialogComposites(tokens: VayuColors): List<Color> {
        val veil = resolveGlassVeilColor(
            veilToken = tokens.veil,
            isLight = tokens.isLight,
            isDynamicPalette = tokens.isDynamicPalette,
            veilAlphaOverride = VayuGlassSpec.SHEET_DIALOG_VEIL_ALPHA,
        )
        val scrimmedBackdrops = listOf(
            VayuGlassSpec.OverlayScrimColor.compositeOver(Color.White),
            VayuGlassSpec.OverlayScrimColor.compositeOver(Color.Black),
        )
        val sheenStops = listOf(
            VayuGlassSpec.SheenTopLeftColor,
            VayuGlassSpec.SheenMiddleColor,
            VayuGlassSpec.SheenBottomRightColor,
        )
        return buildList {
            for (backdrop in scrimmedBackdrops) {
                for (sheen in sheenStops) {
                    add(VayuGlassContrast.compositeGlassSurface(backdrop, veil, sheen))
                }
            }
        }
    }

    @Test
    fun resolveSurfaceContextColors_selectsAppOrDarkTokens() {
        assertSame(
            LightVayuColors,
            resolveSurfaceContextColors(
                appColors = LightVayuColors,
                darkSurfaceContext = DarkSurfaceContext(isDarkContext = false),
            ),
        )
        assertSame(
            DarkVayuColors,
            resolveSurfaceContextColors(
                appColors = DarkVayuColors,
                darkSurfaceContext = DarkSurfaceContext(isDarkContext = false),
            ),
        )
        assertSame(
            NowPlayingDefaultDarkVayuColors,
            resolveSurfaceContextColors(
                appColors = LightVayuColors,
                darkSurfaceContext = DarkSurfaceContext(isDarkContext = true, darkColors = null),
            ),
        )
        val customDark = CoverPalette.extract(
            solidPixels(0xFFBF1A33.toInt()),
            CoverAppearance.DARK,
        ).toNowPlayingDarkVayuColors(dynamicArtworkEnabled = true)
        assertSame(
            customDark,
            resolveSurfaceContextColors(
                appColors = LightVayuColors,
                darkSurfaceContext = DarkSurfaceContext(isDarkContext = true, darkColors = customDark),
            ),
        )
    }

    @Test
    fun sheetAndDialogVeil_meetsTextAndSecondaryContrastAcrossWorstCaseBackdrops() {
        assertTrue(
            "Veil alpha must be in 0.85..0.90 (or raised if needed)",
            VayuGlassSpec.SHEET_DIALOG_VEIL_ALPHA in 0.85f..0.95f,
        )

        val tokenSets = buildList {
            add("Default Light" to LightVayuColors)
            add("Default Dark" to DarkVayuColors)
            add("NowPlaying Default Dark" to NowPlayingDefaultDarkVayuColors)
            for (hue in 0 until 360 step 15) {
                val argb = hsvToArgb(hue.toFloat(), 0.90f, 0.85f)
                add("Dynamic Light h=$hue" to CoverPalette.extract(solidPixels(argb), CoverAppearance.LIGHT).toVayuColors())
                val darkPalette = CoverPalette.extract(solidPixels(argb), CoverAppearance.DARK)
                add("Dynamic Dark h=$hue" to darkPalette.toVayuColors())
                add("Dynamic Dark Context h=$hue" to darkPalette.toNowPlayingDarkVayuColors(true))
            }
            add("Dynamic Fallback" to CoverPalette.FALLBACK.toVayuColors())
            add("Dynamic Fallback Context" to CoverPalette.FALLBACK.toNowPlayingDarkVayuColors(true))
        }

        for ((label, tokens) in tokenSets) {
            val surfaces = worstCaseSheetDialogComposites(tokens)
            var minPrimary = Float.MAX_VALUE
            var minSecondary = Float.MAX_VALUE
            for (surface in surfaces) {
                minPrimary = min(minPrimary, VayuGlassContrast.contrastRatio(tokens.primaryText, surface))
                minSecondary = min(minSecondary, VayuGlassContrast.contrastRatio(tokens.secondaryText, surface))
            }
            assertTrue("$label primaryText contrast $minPrimary < 4.5", minPrimary >= 4.5f)
            assertTrue("$label secondaryText contrast $minSecondary < 3.0", minSecondary >= 3.0f)
        }
    }

    @Test
    fun destructiveTokens_meetContrastOnSheetAndDialogSurfacesInAllModes() {
        val tokenSets = buildList {
            add("Default Light" to LightVayuColors)
            add("Default Dark" to DarkVayuColors)
            add("NowPlaying Default Dark" to NowPlayingDefaultDarkVayuColors)
            for (hue in 0 until 360 step 15) {
                val argb = hsvToArgb(hue.toFloat(), 0.90f, 0.85f)
                add("Dynamic Light h=$hue" to CoverPalette.extract(solidPixels(argb), CoverAppearance.LIGHT).toVayuColors())
                val darkPalette = CoverPalette.extract(solidPixels(argb), CoverAppearance.DARK)
                add("Dynamic Dark h=$hue" to darkPalette.toVayuColors())
                add("Dynamic Dark Context h=$hue" to darkPalette.toNowPlayingDarkVayuColors(true))
            }
            add("Dynamic Fallback" to CoverPalette.FALLBACK.toVayuColors())
            add("Dynamic Fallback Context" to CoverPalette.FALLBACK.toNowPlayingDarkVayuColors(true))
        }

        for ((label, tokens) in tokenSets) {
            val surfaces = worstCaseSheetDialogComposites(tokens)
            var minDestructiveText = Float.MAX_VALUE
            for (surface in surfaces) {
                minDestructiveText = min(
                    minDestructiveText,
                    VayuGlassContrast.contrastRatio(tokens.destructive, surface),
                )
            }
            assertTrue(
                "$label destructive text contrast $minDestructiveText < 4.5",
                minDestructiveText >= 4.5f,
            )

            val buttonContrast = VayuGlassContrast.contrastRatio(tokens.onDestructive, tokens.destructive)
            assertTrue(
                "$label destructive button text contrast $buttonContrast < 4.5",
                buttonContrast >= 4.5f,
            )
        }
    }
}
