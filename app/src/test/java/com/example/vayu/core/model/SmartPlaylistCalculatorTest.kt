package com.example.vayu.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartPlaylistCalculatorTest {

    private fun track(
        id: Long,
        title: String = "Track $id",
        artist: String = "Artist $id",
        mimeType: String = "audio/mpeg",
        format: AudioFormat = AudioFormat.MP3,
        relativePath: String = "Music/",
        displayName: String = "track_$id.${format.name.lowercase()}",
        dateAddedSec: Long = id * 10L,
        verifiedCodec: String? = null,
    ) = Track(
        mediaStoreId = id,
        contentUri = "content://media/external/audio/media/$id",
        title = title,
        artist = artist,
        artistId = id,
        album = "Album $id",
        albumId = id,
        albumArtist = null,
        genre = "Jazz",
        trackNumber = id.toInt(),
        year = 2024,
        durationMs = 180_000L,
        sizeBytes = 5_000_000L,
        mimeType = mimeType,
        format = format,
        displayName = displayName,
        relativePath = relativePath,
        dateAddedSec = dateAddedSec,
        dateModifiedSec = dateAddedSec,
        isTagFallbackChecked = true,
        verifiedCodec = verifiedCodec,
    )

    @Test
    fun emptyLibrary_returnsNoSmartLists() {
        val result = SmartPlaylistCalculator.buildAll(
            tracks = emptyList(),
            favoriteTracks = emptyList(),
            playStats = emptyMap(),
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun allFiveLists_appearInExpectedOrder_andHideEmptyLists() {
        val t1 = track(id = 1L, title = "Alpha", format = AudioFormat.FLAC, mimeType = "audio/flac", dateAddedSec = 100L)
        val t2 = track(id = 2L, title = "Beta", format = AudioFormat.MP3, mimeType = "audio/mpeg", dateAddedSec = 200L)
        val stats = mapOf(
            1L to TrackPlayStats(mediaStoreId = 1L, lastPlayedAtMs = 500L, playCount = 3),
        )

        val full = SmartPlaylistCalculator.buildAll(
            tracks = listOf(t1, t2),
            favoriteTracks = listOf(t2),
            playStats = stats,
        )
        assertEquals(
            listOf(
                SmartPlaylistType.FAVORITES,
                SmartPlaylistType.RECENTLY_ADDED,
                SmartPlaylistType.MOST_PLAYED,
                SmartPlaylistType.LOSSLESS,
                SmartPlaylistType.NEVER_PLAYED,
            ),
            full.map { it.type },
        )

        val noFavNoLosslessNoPlays = SmartPlaylistCalculator.buildAll(
            tracks = listOf(t2),
            favoriteTracks = emptyList(),
            playStats = emptyMap(),
        )
        assertEquals(
            listOf(
                SmartPlaylistType.RECENTLY_ADDED,
                SmartPlaylistType.NEVER_PLAYED,
            ),
            noFavNoLosslessNoPlays.map { it.type },
        )
    }

    @Test
    fun favorites_preservesOrderAndIsUncapped() {
        val tracks = (1L..30L).map { id -> track(id = id, title = "Song $id") }
        val favoritesReversed = tracks.reversed()

        val result = SmartPlaylistCalculator.buildAll(
            tracks = tracks,
            favoriteTracks = favoritesReversed,
            playStats = emptyMap(),
        )

        val favList = result.first { it.type == SmartPlaylistType.FAVORITES }
        assertEquals(30, favList.trackCount)
        assertEquals(favoritesReversed.map { it.mediaStoreId }, favList.tracks.map { it.mediaStoreId })
    }

    @Test
    fun recentlyAdded_ordersDescendingAndCapsAtLimit() {
        val tracks = (1L..25L).map { id ->
            track(id = id, title = "Song $id", dateAddedSec = id * 100L)
        }

        val result = SmartPlaylistCalculator.buildAll(
            tracks = tracks,
            favoriteTracks = emptyList(),
            playStats = emptyMap(),
        )

        val recent = result.first { it.type == SmartPlaylistType.RECENTLY_ADDED }
        assertEquals(SMART_LIST_LIMIT, recent.trackCount)
        assertEquals((25L downTo 6L).toList(), recent.tracks.map { it.mediaStoreId })
    }

    @Test
    fun mostPlayed_excludesZeroPlays_handlesTies_andCapsAtLimit() {
        val tracks = (1L..25L).map { id ->
            track(id = id, title = "Track %02d".format(id))
        }
        val stats = buildMap {
            // ID 1 has 0 plays -> excluded
            put(1L, TrackPlayStats(1L, lastPlayedAtMs = 999L, playCount = 0))
            // ID 2 & 3 tied at playCount = 5; ID 3 played more recently
            put(2L, TrackPlayStats(2L, lastPlayedAtMs = 100L, playCount = 5))
            put(3L, TrackPlayStats(3L, lastPlayedAtMs = 200L, playCount = 5))
            // ID 4 & 5 tied at playCount = 5 and same lastPlayedAtMs -> title ascending ("Track 04" < "Track 05")
            put(5L, TrackPlayStats(5L, lastPlayedAtMs = 50L, playCount = 5))
            put(4L, TrackPlayStats(4L, lastPlayedAtMs = 50L, playCount = 5))
            // ID 6..25 have playCount = 1
            for (id in 6L..25L) {
                put(id, TrackPlayStats(id, lastPlayedAtMs = id, playCount = 1))
            }
        }

        val result = SmartPlaylistCalculator.buildAll(
            tracks = tracks,
            favoriteTracks = emptyList(),
            playStats = stats,
        )

        val mostPlayed = result.first { it.type == SmartPlaylistType.MOST_PLAYED }
        assertEquals(SMART_LIST_LIMIT, mostPlayed.trackCount)
        assertEquals(listOf(3L, 2L, 4L, 5L), mostPlayed.tracks.take(4).map { it.mediaStoreId })
        assertTrue(mostPlayed.tracks.none { it.mediaStoreId == 1L })
    }

    @Test
    fun lossless_usesLosslessClassifier_ordersByTitle_andIsUncapped() {
        val losslessTracks = (1L..25L).map { id ->
            val fmt = when {
                id % 3L == 0L -> AudioFormat.WAV
                id % 5L == 0L -> AudioFormat.M4A
                else -> AudioFormat.FLAC
            }
            val mime = when (fmt) {
                AudioFormat.M4A -> "audio/alac"
                AudioFormat.WAV -> "audio/wav"
                else -> "audio/flac"
            }
            track(
                id = id,
                title = "Lossless %02d".format(26 - id),
                format = fmt,
                mimeType = mime,
                verifiedCodec = if (fmt == AudioFormat.M4A) "ALAC" else null,
            )
        }
        val lossyMp3 = track(id = 100L, title = "AAA Lossy MP3", format = AudioFormat.MP3, mimeType = "audio/mpeg")
        val lossyAac = track(id = 101L, title = "AAB Lossy AAC", format = AudioFormat.M4A, mimeType = "audio/mp4a-latm", verifiedCodec = "AAC")
        val lossyOpus = track(id = 102L, title = "AAC Lossy Opus", format = AudioFormat.OPUS, mimeType = "audio/opus")

        val result = SmartPlaylistCalculator.buildAll(
            tracks = losslessTracks + listOf(lossyMp3, lossyAac, lossyOpus),
            favoriteTracks = emptyList(),
            playStats = emptyMap(),
        )

        val lossless = result.first { it.type == SmartPlaylistType.LOSSLESS }
        assertEquals(25, lossless.trackCount)
        assertEquals(losslessTracks.sortedBy { it.title }.map { it.mediaStoreId }, lossless.tracks.map { it.mediaStoreId })
    }

    @Test
    fun neverPlayed_requiresZeroCountAndNoLastPlayedTime_newestFirst_capped() {
        val tracks = (1L..25L).map { id ->
            track(id = id, title = "Song $id", dateAddedSec = id * 10L)
        }
        val stats = mapOf(
            // Played once -> excluded
            25L to TrackPlayStats(25L, lastPlayedAtMs = 1000L, playCount = 1),
            // Zero play count but has a lastPlayedAtMs timestamp -> excluded
            24L to TrackPlayStats(24L, lastPlayedAtMs = 500L, playCount = 0),
            // Zero play count and zero lastPlayedAtMs -> included
            23L to TrackPlayStats(23L, lastPlayedAtMs = 0L, playCount = 0),
        )

        val result = SmartPlaylistCalculator.buildAll(
            tracks = tracks,
            favoriteTracks = emptyList(),
            playStats = stats,
        )

        val neverPlayed = result.first { it.type == SmartPlaylistType.NEVER_PLAYED }
        assertEquals(SMART_LIST_LIMIT, neverPlayed.trackCount)
        assertEquals(23L, neverPlayed.tracks.first().mediaStoreId)
        assertTrue(neverPlayed.tracks.none { it.mediaStoreId == 25L || it.mediaStoreId == 24L })
        assertEquals((23L downTo 4L).toList(), neverPlayed.tracks.map { it.mediaStoreId })
    }

    @Test
    fun respectsLibraryScopeAndDefaultExclusions() {
        val visibleMusic = track(
            id = 1L,
            title = "Keep Me",
            format = AudioFormat.FLAC,
            mimeType = "audio/flac",
            relativePath = "Music/Albums/",
            dateAddedSec = 100L,
        )
        val excludedFolder = track(
            id = 2L,
            title = "Excluded Folder",
            format = AudioFormat.FLAC,
            mimeType = "audio/flac",
            relativePath = "Music/Podcasts/",
            dateAddedSec = 200L,
        )
        val defaultVoiceNote = track(
            id = 3L,
            title = "Voice Note",
            format = AudioFormat.OPUS,
            mimeType = "audio/opus",
            relativePath = "Recordings/",
            dateAddedSec = 300L,
        )

        val scope = LibraryScopeConfig(
            mode = LibraryScopeMode.BLACKLIST,
            blacklistFolders = listOf(FolderScopeRule(path = "Music/Podcasts", includeSubfolders = true)),
        )
        val stats = mapOf(
            1L to TrackPlayStats(1L, lastPlayedAtMs = 100L, playCount = 2),
            2L to TrackPlayStats(2L, lastPlayedAtMs = 200L, playCount = 5),
        )

        val result = SmartPlaylistCalculator.buildAll(
            tracks = listOf(visibleMusic, excludedFolder, defaultVoiceNote),
            favoriteTracks = listOf(visibleMusic, excludedFolder, defaultVoiceNote),
            playStats = stats,
            scopeConfig = scope,
        )

        result.forEach { smartList ->
            assertEquals(listOf(1L), smartList.tracks.map { it.mediaStoreId })
        }
    }

    @Test
    fun recentlyPlayedFromHistory_ordersNewestFirst_dedupes_ignoresUncountedAndDeleted_capsAt100() {
        val tracks = (1L..110L).map { id -> track(id = id, title = "Track $id") }
        val rows = buildList {
            // Uncounted play on track 1 at very high timestamp -> ignored
            add(HistorySmartListRow(id = 1L, trackId = 1L, startedAt = 999_999L, counted = false))
            // Deleted track 999 -> ignored
            add(HistorySmartListRow(id = 2L, trackId = 999L, startedAt = 999_998L, counted = true))
            // Track 2 played twice -> appears once at its latest timestamp (500)
            add(HistorySmartListRow(id = 3L, trackId = 2L, startedAt = 100L, counted = true))
            add(HistorySmartListRow(id = 4L, trackId = 2L, startedAt = 500L, counted = true))
            // Tracks 3..105 played once each
            for (id in 3L..105L) {
                add(HistorySmartListRow(id = id + 10L, trackId = id, startedAt = id, counted = true))
            }
        }

        val recent = SmartPlaylistCalculator.buildRecentlyPlayedFromHistory(tracks, rows)
        assertEquals(HISTORY_SMART_LIST_LIMIT, recent.size)
        assertEquals(2L, recent.first().mediaStoreId)
        assertTrue(recent.none { it.mediaStoreId == 1L || it.mediaStoreId == 999L })
        assertEquals(1, recent.count { it.mediaStoreId == 2L })
    }

    @Test
    fun mostPlayedFromHistory_ordersByCountThenRecency_ignoresUncountedAndDeleted_capsAt100() {
        val tracks = (1L..110L).map { id -> track(id = id, title = "Track %03d".format(id)) }
        val rows = buildList {
            // Uncounted plays on track 1 -> excluded
            repeat(5) { idx ->
                add(HistorySmartListRow(id = idx.toLong(), trackId = 1L, startedAt = 9_000L + idx, counted = false))
            }
            // Deleted track 888 -> excluded
            repeat(10) { idx ->
                add(HistorySmartListRow(id = 100L + idx, trackId = 888L, startedAt = 8_000L + idx, counted = true))
            }
            // Track 2 & 3 both have 3 counted plays; Track 3 is more recent -> 3 before 2
            add(HistorySmartListRow(id = 200L, trackId = 2L, startedAt = 100L, counted = true))
            add(HistorySmartListRow(id = 201L, trackId = 2L, startedAt = 200L, counted = true))
            add(HistorySmartListRow(id = 202L, trackId = 2L, startedAt = 300L, counted = true))
            add(HistorySmartListRow(id = 203L, trackId = 3L, startedAt = 150L, counted = true))
            add(HistorySmartListRow(id = 204L, trackId = 3L, startedAt = 250L, counted = true))
            add(HistorySmartListRow(id = 205L, trackId = 3L, startedAt = 400L, counted = true))
            // Tracks 4..105 each have 1 counted play
            for (id in 4L..105L) {
                add(HistorySmartListRow(id = 300L + id, trackId = id, startedAt = id, counted = true))
            }
        }

        val most = SmartPlaylistCalculator.buildMostPlayedFromHistory(tracks, rows)
        assertEquals(HISTORY_SMART_LIST_LIMIT, most.size)
        assertEquals(listOf(3L, 2L), most.take(2).map { it.mediaStoreId })
        assertTrue(most.none { it.mediaStoreId == 1L || it.mediaStoreId == 888L })
    }

    @Test
    fun neverPlayedFromHistory_excludesOnlyCountedPlays_ordersNewestAddedFirst_andIsUncapped() {
        val tracks = (1L..150L).map { id ->
            track(id = id, title = "Song $id", dateAddedSec = id * 10L)
        }
        val rows = listOf(
            // Track 150 has only an uncounted play -> still in Never played
            HistorySmartListRow(id = 1L, trackId = 150L, startedAt = 500L, counted = false),
            // Track 149 has a counted play -> excluded
            HistorySmartListRow(id = 2L, trackId = 149L, startedAt = 600L, counted = true),
        )

        val never = SmartPlaylistCalculator.buildNeverPlayedFromHistory(tracks, rows)
        assertEquals(149, never.size)
        assertEquals(150L, never.first().mediaStoreId)
        assertTrue(never.none { it.mediaStoreId == 149L })
    }

    @Test
    fun buildAllWithHistory_alwaysIncludesThreeHistoryListsEvenWhenEmpty() {
        val result = SmartPlaylistCalculator.buildAllWithHistory(
            tracks = emptyList(),
            favoriteTracks = emptyList(),
            historyRows = emptyList(),
        )
        assertEquals(
            listOf(
                SmartPlaylistType.RECENTLY_PLAYED,
                SmartPlaylistType.MOST_PLAYED,
                SmartPlaylistType.NEVER_PLAYED,
            ),
            result.map { it.type },
        )
        assertTrue(result.all { it.tracks.isEmpty() })
    }
}
