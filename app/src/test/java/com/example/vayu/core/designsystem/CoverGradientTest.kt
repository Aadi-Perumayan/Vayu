package com.example.vayu.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPaletteOptions
import com.example.vayu.core.palette.CoverPixels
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

        // Dynamic mode with usable palette -> pastel in Light, deep dark in Dark
        val dynamicLight = resolveCoverGradientColor(true, true, false, lightPalette)
        assertNotNull(dynamicLight)
        assertEquals(CoverGradientSpec.DYNAMIC_LIGHT_TOP_ALPHA, dynamicLight!!.alpha, 1f / 255f)
        assertEquals(computeCoverMeshMeanColor(lightPalette).copy(alpha = CoverGradientSpec.DYNAMIC_LIGHT_TOP_ALPHA), dynamicLight)

        val dynamicDark = resolveCoverGradientColor(true, true, true, darkPalette)
        assertNotNull(dynamicDark)
        assertEquals(CoverGradientSpec.DYNAMIC_DARK_TOP_ALPHA, dynamicDark!!.alpha, 1f / 255f)
        assertEquals(computeCoverMeshMeanColor(darkPalette).copy(alpha = CoverGradientSpec.DYNAMIC_DARK_TOP_ALPHA), dynamicDark)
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
    fun stopPositionsAndAlphas_fadeMonotonicallyToZeroByConfiguredHeightFraction() {
        val topColor = Color(0xFFA77C61).copy(alpha = 0.25f)
        val stops = buildCoverGradientStops(topColor)

        assertTrue("Expected multi-stop eased ramp (>= 4 stops)", stops.size >= 4)
        assertEquals(0f, stops.first().first, 1e-6f)
        assertEquals(topColor.alpha, stops.first().second.alpha, 1e-6f)
        assertEquals(CoverGradientSpec.GRADIENT_HEIGHT_FRACTION, stops.last().first, 1e-6f)
        assertEquals(0f, stops.last().second.alpha, 1e-6f)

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

        val halfStops = buildCoverGradientStops(topColor, alphaMultiplier = 0.5f)
        assertEquals(topColor.alpha * 0.5f, halfStops.first().second.alpha, 1e-6f)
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

        // Synthetic covers in Dynamic Light & Dark
        for (cover in syntheticCovers) {
            val pixels = solidPixels(cover.r, cover.g, cover.b)

            val lightPalette = CoverPalette.extract(pixels, CoverAppearance.LIGHT, CoverPaletteOptions())
            val lightGrad = resolveCoverGradientColor(true, true, false, lightPalette)
            if (lightGrad != null) {
                val dynamicLightColors = lightPalette.toVayuColors()
                // Against dynamic light tokens AND against Default Light tokens (detail screen when nothing is playing)
                assertGradientContrast("DynamicLight[${cover.name}]", lightGrad, dynamicLightColors, isDefaultTheme = false)
                assertGradientContrast("DynamicLightOnDefault[${cover.name}]", lightGrad, LightVayuColors, isDefaultTheme = true)
            }

            val darkPalette = CoverPalette.extract(pixels, CoverAppearance.DARK, CoverPaletteOptions())
            val darkGrad = resolveCoverGradientColor(true, true, true, darkPalette)
            if (darkGrad != null) {
                val dynamicDarkColors = darkPalette.toVayuColors()
                // Against dynamic dark tokens AND against Default Dark tokens (detail screen when nothing is playing)
                assertGradientContrast("DynamicDark[${cover.name}]", darkGrad, dynamicDarkColors, isDefaultTheme = false)
                assertGradientContrast("DynamicDarkOnDefault[${cover.name}]", darkGrad, DarkVayuColors, isDefaultTheme = true)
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
