package com.example.vayu.ui.components

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateObserver
import org.junit.Assert.assertEquals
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

    @Test
    fun jumpHost_pushedDetailWinsOverTab_andRestoresTabOnUnregister() {
        val host = JumpToCurrentTrackHost()
        val tabOwner = Any()
        val detailOwner = Any()
        var tabJumps = 0
        var detailJumps = 0

        val tabCanJump = derivedStateOf { true }
        val detailCanJump = derivedStateOf { false }

        host.register(
            owner = tabOwner,
            priority = JUMP_PRIORITY_TAB,
            canJumpState = tabCanJump,
            onJump = { tabJumps++ },
        )
        assertTrue(host.canJump)

        host.register(
            owner = detailOwner,
            priority = JUMP_PRIORITY_DETAIL,
            canJumpState = detailCanJump,
            onJump = { detailJumps++ },
        )
        assertFalse(host.canJump)
        host.jump()
        assertEquals(0, tabJumps)
        assertEquals(1, detailJumps)

        host.unregister(detailOwner)
        assertTrue(host.canJump)
        host.jump()
        assertEquals(1, tabJumps)
    }

    @Test
    fun jumpHost_scrollWithoutVisibilityFlip_causesZeroReaderInvalidations() {
        val host = JumpToCurrentTrackHost()
        val owner = Any()
        val firstVisibleIndex = mutableIntStateOf(10)
        val visibleState = derivedStateOf { firstVisibleIndex.intValue > 2 }
        host.register(
            owner = owner,
            priority = JUMP_PRIORITY_TAB,
            canJumpState = visibleState,
            onJump = {},
        )

        var invalidations = 0
        var initialCanJump = false
        val scopeKey = "miniPlayerJumpSlot"
        val observer = SnapshotStateObserver(onChangedExecutor = { it() })
        observer.start()
        try {
            observer.observeReads(
                scope = scopeKey,
                onValueChangedForScope = { invalidations++ },
            ) {
                initialCanJump = host.canJump
            }
            assertTrue(initialCanJump)

            // Simulate scrolling across multiple rows while target stays off-screen
            for (index in 11..25) {
                firstVisibleIndex.intValue = index
                Snapshot.sendApplyNotifications()
            }
            assertEquals(0, invalidations)

            // Now scroll back so target becomes visible -> visibility flips
            firstVisibleIndex.intValue = 0
            Snapshot.sendApplyNotifications()
            assertEquals(1, invalidations)
            assertFalse(host.canJump)
        } finally {
            observer.stop()
        }
    }
}
