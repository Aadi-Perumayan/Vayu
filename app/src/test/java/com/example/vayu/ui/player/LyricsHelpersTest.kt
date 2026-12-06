package com.example.vayu.ui.player

import com.example.vayu.lyrics.model.LyricsLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsHelpersTest {

    @Test
    fun resolveActiveLyricLineIndex_handlesAllBoundaryAndTimestampCases() {
        val sampleLines = listOf(
            LyricsLine(timeMs = 5_000L, text = "First"),
            LyricsLine(timeMs = 10_000L, text = "Second"),
            LyricsLine(timeMs = 15_000L, text = "Third"),
        )

        // Empty list
        assertEquals(-1, resolveActiveLyricLineIndex(emptyList(), 0L))
        assertEquals(-1, resolveActiveLyricLineIndex(emptyList(), 10_000L))

        // Before the first line
        assertEquals(-1, resolveActiveLyricLineIndex(sampleLines, 0L))
        assertEquals(-1, resolveActiveLyricLineIndex(sampleLines, 4_999L))

        // Exactly on a timestamp
        assertEquals(0, resolveActiveLyricLineIndex(sampleLines, 5_000L))
        assertEquals(1, resolveActiveLyricLineIndex(sampleLines, 10_000L))
        assertEquals(2, resolveActiveLyricLineIndex(sampleLines, 15_000L))

        // Between lines
        assertEquals(0, resolveActiveLyricLineIndex(sampleLines, 7_500L))
        assertEquals(1, resolveActiveLyricLineIndex(sampleLines, 14_999L))

        // After the last line
        assertEquals(2, resolveActiveLyricLineIndex(sampleLines, 99_000L))

        // Equal timestamps select the last matching entry at that timestamp
        val duplicateTimestampLines = listOf(
            LyricsLine(timeMs = 5_000L, text = "Intro"),
            LyricsLine(timeMs = 10_000L, text = "First at 10s"),
            LyricsLine(timeMs = 10_000L, text = "Second at 10s"),
            LyricsLine(timeMs = 20_000L, text = "Later"),
        )
        assertEquals(2, resolveActiveLyricLineIndex(duplicateTimestampLines, 10_000L))
        assertEquals(2, resolveActiveLyricLineIndex(duplicateTimestampLines, 12_000L))
    }

    @Test
    fun lyricsFollowState_pausesOnDragAndResumesOnJumpSeekOrTrackChange() {
        val initial = LyricsFollowState(trackId = 101L, isFollowing = true)
        assertTrue(initial.isFollowing)

        // User drag pauses following
        val paused = reduceLyricsFollowOnUserDrag(initial)
        assertFalse(paused.isFollowing)
        assertEquals(101L, paused.trackId)

        // Repeated drag keeps paused
        assertFalse(reduceLyricsFollowOnUserDrag(paused).isFollowing)

        // Jump-pill tap resumes following
        val resumedByJump = reduceLyricsFollowOnJumpToCurrent(paused)
        assertTrue(resumedByJump.isFollowing)

        // Tap-to-seek resumes following
        val resumedBySeek = reduceLyricsFollowOnTapToSeek(paused)
        assertTrue(resumedBySeek.isFollowing)

        // Same track ID preserves paused state; new track resets to following
        val sameTrack = reduceLyricsFollowOnTrackChange(paused, newTrackId = 101L)
        assertFalse(sameTrack.isFollowing)

        val changedTrack = reduceLyricsFollowOnTrackChange(paused, newTrackId = 202L)
        assertTrue(changedTrack.isFollowing)
        assertEquals(202L, changedTrack.trackId)
    }

    @Test
    fun shouldShowJumpToCurrentPill_onlyVisibleForPausedSyncedLyricsWithLines() {
        // Hidden while following
        assertFalse(shouldShowJumpToCurrentPill(isSynced = true, hasLines = true, isFollowing = true))

        // Visible when synced, non-empty, and paused by manual scroll
        assertTrue(shouldShowJumpToCurrentPill(isSynced = true, hasLines = true, isFollowing = false))

        // Hidden for plain lyrics even if scrolled
        assertFalse(shouldShowJumpToCurrentPill(isSynced = false, hasLines = true, isFollowing = false))

        // Hidden when lines list is empty
        assertFalse(shouldShowJumpToCurrentPill(isSynced = true, hasLines = false, isFollowing = false))
    }

    @Test
    fun canTapLyricLineToSeek_enabledForSyncedAndDisabledForPlain() {
        assertTrue(canTapLyricLineToSeek(isSynced = true))
        assertFalse(canTapLyricLineToSeek(isSynced = false))
    }

    @Test
    fun decideLyricScrollMode_usesInstantForReducedMotionResetOrLargeJump() {
        // Normal step forward with animations enabled -> animated
        assertEquals(
            LyricScrollMode.ANIMATED,
            decideLyricScrollMode(
                reducedMotion = false,
                targetIndex = 5,
                currentAnchorIndex = 4,
                isInitialOrTrackReset = false,
            ),
        )
        assertEquals(
            LyricScrollMode.ANIMATED,
            decideLyricScrollMode(
                reducedMotion = false,
                targetIndex = 10,
                currentAnchorIndex = 4,
                isInitialOrTrackReset = false,
            ),
        )

        // Large jump (e.g., after seek) -> instant
        assertEquals(
            LyricScrollMode.INSTANT,
            decideLyricScrollMode(
                reducedMotion = false,
                targetIndex = 12,
                currentAnchorIndex = 4,
                isInitialOrTrackReset = false,
            ),
        )
        assertEquals(
            LyricScrollMode.INSTANT,
            decideLyricScrollMode(
                reducedMotion = false,
                targetIndex = 2,
                currentAnchorIndex = 15,
                isInitialOrTrackReset = false,
            ),
        )

        // Reduced motion -> instant even for 1-line advance
        assertEquals(
            LyricScrollMode.INSTANT,
            decideLyricScrollMode(
                reducedMotion = true,
                targetIndex = 5,
                currentAnchorIndex = 4,
                isInitialOrTrackReset = false,
            ),
        )

        // Initial/track reset or unknown anchor -> instant
        assertEquals(
            LyricScrollMode.INSTANT,
            decideLyricScrollMode(
                reducedMotion = false,
                targetIndex = 5,
                currentAnchorIndex = 4,
                isInitialOrTrackReset = true,
            ),
        )
        assertEquals(
            LyricScrollMode.INSTANT,
            decideLyricScrollMode(
                reducedMotion = false,
                targetIndex = 5,
                currentAnchorIndex = null,
                isInitialOrTrackReset = false,
            ),
        )
    }
}
