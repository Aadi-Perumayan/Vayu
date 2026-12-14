package com.example.vayu.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JumpToCurrentTrackTest {

    private val visibleSlice = listOf(
        JumpListItemBounds(index = 4, topPx = -20, bottomPx = 100),
        JumpListItemBounds(index = 5, topPx = 100, bottomPx = 220),
        JumpListItemBounds(index = 6, topPx = 220, bottomPx = 340),
        JumpListItemBounds(index = 7, topPx = 340, bottomPx = 460),
    )

    @Test
    fun returnsFalse_whenTargetMissingOrOutOfRangeOrNotLaidOut() {
        assertFalse(
            shouldShowJumpToCurrentTrack(
                targetIndex = null,
                totalItemCount = 20,
                visibleItems = visibleSlice,
                viewportTopPx = 0,
                viewportBottomPx = 400,
            ),
        )
        assertFalse(
            shouldShowJumpToCurrentTrack(
                targetIndex = -1,
                totalItemCount = 20,
                visibleItems = visibleSlice,
                viewportTopPx = 0,
                viewportBottomPx = 400,
            ),
        )
        assertFalse(
            shouldShowJumpToCurrentTrack(
                targetIndex = 20,
                totalItemCount = 20,
                visibleItems = visibleSlice,
                viewportTopPx = 0,
                viewportBottomPx = 400,
            ),
        )
        assertFalse(
            shouldShowJumpToCurrentTrack(
                targetIndex = 5,
                totalItemCount = 20,
                visibleItems = emptyList(),
                viewportTopPx = 0,
                viewportBottomPx = 400,
            ),
        )
    }

    @Test
    fun returnsFalse_whenTargetIsVisibleInViewport() {
        assertFalse(
            shouldShowJumpToCurrentTrack(
                targetIndex = 5,
                totalItemCount = 20,
                visibleItems = visibleSlice,
                viewportTopPx = 0,
                viewportBottomPx = 400,
            ),
        )
        // Partially visible at top
        assertFalse(
            shouldShowJumpToCurrentTrack(
                targetIndex = 4,
                totalItemCount = 20,
                visibleItems = visibleSlice,
                viewportTopPx = 0,
                viewportBottomPx = 400,
            ),
        )
        // Partially visible at bottom above dock
        assertFalse(
            shouldShowJumpToCurrentTrack(
                targetIndex = 7,
                totalItemCount = 20,
                visibleItems = visibleSlice,
                viewportTopPx = 0,
                viewportBottomPx = 400,
            ),
        )
    }

    @Test
    fun returnsTrue_whenTargetIsScrolledOffScreenOrBehindDock() {
        assertTrue(
            shouldShowJumpToCurrentTrack(
                targetIndex = 2,
                totalItemCount = 20,
                visibleItems = visibleSlice,
                viewportTopPx = 0,
                viewportBottomPx = 400,
            ),
        )
        assertTrue(
            shouldShowJumpToCurrentTrack(
                targetIndex = 12,
                totalItemCount = 20,
                visibleItems = visibleSlice,
                viewportTopPx = 0,
                viewportBottomPx = 400,
            ),
        )
        // Item 7 starts at 340px, completely below dock cutoff at 340px
        assertTrue(
            shouldShowJumpToCurrentTrack(
                targetIndex = 7,
                totalItemCount = 20,
                visibleItems = visibleSlice,
                viewportTopPx = 0,
                viewportBottomPx = 340,
            ),
        )
    }
}
