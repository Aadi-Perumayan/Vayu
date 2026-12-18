package com.example.vayu.playback

import com.example.vayu.core.model.EndOfTrackTimerEvaluator
import com.example.vayu.core.model.EndOfTrackTransitionAction
import com.example.vayu.core.model.EndOfTrackTransitionReason
import com.example.vayu.core.model.SleepTimerMath
import com.example.vayu.core.model.SleepTimerMode
import com.example.vayu.core.model.SleepTimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTimerTest {

    @Test
    fun remainingTimeAndExpiration_useElapsedRealtimeRegardlessOfPause() {
        val startElapsed = 100_000L
        val state = SleepTimerMath.startTimed(
            durationMs = 15 * 60_000L,
            nowElapsedMs = startElapsed,
            fadeEnabled = true,
            fadeDurationSec = 30,
        )

        assertTrue(state.isActive)
        assertEquals(SleepTimerMode.TIMED, state.mode)
        assertEquals(15 * 60_000L, SleepTimerMath.remainingMs(state, startElapsed))
        assertFalse(SleepTimerMath.isExpired(state, startElapsed + 14 * 60_000L))

        assertEquals(45_000L, SleepTimerMath.remainingMs(state, startElapsed + 15 * 60_000L - 45_000L))
        assertTrue(SleepTimerMath.isExpired(state, startElapsed + 15 * 60_000L))
        assertEquals(0L, SleepTimerMath.remainingMs(state, startElapsed + 20 * 60_000L))

        val inactive = SleepTimerState()
        assertEquals(0L, SleepTimerMath.remainingMs(inactive, startElapsed))
        assertFalse(SleepTimerMath.isExpired(inactive, startElapsed))
    }

    @Test
    fun extend_addsDurationAndExitsFadeWhenPushedBeyondFadeWindow() {
        val start = 50_000L
        val state = SleepTimerMath.startTimed(
            durationMs = 60_000L,
            nowElapsedMs = start,
            fadeEnabled = true,
            fadeDurationSec = 30,
        )

        // Move into the last 10s (mid-fade)
        val midFadeNow = start + 50_000L
        val extended5 = SleepTimerMath.extend(state, addMs = 5 * 60_000L, nowElapsedMs = midFadeNow)
        assertEquals(310_000L, SleepTimerMath.remainingMs(extended5, midFadeNow))
        assertFalse(extended5.isFading)

        // Extend again by +15m
        val extended15 = SleepTimerMath.extend(extended5, addMs = 15 * 60_000L, nowElapsedMs = midFadeNow)
        assertEquals(1_210_000L, SleepTimerMath.remainingMs(extended15, midFadeNow))
        assertFalse(extended15.isFading)
    }

    @Test
    fun fadeVolumeCurve_andReplayGainCompositionDoNotFight() {
        val fadeMs = 30_000L

        assertEquals(1f, SleepTimerMath.fadeMultiplier(45_000L, fadeMs, fadeEnabled = true), 0.0001f)
        assertEquals(1f, SleepTimerMath.fadeMultiplier(30_000L, fadeMs, fadeEnabled = true), 0.0001f)
        assertEquals(0.25f, SleepTimerMath.fadeMultiplier(15_000L, fadeMs, fadeEnabled = true), 0.0001f)
        assertEquals(0f, SleepTimerMath.fadeMultiplier(0L, fadeMs, fadeEnabled = true), 0.0001f)

        // Disabled fade stays 1f even near 0ms
        assertEquals(1f, SleepTimerMath.fadeMultiplier(1_000L, fadeMs, fadeEnabled = false), 0.0001f)

        // ReplayGain -6dB (~0.5f) multiplied by mid-fade (0.25f) yields 0.125f, never jumping back to 0.25f
        assertEquals(0.125f, SleepTimerMath.effectiveVolume(replayGainMultiplier = 0.5f, sleepFadeMultiplier = 0.25f), 0.0001f)
        // Restoring sleepFadeMultiplier = 1f returns exact ReplayGain volume
        assertEquals(0.5f, SleepTimerMath.effectiveVolume(replayGainMultiplier = 0.5f, sleepFadeMultiplier = 1f), 0.0001f)
    }

    @Test
    fun nextDelayMs_sleepsUntilFadeStartWhenOutsideFadeWindow() {
        val start = 10_000L
        val state = SleepTimerMath.startTimed(
            durationMs = 120_000L,
            nowElapsedMs = start,
            fadeEnabled = true,
            fadeDurationSec = 30,
        )
        assertEquals(90_000L, SleepTimerMath.nextDelayMs(state, start))
        assertEquals(SleepTimerMath.FADE_STEP_INTERVAL_MS, SleepTimerMath.nextDelayMs(state, start + 100_000L))

        val noFade = SleepTimerMath.startTimed(
            durationMs = 120_000L,
            nowElapsedMs = start,
            fadeEnabled = false,
            fadeDurationSec = 30,
        )
        assertEquals(120_000L, SleepTimerMath.nextDelayMs(noFade, start))
        assertNull(SleepTimerMath.nextDelayMs(SleepTimerState(), start))
    }

    @Test
    fun endOfTrackMode_handlesAutoEndRepeatAndSkipMidFade() {
        val armed = SleepTimerMath.startEndOfTrack(
            currentMediaId = "track_1",
            fadeEnabled = true,
            fadeDurationSec = 30,
        )
        assertTrue(armed.isActive)
        assertEquals(SleepTimerMode.END_OF_TRACK, armed.mode)

        assertEquals(
            EndOfTrackTransitionAction.FIRE_AND_PAUSE,
            EndOfTrackTimerEvaluator.evaluateTransition(armed, EndOfTrackTransitionReason.AUTO, "track_2"),
        )
        assertEquals(
            EndOfTrackTransitionAction.FIRE_AND_PAUSE,
            EndOfTrackTimerEvaluator.evaluateTransition(armed, EndOfTrackTransitionReason.REPEAT, "track_1"),
        )
        assertEquals(
            EndOfTrackTransitionAction.RESTORE_FADE_AND_CLEAR,
            EndOfTrackTimerEvaluator.evaluateTransition(armed, EndOfTrackTransitionReason.SEEK, "track_2"),
        )
        assertEquals(
            EndOfTrackTransitionAction.RESTORE_FADE_AND_CLEAR,
            EndOfTrackTimerEvaluator.evaluateTransition(armed, EndOfTrackTransitionReason.PLAYLIST_CHANGED, "track_2"),
        )
        assertEquals(
            EndOfTrackTransitionAction.NONE,
            EndOfTrackTimerEvaluator.evaluateTransition(armed, EndOfTrackTransitionReason.PLAYLIST_CHANGED, "track_1"),
        )
        assertEquals(
            EndOfTrackTransitionAction.RESTORE_FADE_AND_CLEAR,
            EndOfTrackTimerEvaluator.evaluateTransition(armed, EndOfTrackTransitionReason.PLAYLIST_CHANGED, null),
        )
        assertEquals(
            EndOfTrackTransitionAction.NONE,
            EndOfTrackTimerEvaluator.evaluateTransition(SleepTimerState(), EndOfTrackTransitionReason.AUTO, "track_2"),
        )
    }
}
