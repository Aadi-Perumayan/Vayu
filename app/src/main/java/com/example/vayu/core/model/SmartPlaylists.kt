package com.example.vayu.core.model

import androidx.compose.runtime.Immutable

/**
 * Maximum track count for capped automatic smart lists (Recently added, Most played, Never played).
 */
const val SMART_LIST_LIMIT = 20

/**
 * Maximum track count for history-backed smart lists (Recently played, Most played).
 */
const val HISTORY_SMART_LIST_LIMIT = 100

@Immutable
data class HistorySmartListRow(
    val id: Long = 0L,
    val trackId: Long?,
    val startedAt: Long,
    val counted: Boolean,
)

enum class SmartPlaylistType(
    val routeKey: String,
    val title: String,
) {
    FAVORITES(
        routeKey = "favorites",
        title = "Favorites",
    ),
    RECENTLY_PLAYED(
        routeKey = "recently_played",
        title = "Recently played",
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

    val isHistoryDriven: Boolean
        get() = this == RECENTLY_PLAYED || this == MOST_PLAYED || this == NEVER_PLAYED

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
        val titleCmp = AlphabeticalSort.compareText(a.title, b.title)
        if (titleCmp != 0) return@Comparator titleCmp
        b.mediaStoreId.compareTo(a.mediaStoreId)
    }

    private val titleComparator = AlphabeticalSort.trackTitleComparator(ascending = true)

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

    /**
     * Builds the full Smart lists section with Recently played, Most played, and Never played
     * backed by `play_history` rows. History-backed lists are always included even when empty.
     */
    fun buildAllWithHistory(
        tracks: List<Track>,
        favoriteTracks: List<Track>,
        historyRows: List<HistorySmartListRow>,
        scopeConfig: LibraryScopeConfig? = null,
        cappedLimit: Int = SMART_LIST_LIMIT,
        historyLimit: Int = HISTORY_SMART_LIST_LIMIT,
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

        val recentlyPlayed = buildRecentlyPlayedFromHistory(
            tracks = scopedTracks,
            historyRows = historyRows,
            limit = historyLimit,
        )
        val recentlyAdded = scopedTracks
            .sortedWith(recentlyAddedComparator)
            .take(cappedLimit)
        val mostPlayed = buildMostPlayedFromHistory(
            tracks = scopedTracks,
            historyRows = historyRows,
            limit = historyLimit,
        )
        val lossless = scopedTracks
            .filter { LosslessClassifier.isVerifiablyLossless(it) }
            .sortedWith(titleComparator)
        val neverPlayed = buildNeverPlayedFromHistory(
            tracks = scopedTracks,
            historyRows = historyRows,
        )

        return buildList {
            if (scopedFavorites.isNotEmpty()) {
                add(SmartPlaylist(type = SmartPlaylistType.FAVORITES, tracks = scopedFavorites))
            }
            add(SmartPlaylist(type = SmartPlaylistType.RECENTLY_PLAYED, tracks = recentlyPlayed))
            if (recentlyAdded.isNotEmpty()) {
                add(SmartPlaylist(type = SmartPlaylistType.RECENTLY_ADDED, tracks = recentlyAdded))
            }
            add(SmartPlaylist(type = SmartPlaylistType.MOST_PLAYED, tracks = mostPlayed))
            if (lossless.isNotEmpty()) {
                add(SmartPlaylist(type = SmartPlaylistType.LOSSLESS, tracks = lossless))
            }
            add(SmartPlaylist(type = SmartPlaylistType.NEVER_PLAYED, tracks = neverPlayed))
        }
    }

    fun buildRecentlyPlayedFromHistory(
        tracks: List<Track>,
        historyRows: List<HistorySmartListRow>,
        limit: Int = HISTORY_SMART_LIST_LIMIT,
    ): List<Track> {
        if (tracks.isEmpty() || historyRows.isEmpty() || limit <= 0) return emptyList()
        val tracksById = tracks.associateBy { it.mediaStoreId }
        val sortedCounted = historyRows
            .asSequence()
            .filter { it.counted && it.trackId != null }
            .sortedWith(
                compareByDescending<HistorySmartListRow> { it.startedAt }
                    .thenByDescending { it.id },
            )
        val seenIds = HashSet<Long>()
        val result = ArrayList<Track>(minOf(limit, tracks.size))
        for (row in sortedCounted) {
            val id = row.trackId ?: continue
            val track = tracksById[id] ?: continue
            if (seenIds.add(id)) {
                result.add(track)
                if (result.size >= limit) break
            }
        }
        return result
    }

    fun buildMostPlayedFromHistory(
        tracks: List<Track>,
        historyRows: List<HistorySmartListRow>,
        limit: Int = HISTORY_SMART_LIST_LIMIT,
    ): List<Track> {
        if (tracks.isEmpty() || historyRows.isEmpty() || limit <= 0) return emptyList()
        val tracksById = tracks.associateBy { it.mediaStoreId }
        val counts = HashMap<Long, Int>()
        val latestStartedAt = HashMap<Long, Long>()
        for (row in historyRows) {
            if (!row.counted) continue
            val id = row.trackId ?: continue
            if (!tracksById.containsKey(id)) continue
            counts[id] = (counts[id] ?: 0) + 1
            val prev = latestStartedAt[id] ?: Long.MIN_VALUE
            if (row.startedAt > prev) {
                latestStartedAt[id] = row.startedAt
            }
        }
        if (counts.isEmpty()) return emptyList()
        return counts.keys
            .asSequence()
            .mapNotNull { id -> tracksById[id] }
            .sortedWith { a, b ->
                val countCmp = (counts[b.mediaStoreId] ?: 0).compareTo(counts[a.mediaStoreId] ?: 0)
                if (countCmp != 0) return@sortedWith countCmp
                val timeCmp = (latestStartedAt[b.mediaStoreId] ?: 0L).compareTo(latestStartedAt[a.mediaStoreId] ?: 0L)
                if (timeCmp != 0) return@sortedWith timeCmp
                titleComparator.compare(a, b)
            }
            .take(limit)
            .toList()
    }

    fun buildNeverPlayedFromHistory(
        tracks: List<Track>,
        historyRows: List<HistorySmartListRow>,
    ): List<Track> {
        if (tracks.isEmpty()) return emptyList()
        val countedIds = HashSet<Long>()
        for (row in historyRows) {
            if (row.counted && row.trackId != null) {
                countedIds.add(row.trackId)
            }
        }
        return tracks
            .asSequence()
            .filter { it.mediaStoreId !in countedIds }
            .sortedWith(recentlyAddedComparator)
            .toList()
    }
}
