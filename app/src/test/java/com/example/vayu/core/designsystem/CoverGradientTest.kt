package com.example.vayu.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.CoverGradientStrength
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverColorSample
import com.example.vayu.core.palette.CoverColorSampler
import com.example.vayu.core.palette.CoverCorner
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPaletteOptions
import com.example.vayu.core.palette.CoverPixels
import com.example.vayu.core.palette.CoverZonePosition
import com.example.vayu.core.palette.OklabMath
import com.example.vayu.core.palette.ZoneColorSample
import com.example.vayu.data.preferences.AppPreferencesDataStore
import com.example.vayu.ui.theme.CoverGradientRoute
import com.example.vayu.ui.theme.CoverGradientSource
import com.example.vayu.ui.theme.resolveCoverGradientSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverGradientTest {

    private data class SyntheticCover(
        val name: String,
        val r: Int,
        val g: Int,
        val b: Int,
    )

    private val syntheticCovers = listOf(
        SyntheticCover("saturated_red", 230, 32, 32),
        SyntheticCover("saturated_green", 24, 190, 64),
        SyntheticCover("saturated_blue", 30, 80, 235),
        SyntheticCover("yellow", 255, 230, 0),
        SyntheticCover("near_white", 244, 242, 238),
        SyntheticCover("near_black", 18, 18, 22),
        SyntheticCover("grey", 128, 128, 132),
        SyntheticCover("warm_amber", 235, 145, 36),
    )

    @Test
    fun decorativeGradientsEnabled_followsCoverGradientSetting() {
        assertTrue(decorativeGradientsEnabled(coverGradientEnabled = true))
        assertFalse(decorativeGradientsEnabled(coverGradientEnabled = false))
    }

    @Test
    fun settingParse_coverGradientEnabledDefaultsTrueWhenMissingAndPersists() = runBlocking {
        val state = MutableStateFlow(emptyPreferences())
        val fakeStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = state
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
                state.updateAndGet { current -> transform(current) }
        }
        val prefs = AppPreferencesDataStore(fakeStore)

        // Missing key -> true
        assertTrue(prefs.coverGradientEnabled.first())

        prefs.setCoverGradientEnabled(false)
        assertEquals(false, prefs.coverGradientEnabled.first())

        prefs.setCoverGradientEnabled(true)
        assertTrue(prefs.coverGradientEnabled.first())

        // Removing key -> true
        fakeStore.updateData { current ->
            current.toMutablePreferences().apply {
                remove(booleanPreferencesKey("cover_gradient_enabled"))
            }
        }
        assertTrue(prefs.coverGradientEnabled.first())
    }

    @Test
    fun settingParse_coverGradientStrengthDefaultsNormalAndPersists() = runBlocking {
        val state = MutableStateFlow(emptyPreferences())
        val fakeStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = state
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
                state.updateAndGet { current -> transform(current) }
        }
        val prefs = AppPreferencesDataStore(fakeStore)

        assertEquals(CoverGradientStrength.NORMAL, prefs.coverGradientStrength.first())

        prefs.setCoverGradientStrength(CoverGradientStrength.SOFT)
        assertEquals(CoverGradientStrength.SOFT, prefs.coverGradientStrength.first())

        prefs.setCoverGradientStrength(CoverGradientStrength.VIVID)
        assertEquals(CoverGradientStrength.VIVID, prefs.coverGradientStrength.first())

        fakeStore.updateData { current ->
            current.toMutablePreferences().apply {
                remove(stringPreferencesKey("cover_gradient_strength"))
            }
        }
        assertEquals(CoverGradientStrength.NORMAL, prefs.coverGradientStrength.first())
    }

    @Test
    fun gradientStrength_softUnchangedChromaOrderingAndInGamutHuePreservation() {
        // Moderate unsaturated color so Soft < Normal < Vivid strictly increases chroma
        val base = Color(0.55f, 0.42f, 0.36f)
        val soft = applyCoverGradientStrength(base, CoverGradientStrength.SOFT)
        val normal = applyCoverGradientStrength(base, CoverGradientStrength.NORMAL)
        val vivid = applyCoverGradientStrength(base, CoverGradientStrength.VIVID)

        assertEquals(base, soft)

        val cSoft = OklabMath.chroma(soft.toOklab().let { com.example.vayu.core.palette.Oklab(it.l, it.a, it.b) })
        val cNormal = OklabMath.chroma(normal.toOklab().let { com.example.vayu.core.palette.Oklab(it.l, it.a, it.b) })
        val cVivid = OklabMath.chroma(vivid.toOklab().let { com.example.vayu.core.palette.Oklab(it.l, it.a, it.b) })
        assertTrue("Expected Soft ($cSoft) < Normal ($cNormal)", cSoft < cNormal)
        assertTrue("Expected Normal ($cNormal) < Vivid ($cVivid)", cNormal < cVivid)

        // Saturated color pushed out of gamut by 1.5x must clamp cleanly into sRGB without shifting hue
        val saturated = Color(0.92f, 0.25f, 0.18f)
        val satLab = saturated.toOklab().let { com.example.vayu.core.palette.Oklab(it.l, it.a, it.b) }
        assertFalse(OklabMath.isInLinearSrgbGamut(satLab.l, satLab.a * 1.5f, satLab.b * 1.5f))

        val clampedVivid = applyCoverGradientStrength(saturated, CoverGradientStrength.VIVID)
        assertTrue(clampedVivid.red in 0f..1f)
        assertTrue(clampedVivid.green in 0f..1f)
        assertTrue(clampedVivid.blue in 0f..1f)

        val clampedLab = clampedVivid.toOklab().let { com.example.vayu.core.palette.Oklab(it.l, it.a, it.b) }
        val origHue = OklabMath.hueDegrees(satLab)
        val clampedHue = OklabMath.hueDegrees(clampedLab)
        val hueDiff = kotlin.math.min(
            kotlin.math.abs(origHue - clampedHue),
            360f - kotlin.math.abs(origHue - clampedHue),
        )
        assertTrue("Expected hue shift <= 1.5 deg after gamut reduction, got $hueDiff", hueDiff <= 1.5f)
    }

    @Test
    fun gradientColorSelection_coversSettingOffDefaultAndDynamicModes() {
        val lightPalette = CoverPalette.extract(
            pixels = solidPixels(235, 145, 36),
            appearance = CoverAppearance.LIGHT,
        )
        val darkPalette = CoverPalette.extract(
            pixels = solidPixels(235, 145, 36),
            appearance = CoverAppearance.DARK,
        )

        // Setting off -> always null
        assertNull(resolveCoverGradientColor(false, true, false, lightPalette))
        assertNull(resolveCoverGradientColor(false, true, true, darkPalette))
        assertNull(resolveCoverGradientColor(false, false, false, null))
        assertNull(resolveCoverGradientColor(false, false, true, null))

        // Default artwork mode -> fixed warm accent at mode alpha
        assertEquals(
            LightVayuColors.accent.copy(alpha = CoverGradientSpec.DEFAULT_LIGHT_TOP_ALPHA),
            resolveCoverGradientColor(true, false, false, lightPalette),
        )
        assertEquals(
            DarkVayuColors.accent.copy(alpha = CoverGradientSpec.DEFAULT_DARK_TOP_ALPHA),
            resolveCoverGradientColor(true, false, true, darkPalette),
        )

        // Dynamic mode without palette or with fallback -> null
        assertNull(resolveCoverGradientColor(true, true, false, null))
        assertNull(resolveCoverGradientColor(true, true, true, null))
        assertNull(resolveCoverGradientColor(true, true, false, CoverPalette.FALLBACK))
        assertNull(resolveCoverGradientColor(true, true, true, CoverPalette.FALLBACK))

        // Dynamic mode with usable palette -> pastel in Light, deep dark in Dark, 3 stops
        val lightStops = resolveCoverGradientColors(true, true, false, lightPalette, CoverGradientStrength.NORMAL)
        assertNotNull(lightStops)
        assertEquals(CoverGradientSpec.DYNAMIC_LIGHT_TOP_ALPHA, lightStops!!.primary.alpha, 1f / 255f)
        assertEquals(CoverGradientSpec.DYNAMIC_LIGHT_TOP_ALPHA, lightStops.secondary.alpha, 1f / 255f)
        assertEquals(CoverGradientSpec.DYNAMIC_LIGHT_TOP_ALPHA, lightStops.accent.alpha, 1f / 255f)

        val darkStops = resolveCoverGradientColors(true, true, true, darkPalette, CoverGradientStrength.NORMAL)
        assertNotNull(darkStops)
        assertEquals(CoverGradientSpec.DYNAMIC_DARK_TOP_ALPHA, darkStops!!.primary.alpha, 1f / 255f)
        assertEquals(CoverGradientSpec.DYNAMIC_DARK_TOP_ALPHA, darkStops.secondary.alpha, 1f / 255f)
        assertEquals(CoverGradientSpec.DYNAMIC_DARK_TOP_ALPHA, darkStops.accent.alpha, 1f / 255f)
    }

    @Test
    fun routeSourceSelection_resolvesPerRouteAndFallsBackCleanly() {
        val current = dummyTrack(1L, "Current")
        val lastPlayed = dummyTrack(2L, "LastPlayed")
        val newestAlbum = dummyTrack(3L, "NewestAlbum")
        val albumCover = dummyTrack(4L, "AlbumCover")
        val playlistFirst = dummyTrack(5L, "PlaylistFirst")
        val smartFirst = dummyTrack(6L, "SmartFirst")

        // Tabs & Settings: current or last played
        assertEquals(
            CoverGradientSource.TrackCover(current),
            resolveCoverGradientSource(CoverGradientRoute.TAB, currentTrack = current, lastPlayedTrack = lastPlayed),
        )
        assertEquals(
            CoverGradientSource.TrackCover(lastPlayed),
            resolveCoverGradientSource(CoverGradientRoute.TAB, currentTrack = null, lastPlayedTrack = lastPlayed),
        )
        assertEquals(
            CoverGradientSource.None,
            resolveCoverGradientSource(CoverGradientRoute.TAB, currentTrack = null, lastPlayedTrack = null, homeHeroFallbackTrack = newestAlbum),
        )
        assertEquals(
            CoverGradientSource.TrackCover(current),
            resolveCoverGradientSource(CoverGradientRoute.SETTINGS, currentTrack = current, lastPlayedTrack = lastPlayed),
        )
        assertEquals(
            CoverGradientSource.TrackCover(lastPlayed),
            resolveCoverGradientSource(CoverGradientRoute.SETTINGS, currentTrack = null, lastPlayedTrack = lastPlayed),
        )
        assertEquals(
            CoverGradientSource.None,
            resolveCoverGradientSource(CoverGradientRoute.SETTINGS),
        )

        // Home: hero subject (current -> lastPlayed -> newestAlbum -> None)
        assertEquals(
            CoverGradientSource.TrackCover(current),
            resolveCoverGradientSource(
                CoverGradientRoute.HOME,
                currentTrack = current,
                lastPlayedTrack = lastPlayed,
                homeHeroFallbackTrack = newestAlbum,
            ),
        )
        assertEquals(
            CoverGradientSource.TrackCover(lastPlayed),
            resolveCoverGradientSource(
                CoverGradientRoute.HOME,
                currentTrack = null,
                lastPlayedTrack = lastPlayed,
                homeHeroFallbackTrack = newestAlbum,
            ),
        )
        assertEquals(
            CoverGradientSource.TrackCover(newestAlbum),
            resolveCoverGradientSource(
                CoverGradientRoute.HOME,
                currentTrack = null,
                lastPlayedTrack = null,
                homeHeroFallbackTrack = newestAlbum,
            ),
        )
        assertEquals(
            CoverGradientSource.None,
            resolveCoverGradientSource(CoverGradientRoute.HOME),
        )

        // Album detail
        assertEquals(
            CoverGradientSource.TrackCover(albumCover),
            resolveCoverGradientSource(CoverGradientRoute.ALBUM_DETAIL, currentTrack = current, albumCoverTrack = albumCover),
        )
        assertEquals(
            CoverGradientSource.None,
            resolveCoverGradientSource(CoverGradientRoute.ALBUM_DETAIL, currentTrack = current, albumCoverTrack = null),
        )

        // Playlist detail: custom cover overrides first track, otherwise first track fallback, else None
        assertEquals(
            CoverGradientSource.CustomCover("/covers/custom.jpg", 123L),
            resolveCoverGradientSource(
                CoverGradientRoute.PLAYLIST_DETAIL,
                playlistCustomCoverPath = "/covers/custom.jpg",
                playlistUpdatedAtMs = 123L,
                playlistFirstTrack = playlistFirst,
            ),
        )
        assertEquals(
            CoverGradientSource.TrackCover(playlistFirst),
            resolveCoverGradientSource(
                CoverGradientRoute.PLAYLIST_DETAIL,
                playlistCustomCoverPath = "   ",
                playlistFirstTrack = playlistFirst,
            ),
        )
        assertEquals(
            CoverGradientSource.None,
            resolveCoverGradientSource(
                CoverGradientRoute.PLAYLIST_DETAIL,
                playlistCustomCoverPath = null,
                playlistFirstTrack = null,
            ),
        )

        // Smart list: first track or None
        assertEquals(
            CoverGradientSource.TrackCover(smartFirst),
            resolveCoverGradientSource(CoverGradientRoute.SMART_LIST_DETAIL, smartListFirstTrack = smartFirst),
        )
        assertEquals(
            CoverGradientSource.None,
            resolveCoverGradientSource(CoverGradientRoute.SMART_LIST_DETAIL, smartListFirstTrack = null),
        )

        // Other routes -> None
        assertEquals(
            CoverGradientSource.None,
            resolveCoverGradientSource(CoverGradientRoute.OTHER, currentTrack = current),
        )
    }

    @Test
    fun sampleGradient_preservesVividZonesAndNeutralHazeAndStrengthAndHomeSpan() {
        val redGoldSample = CoverColorSample(
            zoneColors = listOf(
                ZoneColorSample(0xFFE02020.toInt(), CoverZonePosition.TOP_LEFT),
                ZoneColorSample(0xFFF2B705.toInt(), CoverZonePosition.TOP_RIGHT),
                ZoneColorSample(0xFF2855C8.toInt(), CoverZonePosition.BOTTOM_LEFT),
            ),
            brightestCorner = CoverCorner.TOP_RIGHT,
            isNeutral = false,
        )

        // Setting off -> null
        assertNull(
            resolveCoverGradientColorsFromSample(
                enabled = false,
                dynamicArtworkEnabled = true,
                isDarkAppearance = true,
                colorSample = redGoldSample,
            ),
        )

        // Default mode -> warm cream/brown accent unchanged
        val defaultLight = resolveCoverGradientColorsFromSample(
            enabled = true,
            dynamicArtworkEnabled = false,
            isDarkAppearance = false,
            colorSample = redGoldSample,
        )!!
        assertEquals(
            LightVayuColors.accent.copy(alpha = CoverGradientSpec.DEFAULT_LIGHT_TOP_ALPHA),
            defaultLight.primary,
        )

        // Dynamic mode -> luminous vivid stops respecting Soft < Normal < Vivid
        val softDark = resolveCoverGradientColorsFromSample(
            enabled = true,
            dynamicArtworkEnabled = true,
            isDarkAppearance = true,
            colorSample = redGoldSample,
            strength = CoverGradientStrength.SOFT,
            heightFraction = CoverGradientSpec.HOME_GRADIENT_HEIGHT_FRACTION,
        )!!
        val vividDark = resolveCoverGradientColorsFromSample(
            enabled = true,
            dynamicArtworkEnabled = true,
            isDarkAppearance = true,
            colorSample = redGoldSample,
            strength = CoverGradientStrength.VIVID,
            heightFraction = CoverGradientSpec.HOME_GRADIENT_HEIGHT_FRACTION,
        )!!
        assertFalse(softDark.isNeutralHaze)
        assertEquals(CoverGradientSpec.HOME_GRADIENT_HEIGHT_FRACTION, softDark.heightFraction, 1e-5f)
        val builtHome = buildCoverGradientStops(vividDark)
        assertEquals(CoverGradientSpec.HOME_GRADIENT_HEIGHT_FRACTION, builtHome.last().first, 1e-4f)
        assertEquals(0f, builtHome.last().second.alpha, 1e-5f)
        assertGradientContrast("SampleVividDark", vividDark.primary, DarkVayuColors, isDefaultTheme = true)

        // Neutral sample -> frosted neutral white/grey haze (R==G==B), zero invented hues
        val neutralSample = CoverColorSample.NEUTRAL_DEFAULT.copy(brightestCorner = CoverCorner.TOP_RIGHT)
        for (isDark in listOf(false, true)) {
            val hazeStops = resolveCoverGradientColorsFromSample(
                enabled = true,
                dynamicArtworkEnabled = true,
                isDarkAppearance = isDark,
                colorSample = neutralSample,
                strength = CoverGradientStrength.VIVID,
            )!!
            assertTrue(hazeStops.isNeutralHaze)
            assertEquals(CoverCorner.TOP_RIGHT.xFraction, hazeStops.brightestXFraction, 1e-5f)
            for (c in listOf(hazeStops.primary, hazeStops.secondary, hazeStops.accent)) {
                assertEquals(c.red, c.green, 0.005f)
                assertEquals(c.green, c.blue, 0.005f)
            }
            val theme = if (isDark) DarkVayuColors else LightVayuColors
            assertGradientContrast("NeutralHaze[isDark=$isDark]", hazeStops.primary, theme, isDefaultTheme = true)
        }
    }

    @Test
    fun stopPositionsAndAlphas_fadeMonotonicallyToZeroByConfiguredHeightFraction() {
        val multiStops = CoverGradientStops(
            primary = Color(0xFF2855C8).copy(alpha = 0.22f),
            secondary = Color(0xFFE6397A).copy(alpha = 0.22f),
            accent = Color(0xFFE68A2E).copy(alpha = 0.22f),
        )
        val stops = buildCoverGradientStops(multiStops)

        assertTrue("Expected 6..8 stops, got ${stops.size}", stops.size in 6..8)
        assertEquals(0f, stops.first().first, 1e-6f)
        assertEquals(multiStops.primary.alpha, stops.first().second.alpha, 1e-6f)
        assertEquals(CoverGradientSpec.GRADIENT_HEIGHT_FRACTION, stops.last().first, 1e-6f)
        assertEquals(0f, stops.last().second.alpha, 1e-6f)

        // Intermediate OKLab stop between blue (primary) and pink (secondary) retains chroma (not muddy grey)
        val midOklab = stops[1].second.toOklab()
        val midChroma = OklabMath.chroma(com.example.vayu.core.palette.Oklab(midOklab.l, midOklab.a, midOklab.b))
        assertTrue("Expected OKLab intermediate stop to stay chromatic, was $midChroma", midChroma > 0.08f)

        for (i in 1 until stops.size) {
            assertTrue(
                "Stop positions must strictly increase: ${stops[i - 1].first} -> ${stops[i].first}",
                stops[i].first > stops[i - 1].first,
            )
            assertTrue(
                "Stop alphas must strictly decrease: ${stops[i - 1].second.alpha} -> ${stops[i].second.alpha}",
                stops[i].second.alpha < stops[i - 1].second.alpha,
            )
        }

        val halfStops = buildCoverGradientStops(multiStops, alphaMultiplier = 0.5f)
        assertEquals(multiStops.primary.alpha * 0.5f, halfStops.first().second.alpha, 1e-6f)
        assertEquals(0f, halfStops.last().second.alpha, 1e-6f)
    }

    @Test
    fun strongestGradientArea_preservesTextAndGlyphContrastInLightAndDark() {
        // Default Light & Dark
        val defaultLightGradient = resolveCoverGradientColor(
            enabled = true,
            dynamicArtworkEnabled = false,
            isDarkAppearance = false,
            palette = null,
        )!!
        assertGradientContrast(
            label = "DefaultLight",
            gradientColor = defaultLightGradient,
            themeColors = LightVayuColors,
            isDefaultTheme = true,
        )

        val defaultDarkGradient = resolveCoverGradientColor(
            enabled = true,
            dynamicArtworkEnabled = false,
            isDarkAppearance = true,
            palette = null,
        )!!
        assertGradientContrast(
            label = "DefaultDark",
            gradientColor = defaultDarkGradient,
            themeColors = DarkVayuColors,
            isDefaultTheme = true,
        )

        // Synthetic covers in Dynamic Light & Dark across Primary, Secondary, and Accent at VIVID
        val multiColorGrid = multiColorGridPixels()
        val coverCases = syntheticCovers.map { it.name to solidPixels(it.r, it.g, it.b) } +
            listOf("multi_color_grid" to multiColorGrid)

        for ((name, pixels) in coverCases) {
            val lightPalette = CoverPalette.extract(pixels, CoverAppearance.LIGHT, CoverPaletteOptions())
            val lightStops = resolveCoverGradientColors(
                enabled = true,
                dynamicArtworkEnabled = true,
                isDarkAppearance = false,
                palette = lightPalette,
                strength = CoverGradientStrength.VIVID,
            )
            if (lightStops != null) {
                val dynamicLightColors = lightPalette.toVayuColors()
                for ((stopLabel, stopColor) in listOf(
                    "primary" to lightStops.primary,
                    "secondary" to lightStops.secondary,
                    "accent" to lightStops.accent,
                )) {
                    assertGradientContrast("DynamicLight[$name][$stopLabel]", stopColor, dynamicLightColors, isDefaultTheme = false)
                    assertGradientContrast("DynamicLightOnDefault[$name][$stopLabel]", stopColor, LightVayuColors, isDefaultTheme = true)
                }
            }

            val darkPalette = CoverPalette.extract(pixels, CoverAppearance.DARK, CoverPaletteOptions())
            val darkStops = resolveCoverGradientColors(
                enabled = true,
                dynamicArtworkEnabled = true,
                isDarkAppearance = true,
                palette = darkPalette,
                strength = CoverGradientStrength.VIVID,
            )
            if (darkStops != null) {
                val dynamicDarkColors = darkPalette.toVayuColors()
                for ((stopLabel, stopColor) in listOf(
                    "primary" to darkStops.primary,
                    "secondary" to darkStops.secondary,
                    "accent" to darkStops.accent,
                )) {
                    assertGradientContrast("DynamicDark[$name][$stopLabel]", stopColor, dynamicDarkColors, isDefaultTheme = false)
                    assertGradientContrast("DynamicDarkOnDefault[$name][$stopLabel]", stopColor, DarkVayuColors, isDefaultTheme = true)
                }
            }
        }
    }

    private fun assertGradientContrast(
        label: String,
        gradientColor: Color,
        themeColors: VayuColors,
        isDefaultTheme: Boolean,
    ) {
        val topBackground = gradientColor.compositeOver(themeColors.background)
        val baseBackdrops = buildList {
            add("background" to topBackground)
            if (isDefaultTheme) {
                add("primarySurface" to gradientColor.compositeOver(themeColors.primarySurface))
                add("secondarySurface" to gradientColor.compositeOver(themeColors.secondarySurface))
            } else {
                add("glassOverGradient" to themeColors.glassSurface.compositeOver(topBackground))
            }
        }
        for ((surfaceName, topBackdrop) in baseBackdrops) {
            val primaryTextContrast = VayuGlassContrast.contrastRatio(themeColors.primaryText, topBackdrop)
            assertTrue(
                "$label on $surfaceName: primaryText contrast $primaryTextContrast < 4.5",
                primaryTextContrast >= 4.5f,
            )

            val secondaryTextContrast = VayuGlassContrast.contrastRatio(themeColors.secondaryText, topBackdrop)
            assertTrue(
                "$label on $surfaceName: secondaryText contrast $secondaryTextContrast < 4.5",
                secondaryTextContrast >= 4.5f,
            )

            val accentTextContrast = VayuGlassContrast.contrastRatio(themeColors.accentText, topBackdrop)
            assertTrue(
                "$label on $surfaceName: accentText contrast $accentTextContrast < 4.5",
                accentTextContrast >= 4.5f,
            )

            // Glyphs & outlines >= 3.0:1
            assertTrue(
                "$label on $surfaceName: primary glyph contrast < 3.0",
                primaryTextContrast >= 3.0f,
            )
            assertTrue(
                "$label on $surfaceName: secondary glyph contrast < 3.0",
                secondaryTextContrast >= 3.0f,
            )
            if (isDefaultTheme && surfaceName != "secondarySurface") {
                val accentGlyphContrast = VayuGlassContrast.contrastRatio(themeColors.accent, topBackdrop)
                assertTrue(
                    "$label on $surfaceName: accent glyph contrast $accentGlyphContrast < 3.0",
                    accentGlyphContrast >= 3.0f,
                )
            }
        }
    }

    private fun solidPixels(r: Int, g: Int, b: Int, width: Int = 64, height: Int = 64): CoverPixels {
        val argb = (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)
        return CoverPixels(width, height, IntArray(width * height) { argb })
    }

    private fun multiColorGridPixels(): CoverPixels {
        val zoneColors = intArrayOf(
            0xFF2855B8.toInt(), 0xFF3A6EC8.toInt(), 0xFF24499E.toInt(),
            0xFFD96432.toInt(), 0xFF2A58B0.toInt(), 0xFFE6397A.toInt(),
            0xFF2E8B57.toInt(), 0xFF244890.toInt(), 0xFF335CA8.toInt(),
        )
        val w = 24
        val h = 24
        val out = IntArray(w * h)
        for (y in 0 until h) {
            val row = (y * 3) / h
            for (x in 0 until w) {
                val col = (x * 3) / w
                out[y * w + x] = zoneColors[row * 3 + col]
            }
        }
        return CoverPixels(w, h, out)
    }

    private fun dummyTrack(id: Long, title: String): Track = Track(
        mediaStoreId = id,
        contentUri = "content://media/external/audio/media/$id",
        title = title,
        artist = "Artist",
        artistId = id,
        album = "Album",
        albumId = id * 10,
        albumArtist = null,
        genre = null,
        trackNumber = 1,
        year = 2024,
        durationMs = 180_000L,
        sizeBytes = 1024L,
        mimeType = "audio/flac",
        format = AudioFormat.FLAC,
        displayName = "$title.flac",
        relativePath = "Music/",
        dateAddedSec = 1_000L,
        dateModifiedSec = 1_000L,
        isTagFallbackChecked = true,
    )
}
