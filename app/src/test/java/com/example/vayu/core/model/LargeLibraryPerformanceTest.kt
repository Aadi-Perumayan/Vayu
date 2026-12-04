package com.example.vayu.core.model

import com.example.vayu.data.local.db.TrackQueryBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LargeLibraryPerformanceTest {

    private fun generateTracks(count: Int): List<Track> =
        List(count) { idx ->
            val albumIdx = idx / 12
            val artistIdx = albumIdx / 4
            Track(
                mediaStoreId = idx + 1L,
                contentUri = "content://media/external/audio/media/${idx + 1}",
                title = "Track ${idx.toString().padStart(4, '0')}",
                artist = "Artist $artistIdx",
                artistId = artistIdx + 1L,
                album = "Album $albumIdx",
                albumId = albumIdx + 1L,
                albumArtist = "Artist $artistIdx",
                genre = if (idx % 3 == 0) "Jazz" else "Classical",
                trackNumber = (idx % 12) + 1,
                year = 2000 + (albumIdx % 25),
                durationMs = 180_000L + (idx % 120) * 1_000L,
                sizeBytes = 25_000_000L,
                mimeType = "audio/flac",
                format = if (idx % 5 == 0) AudioFormat.MP3 else AudioFormat.FLAC,
                displayName = "track_$idx.flac",
                relativePath = "Music/Artist $artistIdx/Album $albumIdx/",
                dateAddedSec = 1_700_000_000L + idx,
                dateModifiedSec = 1_700_000_000L + idx,
                isTagFallbackChecked = false,
            )
        }

    @Test
    fun buildAlbumsSortAndFilter_handles5000TracksEfficiently() {
        val tracks = generateTracks(5_000)

        val t0 = System.nanoTime()
        val albums = FolderHierarchyBuilder.buildAlbums(tracks)
        val sortedAlbums = TrackAndAlbumSorter.sortAlbums(albums, AlbumSortSpec())
        val folderContents = FolderHierarchyBuilder.buildContents(tracks, "Music/Artist 10")
        val filtered = TrackAndAlbumSorter.filterTracks(
            tracks = tracks,
            filter = TrackFilterState(formats = setOf(AudioFormat.FLAC), losslessOnly = true),
            favoriteIds = emptySet(),
            searchQuery = "Album 42",
        )
        val sortedTracks = TrackAndAlbumSorter.sortTracks(tracks, TrackSortSpec(), emptyMap())
        val query = TrackQueryBuilder.buildTracksQuery(
            sortSpec = TrackSortSpec(),
            filterState = TrackFilterState(formats = setOf(AudioFormat.FLAC)),
            searchQuery = "Track 0500",
        )
        val elapsedMs = (System.nanoTime() - t0) / 1_000_000L

        assertEquals(417, sortedAlbums.size)
        assertTrue(folderContents.subfolders.isNotEmpty())
        assertTrue(filtered.isNotEmpty())
        assertEquals(5_000, sortedTracks.size)
        assertTrue(query.sql.contains("ORDER BY"))
        // Generous upper bound for CI/JVM warm/cold variance; typically < 150ms
        assertTrue("5,000-track operations took ${elapsedMs}ms", elapsedMs < 2_500L)
    }
}
