package com.example.vayu.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistDuplicateTest {

    @Test
    fun checkPlaylistDuplicates_noDuplicates_returnsAllAsNew() {
        val tracks = listOf(track(1L), track(2L), track(3L))
        val result = checkPlaylistDuplicates(tracks, setOf(10L, 20L))
        assertFalse(result.hasDuplicates)
        assertEquals(0, result.duplicateCount)
        assertEquals(3, result.totalCount)
        assertEquals(listOf(1L, 2L, 3L), result.newTracks.map { it.mediaStoreId })
    }

    @Test
    fun checkPlaylistDuplicates_partialDuplicates_countsAndFiltersNew() {
        val tracks = listOf(track(1L), track(2L), track(3L), track(4L))
        val result = checkPlaylistDuplicates(tracks, setOf(2L, 4L, 99L))
        assertTrue(result.hasDuplicates)
        assertEquals(2, result.duplicateCount)
        assertEquals(4, result.totalCount)
        assertEquals(listOf(1L, 3L), result.newTracks.map { it.mediaStoreId })
    }

    @Test
    fun checkPlaylistDuplicates_allDuplicates_returnsEmptyNewTracks() {
        val tracks = listOf(track(1L), track(2L))
        val result = checkPlaylistDuplicates(tracks, setOf(1L, 2L))
        assertTrue(result.hasDuplicates)
        assertEquals(2, result.duplicateCount)
        assertEquals(2, result.totalCount)
        assertTrue(result.newTracks.isEmpty())
    }

    private fun track(id: Long) = Track(
        mediaStoreId = id,
        contentUri = "content://test/$id",
        title = "Track $id",
        artist = "Artist",
        artistId = 1L,
        album = "Album",
        albumId = 1L,
        albumArtist = null,
        genre = null,
        trackNumber = 1,
        year = 2024,
        durationMs = 1000L,
        sizeBytes = 1000L,
        mimeType = "audio/flac",
        format = AudioFormat.FLAC,
        displayName = "track_$id",
        relativePath = "Music/",
        dateAddedSec = 1000L,
        dateModifiedSec = 1000L,
        isTagFallbackChecked = true,
    )
}
