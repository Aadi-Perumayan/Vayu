package com.example.vayu.ui.components

import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailHeroTest {

    private fun sampleTrack(
        id: Long,
        albumId: Long = id,
        trackNumber: Int = id.toInt(),
    ): Track = Track(
        mediaStoreId = id,
        contentUri = "content://media/external/audio/media/$id",
        title = "Track $id",
        artist = "Artist $id",
        artistId = id,
        album = "Album $albumId",
        albumId = albumId,
        albumArtist = null,
        genre = "Classical",
        trackNumber = trackNumber,
        year = 2024,
        durationMs = 200_000L,
        sizeBytes = 10_000_000L,
        mimeType = "audio/flac",
        format = AudioFormat.FLAC,
        displayName = "track_$id.flac",
        relativePath = "Music/",
        dateAddedSec = 1_700_000_000L,
        dateModifiedSec = 1_700_000_000L,
        isTagFallbackChecked = true,
    )

    @Test
    fun selectHeroCollage_emptyOrAllNullArtwork_returnsNone() {
        assertEquals(HeroCollagePlan.None, selectHeroCollage(emptyList()))

        val tracks = listOf(sampleTrack(1L, albumId = 10L), sampleTrack(2L, albumId = 20L))
        val plan = selectHeroCollage(tracks) { null }
        assertEquals(HeroCollagePlan.None, plan)
    }

    @Test
    fun selectHeroCollage_singleDistinctArtwork_returnsSingle() {
        val t1 = sampleTrack(1L, albumId = 10L)
        val t2 = sampleTrack(2L, albumId = 10L)
        val t3 = sampleTrack(3L, albumId = 10L)

        val plan = selectHeroCollage(listOf(t1, t2, t3))
        assertTrue(plan is HeroCollagePlan.Single)
        assertEquals(t1, (plan as HeroCollagePlan.Single).track)
    }

    @Test
    fun selectHeroCollage_twoDistinctArtworks_repeatsFromStartInOrder() {
        val t1 = sampleTrack(1L, albumId = 10L)
        val t2 = sampleTrack(2L, albumId = 10L)
        val t3 = sampleTrack(3L, albumId = 20L)

        val plan = selectHeroCollage(listOf(t1, t2, t3))
        assertTrue(plan is HeroCollagePlan.Grid2x2)
        assertEquals(
            listOf(t1, t3, t1, t3),
            (plan as HeroCollagePlan.Grid2x2).tiles,
        )
    }

    @Test
    fun selectHeroCollage_threeDistinctArtworks_repeatsFromStartInOrder() {
        val t1 = sampleTrack(1L, albumId = 10L)
        val t2 = sampleTrack(2L, albumId = 20L)
        val t3 = sampleTrack(3L, albumId = 20L)
        val t4 = sampleTrack(4L, albumId = 30L)

        val plan = selectHeroCollage(listOf(t1, t2, t3, t4))
        assertTrue(plan is HeroCollagePlan.Grid2x2)
        assertEquals(
            listOf(t1, t2, t4, t1),
            (plan as HeroCollagePlan.Grid2x2).tiles,
        )
    }

    @Test
    fun selectHeroCollage_fourOrMoreDistinct_preservesTrackOrderAndCapsAtFour() {
        val t1 = sampleTrack(1L, albumId = 10L)
        val t2 = sampleTrack(2L, albumId = 20L)
        val t3 = sampleTrack(3L, albumId = 20L)
        val t4 = sampleTrack(4L, albumId = 30L)
        val t5 = sampleTrack(5L, albumId = 30L)
        val t6 = sampleTrack(6L, albumId = 30L)
        val t7 = sampleTrack(7L, albumId = 40L)
        val t8 = sampleTrack(8L, albumId = 50L)

        val plan = selectHeroCollage(listOf(t1, t2, t3, t4, t5, t6, t7, t8))
        assertTrue(plan is HeroCollagePlan.Grid2x2)
        assertEquals(
            listOf(t1, t2, t4, t7),
            (plan as HeroCollagePlan.Grid2x2).tiles,
        )
    }

    @Test
    fun selectHeroCollage_skipsNullKeysAndDistinctsByFallbackTrackKey() {
        val t1 = sampleTrack(1L, albumId = 0L)
        val t2 = sampleTrack(2L, albumId = 0L)
        val t3 = sampleTrack(3L, albumId = 30L)

        val plan = selectHeroCollage(listOf(t1, t2, t3)) { track ->
            if (track.mediaStoreId == 2L) null else trackHeroArtworkKey(track)
        }
        assertTrue(plan is HeroCollagePlan.Grid2x2)
        assertEquals(listOf(t1, t3, t1, t3), (plan as HeroCollagePlan.Grid2x2).tiles)
    }

    @Test
    fun resolveDetailHeroTitleSizeSp_stepsDownByLength() {
        assertEquals(44, resolveDetailHeroTitleSizeSp(""))
        assertEquals(44, resolveDetailHeroTitleSizeSp("Thriller"))
        assertEquals(44, resolveDetailHeroTitleSizeSp("  123456789012345678  "))
        assertEquals(36, resolveDetailHeroTitleSizeSp("1234567890123456789"))
        assertEquals(36, resolveDetailHeroTitleSizeSp("Random Access Memories"))
        assertEquals(36, resolveDetailHeroTitleSizeSp("123456789012345678901234567890123456"))
        assertEquals(30, resolveDetailHeroTitleSizeSp("1234567890123456789012345678901234567"))
        assertEquals(30, resolveDetailHeroTitleSizeSp("The Rise and Fall of Ziggy Stardust and the Spiders from Mars"))
    }

    @Test
    fun resolveTrackRowLeading_coverAlwaysUsesCover() {
        assertEquals(
            ResolvedTrackRowLeading.Cover,
            resolveTrackRowLeading(TrackRowLeading.Cover, isCurrentTrack = false),
        )
        assertEquals(
            ResolvedTrackRowLeading.Cover,
            resolveTrackRowLeading(TrackRowLeading.Cover, isCurrentTrack = true),
        )
    }

    @Test
    fun resolveTrackRowLeading_missingOrZeroNumberFallsBackToCover() {
        assertEquals(
            ResolvedTrackRowLeading.Cover,
            resolveTrackRowLeading(TrackRowLeading.Number(null), isCurrentTrack = false),
        )
        assertEquals(
            ResolvedTrackRowLeading.Cover,
            resolveTrackRowLeading(TrackRowLeading.Number(0), isCurrentTrack = false),
        )
        assertEquals(
            ResolvedTrackRowLeading.Cover,
            resolveTrackRowLeading(TrackRowLeading.Number(0), isCurrentTrack = true),
        )
        assertEquals(
            ResolvedTrackRowLeading.Cover,
            resolveTrackRowLeading(TrackRowLeading.Number(-2), isCurrentTrack = true),
        )
    }

    @Test
    fun resolveTrackRowLeading_positiveNumberShowsNumberOrPlayingIndicatorWhenCurrent() {
        assertEquals(
            ResolvedTrackRowLeading.TrackNumber("1"),
            resolveTrackRowLeading(TrackRowLeading.Number(1), isCurrentTrack = false),
        )
        assertEquals(
            ResolvedTrackRowLeading.TrackNumber("14"),
            resolveTrackRowLeading(TrackRowLeading.Number(14), isCurrentTrack = false),
        )
        assertEquals(
            ResolvedTrackRowLeading.PlayingIndicator,
            resolveTrackRowLeading(TrackRowLeading.Number(1), isCurrentTrack = true),
        )
    }
}
