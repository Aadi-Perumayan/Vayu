package com.example.vayu.core.model

import androidx.compose.runtime.Immutable

@Immutable
data class PlaylistInfoState(
    val songCount: Int = 0,
    val totalDurationMs: Long = 0L,
    val totalSizeBytes: Long = 0L,
    val hiResCount: Int = 0,
    val formatsSummary: String = "—",
    val isScanningAudioInfo: Boolean = false,
)

fun computePlaylistInfoState(tracks: List<Track>): PlaylistInfoState {
    if (tracks.isEmpty()) {
        return PlaylistInfoState()
    }

    var totalDurationMs = 0L
    var totalSizeBytes = 0L
    var hiResCount = 0
    var hasUnchecked = false
    val formatCounts = LinkedHashMap<String, Int>()

    for (track in tracks) {
        totalDurationMs += track.durationMs.coerceAtLeast(0L)
        totalSizeBytes += track.sizeBytes.coerceAtLeast(0L)
        if (!track.audioInfoChecked) {
            hasUnchecked = true
        } else if (AudioInfoFormatter.isHiRes(track.format, track.bitDepth, track.sampleRateHz)) {
            hiResCount++
        }
        val label = track.format.label
        formatCounts[label] = (formatCounts[label] ?: 0) + 1
    }

    val formatsSummary = if (hasUnchecked) {
        "Scanning\u2026"
    } else {
        formatFormatsBreakdown(formatCounts)
    }

    return PlaylistInfoState(
        songCount = tracks.size,
        totalDurationMs = totalDurationMs,
        totalSizeBytes = totalSizeBytes,
        hiResCount = if (hasUnchecked) 0 else hiResCount,
        formatsSummary = formatsSummary,
        isScanningAudioInfo = hasUnchecked,
    )
}

internal fun formatFormatsBreakdown(formatCounts: Map<String, Int>): String {
    if (formatCounts.isEmpty()) return "—"
    val sorted = formatCounts.entries.sortedWith(
        compareByDescending<Map.Entry<String, Int>> { it.value }
            .thenBy { it.key },
    )
    val top = sorted.take(4).joinToString(" · ") { "${it.key} ${it.value}" }
    val extra = sorted.size - 4
    return if (extra > 0) "$top +$extra more" else top
}

fun formatPlaylistDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "0 min"
    val totalSec = durationMs / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    return when {
        hours > 0L && minutes > 0L -> "$hours h $minutes min"
        hours > 0L -> "$hours h"
        minutes > 0L -> "$minutes min"
        totalSec > 0L -> "$totalSec sec"
        else -> "0 min"
    }
}
