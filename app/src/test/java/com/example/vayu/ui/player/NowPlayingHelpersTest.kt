package com.example.vayu.ui.player

import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.unit.dp
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.TechnicalAudioInfo
import com.example.vayu.ui.adaptive.VayuAdaptiveLayoutInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
