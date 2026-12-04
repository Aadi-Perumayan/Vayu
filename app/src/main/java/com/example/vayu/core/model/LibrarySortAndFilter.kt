package com.example.vayu.core.model

import androidx.compose.runtime.Immutable

enum class SortScreen {
    TRACKS,
    ALBUMS,
    ALBUM_DETAIL,
    FOLDER_DETAIL,
    PLAYLIST_DETAIL,
}

enum class TrackSortOption(
    val label: String,
    val defaultAscending: Boolean,
) {
    CUSTOM_ORDER("Custom order", true),
    TRACK_NUMBER("Track number", true),
    TITLE("Title", true),
    ARTIST("Artist", true),
    ALBUM("Album", true),
    RECENTLY_ADDED("Recently added", false),
    RECENTLY_PLAYED("Recently played", false),
    MOST_PLAYED("Most played", false),
    DURATION("Duration", false),
    FILE_SIZE("File size", false);

    companion object {
        fun optionsForScreen(screen: SortScreen): List<TrackSortOption> = when (screen) {
            SortScreen.TRACKS -> listOf(
                TITLE,
                ARTIST,
                ALBUM,
                RECENTLY_ADDED,
                RECENTLY_PLAYED,
                MOST_PLAYED,
                DURATION,
                FILE_SIZE,
            )
            SortScreen.ALBUM_DETAIL -> listOf(
                TRACK_NUMBER,
                TITLE,
                DURATION,
                RECENTLY_PLAYED,
                MOST_PLAYED,
            )
            SortScreen.FOLDER_DETAIL -> listOf(
                TITLE,
                ARTIST,
                ALBUM,
                RECENTLY_ADDED,
                RECENTLY_PLAYED,
                MOST_PLAYED,
                DURATION,
                FILE_SIZE,
            )
            SortScreen.PLAYLIST_DETAIL -> listOf(
                CUSTOM_ORDER,
                TITLE,
                ARTIST,
                ALBUM,
                RECENTLY_ADDED,
                DURATION,
            )
            SortScreen.ALBUMS -> emptyList()
        }

        fun defaultForScreen(screen: SortScreen): TrackSortSpec = when (screen) {
            SortScreen.ALBUM_DETAIL -> TrackSortSpec(TRACK_NUMBER, ascending = true)
            SortScreen.PLAYLIST_DETAIL -> TrackSortSpec(CUSTOM_ORDER, ascending = true)
            else -> TrackSortSpec(TITLE, ascending = true)
        }
    }
}

enum class AlbumSortOption(
    val label: String,
    val defaultAscending: Boolean,
) {
    TITLE("Title", true),
    ARTIST("Artist", true),
    YEAR("Year", false),
    RECENTLY_ADDED("Recently added", false),
}

@Immutable
data class TrackSortSpec(
    val option: TrackSortOption = TrackSortOption.TITLE,
    val ascending: Boolean = true,
)

@Immutable
data class AlbumSortSpec(
    val option: AlbumSortOption = AlbumSortOption.TITLE,
    val ascending: Boolean = true,
)

@Immutable
data class TrackFilterState(
    val formats: Set<AudioFormat> = emptySet(),
    val genres: Set<String> = emptySet(),
    val folders: Set<String> = emptySet(),
    val favoritesOnly: Boolean = false,
    val losslessOnly: Boolean = false,
) {
    val isActive: Boolean
        get() = formats.isNotEmpty() ||
            genres.isNotEmpty() ||
            folders.isNotEmpty() ||
            favoritesOnly ||
            losslessOnly

    val activeCount: Int
        get() = formats.size +
            genres.size +
            folders.size +
            (if (favoritesOnly) 1 else 0) +
            (if (losslessOnly) 1 else 0)
}

@Immutable
data class PlaybackHistoryEntry(
    val historyId: Long,
    val track: Track,
    val playedAtMs: Long,
)

@Immutable
data class RecentAlbumEntry(
    val albumSummary: AlbumSummary,
    val lastPlayedAtMs: Long,
)

@Immutable
data class TrackPlayStats(
    val mediaStoreId: Long,
    val lastPlayedAtMs: Long,
    val playCount: Int,
)

object LosslessClassifier {
    fun isVerifiablyLossless(
        format: AudioFormat,
        mimeType: String?,
        verifiedCodec: String?,
    ): Boolean {
        val codecUpper = verifiedCodec?.trim()?.uppercase()
        val mimeLower = mimeType?.trim()?.lowercase().orEmpty()
        return when (format) {
            AudioFormat.FLAC -> true
            AudioFormat.WAV -> codecUpper == null || codecUpper == "PCM"
            AudioFormat.M4A -> mimeLower.contains("alac") || codecUpper == "ALAC"
            AudioFormat.MP3, AudioFormat.OGG, AudioFormat.OPUS -> false
        }
    }

    fun isVerifiablyLossless(track: Track): Boolean =
        isVerifiablyLossless(
            format = track.format,
            mimeType = track.mimeType,
            verifiedCodec = track.verifiedCodec,
        )
}

object TrackAndAlbumSorter {
    fun filterTracks(
        tracks: List<Track>,
        filter: TrackFilterState,
        favoriteIds: Set<Long>,
        searchQuery: String = "",
    ): List<Track> {
        val trimmedQuery = searchQuery.trim()
        if (!filter.isActive && trimmedQuery.isEmpty()) return tracks
        return tracks.filter { track ->
            val matchesFormat = filter.formats.isEmpty() || track.format in filter.formats
            val matchesGenre = filter.genres.isEmpty() ||
                (track.genre != null && filter.genres.any { it.equals(track.genre, ignoreCase = true) })
            val normalizedFolder = FolderHierarchyBuilder.normalizePath(track.relativePath)
            val matchesFolder = filter.folders.isEmpty() ||
                filter.folders.any { it.equals(normalizedFolder, ignoreCase = true) }
            val matchesFav = !filter.favoritesOnly || track.mediaStoreId in favoriteIds
            val matchesLossless = !filter.losslessOnly || LosslessClassifier.isVerifiablyLossless(track)
            val matchesQuery = trimmedQuery.isEmpty() ||
                track.title.contains(trimmedQuery, ignoreCase = true) ||
                track.artist.contains(trimmedQuery, ignoreCase = true) ||
                track.album.contains(trimmedQuery, ignoreCase = true) ||
                (track.albumArtist?.contains(trimmedQuery, ignoreCase = true) == true) ||
                track.relativePath.contains(trimmedQuery, ignoreCase = true) ||
                (track.genre?.contains(trimmedQuery, ignoreCase = true) == true)

            matchesFormat && matchesGenre && matchesFolder && matchesFav && matchesLossless && matchesQuery
        }
    }

    fun sortTracks(
        tracks: List<Track>,
        sortSpec: TrackSortSpec,
        playStats: Map<Long, TrackPlayStats> = emptyMap(),
    ): List<Track> {
        if (tracks.size <= 1) return tracks
        val asc = sortSpec.ascending
        val comparator: Comparator<Track> = when (sortSpec.option) {
            TrackSortOption.CUSTOM_ORDER -> return if (asc) tracks else tracks.asReversed()
            TrackSortOption.TRACK_NUMBER -> Comparator { a, b ->
                val aNum = a.trackNumber.takeIf { it > 0 } ?: Int.MAX_VALUE
                val bNum = b.trackNumber.takeIf { it > 0 } ?: Int.MAX_VALUE
                val cmp = if (asc) aNum.compareTo(bNum) else bNum.compareTo(aNum)
                if (cmp != 0) cmp else a.title.compareTo(b.title, ignoreCase = true)
            }
            TrackSortOption.TITLE -> Comparator { a, b ->
                val cmp = a.title.compareTo(b.title, ignoreCase = true)
                val ordered = if (asc) cmp else -cmp
                if (ordered != 0) ordered else a.artist.compareTo(b.artist, ignoreCase = true)
            }
            TrackSortOption.ARTIST -> Comparator { a, b ->
                val cmp = a.artist.compareTo(b.artist, ignoreCase = true)
                val ordered = if (asc) cmp else -cmp
                if (ordered != 0) ordered else a.title.compareTo(b.title, ignoreCase = true)
            }
            TrackSortOption.ALBUM -> Comparator { a, b ->
                val cmp = a.album.compareTo(b.album, ignoreCase = true)
                val ordered = if (asc) cmp else -cmp
                if (ordered != 0) {
                    ordered
                } else {
                    val trackCmp = (a.trackNumber.takeIf { it > 0 } ?: Int.MAX_VALUE)
                        .compareTo(b.trackNumber.takeIf { it > 0 } ?: Int.MAX_VALUE)
                    if (trackCmp != 0) trackCmp else a.title.compareTo(b.title, ignoreCase = true)
                }
            }
            TrackSortOption.RECENTLY_ADDED -> Comparator { a, b ->
                val cmp = a.dateAddedSec.compareTo(b.dateAddedSec)
                val ordered = if (asc) cmp else -cmp
                if (ordered != 0) ordered else a.title.compareTo(b.title, ignoreCase = true)
            }
            TrackSortOption.RECENTLY_PLAYED -> Comparator { a, b ->
                val aTime = playStats[a.mediaStoreId]?.lastPlayedAtMs ?: 0L
                val bTime = playStats[b.mediaStoreId]?.lastPlayedAtMs ?: 0L
                val cmp = aTime.compareTo(bTime)
                val ordered = if (asc) cmp else -cmp
                if (ordered != 0) ordered else a.title.compareTo(b.title, ignoreCase = true)
            }
            TrackSortOption.MOST_PLAYED -> Comparator { a, b ->
                val aCount = playStats[a.mediaStoreId]?.playCount ?: 0
                val bCount = playStats[b.mediaStoreId]?.playCount ?: 0
                val cmp = aCount.compareTo(bCount)
                val ordered = if (asc) cmp else -cmp
                if (ordered != 0) {
                    ordered
                } else {
                    val aTime = playStats[a.mediaStoreId]?.lastPlayedAtMs ?: 0L
                    val bTime = playStats[b.mediaStoreId]?.lastPlayedAtMs ?: 0L
                    val timeCmp = bTime.compareTo(aTime)
                    if (timeCmp != 0) timeCmp else a.title.compareTo(b.title, ignoreCase = true)
                }
            }
            TrackSortOption.DURATION -> Comparator { a, b ->
                val cmp = a.durationMs.compareTo(b.durationMs)
                val ordered = if (asc) cmp else -cmp
                if (ordered != 0) ordered else a.title.compareTo(b.title, ignoreCase = true)
            }
            TrackSortOption.FILE_SIZE -> Comparator { a, b ->
                val cmp = a.sizeBytes.compareTo(b.sizeBytes)
                val ordered = if (asc) cmp else -cmp
                if (ordered != 0) ordered else a.title.compareTo(b.title, ignoreCase = true)
            }
        }
        return tracks.sortedWith(comparator)
    }

    fun sortAlbums(
        albums: List<AlbumSummary>,
        sortSpec: AlbumSortSpec,
    ): List<AlbumSummary> {
        if (albums.size <= 1) return albums
        val asc = sortSpec.ascending
        val comparator: Comparator<AlbumSummary> = when (sortSpec.option) {
            AlbumSortOption.TITLE -> Comparator { a, b ->
                val cmp = a.title.compareTo(b.title, ignoreCase = true)
                val ordered = if (asc) cmp else -cmp
                if (ordered != 0) ordered else a.artist.compareTo(b.artist, ignoreCase = true)
            }
            AlbumSortOption.ARTIST -> Comparator { a, b ->
                val cmp = a.artist.compareTo(b.artist, ignoreCase = true)
                val ordered = if (asc) cmp else -cmp
                if (ordered != 0) ordered else a.title.compareTo(b.title, ignoreCase = true)
            }
            AlbumSortOption.YEAR -> Comparator { a, b ->
                val aKnown = a.year > 0
                val bKnown = b.year > 0
                when {
                    aKnown != bKnown -> if (aKnown) -1 else 1
                    else -> {
                        val cmp = a.year.compareTo(b.year)
                        val ordered = if (asc) cmp else -cmp
                        if (ordered != 0) ordered else a.title.compareTo(b.title, ignoreCase = true)
                    }
                }
            }
            AlbumSortOption.RECENTLY_ADDED -> Comparator { a, b ->
                val cmp = a.latestDateAddedSec.compareTo(b.latestDateAddedSec)
                val ordered = if (asc) cmp else -cmp
                if (ordered != 0) ordered else a.title.compareTo(b.title, ignoreCase = true)
            }
        }
        return albums.sortedWith(comparator)
    }
}
