package com.example.vayu.core.model

import androidx.compose.runtime.Immutable
import kotlin.math.max

enum class SleepTimerMode {
    TIMED,
    END_OF_TRACK,
}

@Immutable
data class SleepTimerState(
    val isActive: Boolean = false,
    val mode: SleepTimerMode = SleepTimerMode.TIMED,
    val endElapsedMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val fadeEnabled: Boolean = true,
    val fadeDurationMs: Long = DEFAULT_FADE_DURATION_MS,
    val targetTrackMediaId: String? = null,
    val isFading: Boolean = false,
) {
    companion object {
        const val DEFAULT_FADE_DURATION_SEC = 30
        const val MIN_FADE_DURATION_SEC = 5
        const val MAX_FADE_DURATION_SEC = 120
        const val DEFAULT_FADE_DURATION_MS = DEFAULT_FADE_DURATION_SEC * 1_000L
        const val DEFAULT_TIMER_MINUTES = 30
    }
}

enum class EndOfTrackTransitionReason {
    AUTO,
    REPEAT,
    SEEK,
    PLAYLIST_CHANGED,
}

enum class EndOfTrackTransitionAction {
    NONE,
    FIRE_AND_PAUSE,
    RESTORE_FADE_AND_KEEP_ARMED,
    RESTORE_FADE_AND_CLEAR,
}

object SleepTimerMath {
    const val FADE_STEP_INTERVAL_MS = 100L

    fun clampFadeDurationSec(seconds: Int): Int =
        seconds.coerceIn(
            SleepTimerState.MIN_FADE_DURATION_SEC,
            SleepTimerState.MAX_FADE_DURATION_SEC,
        )

    fun clampTimerMinutes(minutes: Int): Int = minutes.coerceIn(1, 720)

    fun startTimed(
        durationMs: Long,
        nowElapsedMs: Long,
        fadeEnabled: Boolean,
        fadeDurationSec: Int,
    ): SleepTimerState {
        val safeDuration = durationMs.coerceAtLeast(1_000L)
        val safeFadeMs = if (fadeEnabled) clampFadeDurationSec(fadeDurationSec) * 1_000L else 0L
        return SleepTimerState(
            isActive = true,
            mode = SleepTimerMode.TIMED,
            endElapsedMs = nowElapsedMs + safeDuration,
            totalDurationMs = safeDuration,
            fadeEnabled = fadeEnabled,
            fadeDurationMs = safeFadeMs,
            targetTrackMediaId = null,
            isFading = fadeEnabled && safeFadeMs > 0L && safeDuration <= safeFadeMs,
        )
    }

    fun startEndOfTrack(
        currentMediaId: String?,
        fadeEnabled: Boolean,
        fadeDurationSec: Int,
    ): SleepTimerState {
        val safeFadeMs = if (fadeEnabled) clampFadeDurationSec(fadeDurationSec) * 1_000L else 0L
        return SleepTimerState(
            isActive = true,
            mode = SleepTimerMode.END_OF_TRACK,
            endElapsedMs = 0L,
            totalDurationMs = 0L,
            fadeEnabled = fadeEnabled,
            fadeDurationMs = safeFadeMs,
            targetTrackMediaId = currentMediaId,
            isFading = false,
        )
    }

    fun remainingMs(state: SleepTimerState, nowElapsedMs: Long): Long {
        if (!state.isActive || state.mode != SleepTimerMode.TIMED) return 0L
        return (state.endElapsedMs - nowElapsedMs).coerceAtLeast(0L)
    }

    fun isExpired(state: SleepTimerState, nowElapsedMs: Long): Boolean =
        state.isActive && state.mode == SleepTimerMode.TIMED && nowElapsedMs >= state.endElapsedMs

    fun extend(
        state: SleepTimerState,
        addMs: Long,
        nowElapsedMs: Long,
    ): SleepTimerState {
        if (!state.isActive || addMs <= 0L) return state
        return if (state.mode == SleepTimerMode.TIMED) {
            val baseEnd = max(state.endElapsedMs, nowElapsedMs)
            val newEnd = baseEnd + addMs
            val newRemaining = (newEnd - nowElapsedMs).coerceAtLeast(0L)
            val stillFading = state.fadeEnabled && state.fadeDurationMs > 0L && newRemaining <= state.fadeDurationMs
            state.copy(
                endElapsedMs = newEnd,
                totalDurationMs = state.totalDurationMs + addMs,
                isFading = stillFading,
            )
        } else {
            val newRemaining = addMs
            val stillFading = state.fadeEnabled && state.fadeDurationMs > 0L && newRemaining <= state.fadeDurationMs
            state.copy(
                mode = SleepTimerMode.TIMED,
                endElapsedMs = nowElapsedMs + addMs,
                totalDurationMs = addMs,
                targetTrackMediaId = null,
                isFading = stillFading,
            )
        }
    }

    fun fadeMultiplier(
        remainingMs: Long,
        fadeDurationMs: Long,
        fadeEnabled: Boolean,
    ): Float {
        if (!fadeEnabled || fadeDurationMs <= 0L) return 1f
        if (remainingMs >= fadeDurationMs) return 1f
        if (remainingMs <= 0L) return 0f
        val linear = (remainingMs.toFloat() / fadeDurationMs.toFloat()).coerceIn(0f, 1f)
        // Quadratic perceptual curve prevents an abrupt volume cliff right before pause.
        return (linear * linear).coerceIn(0f, 1f)
    }

    fun effectiveVolume(
        replayGainMultiplier: Float,
        sleepFadeMultiplier: Float,
    ): Float = (replayGainMultiplier * sleepFadeMultiplier).coerceIn(0f, 1f)

    fun nextDelayMs(state: SleepTimerState, nowElapsedMs: Long): Long? {
        if (!state.isActive || state.mode != SleepTimerMode.TIMED) return null
        val rem = remainingMs(state, nowElapsedMs)
        if (rem <= 0L) return 0L
        return if (state.fadeEnabled && state.fadeDurationMs > 0L) {
            if (rem > state.fadeDurationMs) {
                rem - state.fadeDurationMs
            } else {
                minOf(rem, FADE_STEP_INTERVAL_MS)
            }
        } else {
            rem
        }
    }
}

object EndOfTrackTimerEvaluator {
    fun evaluateTransition(
        state: SleepTimerState,
        reason: EndOfTrackTransitionReason,
        newMediaId: String?,
    ): EndOfTrackTransitionAction {
        if (!state.isActive || state.mode != SleepTimerMode.END_OF_TRACK) {
            return EndOfTrackTransitionAction.NONE
        }
        return when (reason) {
            EndOfTrackTransitionReason.AUTO,
            EndOfTrackTransitionReason.REPEAT -> EndOfTrackTransitionAction.FIRE_AND_PAUSE
            EndOfTrackTransitionReason.SEEK -> {
                if (newMediaId == null) {
                    EndOfTrackTransitionAction.RESTORE_FADE_AND_CLEAR
                } else {
                    EndOfTrackTransitionAction.RESTORE_FADE_AND_KEEP_ARMED
                }
            }
            EndOfTrackTransitionReason.PLAYLIST_CHANGED -> {
                if (newMediaId == null) {
                    EndOfTrackTransitionAction.RESTORE_FADE_AND_CLEAR
                } else if (state.targetTrackMediaId != null && state.targetTrackMediaId != newMediaId) {
                    EndOfTrackTransitionAction.RESTORE_FADE_AND_KEEP_ARMED
                } else {
                    EndOfTrackTransitionAction.NONE
                }
            }
        }
    }
}
