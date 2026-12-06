package com.example.vayu.ui.components

import androidx.compose.ui.unit.Constraints
import com.example.vayu.core.designsystem.DarkVayuColors
import com.example.vayu.core.designsystem.LightVayuColors
import com.example.vayu.core.designsystem.VayuGlassContrast
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.TrackFilterState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedListComponentsTest {

    @Test
    fun shouldShowFlacBadge_onlyForFlacOrVerifiedFlacCodec() {
        assertTrue(shouldShowFlacBadge(sampleTrack(format = AudioFormat.FLAC)))
        assertTrue(shouldShowFlacBadge(sampleTrack(format = AudioFormat.WAV, verifiedCodec = "flac")))
        assertFalse(shouldShowFlacBadge(sampleTrack(format = AudioFormat.MP3)))
        assertFalse(shouldShowFlacBadge(sampleTrack(format = AudioFormat.OPUS)))
        assertFalse(shouldShowFlacBadge(sampleTrack(format = AudioFormat.M4A, verifiedCodec = "ALAC")))
        assertFalse(shouldShowFlacBadge(sampleTrack(format = AudioFormat.WAV, verifiedCodec = "PCM")))
    }

    @Test
    fun formatActiveFiltersSummary_formatsExpectedSummary() {
        assertEquals("", formatActiveFiltersSummary(TrackFilterState()))
        assertEquals(
            "Lossless · Favorites",
            formatActiveFiltersSummary(TrackFilterState(losslessOnly = true, favoritesOnly = true)),
        )
        assertEquals(
            "Lossless · FLAC · M4A / AAC · Classical · Device root",
            formatActiveFiltersSummary(
                TrackFilterState(
                    losslessOnly = true,
                    formats = setOf(AudioFormat.FLAC, AudioFormat.M4A),
                    genres = setOf("Classical"),
                    folders = setOf(""),
                ),
            ),
        )
    }

    @Test
    fun defaultThemes_flacBadgeAndRowText_meetWcag45Contrast() {
        for (tokens in listOf(LightVayuColors, DarkVayuColors)) {
            val primaryOnBg = VayuGlassContrast.contrastRatio(tokens.primaryText, tokens.background)
            val secondaryOnBg = VayuGlassContrast.contrastRatio(tokens.secondaryText, tokens.background)
            val accentOnSelected = VayuGlassContrast.contrastRatio(tokens.accentText, tokens.selectedFill)
            val primaryOnSelected = VayuGlassContrast.contrastRatio(tokens.primaryText, tokens.selectedFill)
            val secondaryOnSelected = VayuGlassContrast.contrastRatio(tokens.secondaryText, tokens.selectedFill)

            assertTrue("primaryOnBg=$primaryOnBg", primaryOnBg >= 4.5f)
            assertTrue("secondaryOnBg=$secondaryOnBg", secondaryOnBg >= 4.5f)
            assertTrue("accentOnSelected=$accentOnSelected", accentOnSelected >= 4.5f)
            assertTrue("primaryOnSelected=$primaryOnSelected", primaryOnSelected >= 4.5f)
            assertTrue("secondaryOnSelected=$secondaryOnSelected", secondaryOnSelected >= 4.5f)
        }
    }

    @Test
    fun resolveLibraryToolRowSingleLinePlan_expandsLeadingWhenFitsOnSingleRow() {
        val plan = resolveLibraryToolRowSingleLinePlan(
            maxWidth = 900,
            leadingIntrinsicWidth = 260,
            trailingWidths = listOf(144, 144),
            gapPx = 24,
        )

        assertEquals(LibraryToolRowSingleLinePlan(availableLeadingWidth = 564), plan)
    }

    @Test
    fun resolveLibraryToolRowSingleLinePlan_fitsExactBoundary() {
        // 260 + 144 + 144 + 2 * 24 = 596
        val plan = resolveLibraryToolRowSingleLinePlan(
            maxWidth = 596,
            leadingIntrinsicWidth = 260,
            trailingWidths = listOf(144, 144),
            gapPx = 24,
        )

        assertEquals(LibraryToolRowSingleLinePlan(availableLeadingWidth = 260), plan)
    }

    @Test
    fun resolveLibraryToolRowSingleLinePlan_returnsNullWhenOverflowingOrUnbounded() {
        assertNull(
            resolveLibraryToolRowSingleLinePlan(
                maxWidth = 595,
                leadingIntrinsicWidth = 260,
                trailingWidths = listOf(144, 144),
                gapPx = 24,
            ),
        )
        assertNull(
            resolveLibraryToolRowSingleLinePlan(
                maxWidth = Constraints.Infinity,
                leadingIntrinsicWidth = 260,
                trailingWidths = listOf(144, 144),
                gapPx = 24,
            ),
        )
    }

    private fun sampleTrack(
        format: AudioFormat,
        verifiedCodec: String? = null,
    ): Track = Track(
        mediaStoreId = 1L,
        contentUri = "content://media/external/audio/media/1",
        title = "Sample",
        artist = "Artist",
        artistId = 1L,
        album = "Album",
        albumId = 1L,
        albumArtist = null,
        genre = "Classical",
        trackNumber = 1,
        year = 2024,
        durationMs = 180_000L,
        sizeBytes = 10_000_000L,
        mimeType = "audio/flac",
        format = format,
        displayName = "sample.flac",
        relativePath = "Music/",
        dateAddedSec = 1_700_000_000L,
        dateModifiedSec = 1_700_000_000L,
        isTagFallbackChecked = true,
        verifiedCodec = verifiedCodec,
    )
}
