package com.example.vayu.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VayuNavigationTransitionsTest {

    @Test
    fun buildSharedCoverKey_isStableAndUniquePerTypeAndId() {
        val albumA1 = buildSharedCoverKey(SharedCoverType.ALBUM, "42")
        val albumA2 = buildSharedCoverKey(SharedCoverType.ALBUM, "42")
        val albumB = buildSharedCoverKey(SharedCoverType.ALBUM, "43")
        val playlistSameId = buildSharedCoverKey(SharedCoverType.PLAYLIST, "42")
        val smartSameId = buildSharedCoverKey(SharedCoverType.SMART_PLAYLIST, "42")
        val nowPlaying = buildSharedCoverKey(SharedCoverType.NOW_PLAYING)

        assertEquals(albumA1, albumA2)
        assertNotEquals(albumA1, albumB)
        assertNotEquals(albumA1, playlistSameId)
        assertNotEquals(albumA1, smartSameId)
        assertNotEquals(playlistSameId, smartSameId)
        assertEquals("cover:now_playing", nowPlaying)
        assertTrue(albumA1.startsWith("cover:album:"))
        assertTrue(playlistSameId.startsWith("cover:playlist:"))
        assertTrue(smartSameId.startsWith("cover:smart_playlist:"))
    }

    @Test
    fun selectTransitionKind_handlesEachDestinationTypeAndReducedMotion() {
        assertEquals(
            VayuTransitionKind.TAB_DEFAULT,
            selectTransitionKind(VayuDestinationType.TAB, reducedMotion = false),
        )
        assertEquals(
            VayuTransitionKind.DETAIL_SLIDE_FADE,
            selectTransitionKind(VayuDestinationType.DETAIL, reducedMotion = false, flyingCoverActive = false),
        )
        assertEquals(
            VayuTransitionKind.FLYING_COVER_FADE,
            selectTransitionKind(VayuDestinationType.DETAIL, reducedMotion = false, flyingCoverActive = true),
        )
        assertEquals(
            VayuTransitionKind.NOW_PLAYING_BOTTOM_SLIDE,
            selectTransitionKind(VayuDestinationType.NOW_PLAYING, reducedMotion = false, flyingCoverActive = false),
        )
        assertEquals(
            VayuTransitionKind.FLYING_COVER_FADE,
            selectTransitionKind(VayuDestinationType.NOW_PLAYING, reducedMotion = false, flyingCoverActive = true),
        )
        assertEquals(
            VayuTransitionKind.MODE_FADE_SCALE,
            selectTransitionKind(VayuDestinationType.OVERLAY_MODE, reducedMotion = false),
        )

        for (destType in VayuDestinationType.entries) {
            assertEquals(
                VayuTransitionKind.INSTANT,
                selectTransitionKind(destType, reducedMotion = true, flyingCoverActive = false),
            )
            assertEquals(
                VayuTransitionKind.INSTANT,
                selectTransitionKind(destType, reducedMotion = true, flyingCoverActive = true),
            )
        }
    }

    @Test
    fun isFlyingCoverEnabled_requiresReducedMotionOffAndSourceAvailable() {
        assertTrue(isFlyingCoverEnabled(reducedMotion = false, hasSource = true))
        assertFalse(isFlyingCoverEnabled(reducedMotion = true, hasSource = true))
        assertFalse(isFlyingCoverEnabled(reducedMotion = false, hasSource = false))
        assertFalse(isFlyingCoverEnabled(reducedMotion = true, hasSource = false))
    }

    @Test
    fun resolveBackTarget_enforcesExpectedPriorityOrder() {
        assertEquals(
            VayuBackTarget.MODES_PANEL,
            resolveBackTarget(
                isModesPanelOpen = true,
                hasOpenSheetOrDialog = true,
                isMultiSelectActive = true,
                isReorderModeActive = true,
                isLyricsOpen = true,
                isBedsideOpen = true,
                isFocusOpen = true,
                isNowPlayingOpen = true,
                canPopNavBackStack = true,
            ),
        )
        assertEquals(
            VayuBackTarget.OVERLAY_SHEET_OR_DIALOG,
            resolveBackTarget(
                hasOpenSheetOrDialog = true,
                isMultiSelectActive = true,
                isReorderModeActive = true,
                isLyricsOpen = true,
                isNowPlayingOpen = true,
                canPopNavBackStack = true,
            ),
        )
        assertEquals(
            VayuBackTarget.MULTI_SELECT,
            resolveBackTarget(
                isMultiSelectActive = true,
                isReorderModeActive = true,
                isNowPlayingOpen = true,
                canPopNavBackStack = true,
            ),
        )
        assertEquals(
            VayuBackTarget.REORDER_MODE,
            resolveBackTarget(
                isReorderModeActive = true,
                canPopNavBackStack = true,
            ),
        )
        assertEquals(
            VayuBackTarget.LYRICS_OVERLAY,
            resolveBackTarget(
                isLyricsOpen = true,
                isBedsideOpen = true,
                isFocusOpen = true,
                isNowPlayingOpen = true,
                canPopNavBackStack = true,
            ),
        )
        assertEquals(
            VayuBackTarget.BEDSIDE_OVERLAY,
            resolveBackTarget(
                isBedsideOpen = true,
                isFocusOpen = true,
                isNowPlayingOpen = true,
                canPopNavBackStack = true,
            ),
        )
        assertEquals(
            VayuBackTarget.FOCUS_OVERLAY,
            resolveBackTarget(
                isFocusOpen = true,
                isNowPlayingOpen = true,
                canPopNavBackStack = true,
            ),
        )
        assertEquals(
            VayuBackTarget.NOW_PLAYING_OVERLAY,
            resolveBackTarget(
                isNowPlayingOpen = true,
                canPopNavBackStack = true,
            ),
        )
        assertEquals(
            VayuBackTarget.NAV_BACK_STACK,
            resolveBackTarget(canPopNavBackStack = true),
        )
        assertNull(resolveBackTarget())
    }
}
