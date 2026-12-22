package com.example.vayu.ui.screens

import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.FolderScopeRule
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.SMART_LIST_LIMIT
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.TrackPlayStats
import com.example.vayu.playback.resolveSavedQueueStartPlan
import com.example.vayu.ui.components.computeHeroCollageTileSizePx
import com.example.vayu.ui.components.resolveHomeHeroPillState
import com.example.vayu.ui.components.resolveHomeHeroTitleSizeSp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class HomeHeroAndShelvesTest {

    private fun sampleTrack(
        id: Long,
        title: String = "Track $id",
        artist: String = "Artist $id",
        album: String = "Album $id",
        albumId: Long = id,
        trackNumber: Int = 1,
        dateAddedSec: Long = id * 100L,
        relativePath: String = "Music/",
    ): Track = Track(
        mediaStoreId = id,
        contentUri = "content://media/external/audio/media/$id",
        title = title,
        artist = artist,
        artistId = id,
        album = album,
        albumId = albumId,
        albumArtist = null,
        genre = "Jazz",
        trackNumber = trackNumber,
        year = 2024,
        durationMs = 210_000L,
        sizeBytes = 12_000_000L,
        mimeType = "audio/flac",
        format = AudioFormat.FLAC,
        displayName = "track_$id.flac",
        relativePath = relativePath,
        dateAddedSec = dateAddedSec,
        dateModifiedSec = dateAddedSec,
        isTagFallbackChecked = true,
    )

    @Test
    fun selectHomeHeroSubject_emptyLibrary_returnsNull() {
        val current = sampleTrack(1L)
        assertNull(
            selectHomeHeroSubject(
                currentTrack = null,
                recentTracks = emptyList(),
                newestAlbums = emptyList(),
                allTracks = emptyList(),
            ),
        )
        assertNull(
            selectHomeHeroSubject(
                currentTrack = current,
                recentTracks = listOf(current),
                newestAlbums = emptyList(),
                allTracks = emptyList(),
            ),
        )
    }

    @Test
    fun selectHomeHeroSubject_prefersCurrentLoadedTrackOverLastPlayedAndNewestAlbum() {
        val current = sampleTrack(1L, title = "Currently Loaded", dateAddedSec = 100L)
        val recent = sampleTrack(2L, title = "Last Played", dateAddedSec = 200L)
        val newest = sampleTrack(3L, title = "Newest Track", album = "Newest Album", albumId = 30L, dateAddedSec = 999L)
        val allTracks = listOf(current, recent, newest)

        val subject = selectHomeHeroSubject(
            currentTrack = current,
            recentTracks = listOf(recent),
            newestAlbums = selectRecentlyAddedAlbums(allTracks),
            allTracks = allTracks,
        )

        assertTrue(subject is HomeHeroSubject.TrackSubject)
        assertEquals(current, (subject as HomeHeroSubject.TrackSubject).track)
        assertEquals(HomeHeroEyebrow.CONTINUE_LISTENING, subject.eyebrow)
    }

    @Test
    fun selectHomeHeroSubject_usesLastPlayedWhenNothingLoaded() {
        val recent = sampleTrack(2L, title = "Last Played", dateAddedSec = 200L)
        val newest = sampleTrack(3L, title = "Newest Track", album = "Newest Album", albumId = 30L, dateAddedSec = 999L)
        val allTracks = listOf(recent, newest)

        val subject = selectHomeHeroSubject(
            currentTrack = null,
            recentTracks = listOf(recent),
            newestAlbums = selectRecentlyAddedAlbums(allTracks),
            allTracks = allTracks,
        )

        assertTrue(subject is HomeHeroSubject.TrackSubject)
        assertEquals(recent, (subject as HomeHeroSubject.TrackSubject).track)
        assertEquals(HomeHeroEyebrow.CONTINUE_LISTENING, subject.eyebrow)
    }

    @Test
    fun selectHomeHeroSubject_fallsBackToNewestAlbumWhenNothingEverPlayed() {
        val olderTrack = sampleTrack(1L, album = "Older Album", albumId = 10L, dateAddedSec = 100L)
        val newestTrack2 = sampleTrack(2L, album = "Newest Album", albumId = 20L, trackNumber = 2, dateAddedSec = 500L)
        val newestTrack1 = sampleTrack(3L, album = "Newest Album", albumId = 20L, trackNumber = 1, dateAddedSec = 450L)
        val allTracks = listOf(olderTrack, newestTrack2, newestTrack1)
        val newestAlbums = selectRecentlyAddedAlbums(allTracks)

        val subject = selectHomeHeroSubject(
            currentTrack = null,
            recentTracks = emptyList(),
            newestAlbums = newestAlbums,
            allTracks = allTracks,
        )

        assertTrue(subject is HomeHeroSubject.NewestAlbumSubject)
        val albumSubject = subject as HomeHeroSubject.NewestAlbumSubject
        assertEquals("Newest Album", albumSubject.title)
        assertEquals(HomeHeroEyebrow.JUST_ADDED, albumSubject.eyebrow)
        assertEquals(listOf(newestTrack1, newestTrack2), albumSubject.albumTracks)
    }

    @Test
    fun selectHomeHeroSubject_prefersExistingPlayHistoryRowWhenNothingLoaded() {
        val historyTrack = sampleTrack(10L, title = "From Play History", dateAddedSec = 100L)
        val recentTrack = sampleTrack(20L, title = "From Recent Plays", dateAddedSec = 200L)
        val deletedHistoryTrack = sampleTrack(999L, title = "Deleted Track")
        val allTracks = listOf(historyTrack, recentTrack)

        val subject = selectHomeHeroSubject(
            currentTrack = null,
            recentTracks = listOf(recentTrack),
            newestAlbums = selectRecentlyAddedAlbums(allTracks),
            allTracks = allTracks,
            lastHistoryTrack = historyTrack,
        )
        assertEquals(HomeHeroSubject.TrackSubject(historyTrack), subject)

        val fallbackSubject = selectHomeHeroSubject(
            currentTrack = null,
            recentTracks = listOf(recentTrack),
            newestAlbums = selectRecentlyAddedAlbums(allTracks),
            allTracks = allTracks,
            lastHistoryTrack = deletedHistoryTrack,
        )
        assertEquals(HomeHeroSubject.TrackSubject(recentTrack), fallbackSubject)
    }

    @Test
    fun resolveHomeHeroAction_handlesPlayingPausedNotLoadedAndAlbumFallback() {
        val track = sampleTrack(10L)
        val trackSubject = HomeHeroSubject.TrackSubject(track)

        assertEquals(
            HomeHeroAction.OpenNowPlaying,
            resolveHomeHeroAction(trackSubject, loadedTrackId = 10L, isPlaying = true),
        )
        assertTrue(isHeroSubjectPlaying(trackSubject, loadedTrackId = 10L, isPlaying = true))

        assertEquals(
            HomeHeroAction.ResumeLoadedTrack(track),
            resolveHomeHeroAction(trackSubject, loadedTrackId = 10L, isPlaying = false),
        )
        assertFalse(isHeroSubjectPlaying(trackSubject, loadedTrackId = 10L, isPlaying = false))

        assertEquals(
            HomeHeroAction.StartPlayedTrack(track),
            resolveHomeHeroAction(trackSubject, loadedTrackId = null, isPlaying = false),
        )
        assertEquals(
            HomeHeroAction.StartPlayedTrack(track),
            resolveHomeHeroAction(trackSubject, loadedTrackId = 99L, isPlaying = true),
        )
        assertFalse(isHeroSubjectPlaying(trackSubject, loadedTrackId = 99L, isPlaying = true))

        val albumTracks = listOf(sampleTrack(20L), sampleTrack(21L))
        val album = selectRecentlyAddedAlbums(albumTracks).first()
        val albumSubject = HomeHeroSubject.NewestAlbumSubject(album, albumTracks)
        assertEquals(
            HomeHeroAction.StartAlbum(albumTracks),
            resolveHomeHeroAction(albumSubject, loadedTrackId = null, isPlaying = false),
        )
        assertFalse(isHeroSubjectPlaying(albumSubject, loadedTrackId = 20L, isPlaying = true))

        assertEquals(
            HomeHeroAction.None,
            resolveHomeHeroAction(null, loadedTrackId = null, isPlaying = false),
        )
    }

    @Test
    fun resolveSavedQueueStartPlan_usesSavedQueueAndPositionWhenMatchingElseFallback() {
        val t1 = sampleTrack(1L)
        val t2 = sampleTrack(2L)
        val t3 = sampleTrack(3L)
        val savedQueue = listOf(t1, t2)
        val tracksFallback = listOf(t1, t2, t3)

        val matchedPlan = resolveSavedQueueStartPlan(
            savedQueue = savedQueue,
            savedIndex = 1,
            savedPositionMs = 45_000L,
            fallbackTracks = tracksFallback,
            targetTrack = t2,
        )
        assertEquals(savedQueue, matchedPlan.tracks)
        assertEquals(1, matchedPlan.startIndex)
        assertEquals(45_000L, matchedPlan.positionMs)

        val fallbackPlan = resolveSavedQueueStartPlan(
            savedQueue = savedQueue,
            savedIndex = 0,
            savedPositionMs = 45_000L,
            fallbackTracks = tracksFallback,
            targetTrack = t3,
        )
        assertEquals(tracksFallback, fallbackPlan.tracks)
        assertEquals(2, fallbackPlan.startIndex)
        assertEquals(0L, fallbackPlan.positionMs)
    }

    @Test
    fun resolveHomeHeroTitleSizeSp_stepsDownFrom44To36To32() {
        assertEquals(44, resolveHomeHeroTitleSizeSp(""))
        assertEquals(44, resolveHomeHeroTitleSizeSp("Short Title"))
        assertEquals(44, resolveHomeHeroTitleSizeSp("  123456789012345678  "))
        assertEquals(36, resolveHomeHeroTitleSizeSp("1234567890123456789"))
        assertEquals(36, resolveHomeHeroTitleSizeSp("123456789012345678901234567890123456"))
        assertEquals(32, resolveHomeHeroTitleSizeSp("1234567890123456789012345678901234567"))
        assertEquals(32, resolveHomeHeroTitleSizeSp("A Very Long Album Or Track Title That Exceeds Thirty Six Characters"))
    }

    @Test
    fun computeHeroCollageTileSizePx_coversRotatedHeroWithoutEmptyCorners() {
        val width = 412f
        val height = 460f
        val gap = 12f
        val radius = 26f
        val tile = computeHeroCollageTileSizePx(
            containerWidthPx = width,
            containerHeightPx = height,
            gapPx = gap,
            cornerRadiusPx = radius,
            rotationDegrees = -16f,
        )
        val totalGridSpan = tile * 3f + gap * 2f
        val rad = Math.toRadians(16.0)
        val requiredY = (width * sin(rad) + height * cos(rad)).toFloat()
        assertTrue(totalGridSpan >= requiredY + radius * 2f - 0.01f)
        assertEquals(0f, computeHeroCollageTileSizePx(0f, height, gap, radius))
    }

    @Test
    fun selectRecentlyAddedAlbums_takesNewestTenByDateAdded() {
        val tracks = (1L..15L).map { idx ->
            sampleTrack(
                id = idx,
                album = "Album %02d".format(idx),
                albumId = idx,
                dateAddedSec = idx * 1_000L,
            )
        }

        val albums = selectRecentlyAddedAlbums(tracks)
        assertEquals(10, albums.size)
        assertEquals((15L downTo 6L).toList(), albums.map { it.albumId })
        assertTrue(selectRecentlyAddedAlbums(emptyList()).isEmpty())
    }

    @Test
    fun selectOnRepeatTracks_takesFirstThreeOfMostPlayedAndRespectsScope() {
        val tracks = (1L..25L).map { id ->
            sampleTrack(
                id = id,
                title = "Song %02d".format(id),
                relativePath = if (id == 25L) "Music/Excluded/" else "Music/",
            )
        }
        val stats = buildMap {
            for (id in 1L..25L) {
                put(id, TrackPlayStats(id, lastPlayedAtMs = id * 100L, playCount = id.toInt()))
            }
        }
        val scope = LibraryScopeConfig(
            mode = LibraryScopeMode.BLACKLIST,
            blacklistFolders = listOf(FolderScopeRule(path = "Music/Excluded", includeSubfolders = true)),
        )

        val mostPlayed = selectMostPlayedTracks(tracks = tracks, playStats = stats, scopeConfig = scope)
        assertEquals(SMART_LIST_LIMIT, mostPlayed.size)
        assertEquals(listOf(24L, 23L, 22L), selectOnRepeatTracks(mostPlayed).map { it.mediaStoreId })

        val emptyMostPlayed = selectMostPlayedTracks(tracks = tracks, playStats = emptyMap(), scopeConfig = scope)
        assertTrue(emptyMostPlayed.isEmpty())
        assertTrue(selectOnRepeatTracks(emptyMostPlayed).isEmpty())
    }

    @Test
    fun selectRecentlyAddedTracks_takesNewestTwelveDescendingWithIdTieBreaker() {
        val tracks = (1L..16L).map { id ->
            val dateAdded = when (id) {
                14L, 15L, 16L -> 5_000L
                else -> id * 100L
            }
            sampleTrack(
                id = id,
                title = "Song $id",
                dateAddedSec = dateAdded,
            )
        }

        val recent = selectRecentlyAddedTracks(tracks)
        assertEquals(12, recent.size)
        assertEquals(
            listOf(16L, 15L, 14L, 13L, 12L, 11L, 10L, 9L, 8L, 7L, 6L, 5L),
            recent.map { it.mediaStoreId },
        )
        assertTrue(selectRecentlyAddedTracks(emptyList()).isEmpty())
    }

    @Test
    fun resolveHomeHeroPillState_showsTagOnlyWhenTrackLoadedAndPlaying() {
        val noTrack = resolveHomeHeroPillState(hasTrack = false, isPlaying = false)
        assertFalse(noTrack.isVisible)
        assertFalse(noTrack.showNowPlayingTag)

        val noTrackPlaying = resolveHomeHeroPillState(hasTrack = false, isPlaying = true)
        assertFalse(noTrackPlaying.isVisible)
        assertFalse(noTrackPlaying.showNowPlayingTag)

        val paused = resolveHomeHeroPillState(hasTrack = true, isPlaying = false)
        assertTrue(paused.isVisible)
        assertFalse(paused.showNowPlayingTag)

        val playing = resolveHomeHeroPillState(hasTrack = true, isPlaying = true)
        assertTrue(playing.isVisible)
        assertTrue(playing.showNowPlayingTag)
    }
}
