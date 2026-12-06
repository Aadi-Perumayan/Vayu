package com.example.vayu.core.model

object FolderHierarchyBuilder {

    data class FolderContents(
        val currentPath: String,
        val displayName: String,
        val subfolders: List<FolderItem>,
        val directTracks: List<Track>,
        val allTracksRecursive: List<Track>,
    )

    fun normalizePath(rawRelativePath: String): String =
        rawRelativePath
            .replace('\\', '/')
            .trim()
            .trim('/')

    fun buildContents(tracks: List<Track>, currentPath: String): FolderContents {
        val normalizedCurrent = normalizePath(currentPath)
        val prefix = if (normalizedCurrent.isEmpty()) "" else "$normalizedCurrent/"

        val directTracks = mutableListOf<Track>()
        val allTracksRecursive = mutableListOf<Track>()
        val subfolderCounts = linkedMapOf<String, Int>()

        for (track in tracks) {
            val trackPath = normalizePath(track.relativePath)
            if (normalizedCurrent.isEmpty()) {
                allTracksRecursive += track
                if (trackPath.isEmpty()) {
                    directTracks += track
                } else {
                    val firstSegment = trackPath.substringBefore('/')
                    subfolderCounts[firstSegment] = (subfolderCounts[firstSegment] ?: 0) + 1
                }
            } else if (trackPath == normalizedCurrent) {
                directTracks += track
                allTracksRecursive += track
            } else if (trackPath.startsWith(prefix)) {
                allTracksRecursive += track
                val remainder = trackPath.removePrefix(prefix)
                val nextSegment = remainder.substringBefore('/')
                val childPath = "$normalizedCurrent/$nextSegment"
                subfolderCounts[childPath] = (subfolderCounts[childPath] ?: 0) + 1
            }
        }

        val subfolders = subfolderCounts.entries
            .map { (path, count) ->
                FolderItem(
                    path = path,
                    name = path.substringAfterLast('/'),
                    trackCount = count,
                )
            }
            .sortedBy { it.name.lowercase() }

        val sortedDirect = directTracks.sortedWith(AlphabeticalSort.trackTitleComparator(ascending = true))
        val sortedAll = allTracksRecursive.sortedWith(
            Comparator { a, b ->
                val pathCmp = normalizePath(a.relativePath).lowercase()
                    .compareTo(normalizePath(b.relativePath).lowercase())
                if (pathCmp != 0) return@Comparator pathCmp
                val numCmp = (a.trackNumber.takeIf { n -> n > 0 } ?: Int.MAX_VALUE)
                    .compareTo(b.trackNumber.takeIf { n -> n > 0 } ?: Int.MAX_VALUE)
                if (numCmp != 0) return@Comparator numCmp
                AlphabeticalSort.compare(a.title, a.mediaStoreId, b.title, b.mediaStoreId)
            },
        )

        return FolderContents(
            currentPath = normalizedCurrent,
            displayName = if (normalizedCurrent.isEmpty()) "Folders" else normalizedCurrent.substringAfterLast('/'),
            subfolders = subfolders,
            directTracks = sortedDirect,
            allTracksRecursive = sortedAll,
        )
    }

    fun buildAlbums(tracks: List<Track>): List<AlbumSummary> {
        if (tracks.isEmpty()) return emptyList()
        return tracks
            .groupBy { it.albumGroupingKey() }
            .map { (key, albumTracks) ->
                val rep = albumTracks.firstOrNull { it.albumId > 0L } ?: albumTracks.first()
                val year = albumTracks.maxOfOrNull { it.year } ?: 0
                val displayArtist = albumTracks
                    .mapNotNull { it.albumArtist?.takeIf { a -> a.isNotBlank() } }
                    .firstOrNull()
                    ?: rep.artist
                AlbumSummary(
                    albumKey = key,
                    albumId = rep.albumId,
                    title = rep.album,
                    artist = displayArtist,
                    year = year,
                    trackCount = albumTracks.size,
                    totalDurationMs = albumTracks.sumOf { it.durationMs.coerceAtLeast(0L) },
                    representativeTrack = rep,
                    coverTracks = albumTracks.take(12),
                    latestDateAddedSec = albumTracks.maxOfOrNull { it.dateAddedSec } ?: 0L,
                )
            }
            .sortedWith(AlphabeticalSort.albumTitleComparator(ascending = true))
    }
}
