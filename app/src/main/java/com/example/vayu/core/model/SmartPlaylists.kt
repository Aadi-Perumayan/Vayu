package com.example.vayu.core.model

import androidx.compose.runtime.Immutable

/**
 * Maximum track count for capped automatic smart lists (Recently added, Most played, Never played).
 */
const val SMART_LIST_LIMIT = 20

enum class SmartPlaylistType(
    val routeKey: String,
    val title: String,
) {
    FAVORITES(
        routeKey = "favorites",
        title = "Favorites",
    ),
    RECENTLY_ADDED(
        routeKey = "recently_added",
        title = "Recently added",
    ),
    MOST_PLAYED(
        routeKey = "most_played",
        title = "Most played",
    ),
    LOSSLESS(
        routeKey = "lossless",
        title = "Lossless",
    ),
    NEVER_PLAYED(
        routeKey = "never_played",
        title = "Never played",
    );

    companion object {
        fun fromRouteKey(routeKey: String?): SmartPlaylistType? =
            entries.firstOrNull { it.routeKey == routeKey }
    }
}

@Immutable
data class SmartPlaylist(
    val type: SmartPlaylistType,
    val tracks: List<Track>,
) {
    val id: String
        get() = "smart:${type.routeKey}"

    val title: String
        get() = type.title

    val trackCount: Int
        get() = tracks.size

    val totalDurationMs: Long
        get() = tracks.sumOf { it.durationMs.coerceAtLeast(0L) }

    val coverTrack: Track?
        get() = tracks.firstOrNull()
}

object SmartPlaylistCalculator {

    private val recentlyAddedComparator = Comparator<Track> { a, b ->
        val dateCmp = b.dateAddedSec.compareTo(a.dateAddedSec)
        if (dateCmp != 0) return@Comparator dateCmp
        val titleCmp = a.title.compareTo(b.title, ignoreCase = true)
        if (titleCmp != 0) return@Comparator titleCmp
        b.mediaStoreId.compareTo(a.mediaStoreId)
    }

    private val titleComparator = Comparator<Track> { a, b ->
        val titleCmp = a.title.compareTo(b.title, ignoreCase = true)
        if (titleCmp != 0) return@Comparator titleCmp
        val artistCmp = a.artist.compareTo(b.artist, ignoreCase = true)
        if (artistCmp != 0) return@Comparator artistCmp
        a.mediaStoreId.compareTo(b.mediaStoreId)
    }

    fun buildAll(
        tracks: List<Track>,
        favoriteTracks: List<Track>,
        playStats: Map<Long, TrackPlayStats>,
        scopeConfig: LibraryScopeConfig? = null,
        limit: Int = SMART_LIST_LIMIT,
    ): List<SmartPlaylist> {
        val scopedTracks = if (scopeConfig == null) {
            tracks
        } else {
            tracks.filter { track ->
                LibraryScopeFilter.isTrackVisible(
                    relativePath = track.relativePath,
                    displayName = track.displayName,
                    config = scopeConfig,
                )
            }
        }

        val scopedFavorites = if (scopeConfig == null) {
            favoriteTracks
        } else {
            favoriteTracks.filter { track ->
                LibraryScopeFilter.isTrackVisible(
                    relativePath = track.relativePath,
                    displayName = track.displayName,
                    config = scopeConfig,
                )
            }
        }

        val recentlyAdded = scopedTracks
            .sortedWith(recentlyAddedComparator)
            .take(limit)

        val mostPlayed = scopedTracks
            .filter { (playStats[it.mediaStoreId]?.playCount ?: 0) > 0 }
            .sortedWith { a, b ->
                val aStats = playStats[a.mediaStoreId]
                val bStats = playStats[b.mediaStoreId]
                val aCount = aStats?.playCount ?: 0
                val bCount = bStats?.playCount ?: 0
                val countCmp = bCount.compareTo(aCount)
                if (countCmp != 0) return@sortedWith countCmp
                val aTime = aStats?.lastPlayedAtMs ?: 0L
                val bTime = bStats?.lastPlayedAtMs ?: 0L
                val timeCmp = bTime.compareTo(aTime)
                if (timeCmp != 0) return@sortedWith timeCmp
                titleComparator.compare(a, b)
            }
            .take(limit)

        val lossless = scopedTracks
            .filter { LosslessClassifier.isVerifiablyLossless(it) }
            .sortedWith(titleComparator)

        val neverPlayed = scopedTracks
            .filter { track ->
                val stats = playStats[track.mediaStoreId]
                stats == null || (stats.playCount <= 0 && stats.lastPlayedAtMs <= 0L)
            }
            .sortedWith(recentlyAddedComparator)
            .take(limit)

        return listOf(
            SmartPlaylist(type = SmartPlaylistType.FAVORITES, tracks = scopedFavorites),
            SmartPlaylist(type = SmartPlaylistType.RECENTLY_ADDED, tracks = recentlyAdded),
            SmartPlaylist(type = SmartPlaylistType.MOST_PLAYED, tracks = mostPlayed),
            SmartPlaylist(type = SmartPlaylistType.LOSSLESS, tracks = lossless),
            SmartPlaylist(type = SmartPlaylistType.NEVER_PLAYED, tracks = neverPlayed),
        ).filter { it.tracks.isNotEmpty() }
    }
}
