package com.example.vayu.playback

import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CollageLayoutSelectorTest {

    private fun track(id: Long, albumId: Long): Track = Track(
        mediaStoreId = id,
        contentUri = "content://media/external/audio/media/$id",
        title = "Track $id",
        artist = "Artist",
        artistId = 1L,
        album = "Album $albumId",
        albumId = albumId,
        albumArtist = null,
        genre = null,
        trackNumber = id.toInt(),
        year = 2024,
        durationMs = 180_000L,
        sizeBytes = 10_000_000L,
        mimeType = "audio/flac",
        format = AudioFormat.FLAC,
        displayName = "track_$id.flac",
        relativePath = "Music/",
        dateAddedSec = 0L,
        dateModifiedSec = 0L,
        isTagFallbackChecked = true,
    )

    @Test
    fun noArtworkReturnsEmptyPlan() {
        val plan = CollageLayoutSelector.selectPlan(
            tracks = listOf(track(1L, 10L), track(2L, 20L)),
            artKeyOfTrack = { null },
            artByKey = emptyMap<String, String>(),
        )
        assertTrue(plan is CollageLayoutPlan.Empty)
    }

    @Test
    fun singleDominantArtworkSelectedWhenOneAlbumHasMajority() {
        val tracks = listOf(
            track(1L, 100L),
            track(2L, 100L),
            track(3L, 100L),
            track(4L, 200L),
        )
        val artMap = mapOf("100" to "Art100", "200" to "Art200")

        val plan = CollageLayoutSelector.selectPlan(
            tracks = tracks,
            artKeyOfTrack = { it.albumId.toString() },
            artByKey = artMap,
        )

        assertTrue(plan is CollageLayoutPlan.SingleDominant)
        assertEquals("Art100", (plan as CollageLayoutPlan.SingleDominant).art)
    }

    @Test
    fun fourDistinctArtworksProduce2x2Grid() {
        val tracks = listOf(
            track(1L, 10L),
            track(2L, 20L),
            track(3L, 30L),
            track(4L, 40L),
        )
        val artMap = mapOf("10" to "A", "20" to "B", "30" to "C", "40" to "D")

        val plan = CollageLayoutSelector.selectPlan(
            tracks = tracks,
            artKeyOfTrack = { it.albumId.toString() },
            artByKey = artMap,
        )

        assertTrue(plan is CollageLayoutPlan.Grid2x2)
        assertEquals(listOf("A", "B", "C", "D"), (plan as CollageLayoutPlan.Grid2x2).quadrants)
    }

    @Test
    fun twoBalancedArtworksProduce2x2Grid() {
        val tracks = listOf(track(1L, 10L), track(2L, 20L))
        val artMap = mapOf("10" to "A", "20" to "B")

        val plan = CollageLayoutSelector.selectPlan(
            tracks = tracks,
            artKeyOfTrack = { it.albumId.toString() },
            artByKey = artMap,
        )

        assertTrue(plan is CollageLayoutPlan.Grid2x2)
        assertEquals(listOf("A", "B", "B", "A"), (plan as CollageLayoutPlan.Grid2x2).quadrants)
    }
}
