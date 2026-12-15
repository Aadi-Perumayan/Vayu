package com.example.vayu.core.backup

import kotlin.math.abs

const val BACKUP_DURATION_TOLERANCE_MS: Long = 2_000L

data class MatchableTrack(
    val mediaStoreId: Long,
    val filePath: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val dateAddedSec: Long,
)

fun buildTrackFilePath(relativePath: String, displayName: String): String {
    val cleanDir = relativePath.replace('\\', '/').trim('/')
    val cleanName = displayName.trim('/')
    return when {
        cleanDir.isEmpty() -> cleanName
        cleanName.isEmpty() -> cleanDir
        else -> "$cleanDir/$cleanName"
    }
}

class BackupTrackMatcher(tracks: List<MatchableTrack>) {
    private val byFilePath: Map<String, MatchableTrack>
    private val byTitleArtist: Map<Pair<String, String>, List<MatchableTrack>>

    init {
        val pathMap = HashMap<String, MatchableTrack>(tracks.size)
        val metaMap = HashMap<Pair<String, String>, MutableList<MatchableTrack>>(tracks.size)
        for (track in tracks) {
            if (track.filePath.isNotEmpty() && !pathMap.containsKey(track.filePath)) {
                pathMap[track.filePath] = track
            }
            val key = normalizeKey(track.title) to normalizeKey(track.artist)
            metaMap.getOrPut(key) { mutableListOf() }.add(track)
        }
        byFilePath = pathMap
        byTitleArtist = metaMap
    }

    fun match(ref: BackupTrackRef): MatchableTrack? {
        if (ref.filePath.isNotEmpty()) {
            byFilePath[ref.filePath]?.let { return it }
        }
        val key = normalizeKey(ref.title) to normalizeKey(ref.artist)
        val candidates = byTitleArtist[key] ?: return null
        var best: MatchableTrack? = null
        var bestDiff = Long.MAX_VALUE
        for (candidate in candidates) {
            val diff = abs(candidate.durationMs - ref.durationMs)
            if (diff <= BACKUP_DURATION_TOLERANCE_MS && diff < bestDiff) {
                best = candidate
                bestDiff = diff
            }
        }
        return best
    }

    private fun normalizeKey(raw: String): String = raw.trim().lowercase()
}

data class HistoryDedupKey(
    val startedAt: Long,
    val trackId: Long?,
    val titleLower: String,
    val artistLower: String,
)

fun historyDedupKey(
    startedAt: Long,
    trackId: Long?,
    title: String?,
    artist: String?,
): HistoryDedupKey = HistoryDedupKey(
    startedAt = startedAt,
    trackId = trackId,
    titleLower = title.orEmpty().trim().lowercase(),
    artistLower = artist.orEmpty().trim().lowercase(),
)
