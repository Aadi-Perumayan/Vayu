package com.example.vayu.ui.player

import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.Track
import com.example.vayu.playback.QueueEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class QueueExtrasTest {

    private fun fakeTrack(id: Long) = Track(
        mediaStoreId = id,
        contentUri = "content://media/external/audio/media/$id",
        title = "Track $id",
        artist = "Artist",
        artistId = 1L,
        album = "Album",
        albumId = 1L,
        albumArtist = null,
        genre = null,
        trackNumber = id.toInt(),
        year = 2024,
        durationMs = 180_000L,
        sizeBytes = 5_000_000L,
        mimeType = "audio/flac",
        format = AudioFormat.FLAC,
        displayName = "track_$id.flac",
        relativePath = "Music/",
        dateAddedSec = 1_700_000_000L,
        dateModifiedSec = 1_700_000_000L,
        isTagFallbackChecked = false,
    )

    private fun fakeQueue(count: Int): List<QueueEntry> =
        (1..count).map { idx ->
            QueueEntry(queueUid = idx.toLong(), track = fakeTrack(idx.toLong()))
        }

    @Test
    fun splitQueueSections_separatesPreviouslyPlayedCurrentAndUpNextWithoutDuplication() {
        val queue = fakeQueue(5)
        val sections = splitQueueSections(queue, currentIndex = 2)

        assertEquals(listOf(1L, 2L), sections.previouslyPlayed.map { it.queueUid })
        assertEquals(3L, sections.current?.queueUid)
        assertEquals(listOf(4L, 5L), sections.upNext.map { it.queueUid })
        assertEquals(
            queue.size,
            sections.previouslyPlayed.size + (if (sections.current != null) 1 else 0) + sections.upNext.size,
        )
    }

    @Test
    fun splitQueueSections_handlesFirstAndLastAndInvalidIndices() {
        val queue = fakeQueue(3)

        val atStart = splitQueueSections(queue, currentIndex = 0)
        assertTrue(atStart.previouslyPlayed.isEmpty())
        assertEquals(1L, atStart.current?.queueUid)
        assertEquals(listOf(2L, 3L), atStart.upNext.map { it.queueUid })

        val atEnd = splitQueueSections(queue, currentIndex = 2)
        assertEquals(listOf(1L, 2L), atEnd.previouslyPlayed.map { it.queueUid })
        assertEquals(3L, atEnd.current?.queueUid)
        assertTrue(atEnd.upNext.isEmpty())

        val empty = splitQueueSections(emptyList(), currentIndex = -1)
        assertTrue(empty.previouslyPlayed.isEmpty())
        assertNull(empty.current)
        assertTrue(empty.upNext.isEmpty())
    }

    @Test
    fun defaultQueuePlaylistName_startsWithQueuePrefixAndFormattedDate() {
        val fixedTimeMs = 1_733_313_600_000L // Dec 4, 2024 UTC
        val name = defaultQueuePlaylistName(nowMs = fixedTimeMs, locale = Locale.US)
        assertTrue(name.startsWith("Queue, "))
        assertTrue(name.length > "Queue, ".length)
    }
}
