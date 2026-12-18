package com.example.vayu.core.model

import java.util.Locale
import kotlin.math.roundToLong

object LyricsTimingNudge {
    const val MIN_OFFSET_MS = -5_000L
    const val MAX_OFFSET_MS = 5_000L
    const val STEP_MS = 100L

    fun clampOffsetMs(offsetMs: Long): Long {
        val snapped = ((offsetMs.toDouble() / STEP_MS.toDouble()).roundToLong()) * STEP_MS
        return snapped.coerceIn(MIN_OFFSET_MS, MAX_OFFSET_MS)
    }

    fun stepOffsetMs(currentOffsetMs: Long, deltaSteps: Int): Long =
        clampOffsetMs(currentOffsetMs + deltaSteps * STEP_MS)

    fun effectiveLyricsPositionMs(playerPositionMs: Long, offsetMs: Long): Long =
        playerPositionMs - offsetMs

    fun formatOffsetSeconds(offsetMs: Long): String {
        val clamped = clampOffsetMs(offsetMs)
        if (clamped == 0L) return "0.0 s"
        val seconds = clamped / 1_000.0
        return String.format(Locale.US, "%+.1f s", seconds)
    }
}
