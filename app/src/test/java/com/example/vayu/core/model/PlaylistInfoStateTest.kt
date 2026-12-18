package com.example.vayu.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistInfoStateTest {

    @Test
    fun computePlaylistInfoState_emptyList_returnsZerosAndDash() {
        val state = computePlaylistInfoState(emptyList())
        assertEquals(0, state.songCount)
        assertEquals(0L, state.totalDurationMs)
        assertEquals(0L, state.totalSizeBytes)
        assertEquals(0, state.hiResCount)
        assertEquals("—", state.formatsSummary)
        assertFalse(state.isScanningAudioInfo)
    }

    @Test
    fun computePlaylistInfoState_uncheckedTrack_showsScanning() {
        val tracks = listOf(
            sampleTrack(id = 1L, format = AudioFormat.FLAC, bitDepth = 24, sampleRateHz = 96_000, checked = true),
            sampleTrack(id = 2L, format = AudioFormat.MP3, bitDepth = null, sampleRateHz = null, checked = false),
        )
        val state = computePlaylistInfoState(tracks)
        assertEquals(2, state.songCount)
        assertTrue(state.isScanningAudioInfo)
        assertEquals("Scanning\u2026", state.formatsSummary)
    }

    @Test
    fun computePlaylistInfoState_checkedTracks_computesHiResAndTop4Formats() {
        val tracks = listOf(
            sampleTrack(id = 1L, format = AudioFormat.FLAC, bitDepth = 24, sampleRateHz = 96_000, checked = true, durationMs = 120_000L, sizeBytes = 10_000L),
            sampleTrack(id = 2L, format = AudioFormat.FLAC, bitDepth = 16, sampleRateHz = 44_100, checked = true, durationMs = 180_000L, sizeBytes = 5_000L),
            sampleTrack(id = 3L, format = AudioFormat.FLAC, bitDepth = 16, sampleRateHz = 88_200, checked = true, durationMs = 60_000L, sizeBytes = 8_000L),
            sampleTrack(id = 4L, format = AudioFormat.MP3, bitDepth = null, sampleRateHz = 44_100, checked = true),
            sampleTrack(id = 5L, format = AudioFormat.MP3, bitDepth = null, sampleRateHz = 44_100, checked = true),
            sampleTrack(id = 6L, format = AudioFormat.WAV, bitDepth = 24, sampleRateHz = 48_000, checked = true),
            sampleTrack(id = 7L, format = AudioFormat.OGG, bitDepth = null, sampleRateHz = 44_100, checked = true),
            sampleTrack(id = 8L, format = AudioFormat.M4A, bitDepth = null, sampleRateHz = 44_100, checked = true),
        )
        val state = computePlaylistInfoState(tracks)
        assertEquals(8, state.songCount)
        assertFalse(state.isScanningAudioInfo)
        assertEquals(3, state.hiResCount)
        assertEquals("FLAC 3 · MP3 2 · M4A 1 · OGG 1 +1 more", state.formatsSummary)
    }

    @Test
    fun formatPlaylistDuration_formatsHoursMinutesSeconds() {
        assertEquals("0 min", formatPlaylistDuration(0L))
        assertEquals("45 sec", formatPlaylistDuration(45_000L))
        assertEquals("12 min", formatPlaylistDuration(12 * 60_000L))
        assertEquals("3 h", formatPlaylistDuration(3 * 3_600_000L))
        assertEquals("3 h 12 min", formatPlaylistDuration(3 * 3_600_000L + 12 * 60_000L))
    }

    private fun sampleTrack(
        id: Long,
        format: AudioFormat,
        bitDepth: Int?,
        sampleRateHz: Int?,
        checked: Boolean,
        durationMs: Long = 1000L,
        sizeBytes: Long = 1000L,
    ) = Track(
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
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        mimeType = "audio/flac",
        format = format,
        displayName = "track_$id",
        relativePath = "Music/",
        dateAddedSec = 1000L,
        dateModifiedSec = 1000L,
        isTagFallbackChecked = true,
        sampleRateHz = sampleRateHz,
        bitDepth = bitDepth,
        audioInfoChecked = checked,
    )
}
