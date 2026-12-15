package com.example.vayu.ui.components

import androidx.compose.ui.graphics.Color
import com.example.vayu.core.designsystem.DarkVayuColors
import com.example.vayu.core.designsystem.NowPlayingDefaultDarkVayuColors
import com.example.vayu.core.designsystem.toNowPlayingDarkVayuColors
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    @Test
    fun computeSplashExitPlan_logoAndIconKnown_returnsFlyWithinDurationCap() {
        val logoBounds = SplashRectPx(left = 60f, top = 120f, right = 192f, bottom = 252f)
        val iconBounds = SplashRectPx(left = 108f, top = 768f, right = 972f, bottom = 1632f)

        val plan = computeSplashExitPlan(
            logoBounds = logoBounds,
            iconViewBounds = iconBounds,
            reducedMotion = false,
            isActivityFinishing = false,
        )

        assertTrue(plan is SplashExitPlan.Fly)
        val fly = plan as SplashExitPlan.Fly
        // Logo is up and to the left of centered splash icon
        assertTrue(fly.translationX < -300f)
        assertTrue(fly.translationY < -800f)
        // Scale matches glyph size ratio (~0.215 for 132px badge vs 864px adaptive view)
        assertTrue(fly.targetScale in 0.15f..0.35f)
        assertTrue(fly.flyDurationMs in 1L..SPLASH_MAX_DURATION_MS)
        assertTrue(fly.backgroundFadeDurationMs in 1L..SPLASH_MAX_DURATION_MS)
        assertTrue(fly.crossfadeStartFraction in 0.5f..0.95f)
    }

    @Test
    fun computeSplashExitPlan_unknownBoundsOrReducedMotion_returnsFallbackOrNone() {
        val iconBounds = SplashRectPx(left = 108f, top = 768f, right = 972f, bottom = 1632f)
        val logoBounds = SplashRectPx(left = 60f, top = 120f, right = 192f, bottom = 252f)

        // Unknown logo bounds -> short fade <= 150ms
        val missingLogoPlan = computeSplashExitPlan(
            logoBounds = null,
            iconViewBounds = iconBounds,
            reducedMotion = false,
        )
        assertTrue(missingLogoPlan is SplashExitPlan.Fade)
        assertTrue((missingLogoPlan as SplashExitPlan.Fade).durationMs <= 150L)

        // Empty or null icon bounds -> short fade <= 150ms
        val missingIconPlan = computeSplashExitPlan(
            logoBounds = logoBounds,
            iconViewBounds = null,
            reducedMotion = false,
        )
        assertTrue(missingIconPlan is SplashExitPlan.Fade)
        assertTrue((missingIconPlan as SplashExitPlan.Fade).durationMs <= 150L)

        // Reduced motion -> None (instant)
        val reducedPlan = computeSplashExitPlan(
            logoBounds = logoBounds,
            iconViewBounds = iconBounds,
            reducedMotion = true,
        )
        assertEquals(SplashExitPlan.None, reducedPlan)

        // Activity finishing -> None (instant)
        val finishingPlan = computeSplashExitPlan(
            logoBounds = logoBounds,
            iconViewBounds = iconBounds,
            reducedMotion = false,
            isActivityFinishing = true,
        )
        assertEquals(SplashExitPlan.None, finishingPlan)
    }

    @Test
    fun shouldPlayOpeningLogoTransition_playsOnlyOnColdLauncherStartWithoutReducedMotion() {
        assertTrue(
            shouldPlayOpeningLogoTransition(
                hasPlayedInProcess = false,
                hasSavedInstanceState = false,
                isLauncherIntent = true,
                reducedMotion = false,
            ),
        )
        assertFalse(
            shouldPlayOpeningLogoTransition(
                hasPlayedInProcess = true,
                hasSavedInstanceState = false,
                isLauncherIntent = true,
                reducedMotion = false,
            ),
        )
        assertFalse(
            shouldPlayOpeningLogoTransition(
                hasPlayedInProcess = false,
                hasSavedInstanceState = true,
                isLauncherIntent = true,
                reducedMotion = false,
            ),
        )
        assertFalse(
            shouldPlayOpeningLogoTransition(
                hasPlayedInProcess = false,
                hasSavedInstanceState = false,
                isLauncherIntent = false,
                reducedMotion = false,
            ),
        )
        assertFalse(
            shouldPlayOpeningLogoTransition(
                hasPlayedInProcess = false,
                hasSavedInstanceState = false,
                isLauncherIntent = true,
                reducedMotion = true,
            ),
        )
    }

    @Test
    fun computeOpeningOverlayFlyPlan_requiresMeasuredTargetAndComputesFlyToHeader() {
        val overlay = SplashRectPx(left = 0f, top = 0f, right = 1080f, bottom = 2400f)
        val target = SplashRectPx(left = 60f, top = 120f, right = 192f, bottom = 252f)

        assertNull(
            computeOpeningOverlayFlyPlan(
                overlayBounds = overlay,
                targetLogoBounds = SplashRectPx(0f, 0f, 0f, 0f),
                splashIconBounds = null,
                defaultSplashIconSizePx = 864f,
            ),
        )

        val plan = computeOpeningOverlayFlyPlan(
            overlayBounds = overlay,
            targetLogoBounds = target,
            splashIconBounds = SplashRectPx(left = 108f, top = 768f, right = 972f, bottom = 1632f),
            defaultSplashIconSizePx = 864f,
        )
        assertNotNull(plan)
        plan!!
        assertTrue(plan.startScale > 1f)
        assertEquals(1f, plan.endScale, 0.0001f)
        assertTrue(plan.endTranslationX < 0f)
        assertTrue(plan.endTranslationY < 0f)
    }

    private fun solidPixels(width: Int, height: Int, argb: Int): CoverPixels =
        CoverPixels(width, height, IntArray(width * height) { argb })
}
