package com.example.vayu.ui.player

import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.vayu.core.designsystem.VayuGlassContrast
import com.example.vayu.core.designsystem.toNowPlayingDarkVayuColors
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.core.model.TechnicalAudioInfo
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverColorSample
import com.example.vayu.core.palette.CoverCorner
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import com.example.vayu.core.palette.CoverZonePosition
import com.example.vayu.core.palette.PaletteColorMath
import com.example.vayu.core.palette.ZoneColorSample
import com.example.vayu.data.preferences.AppPreferencesDataStore
import com.example.vayu.ui.adaptive.VayuAdaptiveLayoutInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NowPlayingHelpersTest {

    @Test
    fun rewind10_clampsToZeroAndDisabledWhenUnknownOrUnloaded() {
        assertEquals(15_000L, computeRewind10TargetMs(25_000L, 200_000L, isLoaded = true))
        assertEquals(0L, computeRewind10TargetMs(4_000L, 200_000L, isLoaded = true))
        assertEquals(0L, computeRewind10TargetMs(0L, 200_000L, isLoaded = true))
        assertEquals(0L, computeRewind10TargetMs(-500L, 200_000L, isLoaded = true))
        assertNull(computeRewind10TargetMs(15_000L, 0L, isLoaded = true))
        assertNull(computeRewind10TargetMs(15_000L, -1L, isLoaded = true))
        assertNull(computeRewind10TargetMs(15_000L, 200_000L, isLoaded = false))
    }

    @Test
    fun forward10_clampsToDurationAndDisabledWhenUnknownOrUnloaded() {
        assertEquals(35_000L, computeForward10TargetMs(25_000L, 200_000L, isLoaded = true))
        assertEquals(200_000L, computeForward10TargetMs(195_000L, 200_000L, isLoaded = true))
        assertEquals(200_000L, computeForward10TargetMs(200_000L, 200_000L, isLoaded = true))
        assertEquals(200_000L, computeForward10TargetMs(250_000L, 200_000L, isLoaded = true))
        assertNull(computeForward10TargetMs(15_000L, 0L, isLoaded = true))
        assertNull(computeForward10TargetMs(15_000L, -1L, isLoaded = true))
        assertNull(computeForward10TargetMs(15_000L, 200_000L, isLoaded = false))
    }

    @Test
    fun resolveNowPlayingCodecTag_showsFormatOnlyAndHidesWhenUnknown() {
        assertEquals("FLAC", resolveNowPlayingCodecTag(AudioFormat.FLAC, null))
        assertEquals("MP3", resolveNowPlayingCodecTag(AudioFormat.MP3, null))
        assertEquals(
            "FLAC",
            resolveNowPlayingCodecTag(
                AudioFormat.FLAC,
                TechnicalAudioInfo(codec = "flac", bitDepth = 24, sampleRateHz = 96_000),
            ),
        )
        assertEquals(
            "ALAC",
            resolveNowPlayingCodecTag(
                AudioFormat.M4A,
                TechnicalAudioInfo(codec = "alac", bitDepth = 16, sampleRateHz = 44_100),
            ),
        )
        assertEquals(
            "M4A",
            resolveNowPlayingCodecTag(
                AudioFormat.M4A,
                TechnicalAudioInfo(codec = "Unknown"),
            ),
        )
        assertNull(resolveNowPlayingCodecTag(null, null))
        assertNull(resolveNowPlayingCodecTag(null, TechnicalAudioInfo(codec = "   ")))
        assertNull(resolveNowPlayingCodecTag(null, TechnicalAudioInfo(codec = "Unknown")))
    }

    @Test
    fun seekTimeAndStateDescriptionFormatting_matchesExpectedFormats() {
        assertEquals("00:00", formatTime(0L))
        assertEquals("00:00", formatTime(-1_000L))
        assertEquals("01:23", formatTime(83_000L))
        assertEquals("1:02:03", formatTime(3_723_000L))

        assertEquals("-03:33", formatRemainingTime(83_000L, 296_000L))
        assertEquals("-00:00", formatRemainingTime(300_000L, 296_000L))
        assertEquals("-00:00", formatRemainingTime(0L, 0L))

        assertEquals("1:23 of 4:56", formatSeekStateDescription(83_000L, 296_000L))
        assertEquals("0:00 of 4:56", formatSeekStateDescription(-500L, 296_000L))
        assertEquals("4:56 of 4:56", formatSeekStateDescription(350_000L, 296_000L))
        assertEquals("1:01:05 of 1:02:05", formatSeekStateDescription(3_665_000L, 3_725_000L))
        assertEquals("0:00", formatSeekStateDescription(12_000L, 0L))
    }

    @Test
    fun selectNowPlayingLayoutMode_picksPortraitLandscapeAndExpandedVariants() {
        val phonePortrait = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Compact,
            heightSizeClass = WindowHeightSizeClass.Medium,
        )
        assertEquals(NowPlayingLayoutMode.PORTRAIT, selectNowPlayingLayoutMode(phonePortrait))
        assertEquals(310.dp, resolveNowPlayingCoverMaxDp(NowPlayingLayoutMode.PORTRAIT))

        val tabletPortrait = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Medium,
            heightSizeClass = WindowHeightSizeClass.Expanded,
        )
        assertEquals(NowPlayingLayoutMode.PORTRAIT, selectNowPlayingLayoutMode(tabletPortrait))

        val phoneLandscape = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            heightSizeClass = WindowHeightSizeClass.Compact,
        )
        assertEquals(NowPlayingLayoutMode.TWO_PANE_LANDSCAPE, selectNowPlayingLayoutMode(phoneLandscape))
        assertEquals(310.dp, resolveNowPlayingCoverMaxDp(NowPlayingLayoutMode.TWO_PANE_LANDSCAPE))

        val tabletExpanded = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            heightSizeClass = WindowHeightSizeClass.Expanded,
        )
        assertEquals(NowPlayingLayoutMode.TWO_PANE_EXPANDED, selectNowPlayingLayoutMode(tabletExpanded))
        assertEquals(420.dp, resolveNowPlayingCoverMaxDp(NowPlayingLayoutMode.TWO_PANE_EXPANDED))
    }

    @Test
    fun nowPlayingBackground_parseDefaultsAndHandlesUnknownValues() {
        assertEquals(NowPlayingBackground.COVER_FILL, NowPlayingBackground.fromStoredValue(null))
        assertEquals(NowPlayingBackground.COVER_FILL, NowPlayingBackground.fromStoredValue(""))
        assertEquals(NowPlayingBackground.COVER_FILL, NowPlayingBackground.fromStoredValue("UNKNOWN_MODE"))
        assertEquals(NowPlayingBackground.COVER_FILL, NowPlayingBackground.fromStoredValue("COVER_FILL"))
        assertEquals(NowPlayingBackground.GRADIENT_MESH, NowPlayingBackground.fromStoredValue("GRADIENT_MESH"))
        assertEquals(NowPlayingBackground.PLAIN_BLACK, NowPlayingBackground.fromStoredValue("PLAIN_BLACK"))
    }

    @Test
    fun selectNowPlayingLayoutVariant_coversCoverFillAndClassicAdaptiveVariants() {
        val portrait = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Compact,
            heightSizeClass = WindowHeightSizeClass.Medium,
        )
        val landscape = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            heightSizeClass = WindowHeightSizeClass.Compact,
        )
        val tablet = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            heightSizeClass = WindowHeightSizeClass.Expanded,
        )

        assertEquals(
            NowPlayingLayoutVariant.COVER_FILL_PORTRAIT,
            selectNowPlayingLayoutVariant(portrait, NowPlayingBackground.COVER_FILL),
        )
        assertEquals(
            NowPlayingLayoutVariant.COVER_FILL_TWO_PANE_LANDSCAPE,
            selectNowPlayingLayoutVariant(landscape, NowPlayingBackground.COVER_FILL),
        )
        assertEquals(
            NowPlayingLayoutVariant.COVER_FILL_TWO_PANE_EXPANDED,
            selectNowPlayingLayoutVariant(tablet, NowPlayingBackground.COVER_FILL),
        )

        assertEquals(
            NowPlayingLayoutVariant.CLASSIC_PORTRAIT,
            selectNowPlayingLayoutVariant(portrait, NowPlayingBackground.GRADIENT_MESH),
        )
        assertEquals(
            NowPlayingLayoutVariant.CLASSIC_TWO_PANE_LANDSCAPE,
            selectNowPlayingLayoutVariant(landscape, NowPlayingBackground.GRADIENT_MESH),
        )
        assertEquals(
            NowPlayingLayoutVariant.CLASSIC_TWO_PANE_EXPANDED,
            selectNowPlayingLayoutVariant(tablet, NowPlayingBackground.PLAIN_BLACK),
        )
    }

    @Test
    fun computeCoverFillPortraitHeightDp_clampsBetween42And52Percent() {
        val compact640 = computeCoverFillPortraitHeightDp(640.dp)
        assertEquals(640.dp * 0.42f, compact640)

        val tall892 = computeCoverFillPortraitHeightDp(892.dp)
        assertEquals(892.dp * 0.52f, tall892)

        val mid760 = computeCoverFillPortraitHeightDp(760.dp)
        assertEquals(370.dp, mid760)
        assertTrue(mid760 >= 760.dp * 0.42f && mid760 <= 760.dp * 0.52f)
    }

    @Test
    fun coverGestures_doubleTapSwipeAndEdgeInsetDecisions() {
        assertEquals(CoverDoubleTapSide.REWIND, resolveCoverDoubleTapSide(100f, 400f))
        assertEquals(CoverDoubleTapSide.REWIND, resolveCoverDoubleTapSide(199.9f, 400f))
        assertEquals(CoverDoubleTapSide.FORWARD, resolveCoverDoubleTapSide(200f, 400f))
        assertEquals(CoverDoubleTapSide.FORWARD, resolveCoverDoubleTapSide(399f, 400f))
        assertNull(resolveCoverDoubleTapSide(100f, 0f))
        assertNull(resolveCoverDoubleTapSide(-1f, 400f))

        // 25% of 400 = 100
        assertEquals(
            CoverHorizontalSwipeAction.NONE,
            resolveCoverHorizontalSwipeAction(-99f, 400f, -200f, 500f),
        )
        assertEquals(
            CoverHorizontalSwipeAction.NEXT,
            resolveCoverHorizontalSwipeAction(-100f, 400f, 0f, 500f),
        )
        assertEquals(
            CoverHorizontalSwipeAction.NEXT,
            resolveCoverHorizontalSwipeAction(-20f, 400f, -550f, 500f),
        )
        assertEquals(
            CoverHorizontalSwipeAction.PREVIOUS,
            resolveCoverHorizontalSwipeAction(100f, 400f, 0f, 500f),
        )
        assertEquals(
            CoverHorizontalSwipeAction.PREVIOUS,
            resolveCoverHorizontalSwipeAction(20f, 400f, 550f, 500f),
        )

        assertTrue(isWithinHorizontalEdgeInset(10f, 1080f, leftInsetPx = 48f, rightInsetPx = 48f))
        assertTrue(isWithinHorizontalEdgeInset(1050f, 1080f, leftInsetPx = 48f, rightInsetPx = 48f))
        assertFalse(isWithinHorizontalEdgeInset(200f, 1080f, leftInsetPx = 48f, rightInsetPx = 48f))

        assertEquals(32f, clampCoverHorizontalNudgePx(120f, 32f), 0.001f)
        assertEquals(-32f, clampCoverHorizontalNudgePx(-120f, 32f), 0.001f)
        assertEquals(18f, clampCoverHorizontalNudgePx(18f, 32f), 0.001f)
    }

    @Test
    fun readabilityGradient_meetsContrastOnPureWhiteCover() {
        val whitePixels = IntArray(16) { 0xFFFFFFFF.toInt() }
        val whitePalette = CoverPalette.extract(
            CoverPixels(width = 4, height = 4, argb = whitePixels),
            CoverAppearance.DARK,
        )
        val dynamicBgToken = whitePalette.toNowPlayingDarkVayuColors(dynamicArtworkEnabled = true).background
        val overlayTokens = listOf(
            resolveReadabilityOverlayColor(dynamicArtworkEnabled = false, darkBackgroundToken = dynamicBgToken),
            resolveReadabilityOverlayColor(dynamicArtworkEnabled = true, darkBackgroundToken = dynamicBgToken),
        )
        val alphas = listOf(READABILITY_ALPHA_AT_TITLE, READABILITY_ALPHA_AT_BOTTOM)
        val backdrops = listOf(Color.White, Color(0xFFF5F1EA), Color(0xFF171513))

        for (backdrop in backdrops) {
            for (overlayColor in overlayTokens) {
                for (alpha in alphas) {
                    val composite = compositeReadabilityBackground(
                        backdropColor = backdrop,
                        overlayColor = overlayColor,
                        overlayAlpha = alpha,
                    )
                    // Title text (#FFFFFF) >= 4.5:1
                    assertTrue(VayuGlassContrast.contrastRatio(NowPlayingPrimaryWhite, composite) >= 4.5f)
                    // Artist text (75% white) >= 4.5:1
                    assertTrue(VayuGlassContrast.contrastRatio(NowPlayingSecondaryWhite, composite) >= 4.5f)
                    // Seek times (80% white) >= 4.5:1
                    assertTrue(VayuGlassContrast.contrastRatio(NowPlayingTimesWhite, composite) >= 4.5f)
                    // Transport & icon glyphs (#FFFFFF) >= 3.0:1
                    assertTrue(VayuGlassContrast.contrastRatio(NowPlayingPrimaryWhite, composite) >= 3.0f)
                }
            }
        }
    }

    @Test
    fun blurredCoverCache_keysDeterministicallyAndEvictsFourthEntry() {
        val t1 = Track(
            mediaStoreId = 1L,
            contentUri = "content://audio/1",
            title = "A",
            artist = "Artist",
            artistId = 1L,
            album = "Album",
            albumId = 1L,
            albumArtist = "Artist",
            genre = null,
            trackNumber = 1,
            year = 2024,
            durationMs = 180_000L,
            sizeBytes = 1024L,
            mimeType = "audio/flac",
            format = AudioFormat.FLAC,
            displayName = "a.flac",
            relativePath = "Music/",
            dateAddedSec = 100L,
            dateModifiedSec = 100L,
            isTagFallbackChecked = false,
        )
        val t2 = t1.copy(mediaStoreId = 2L, albumId = 2L)
        val t3 = t1.copy(mediaStoreId = 3L, albumId = 3L)
        val t4 = t1.copy(mediaStoreId = 4L, albumId = 4L)

        val k1 = buildBlurredCoverCacheKey(t1)
        val k2 = buildBlurredCoverCacheKey(t2)
        val k3 = buildBlurredCoverCacheKey(t3)
        val k4 = buildBlurredCoverCacheKey(t4)
        assertNotEquals(k1, k2)
        assertEquals(k1, buildBlurredCoverCacheKey(t1))

        val cache = BlurredCoverLruCache<String>(maxEntries = 3)
        cache.put(k1, "bmp1")
        cache.put(k2, "bmp2")
        cache.put(k3, "bmp3")
        // Touch k1 so k2 becomes least-recently-used.
        assertEquals("bmp1", cache.get(k1))

        cache.put(k4, "bmp4")
        assertEquals(3, cache.size())
        assertTrue(cache.containsKey(k1))
        assertFalse(cache.containsKey(k2))
        assertTrue(cache.containsKey(k3))
        assertTrue(cache.containsKey(k4))
    }

    @Test
    fun blurArgbPixels_smoothsHighContrastPixelsWithOpaqueAlpha() {
        val w = 16
        val h = 16
        val pixels = IntArray(w * h) { idx ->
            if ((idx % w) < w / 2) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
        }
        blurArgbPixels(pixels = pixels, width = w, height = h, radius = 3, passes = 3)
        val midLeft = pixels[(h / 2) * w + (w / 2 - 1)]
        val midRight = pixels[(h / 2) * w + (w / 2)]
        val leftRed = (midLeft ushr 16) and 0xFF
        val rightRed = (midRight ushr 16) and 0xFF
        assertTrue(leftRed in 100..220)
        assertTrue(rightRed in 40..170)
        assertEquals(0xFF, (midLeft ushr 24) and 0xFF)
    }

    @Test
    fun appPreferencesDataStore_nowPlayingBackgroundKeyParsesDefaultAndUnknown() = runBlocking {
        val state = MutableStateFlow(emptyPreferences())
        val fakeDataStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = state
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                val next = transform(state.value)
                state.value = next
                return next
            }
        }
        val prefs = AppPreferencesDataStore(fakeDataStore)

        assertEquals(NowPlayingBackground.COVER_FILL, prefs.nowPlayingBackground.first())

        prefs.setNowPlayingBackground(NowPlayingBackground.PLAIN_BLACK)
        assertEquals("PLAIN_BLACK", state.value[stringPreferencesKey("now_playing_background")])
        assertEquals(NowPlayingBackground.PLAIN_BLACK, prefs.nowPlayingBackground.first())

        fakeDataStore.updateData { current ->
            current.toMutablePreferences().apply {
                this[stringPreferencesKey("now_playing_background")] = "CORRUPT_VALUE"
            }
        }
        assertEquals(NowPlayingBackground.COVER_FILL, prefs.nowPlayingBackground.first())
    }

    @Test
    fun coverFillBlurIsLighter_andScrimEnsuresContrastFromLuminance() {
        assertTrue(BLUR_RADIUS_PX < 12)
        assertTrue(BLUR_BOX_PASSES < 3)

        val darkScrim = computeRequiredDarkScrimAlpha(backgroundLuminance = 0.05f)
        assertEquals(COVER_FILL_BASE_SCRIM_ALPHA, darkScrim, 1e-4f)

        val whiteLuminance = 1.0f
        val whiteScrim = computeRequiredDarkScrimAlpha(backgroundLuminance = whiteLuminance)
        assertTrue("Expected white cover scrim > 0.45f, was $whiteScrim", whiteScrim > 0.45f)
        val compositedWhite = PaletteColorMath.blendRgb(
            baseArgb = CoverPalette.COLOR_WHITE,
            overlayArgb = CoverPalette.DARK_SCRIM_COLOR,
            overlayAlpha = whiteScrim,
        )
        val contrast = PaletteColorMath.contrastRatio(CoverPalette.COLOR_WHITE, compositedWhite)
        assertTrue("Expected contrast >= 4.5:1 over pure white, was $contrast", contrast >= 4.5f)
    }

    @Test
    fun gradientMeshSpec_placesZoneGlowsAndNeutralHazeTowardBrightestCorner() {
        val colorful = CoverColorSample(
            zoneColors = listOf(
                ZoneColorSample(0xFFE02020.toInt(), CoverZonePosition.TOP_LEFT),
                ZoneColorSample(0xFFF2B705.toInt(), CoverZonePosition.TOP_RIGHT),
                ZoneColorSample(0xFF2855C8.toInt(), CoverZonePosition.BOTTOM_RIGHT),
            ),
            brightestCorner = CoverCorner.TOP_RIGHT,
            isNeutral = false,
        )
        val colorSpec = buildNowPlayingMeshGlowSpec(colorful, dynamicArtworkEnabled = true)
        assertFalse(colorSpec.isNeutralHaze)
        assertEquals(3, colorSpec.spots.size)
        assertEquals(CoverZonePosition.TOP_LEFT.xFraction, colorSpec.spots[0].centerXFraction, 1e-4f)
        assertEquals(CoverZonePosition.TOP_RIGHT.xFraction, colorSpec.spots[1].centerXFraction, 1e-4f)
        assertEquals(CoverZonePosition.BOTTOM_RIGHT.yFraction, colorSpec.spots[2].centerYFraction, 1e-4f)

        for (spot in colorSpec.spots) {
            val blended = PaletteColorMath.blendRgb(colorSpec.baseFillArgb, spot.colorArgb, spot.centerAlpha)
            val scrimmed = PaletteColorMath.blendRgb(blended, CoverPalette.DARK_SCRIM_COLOR, colorSpec.scrimAlpha)
            val contrast = PaletteColorMath.contrastRatio(CoverPalette.COLOR_WHITE, scrimmed)
            assertTrue("Expected mesh contrast >= 4.5:1, was $contrast", contrast >= 4.5f)
        }

        val neutral = CoverColorSample.NEUTRAL_DEFAULT.copy(brightestCorner = CoverCorner.BOTTOM_RIGHT)
        val neutralSpec = buildNowPlayingMeshGlowSpec(neutral, dynamicArtworkEnabled = true)
        assertTrue(neutralSpec.isNeutralHaze)
        assertEquals(CoverCorner.BOTTOM_RIGHT.xFraction, neutralSpec.spots[0].centerXFraction, 1e-4f)
        assertEquals(CoverCorner.BOTTOM_RIGHT.yFraction, neutralSpec.spots[0].centerYFraction, 1e-4f)
        for (spot in neutralSpec.spots) {
            val r = (spot.colorArgb ushr 16) and 0xFF
            val g = (spot.colorArgb ushr 8) and 0xFF
            val b = spot.colorArgb and 0xFF
            assertEquals(r, g)
            assertEquals(g, b)
        }
        val peakNeutral = PaletteColorMath.blendRgb(
            neutralSpec.baseFillArgb,
            neutralSpec.spots[0].colorArgb,
            neutralSpec.spots[0].centerAlpha,
        )
        val scrimmedNeutral = PaletteColorMath.blendRgb(
            peakNeutral,
            CoverPalette.DARK_SCRIM_COLOR,
            neutralSpec.scrimAlpha,
        )
        assertTrue(PaletteColorMath.contrastRatio(CoverPalette.COLOR_WHITE, scrimmedNeutral) >= 4.5f)
    }
}
