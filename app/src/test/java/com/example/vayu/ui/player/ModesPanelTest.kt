package com.example.vayu.ui.player

import com.example.vayu.core.model.RepeatMode
import com.example.vayu.core.model.SleepTimerMode
import com.example.vayu.core.model.SleepTimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ModesPanelTest {

    @Test
    fun formatModesSleepTimerStatus_handlesOffUnderMinuteRoundingAndEndOfTrack() {
        assertEquals(
            "Off",
            formatModesSleepTimerStatus(
                sleepTimerState = SleepTimerState(isActive = false),
                nowElapsedMs = 1_000L,
            ),
        )
        assertEquals(
            "Stop after this track",
            formatModesSleepTimerStatus(
                sleepTimerState = SleepTimerState(
                    isActive = true,
                    mode = SleepTimerMode.END_OF_TRACK,
                ),
                nowElapsedMs = 1_000L,
            ),
        )
        assertEquals(
            "Less than 1 min left",
            formatModesSleepTimerStatus(
                sleepTimerState = SleepTimerState(
                    isActive = true,
                    mode = SleepTimerMode.TIMED,
                    endElapsedMs = 60_999L,
                ),
                nowElapsedMs = 1_000L,
            ),
        )
        assertEquals(
            "1 min left",
            formatModesSleepTimerStatus(
                sleepTimerState = SleepTimerState(
                    isActive = true,
                    mode = SleepTimerMode.TIMED,
                    endElapsedMs = 61_000L,
                ),
                nowElapsedMs = 1_000L,
            ),
        )
        assertEquals(
            "2 min left",
            formatModesSleepTimerStatus(
                sleepTimerState = SleepTimerState(
                    isActive = true,
                    mode = SleepTimerMode.TIMED,
                    endElapsedMs = 61_001L,
                ),
                nowElapsedMs = 1_000L,
            ),
        )
        assertEquals(
            "30 min left",
            formatModesSleepTimerStatus(
                sleepTimerState = SleepTimerState(
                    isActive = true,
                    mode = SleepTimerMode.TIMED,
                    endElapsedMs = 1_801_000L,
                ),
                nowElapsedMs = 1_000L,
            ),
        )
        assertEquals(
            "Off",
            formatModesSleepTimerStatus(
                sleepTimerState = SleepTimerState(
                    isActive = true,
                    mode = SleepTimerMode.TIMED,
                    endElapsedMs = 1_000L,
                ),
                nowElapsedMs = 1_000L,
            ),
        )
    }

    @Test
    fun formatModesRepeatStatus_returnsExpectedLabels() {
        assertEquals("Off", formatModesRepeatStatus(RepeatMode.OFF))
        assertEquals("All", formatModesRepeatStatus(RepeatMode.ALL))
        assertEquals("One", formatModesRepeatStatus(RepeatMode.ONE))
    }

    @Test
    fun formatModesShuffleStatus_returnsExpectedLabels() {
        assertEquals("Off", formatModesShuffleStatus(false))
        assertEquals("On", formatModesShuffleStatus(true))
    }

    @Test
    fun buildModesPanelRowModels_matchesSpecOrderAndGrouping() {
        val rows = buildModesPanelRowModels()
        assertEquals(
            listOf(
                ModesPanelItemId.FOCUS,
                ModesPanelItemId.BEDSIDE,
                ModesPanelItemId.VISUALIZER,
                ModesPanelItemId.SLEEP_TIMER,
                ModesPanelItemId.REPEAT_AND_SHUFFLE,
            ),
            rows.map { it.id },
        )
        assertEquals(listOf(0, 0, 0, 1, 1), rows.map { it.group })
        assertFalse(rows.any { it.id.name.contains("EQUALIZER") })
    }
}
