package com.example.vayu.playback

import androidx.media3.common.C
import androidx.media3.common.Player
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.Track
import com.example.vayu.ui.player.splitQueueSectionsWithShuffle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ShuffleQueueOrderTest {

    private fun fakeOrderNext(
        order: IntArray,
        windowIndex: Int,
        repeatMode: Int,
        shuffleEnabled: Boolean,
    ): Int {
        if (!shuffleEnabled) {
            val next = windowIndex + 1
            return if (next < order.size) next else if (repeatMode == Player.REPEAT_MODE_ALL) 0 else C.INDEX_UNSET
        }
        if (repeatMode == Player.REPEAT_MODE_ONE) return windowIndex
        val pos = order.indexOf(windowIndex)
        if (pos < 0) return C.INDEX_UNSET
        return if (pos + 1 < order.size) {
            order[pos + 1]
        } else if (repeatMode == Player.REPEAT_MODE_ALL) {
            order[0]
        } else {
            C.INDEX_UNSET
        }
    }

    @Test
    fun buildUpNextIndices_handlesShuffleOffAndOnAndRepeatModes() {
        val fakeOrder = intArrayOf(2, 0, 4, 1, 3)

        // Shuffle OFF from index 1 -> [2, 3, 4]
        val off = ShuffleQueueOrder.buildUpNextIndices(
            itemCount = 5,
            currentIndex = 1,
            shuffleEnabled = false,
            repeatAll = false,
        ) { idx, rep, shuf -> fakeOrderNext(fakeOrder, idx, rep, shuf) }
        assertEquals(listOf(2, 3, 4), off)

        // Shuffle ON, Repeat OFF from index 0 (position 1 in fakeOrder) -> [4, 1, 3]
        val onRepeatOff = ShuffleQueueOrder.buildUpNextIndices(
            itemCount = 5,
            currentIndex = 0,
            shuffleEnabled = true,
            repeatAll = false,
        ) { idx, rep, shuf -> fakeOrderNext(fakeOrder, idx, rep, shuf) }
        assertEquals(listOf(4, 1, 3), onRepeatOff)

        // Shuffle ON, Repeat ALL from index 0 -> wraps around to [4, 1, 3, 2] and stops before 0
        val onRepeatAll = ShuffleQueueOrder.buildUpNextIndices(
            itemCount = 5,
            currentIndex = 0,
            shuffleEnabled = true,
            repeatAll = true,
        ) { idx, rep, shuf -> fakeOrderNext(fakeOrder, idx, rep, shuf) }
        assertEquals(listOf(4, 1, 3, 2), onRepeatAll)

        // Shuffle ON, Repeat ONE (caller passes repeatAll = false) -> [4, 1, 3]
        val onRepeatOne = ShuffleQueueOrder.buildUpNextIndices(
            itemCount = 5,
            currentIndex = 0,
            shuffleEnabled = true,
            repeatAll = false,
        ) { idx, rep, shuf -> fakeOrderNext(fakeOrder, idx, rep, shuf) }
        assertEquals(listOf(4, 1, 3), onRepeatOne)

        // Last item in shuffle order (index 3) with Repeat OFF -> empty
        val lastItem = ShuffleQueueOrder.buildUpNextIndices(
            itemCount = 5,
            currentIndex = 3,
            shuffleEnabled = true,
            repeatAll = false,
        ) { idx, rep, shuf -> fakeOrderNext(fakeOrder, idx, rep, shuf) }
        assertTrue(lastItem.isEmpty())
    }

    @Test
    fun buildCurrentFirstShuffleOrder_keepsCurrentFirstAndIsValidDifferentPermutation() {
        val previousUpcoming = listOf(0, 1, 3, 4)
        val order = ShuffleQueueOrder.buildCurrentFirstShuffleOrder(
            itemCount = 5,
            currentIndex = 2,
            previousUpcoming = previousUpcoming,
            random = Random(42),
        )
        assertEquals(5, order.size)
        assertEquals(2, order[0])
        assertEquals(setOf(0, 1, 2, 3, 4), order.toSet())
        assertNotEquals(previousUpcoming, order.drop(1))

        // Minimum size with 2 remaining items: still differs from previousUpcoming
        val tinyPrevious = listOf(0, 2)
        val tinyOrder = ShuffleQueueOrder.buildCurrentFirstShuffleOrder(
            itemCount = 3,
            currentIndex = 1,
            previousUpcoming = tinyPrevious,
            random = Random(0),
        )
        assertEquals(1, tinyOrder[0])
        assertEquals(setOf(0, 1, 2), tinyOrder.toSet())
        assertNotEquals(tinyPrevious, tinyOrder.drop(1))
    }

    @Test
    fun splitQueueSectionsWithShuffle_mapsTappedItemToRealQueueIndex() {
        val queue = List(4) { idx ->
            QueueEntry(
                queueUid = 100L + idx,
                track = Track(
                    mediaStoreId = 10L + idx,
                    contentUri = "content://track/$idx",
                    title = "Track $idx",
                    artist = "Artist",
                    artistId = 1L,
                    album = "Album",
                    albumId = 1L,
                    albumArtist = null,
                    genre = null,
                    trackNumber = idx + 1,
                    year = 2024,
                    durationMs = 180_000L,
                    sizeBytes = 10_000_000L,
                    mimeType = "audio/flac",
                    format = AudioFormat.FLAC,
                    displayName = "track_$idx.flac",
                    relativePath = "Music/",
                    dateAddedSec = 1_000L,
                    dateModifiedSec = 1_000L,
                    isTagFallbackChecked = true,
                ),
            )
        }
        val sections = splitQueueSectionsWithShuffle(
            queue = queue,
            currentIndex = 1,
            shuffleEnabled = true,
            shuffledUpNextIndices = listOf(3, 0, 2),
        )
        assertTrue(sections.previouslyPlayed.isEmpty())
        assertEquals(1, sections.current?.queueIndex)
        assertEquals(listOf(3, 0, 2), sections.upNext.map { it.queueIndex })
        assertEquals(listOf(103L, 100L, 102L), sections.upNext.map { it.entry.queueUid })
    }

    @Test
    fun shuffledQueue_containsAllTracksExactlyOnceAndNeverReturnsSingleItemForMultiTrackInput() {
        val tracks = List(12) { it }
        val shuffled = ShuffleQueueOrder.shuffledQueue(tracks, random = Random(123))
        assertEquals(tracks.size, shuffled.size)
        assertEquals(tracks.toSet(), shuffled.toSet())
        assertNotEquals(tracks, shuffled)

        assertTrue(ShuffleQueueOrder.shuffledQueue(emptyList<Int>()).isEmpty())
        assertEquals(listOf(7), ShuffleQueueOrder.shuffledQueue(listOf(7)))
    }
}
