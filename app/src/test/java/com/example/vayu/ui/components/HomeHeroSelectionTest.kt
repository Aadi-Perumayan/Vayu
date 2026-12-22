package com.example.vayu.ui.components

import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeHeroSelectionTest {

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
        durationMs = 210_000L,
        sizeBytes = 12_000_000L,
        mimeType = "audio/flac",
        format = AudioFormat.FLAC,
        displayName = "track_$id.flac",
        relativePath = "Music/",
        dateAddedSec = id * 100L,
        dateModifiedSec = id * 100L,
        isTagFallbackChecked = true,
    )

    @Test
    fun fewerThanFiveRecent_fillsFromLibraryWithoutDuplicates() {
        val library = (1L..10L).map(::sampleTrack)
        val recent = listOf(library[1], library[4], library[1]) // duplicate recent id=2

        val selection = selectHomeHeroVStage(
            allTracks = library,
            recentTracks = recent,
            currentTrackId = null,
            seed = 42L,
        )

        assertEquals(5, selection.slots.size)
        assertEquals(2L, selection[HeroSlot.APEX]?.mediaStoreId)
        assertEquals(5L, selection[HeroSlot.MID_LEFT]?.mediaStoreId)
        val allIds = selection.slots.values.map { it.mediaStoreId }
        assertEquals(5, allIds.toSet().size)
        assertTrue(allIds.all { it in 1L..10L })
    }

    @Test
    fun fiveRecent_usesExactlyThoseInSlotOrder() {
        val library = (1L..10L).map(::sampleTrack)
        val recent = listOf(library[9], library[7], library[5], library[3], library[1], library[0])

        val selection = selectHomeHeroVStage(
            allTracks = library,
            recentTracks = recent,
            currentTrackId = null,
            seed = 99L,
        )

        assertEquals(5, selection.slots.size)
        assertEquals(10L, selection[HeroSlot.APEX]?.mediaStoreId)
        assertEquals(8L, selection[HeroSlot.MID_LEFT]?.mediaStoreId)
        assertEquals(6L, selection[HeroSlot.MID_RIGHT]?.mediaStoreId)
        assertEquals(4L, selection[HeroSlot.TOP_LEFT]?.mediaStoreId)
        assertEquals(2L, selection[HeroSlot.TOP_RIGHT]?.mediaStoreId)
    }

    @Test
    fun libraryOfThree_givesThreeSlots() {
        val library = (1L..3L).map(::sampleTrack)
        val recent = listOf(library[2])

        val selection = selectHomeHeroVStage(
            allTracks = library,
            recentTracks = recent,
            currentTrackId = null,
            seed = 7L,
        )

        assertEquals(3, selection.slots.size)
        assertEquals(3L, selection[HeroSlot.APEX]?.mediaStoreId)
        assertTrue(selection[HeroSlot.MID_LEFT] != null)
        assertTrue(selection[HeroSlot.MID_RIGHT] != null)
        assertNull(selection[HeroSlot.TOP_LEFT])
        assertNull(selection[HeroSlot.TOP_RIGHT])
        assertEquals(3, selection.slots.values.map { it.mediaStoreId }.toSet().size)
    }

    @Test
    fun emptyLibrary_givesNoSlots() {
        val selection = selectHomeHeroVStage(
            allTracks = emptyList(),
            recentTracks = listOf(sampleTrack(1L)),
            currentTrackId = 1L,
            seed = 123L,
        )

        assertTrue(selection.isEmpty)
        assertTrue(selection.slots.isEmpty())
        assertNull(selection.highlightedSlot)
        assertNull(selection.highlightedTrack)
    }

    @Test
    fun fillIsStableForSameSeed() {
        val library = (1L..25L).map(::sampleTrack)
        val recent = listOf(library[0])

        val first = selectHomeHeroVStage(
            allTracks = library,
            recentTracks = recent,
            currentTrackId = null,
            seed = 2026L,
        )
        val second = selectHomeHeroVStage(
            allTracks = library,
            recentTracks = recent,
            currentTrackId = null,
            seed = 2026L,
        )

        assertEquals(first.slots.mapValues { it.value.mediaStoreId }, second.slots.mapValues { it.value.mediaStoreId })
    }

    @Test
    fun highlightedSlot_selectsPlayingTrackWhenInsideFive() {
        val library = (1L..8L).map(::sampleTrack)
        val recent = library.take(5)

        val selection = selectHomeHeroVStage(
            allTracks = library,
            recentTracks = recent,
            currentTrackId = 4L,
            seed = 1L,
        )

        assertEquals(HeroSlot.TOP_LEFT, selection.highlightedSlot)
        assertEquals(4L, selection.highlightedTrack?.mediaStoreId)
    }

    @Test
    fun highlightedSlot_defaultsToApexWhenPlayingTrackOutsideFiveOrNull() {
        val library = (1L..8L).map(::sampleTrack)
        val recent = library.take(5)

        val outside = selectHomeHeroVStage(
            allTracks = library,
            recentTracks = recent,
            currentTrackId = 8L,
            seed = 1L,
        )
        assertEquals(HeroSlot.APEX, outside.highlightedSlot)
        assertEquals(1L, outside.highlightedTrack?.mediaStoreId)

        val nonePlaying = selectHomeHeroVStage(
            allTracks = library,
            recentTracks = recent,
            currentTrackId = null,
            seed = 1L,
        )
        assertEquals(HeroSlot.APEX, nonePlaying.highlightedSlot)
        assertEquals(1L, nonePlaying.highlightedTrack?.mediaStoreId)
    }
}
