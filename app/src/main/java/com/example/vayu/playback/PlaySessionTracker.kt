package com.example.vayu.playback

object PlayThresholdPolicy {
    const val MAX_THRESHOLD_MS = 30_000L

    fun thresholdMsForDuration(durationMs: Long): Long {
        if (durationMs <= 0L) return MAX_THRESHOLD_MS
        val halfDuration = (durationMs / 2L).coerceAtLeast(1L)
        return minOf(MAX_THRESHOLD_MS, halfDuration)
    }
}

class PlaySessionTracker(
    private val nowElapsedMs: () -> Long,
) {
    private var currentSessionKey: String? = null
    private var currentMediaStoreId: Long = -1L
    private var thresholdMs: Long = PlayThresholdPolicy.MAX_THRESHOLD_MS
    private var accumulatedPlayMs: Long = 0L
    private var playingSinceElapsedMs: Long? = null
    private var hasRecordedCurrentSession: Boolean = false

    fun onTrackChanged(
        mediaStoreId: Long,
        sessionKey: String?,
        durationMs: Long,
        isPlaying: Boolean,
    ) {
        currentMediaStoreId = mediaStoreId
        currentSessionKey = sessionKey
        thresholdMs = PlayThresholdPolicy.thresholdMsForDuration(durationMs)
        accumulatedPlayMs = 0L
        hasRecordedCurrentSession = false
        playingSinceElapsedMs = if (isPlaying && mediaStoreId > 0L) nowElapsedMs() else null
    }

    fun onRepeatRestart(
        durationMs: Long,
        isPlaying: Boolean,
    ) {
        if (currentMediaStoreId <= 0L) return
        thresholdMs = PlayThresholdPolicy.thresholdMsForDuration(durationMs)
        accumulatedPlayMs = 0L
        hasRecordedCurrentSession = false
        playingSinceElapsedMs = if (isPlaying) nowElapsedMs() else null
    }

    fun onDurationKnown(durationMs: Long) {
        if (durationMs > 0L) {
            thresholdMs = PlayThresholdPolicy.thresholdMsForDuration(durationMs)
        }
    }

    fun onIsPlayingChanged(isPlaying: Boolean): Long? {
        if (currentMediaStoreId <= 0L) {
            playingSinceElapsedMs = null
            return null
        }
        val now = nowElapsedMs()
        if (isPlaying) {
            if (playingSinceElapsedMs == null) {
                playingSinceElapsedMs = now
            }
            return null
        } else {
            val started = playingSinceElapsedMs
            if (started != null) {
                accumulatedPlayMs += (now - started).coerceAtLeast(0L)
                playingSinceElapsedMs = null
            }
            return tryQualifyNow()
        }
    }

    fun remainingDelayMs(): Long? {
        if (currentMediaStoreId <= 0L || hasRecordedCurrentSession || playingSinceElapsedMs == null) {
            return null
        }
        val currentTotal = accumulatedPlayMs + (nowElapsedMs() - playingSinceElapsedMs!!).coerceAtLeast(0L)
        return (thresholdMs - currentTotal).coerceAtLeast(0L)
    }

    fun onTimerFired(): Long? {
        if (currentMediaStoreId <= 0L || hasRecordedCurrentSession) return null
        val started = playingSinceElapsedMs
        if (started != null) {
            val now = nowElapsedMs()
            accumulatedPlayMs += (now - started).coerceAtLeast(0L)
            playingSinceElapsedMs = now
        }
        return tryQualifyNow()
    }

    fun currentSessionKey(): String? = currentSessionKey

    private fun tryQualifyNow(): Long? {
        if (hasRecordedCurrentSession || currentMediaStoreId <= 0L) return null
        return if (accumulatedPlayMs >= thresholdMs) {
            hasRecordedCurrentSession = true
            currentMediaStoreId
        } else {
            null
        }
    }
}
