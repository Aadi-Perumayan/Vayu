package com.example.vayu.core.model

import com.example.vayu.ui.screens.filterTracksByQuery
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryGroupingAndSearchTest {

    private fun sampleTrack(
        id: Long,
        title: String,
        artist: String = "Artist A",
        album: String = "Album A",
        albumId: Long = 10L,
        albumArtist: String? = null,
        genre: String? = "Jazz",
        relativePath: String = "Music/Jazz/",
        trackNumber: Int = 1,
    ) = Track(
        mediaStoreId = id,
        contentUri = "content://media/external/audio/media/$id",
        title = title,
        artist = artist,
        artistId = 1L,
        album = album,
        albumId = albumId,
        albumArtist = albumArtist,
        genre = genre,
        trackNumber = trackNumber,
        year = 2024,
        durationMs = 180_000L,
        sizeBytes = 10_000_000L,
        mimeType = "audio/flac",
        format = AudioFormat.FLAC,
        displayName = "$title.flac",
        relativePath = relativePath,
        dateAddedSec = 100L,
        dateModifiedSec = 100L,
        isTagFallbackChecked = true,
    )

    @Test
    fun folderHierarchy_buildsRootAndNestedSubfolders() {
        val tracks = listOf(
            sampleTrack(1, "Track 1", relativePath = "Music/FLAC/Jazz/"),
            sampleTrack(2, "Track 2", relativePath = "Music/FLAC/Jazz/"),
            sampleTrack(3, "Track 3", relativePath = "Music/FLAC/"),
            sampleTrack(4, "Track 4", relativePath = "Download/"),
        )

        val root = FolderHierarchyBuilder.buildContents(tracks, "")
        assertEquals(listOf("Download", "Music"), root.subfolders.map { it.name })
        assertEquals(1, root.subfolders[0].trackCount)
        assertEquals(3, root.subfolders[1].trackCount)

        val music = FolderHierarchyBuilder.buildContents(tracks, "Music")
        assertEquals(listOf("FLAC"), music.subfolders.map { it.name })
        assertEquals(3, music.subfolders[0].trackCount)
        assertEquals(0, music.directTracks.size)

        val flac = FolderHierarchyBuilder.buildContents(tracks, "Music/FLAC")
        assertEquals(listOf("Jazz"), flac.subfolders.map { it.name })
        assertEquals(1, flac.directTracks.size)
        assertEquals(3, flac.allTracksRecursive.size)
    }

    @Test
    fun filterTracksByQuery_matchesAllSixFields() {
        val t1 = sampleTrack(
            id = 1,
            title = "Blue in Green",
            artist = "Miles Davis",
            album = "Kind of Blue",
            albumArtist = "Miles Davis Sextet",
            genre = "Modal Jazz",
            relativePath = "Music/HiRes/",
        )
        val t2 = sampleTrack(
            id = 2,
            title = "Clair de Lune",
            artist = "Claude Debussy",
            album = "Suite bergamasque",
            albumArtist = "Solo Piano",
            genre = "Classical",
            relativePath = "Music/Piano/",
        )
        val all = listOf(t1, t2)

        assertEquals(listOf(t1), filterTracksByQuery(all, "green"))
        assertEquals(listOf(t1), filterTracksByQuery(all, "miles"))
        assertEquals(listOf(t2), filterTracksByQuery(all, "bergamasque"))
        assertEquals(listOf(t1), filterTracksByQuery(all, "sextet"))
        assertEquals(listOf(t2), filterTracksByQuery(all, "piano"))
        assertEquals(listOf(t1), filterTracksByQuery(all, "modal"))
        assertEquals(emptyList<Track>(), filterTracksByQuery(all, "nonexistent"))
    }
}
