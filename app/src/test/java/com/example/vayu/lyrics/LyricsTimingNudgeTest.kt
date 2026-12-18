package com.example.vayu.lyrics

import com.example.vayu.core.model.LyricsTimingNudge
import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsTimingNudgeTest {

    @Test
    fun effectiveLyricsPositionMs_subtractsOffset() {
        // Positive offset shows lyrics later -> effective lookup position is earlier.
        assertEquals(9_500L, LyricsTimingNudge.effectiveLyricsPositionMs(10_000L, 500L))
        // Negative offset shows lyrics earlier -> effective lookup position is later.
        assertEquals(10_500L, LyricsTimingNudge.effectiveLyricsPositionMs(10_000L, -500L))
        assertEquals(-200L, LyricsTimingNudge.effectiveLyricsPositionMs(100L, 300L))
    }

    @Test
    fun clampOffsetMs_enforcesBoundsAnd100MsSteps() {
        assertEquals(5_000L, LyricsTimingNudge.clampOffsetMs(7_500L))
        assertEquals(-5_000L, LyricsTimingNudge.clampOffsetMs(-9_000L))
        assertEquals(300L, LyricsTimingNudge.clampOffsetMs(260L))
        assertEquals(-200L, LyricsTimingNudge.clampOffsetMs(-210L))
        assertEquals(0L, LyricsTimingNudge.clampOffsetMs(0L))
    }

    @Test
    fun stepOffsetMs_andFormatOffsetSeconds() {
        assertEquals(100L, LyricsTimingNudge.stepOffsetMs(0L, +1))
        assertEquals(-100L, LyricsTimingNudge.stepOffsetMs(0L, -1))
        assertEquals(5_000L, LyricsTimingNudge.stepOffsetMs(5_000L, +1))
        assertEquals(-5_000L, LyricsTimingNudge.stepOffsetMs(-5_000L, -1))

        assertEquals("0.0 s", LyricsTimingNudge.formatOffsetSeconds(0L))
        assertEquals("+0.3 s", LyricsTimingNudge.formatOffsetSeconds(300L))
        assertEquals("-0.3 s", LyricsTimingNudge.formatOffsetSeconds(-300L))
    }
}
