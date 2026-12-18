package com.example.vayu.playback

import com.example.vayu.core.model.SavedPositionPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedPositionPolicyTest {

    private val tenMinutes = 10L * 60_000L
    private val thirtyMinutes = 30L * 60_000L

    @Test
    fun shouldSavePosition_enforcesDurationAndWindowBounds() {
        assertFalse(SavedPositionPolicy.shouldSavePosition(tenMinutes - 1L, 60_000L))
        assertFalse(SavedPositionPolicy.shouldSavePosition(tenMinutes, 14_999L))
        assertTrue(SavedPositionPolicy.shouldSavePosition(tenMinutes, 15_000L))
        assertTrue(SavedPositionPolicy.shouldSavePosition(tenMinutes, tenMinutes - 15_001L))
        assertFalse(SavedPositionPolicy.shouldSavePosition(tenMinutes, tenMinutes - 15_000L))
    }

    @Test
    fun shouldClearPosition_clearsOnEndOrLast15Seconds() {
        assertTrue(SavedPositionPolicy.shouldClearPosition(thirtyMinutes, 60_000L, ended = true))
        assertFalse(SavedPositionPolicy.shouldClearPosition(thirtyMinutes, thirtyMinutes - 15_001L, ended = false))
        assertTrue(SavedPositionPolicy.shouldClearPosition(thirtyMinutes, thirtyMinutes - 15_000L, ended = false))
        assertTrue(SavedPositionPolicy.shouldClearPosition(thirtyMinutes, thirtyMinutes, ended = false))
    }

    @Test
    fun shouldPromptResume_requiresExplicitPickAndNotAlreadyCurrent() {
        assertTrue(
            SavedPositionPolicy.shouldPromptResume(
                savedPositionMs = 120_000L,
                durationMs = thirtyMinutes,
                isExplicitUserPick = true,
                isAlreadyCurrentTrack = false,
            ),
        )
        assertFalse(
            SavedPositionPolicy.shouldPromptResume(
                savedPositionMs = 120_000L,
                durationMs = thirtyMinutes,
                isExplicitUserPick = false,
                isAlreadyCurrentTrack = false,
            ),
        )
        assertFalse(
            SavedPositionPolicy.shouldPromptResume(
                savedPositionMs = 120_000L,
                durationMs = thirtyMinutes,
                isExplicitUserPick = true,
                isAlreadyCurrentTrack = true,
            ),
        )
        assertFalse(
            SavedPositionPolicy.shouldPromptResume(
                savedPositionMs = null,
                durationMs = thirtyMinutes,
                isExplicitUserPick = true,
                isAlreadyCurrentTrack = false,
            ),
        )
    }

    @Test
    fun formatResumePosition_formatsMinutesAndHours() {
        assertEquals("23:10", SavedPositionPolicy.formatResumePosition((23 * 60 + 10) * 1_000L))
        assertEquals("1:05:09", SavedPositionPolicy.formatResumePosition((3600 + 5 * 60 + 9) * 1_000L))
    }
}
