package com.example.vayu.core.model

import com.example.vayu.data.local.db.TrackQueryBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackSortAndFilterTest {

    private fun track(
        id: Long,
        title: String,
        artist: String = "Artist $id",
        album: String = "Album $id",
        albumId: Long = id,
        genre: String? = "Rock",
        trackNumber: Int = id.toInt(),
        year: Int = 2020,
        durationMs: Long = 180_000L,
        sizeBytes: Long = 10_000_000L,
        mimeType: String = "audio/flac",
        format: AudioFormat = AudioFormat.FLAC,
        relativePath: String = "Music/",
        dateAddedSec: Long = 1_000L,
        verifiedCodec: String? = null,
    ) = Track(
        mediaStoreId = id,
        contentUri = "content://media/external/audio/media/$id",
        title = title,
        artist = artist,
        artistId = id,
        album = album,
        albumId = albumId,
        albumArtist = null,
        genre = genre,
        trackNumber = trackNumber,
        year = year,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        mimeType = mimeType,
        format = format,
        displayName = "$title.${format.name.lowercase()}",
        relativePath = relativePath,
        dateAddedSec = dateAddedSec,
        dateModifiedSec = dateAddedSec,
        isTagFallbackChecked = true,
        verifiedCodec = verifiedCodec,
    )

    @Test
    fun sortTracks_supportsAllOptionsAscAndDesc() {
        val t1 = track(1, "Bravo", artist = "Zed", album = "Beta", durationMs = 200_000L, sizeBytes = 5_000L, dateAddedSec = 100L, trackNumber = 2)
        val t2 = track(2, "alpha", artist = "Amy", album = "Gamma", durationMs = 100_000L, sizeBytes = 15_000L, dateAddedSec = 300L, trackNumber = 1)
        val t3 = track(3, "Charlie", artist = "Bob", album = "Alpha", durationMs = 300_000L, sizeBytes = 10_000L, dateAddedSec = 200L, trackNumber = 3)
        val list = listOf(t1, t2, t3)
        val stats = mapOf(
            1L to TrackPlayStats(1L, lastPlayedAtMs = 500L, playCount = 2),
            2L to TrackPlayStats(2L, lastPlayedAtMs = 900L, playCount = 10),
            3L to TrackPlayStats(3L, lastPlayedAtMs = 700L, playCount = 5),
        )

        assertEquals(listOf(t2, t1, t3), TrackAndAlbumSorter.sortTracks(list, TrackSortSpec(TrackSortOption.TITLE, true)))
        assertEquals(listOf(t3, t1, t2), TrackAndAlbumSorter.sortTracks(list, TrackSortSpec(TrackSortOption.TITLE, false)))

        assertEquals(listOf(t2, t3, t1), TrackAndAlbumSorter.sortTracks(list, TrackSortSpec(TrackSortOption.ARTIST, true)))
        assertEquals(listOf(t3, t1, t2), TrackAndAlbumSorter.sortTracks(list, TrackSortSpec(TrackSortOption.ALBUM, true)))

        assertEquals(listOf(t2, t3, t1), TrackAndAlbumSorter.sortTracks(list, TrackSortSpec(TrackSortOption.RECENTLY_ADDED, false)))
        assertEquals(listOf(t1, t3, t2), TrackAndAlbumSorter.sortTracks(list, TrackSortSpec(TrackSortOption.RECENTLY_ADDED, true)))

        assertEquals(listOf(t2, t3, t1), TrackAndAlbumSorter.sortTracks(list, TrackSortSpec(TrackSortOption.RECENTLY_PLAYED, false), stats))
        assertEquals(listOf(t2, t3, t1), TrackAndAlbumSorter.sortTracks(list, TrackSortSpec(TrackSortOption.MOST_PLAYED, false), stats))
        assertEquals(listOf(t1, t3, t2), TrackAndAlbumSorter.sortTracks(list, TrackSortSpec(TrackSortOption.MOST_PLAYED, true), stats))

        assertEquals(listOf(t2, t1, t3), TrackAndAlbumSorter.sortTracks(list, TrackSortSpec(TrackSortOption.DURATION, true)))
        assertEquals(listOf(t3, t1, t2), TrackAndAlbumSorter.sortTracks(list, TrackSortSpec(TrackSortOption.DURATION, false)))

        assertEquals(listOf(t1, t3, t2), TrackAndAlbumSorter.sortTracks(list, TrackSortSpec(TrackSortOption.FILE_SIZE, true)))
        assertEquals(listOf(t2, t3, t1), TrackAndAlbumSorter.sortTracks(list, TrackSortSpec(TrackSortOption.FILE_SIZE, false)))

        assertEquals(listOf(t2, t1, t3), TrackAndAlbumSorter.sortTracks(list, TrackSortSpec(TrackSortOption.TRACK_NUMBER, true)))
        assertEquals(listOf(t1, t2, t3), TrackAndAlbumSorter.sortTracks(list, TrackSortSpec(TrackSortOption.CUSTOM_ORDER, true)))
        assertEquals(listOf(t3, t2, t1), TrackAndAlbumSorter.sortTracks(list, TrackSortSpec(TrackSortOption.CUSTOM_ORDER, false)))
    }

    @Test
    fun sortAlbums_supportsTitleArtistYearAndRecentlyAdded() {
        val a1 = AlbumSummary("k1", 1L, "Beta", "Zed", year = 2018, trackCount = 1, totalDurationMs = 1000L, representativeTrack = track(1, "A"), latestDateAddedSec = 200L)
        val a2 = AlbumSummary("k2", 2L, "alpha", "Amy", year = 2024, trackCount = 1, totalDurationMs = 1000L, representativeTrack = track(2, "B"), latestDateAddedSec = 500L)
        val a3 = AlbumSummary("k3", 3L, "Gamma", "Bob", year = 0, trackCount = 1, totalDurationMs = 1000L, representativeTrack = track(3, "C"), latestDateAddedSec = 100L)
        val albums = listOf(a1, a2, a3)

        assertEquals(listOf(a2, a1, a3), TrackAndAlbumSorter.sortAlbums(albums, AlbumSortSpec(AlbumSortOption.TITLE, true)))
        assertEquals(listOf(a2, a3, a1), TrackAndAlbumSorter.sortAlbums(albums, AlbumSortSpec(AlbumSortOption.ARTIST, true)))
        // Known years first sorted desc, unknown year (0) last
        assertEquals(listOf(a2, a1, a3), TrackAndAlbumSorter.sortAlbums(albums, AlbumSortSpec(AlbumSortOption.YEAR, false)))
        assertEquals(listOf(a1, a2, a3), TrackAndAlbumSorter.sortAlbums(albums, AlbumSortSpec(AlbumSortOption.YEAR, true)))
        assertEquals(listOf(a2, a1, a3), TrackAndAlbumSorter.sortAlbums(albums, AlbumSortSpec(AlbumSortOption.RECENTLY_ADDED, false)))
    }

    @Test
    fun losslessClassifier_neverGuessesForUnverifiedM4aOrLossyFormats() {
        assertTrue(LosslessClassifier.isVerifiablyLossless(AudioFormat.FLAC, "audio/flac", null))
        assertTrue(LosslessClassifier.isVerifiablyLossless(AudioFormat.WAV, "audio/wav", null))
        assertTrue(LosslessClassifier.isVerifiablyLossless(AudioFormat.WAV, "audio/wav", "PCM"))
        assertFalse(LosslessClassifier.isVerifiablyLossless(AudioFormat.WAV, "audio/wav", "ADPCM"))
        assertTrue(LosslessClassifier.isVerifiablyLossless(AudioFormat.M4A, "audio/alac", null))
        assertTrue(LosslessClassifier.isVerifiablyLossless(AudioFormat.M4A, "audio/mp4", "ALAC"))
        assertFalse(LosslessClassifier.isVerifiablyLossless(AudioFormat.M4A, "audio/mp4", null))
        assertFalse(LosslessClassifier.isVerifiablyLossless(AudioFormat.M4A, "audio/mp4", "AAC"))
        assertFalse(LosslessClassifier.isVerifiablyLossless(AudioFormat.MP3, "audio/mpeg", null))
        assertFalse(LosslessClassifier.isVerifiablyLossless(AudioFormat.OGG, "audio/ogg", null))
        assertFalse(LosslessClassifier.isVerifiablyLossless(AudioFormat.OPUS, "audio/opus", null))
    }

    @Test
    fun filterTracks_combinesFormatGenreFolderFavoritesLosslessAndSearch() {
        val flacFavJazz = track(1, "Blue in Green", format = AudioFormat.FLAC, mimeType = "audio/flac", genre = "Jazz", relativePath = "Music/Jazz/")
        val m4aAacFavJazz = track(2, "Blue Train", format = AudioFormat.M4A, mimeType = "audio/mp4", genre = "Jazz", relativePath = "Music/Jazz/", verifiedCodec = "AAC")
        val m4aAlacFavJazz = track(3, "Blue Note", format = AudioFormat.M4A, mimeType = "audio/mp4", genre = "Jazz", relativePath = "Music/Jazz/", verifiedCodec = "ALAC")
        val wavRock = track(4, "Blue Sky", format = AudioFormat.WAV, mimeType = "audio/wav", genre = "Rock", relativePath = "Music/Rock/")
        val all = listOf(flacFavJazz, m4aAacFavJazz, m4aAlacFavJazz, wavRock)
        val favorites = setOf(1L, 2L, 3L)

        // Lossless + Favorites + Genre + Folder + Search combined
        val combinedFilter = TrackFilterState(
            genres = setOf("Jazz"),
            folders = setOf("Music/Jazz"),
            favoritesOnly = true,
            losslessOnly = true,
        )
        assertEquals(
            listOf(flacFavJazz, m4aAlacFavJazz),
            TrackAndAlbumSorter.filterTracks(all, combinedFilter, favorites, searchQuery = "Blue"),
        )

        // Format filter restricts further
        val formatAndLossless = combinedFilter.copy(formats = setOf(AudioFormat.FLAC))
        assertEquals(
            listOf(flacFavJazz),
            TrackAndAlbumSorter.filterTracks(all, formatAndLossless, favorites, searchQuery = "Blue"),
        )
    }

    @Test
    fun trackQueryBuilder_generatesParameterizedSqlWithLosslessAndSortClauses() {
        val query = TrackQueryBuilder.buildTracksQuery(
            sortSpec = TrackSortSpec(TrackSortOption.MOST_PLAYED, ascending = false),
            filterState = TrackFilterState(
                formats = setOf(AudioFormat.FLAC),
                genres = setOf("Jazz"),
                folders = setOf("Music/Jazz"),
                favoritesOnly = true,
                losslessOnly = true,
            ),
            searchQuery = "100%_test",
        )

        val sql = query.sql
        assertTrue(sql.contains("LEFT JOIN recent_plays rp"))
        assertTrue(sql.contains("t.isVisible = 1"))
        assertTrue(sql.contains("EXISTS (SELECT 1 FROM favorites f"))
        assertTrue(sql.contains("UPPER(t.verifiedCodec) = 'ALAC'"))
        assertTrue(sql.contains("COALESCE(rp.playCount, 0) DESC"))
        assertTrue(query.argCount >= 9)
    }
}
