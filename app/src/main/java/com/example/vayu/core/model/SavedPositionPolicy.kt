package com.example.vayu.core.model

object SavedPositionPolicy {
    const val MIN_LONG_TRACK_DURATION_MS = 10L * 60_000L
    const val MIN_POSITION_TO_SAVE_MS = 15_000L
    const val END_CLEAR_MARGIN_MS = 15_000L
    const val SAVE_INTERVAL_MS = 30_000L
    const val MAX_SAVED_POSITIONS = 200

    fun isLongTrack(durationMs: Long): Boolean = durationMs >= MIN_LONG_TRACK_DURATION_MS

    fun shouldSavePosition(
        durationMs: Long,
        positionMs: Long,
    ): Boolean {
        if (!isLongTrack(durationMs)) return false
        if (positionMs < MIN_POSITION_TO_SAVE_MS) return false
        return positionMs < (durationMs - END_CLEAR_MARGIN_MS)
    }

    fun shouldClearPosition(
        durationMs: Long,
        positionMs: Long,
        ended: Boolean,
    ): Boolean {
        if (ended) return true
        if (durationMs <= 0L) return false
        return positionMs >= (durationMs - END_CLEAR_MARGIN_MS)
    }

    fun shouldPromptResume(
        savedPositionMs: Long?,
        durationMs: Long,
        isExplicitUserPick: Boolean,
        isAlreadyCurrentTrack: Boolean,
    ): Boolean {
        if (!isExplicitUserPick || isAlreadyCurrentTrack) return false
        if (savedPositionMs == null) return false
        return shouldSavePosition(durationMs = durationMs, positionMs = savedPositionMs)
    }

    fun formatResumePosition(positionMs: Long): String {
        val totalSeconds = (positionMs.coerceAtLeast(0L) / 1_000L)
        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%d:%02d".format(minutes, seconds)
        }
    }
}
