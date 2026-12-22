package com.example.vayu.core.designsystem

import androidx.compose.ui.graphics.Color
import com.example.vayu.core.model.ColorTheme
import com.example.vayu.core.model.ColourSource
import com.example.vayu.core.model.ResolvedSchemeKind
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.migrateColourSource
import com.example.vayu.core.model.resolveColourSchemeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceStageBTest {

    @Test
    fun migrateColourSource_respectsExplicitStoredValue() {
        assertEquals(
            ColourSource.WALLPAPER,
            migrateColourSource("THEME", legacyDynamicArtworkEnabled = true, legacyColorTheme = "WALLPAPER"),
        )
        assertEquals(
            ColourSource.WALLPAPER,
            migrateColourSource("UNKNOWN", legacyDynamicArtworkEnabled = true, legacyColorTheme = "CLASSIC"),
        )
        assertEquals(
            ColourSource.WALLPAPER,
            migrateColourSource("wallpaper", legacyDynamicArtworkEnabled = true, legacyColorTheme = "REMOVED_THEME"),
        )
        assertEquals(
            ColourSource.TRACK,
            migrateColourSource("TRACK", legacyDynamicArtworkEnabled = false, legacyColorTheme = "CLASSIC"),
        )
    }

    @Test
    fun migrateColourSource_mapsLegacySettingsWhenNewKeyAbsent() {
        assertEquals(
            ColourSource.TRACK,
            migrateColourSource(null, legacyDynamicArtworkEnabled = true, legacyColorTheme = "CLASSIC"),
        )
        assertEquals(
            ColourSource.WALLPAPER,
            migrateColourSource(null, legacyDynamicArtworkEnabled = false, legacyColorTheme = "REMOVED_THEME"),
        )
        assertEquals(
            ColourSource.WALLPAPER,
            migrateColourSource(null, legacyDynamicArtworkEnabled = null, legacyColorTheme = "CLASSIC"),
        )
        assertEquals(
            ColourSource.WALLPAPER,
            migrateColourSource(null, legacyDynamicArtworkEnabled = false, legacyColorTheme = "WALLPAPER"),
        )
        assertEquals(
            ColourSource.WALLPAPER,
            migrateColourSource(null, legacyDynamicArtworkEnabled = null, legacyColorTheme = null),
        )
    }

    @Test
    fun surfaceStyle_fromStoredValue_migratesLegacyAndHandlesUnknown() {
        assertEquals(SurfaceStyle.GLASS, SurfaceStyle.fromStoredValue("GLASS"))
        assertEquals(SurfaceStyle.FLAT, SurfaceStyle.fromStoredValue("FLAT"))
        assertEquals(SurfaceStyle.GLASS, SurfaceStyle.fromStoredValue("classic"))
        assertEquals(SurfaceStyle.GLASS, SurfaceStyle.fromStoredValue("CLASSIC"))
        assertEquals(SurfaceStyle.FLAT, SurfaceStyle.fromStoredValue("wallpaper"))
        assertEquals(SurfaceStyle.FLAT, SurfaceStyle.fromStoredValue("WALLPAPER"))
        assertEquals(SurfaceStyle.DEFAULT, SurfaceStyle.fromStoredValue(null))
        assertEquals(SurfaceStyle.DEFAULT, SurfaceStyle.fromStoredValue(""))
        assertEquals(SurfaceStyle.DEFAULT, SurfaceStyle.fromStoredValue("UNKNOWN_STYLE"))
    }

    @Test
    fun resolveColourSchemeSource_selectsCorrectSourceAndPassesAmoled() {
        val wallpaper = "wallpaper"
        val track = "track"

        val w = resolveColourSchemeSource(
            colourSource = ColourSource.WALLPAPER,
            wallpaperScheme = wallpaper,
            trackScheme = track,
            amoled = true,
        )
        assertEquals(ResolvedSchemeKind.WALLPAPER, w.kind)
        assertEquals(wallpaper, w.value)
        assertEquals(true, w.amoled)

        val tr = resolveColourSchemeSource(
            colourSource = ColourSource.TRACK,
            wallpaperScheme = wallpaper,
            trackScheme = track,
            amoled = true,
        )
        assertEquals(ResolvedSchemeKind.TRACK, tr.kind)
        assertEquals(track, tr.value)
        assertEquals(true, tr.amoled)

        val fallback = resolveColourSchemeSource(
            colourSource = ColourSource.TRACK,
            wallpaperScheme = wallpaper,
            trackScheme = null,
            amoled = true,
        )
        assertEquals(ResolvedSchemeKind.WALLPAPER, fallback.kind)
        assertEquals(wallpaper, fallback.value)
        assertEquals(true, fallback.amoled)
    }

    @Test
    fun resolveGlassVeilColor_appliesAmoledPillAlphaOnlyForAmoledGlassPillOrBar() {
        val baseVeil = Color(0xFF101010).copy(alpha = 0.88f)
        val expectedAmoledPill = Color.Black.copy(alpha = VayuGlassSpec.AMOLED_PILL_GLASS_ALPHA)

        assertEquals(
            expectedAmoledPill,
            resolveGlassVeilColor(
                veilToken = baseVeil,
                isLight = false,
                isDynamicPalette = false,
                veilAlphaOverride = 0.97f,
                isAmoledBlack = true,
                surfaceRole = SurfaceRole.BAR,
            ),
        )
        assertEquals(
            expectedAmoledPill,
            resolveGlassVeilColor(
                veilToken = baseVeil,
                isLight = false,
                isDynamicPalette = false,
                veilAlphaOverride = 0.72f,
                isAmoledBlack = true,
                surfaceRole = SurfaceRole.PILL,
            ),
        )
        assertEquals(
            baseVeil.copy(alpha = 0.97f),
            resolveGlassVeilColor(
                veilToken = baseVeil,
                isLight = false,
                isDynamicPalette = false,
                veilAlphaOverride = 0.97f,
                isAmoledBlack = true,
                surfaceRole = SurfaceRole.DEFAULT,
            ),
        )
        assertEquals(
            baseVeil.copy(alpha = 0.97f),
            resolveGlassVeilColor(
                veilToken = baseVeil,
                isLight = false,
                isDynamicPalette = false,
                veilAlphaOverride = 0.97f,
                isAmoledBlack = false,
                surfaceRole = SurfaceRole.BAR,
            ),
        )
        assertEquals(
            baseVeil.copy(alpha = 0.96f),
            resolveGlassVeilColor(
                veilToken = baseVeil,
                isLight = true,
                isDynamicPalette = false,
                veilAlphaOverride = 0.96f,
                isAmoledBlack = true,
                surfaceRole = SurfaceRole.PILL,
            ),
        )
        assertEquals(0.82f, VayuGlassSpec.AMOLED_PILL_GLASS_ALPHA, 0.0001f)
        assertEquals(0.94f, VayuGlassSpec.DARK_PILL_GLASS_ALPHA, 0.0001f)
        assertEquals(0.88f, VayuGlassSpec.LIGHT_PILL_GLASS_ALPHA, 0.0001f)
        assertEquals(0f, expectedAmoledPill.red, 0.0001f)
        assertEquals(0f, expectedAmoledPill.green, 0.0001f)
        assertEquals(0f, expectedAmoledPill.blue, 0.0001f)
        assertEquals(VayuGlassSpec.AMOLED_PILL_GLASS_ALPHA, expectedAmoledPill.alpha, 0.005f)
        assertEquals(
            Color.Black.copy(alpha = 0.95f),
            resolveGlassVeilColor(
                veilToken = baseVeil,
                isLight = false,
                isDynamicPalette = false,
                isAmoledBlack = true,
                surfaceRole = SurfaceRole.PILL,
                amoledAlphaOverride = 0.95f,
            ),
        )

        assertFalse(
            shouldDrawGlassLightLayers(
                isAmoledBlack = true,
                isLight = false,
                surfaceRole = SurfaceRole.PILL,
            ),
        )
        assertFalse(
            shouldDrawGlassLightLayers(
                isAmoledBlack = true,
                isLight = false,
                surfaceRole = SurfaceRole.BAR,
            ),
        )
        assertTrue(
            shouldDrawGlassLightLayers(
                isAmoledBlack = true,
                isLight = false,
                surfaceRole = SurfaceRole.DEFAULT,
            ),
        )
        assertTrue(
            shouldDrawGlassLightLayers(
                isAmoledBlack = false,
                isLight = false,
                surfaceRole = SurfaceRole.PILL,
            ),
        )
        assertTrue(
            shouldDrawGlassLightLayers(
                isAmoledBlack = false,
                isLight = false,
                surfaceRole = SurfaceRole.BAR,
            ),
        )
        assertTrue(
            shouldDrawGlassLightLayers(
                isAmoledBlack = true,
                isLight = true,
                surfaceRole = SurfaceRole.PILL,
            ),
        )

        val amoledFlatColors = DarkVayuColors.withAmoledBlack()
        assertEquals(
            AmoledSurfaceColors.SecondarySurface,
            resolveFlatSurfaceFill(
                colors = amoledFlatColors,
                isFloatingOrControl = true,
                immersiveDark = false,
            ),
        )
        assertEquals(
            1f,
            resolveFlatSurfaceFill(
                colors = amoledFlatColors,
                isFloatingOrControl = true,
                immersiveDark = false,
            ).alpha,
            0.0001f,
        )
        assertEquals(
            AmoledSurfaceColors.PrimarySurface,
            resolveFlatSurfaceFill(
                colors = amoledFlatColors,
                isFloatingOrControl = false,
                immersiveDark = false,
            ),
        )
    }
}
