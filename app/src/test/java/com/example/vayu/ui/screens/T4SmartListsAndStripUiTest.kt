package com.example.vayu.ui.screens

import androidx.compose.ui.graphics.compositeOver
import com.example.vayu.core.designsystem.DarkVayuColors
import com.example.vayu.core.designsystem.LightVayuColors
import com.example.vayu.core.designsystem.VayuGlassContrast
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.SmartPlaylist
import com.example.vayu.core.model.SmartPlaylistType
import com.example.vayu.core.model.Track
import com.example.vayu.ui.components.ALPHABET_STRIP_RESTING_NORMAL_ALPHA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class T4SmartListsAndStripUiTest {

    private fun sampleTrack(id: Long): Track = Track(
        mediaStoreId = id,
        contentUri = "content://media/external/audio/media/$id",
        title = "Track $id",
        artist = "Artist $id",
        artistId = id,
        album = "Album $id",
        albumId = id,
        albumArtist = null,
        genre = "Jazz",
        trackNumber = 1,
        year = 2024,
        durationMs = 180_000L,
        sizeBytes = 10_000_000L,
        mimeType = "audio/flac",
        format = AudioFormat.FLAC,
        displayName = "track_$id.flac",
        relativePath = "Music/",
        dateAddedSec = 1_000L,
        dateModifiedSec = 1_000L,
        isTagFallbackChecked = true,
    )

    @Test
    fun smartListsPill_defaultCollapsed_toggles_keepsAcrossRecomposition_andHidesWhenEmpty() {
        val initialTabState = PlaylistsTabUiState()
        assertFalse(initialTabState.isSmartListsExpanded)

        val emptyState = resolveSmartListsPillState(
            smartPlaylists = emptyList(),
            isExpanded = true,
        )
        assertFalse(emptyState.isVisible)
        assertEquals(0, emptyState.visibleCount)
        assertFalse(emptyState.isExpanded)

        val threeLists = listOf(
            SmartPlaylist(SmartPlaylistType.FAVORITES, listOf(sampleTrack(1L))),
            SmartPlaylist(SmartPlaylistType.RECENTLY_ADDED, listOf(sampleTrack(2L))),
            SmartPlaylist(SmartPlaylistType.LOSSLESS, listOf(sampleTrack(3L))),
        )
        val collapsedState = resolveSmartListsPillState(
            smartPlaylists = threeLists,
            isExpanded = false,
        )
        assertTrue(collapsedState.isVisible)
        assertEquals(3, collapsedState.visibleCount)
        assertFalse(collapsedState.isExpanded)

        // Toggle expanded and re-evaluate with updated smart list data (simulating recomposition/update)
        var expandedFlag = true
        val expandedState = resolveSmartListsPillState(
            smartPlaylists = threeLists,
            isExpanded = expandedFlag,
        )
        assertTrue(expandedState.isVisible)
        assertTrue(expandedState.isExpanded)
        assertEquals(3, expandedState.visibleCount)

        val updatedLists = threeLists.dropLast(1)
        val recomposedState = resolveSmartListsPillState(
            smartPlaylists = updatedLists,
            isExpanded = expandedFlag,
        )
        assertTrue(recomposedState.isVisible)
        assertTrue(recomposedState.isExpanded)
        assertEquals(2, recomposedState.visibleCount)

        expandedFlag = !expandedFlag
        val collapsedAgain = resolveSmartListsPillState(
            smartPlaylists = updatedLists,
            isExpanded = expandedFlag,
        )
        assertFalse(collapsedAgain.isExpanded)
    }

    @Test
    fun alphabetStrip_restingLetters_meet3To1ContrastInLightAndDark() {
        for ((label, colors) in listOf("Light" to LightVayuColors, "Dark" to DarkVayuColors)) {
            val restingGlyph = colors.secondaryText
                .copy(alpha = ALPHABET_STRIP_RESTING_NORMAL_ALPHA)
                .compositeOver(colors.background)
            val ratio = VayuGlassContrast.contrastRatio(restingGlyph, colors.background)
            assertTrue(
                "$label resting alphabet strip contrast $ratio < 3.0 (alpha=$ALPHABET_STRIP_RESTING_NORMAL_ALPHA)",
                ratio >= 3.0f,
            )
        }
    }
}
