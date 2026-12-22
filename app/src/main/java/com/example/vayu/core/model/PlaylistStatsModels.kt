package com.example.vayu.core.model

import java.util.Locale

const val PLAYLIST_STATS_COLLAPSED_LIMIT = 5

data class PlaylistStatsRow(
    val playlistId: Long,
    val name: String,
    val trackCount: Int,
    val totalDurationMs: Long,
    val playCount: Int,
    val topTrackTitle: String?,
)

data class PlaylistStatsPartition(
    val visible: List<PlaylistStatsRow>,
    val hiddenCount: Int,
    val totalCount: Int,
) {
    val hasOverflow: Boolean get() = hiddenCount > 0
}

/**
 * Sorts playlists by play count descending, breaking ties by name ascending (case-insensitive)
 * and then playlistId ascending for deterministic order.
 */
fun sortPlaylistStatsRows(rows: List<PlaylistStatsRow>): List<PlaylistStatsRow> =
    rows.sortedWith(
        compareByDescending<PlaylistStatsRow> { it.playCount }
            .thenBy { it.name.lowercase(Locale.ROOT) }
            .thenBy { it.name }
            .thenBy { it.playlistId },
    )

/**
 * Splits [rows] into the initially visible slice (up to [collapsedLimit]) and remaining overflow count.
 */
fun splitTopPlaylists(
    rows: List<PlaylistStatsRow>,
    expanded: Boolean,
    collapsedLimit: Int = PLAYLIST_STATS_COLLAPSED_LIMIT,
): PlaylistStatsPartition {
    if (expanded || rows.size <= collapsedLimit) {
        return PlaylistStatsPartition(
            visible = rows,
            hiddenCount = 0,
            totalCount = rows.size,
        )
    }
    val visible = rows.take(collapsedLimit.coerceAtLeast(0))
    return PlaylistStatsPartition(
        visible = visible,
        hiddenCount = rows.size - visible.size,
        totalCount = rows.size,
    )
}

/**
 * Formats playlist duration matching other Stats duration formatting (e.g. "0 min", "42 min", "1 h 32 min").
 */
fun formatPlaylistStatsDuration(
    durationMs: Long,
    locale: Locale = Locale.getDefault(),
): String = formatRotationMinutes(durationMs.coerceAtLeast(0L), locale)
