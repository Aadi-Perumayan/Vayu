package com.example.vayu.ui.navigation

import com.example.vayu.core.designsystem.isReducedMotionFromValues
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
            VayuBackTarget.DOCK_PANEL,
            resolveBackTarget(
                isDockPanelOpen = true,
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

    @Test
    fun resolveTabSwitchDirection_handlesForwardBackwardSameFirstToLastAndReducedMotion() {
        assertEquals(0, tabIndexForRoute(VayuDestination.HOME.route))
        assertEquals(1, tabIndexForRoute(VayuDestination.TRACKS.route))
        assertEquals(2, tabIndexForRoute(VayuDestination.ALBUMS.route))
        assertEquals(3, tabIndexForRoute(VayuDestination.STATS.route))
        assertEquals(4, tabIndexForRoute(VayuDestination.PLAYLISTS.route))
        assertEquals(-1, tabIndexForRoute("folders"))
        assertEquals(-1, tabIndexForRoute("album/{albumKey}"))

        // Forward
        assertEquals(TabSwitchDirection.RIGHT, resolveTabSwitchDirection(0, 1, reducedMotion = false))
        assertEquals(VayuTransitionKind.TAB_SLIDE_FROM_RIGHT, selectTabTransitionKind(0, 1, reducedMotion = false))

        // First to last (no wrap-around)
        assertEquals(TabSwitchDirection.RIGHT, resolveTabSwitchDirection(0, 4, reducedMotion = false))
        assertEquals(VayuTransitionKind.TAB_SLIDE_FROM_RIGHT, selectTabTransitionKind(0, 4, reducedMotion = false))

        // Backward (including last to first)
        assertEquals(TabSwitchDirection.LEFT, resolveTabSwitchDirection(3, 1, reducedMotion = false))
        assertEquals(VayuTransitionKind.TAB_SLIDE_FROM_LEFT, selectTabTransitionKind(3, 1, reducedMotion = false))
        assertEquals(TabSwitchDirection.LEFT, resolveTabSwitchDirection(4, 0, reducedMotion = false))
        assertEquals(VayuTransitionKind.TAB_SLIDE_FROM_LEFT, selectTabTransitionKind(4, 0, reducedMotion = false))

        // Same tab or invalid index
        assertEquals(TabSwitchDirection.NONE, resolveTabSwitchDirection(2, 2, reducedMotion = false))
        assertEquals(VayuTransitionKind.INSTANT, selectTabTransitionKind(2, 2, reducedMotion = false))
        assertEquals(TabSwitchDirection.NONE, resolveTabSwitchDirection(-1, 2, reducedMotion = false))

        // Reduced motion (via pure reduced-motion function)
        val reducedByScale = isReducedMotionFromValues(animatorsEnabled = true, animatorScale = 0f)
        assertTrue(reducedByScale)
        assertEquals(TabSwitchDirection.NONE, resolveTabSwitchDirection(0, 1, reducedMotion = reducedByScale))
        assertEquals(TabSwitchDirection.NONE, resolveTabSwitchDirection(4, 0, reducedMotion = reducedByScale))
        assertEquals(VayuTransitionKind.INSTANT, selectTabTransitionKind(0, 4, reducedMotion = reducedByScale))
    }

    @Test
    fun shouldEnableTabSharedElement_enablesOnlyOnSettledSelectedTabOrSingleTabDetailFlight() {
        // Settled & selected tab -> enabled only for that tab
        assertTrue(
            shouldEnableTabSharedElement(
                tab = VayuDestination.HOME,
                selectedTabRoute = VayuDestination.HOME.route,
                isTabSettled = true,
                isDetailTransitionForThisTab = false,
                hasMultipleMainTabsComposed = false,
            ),
        )
        assertFalse(
            shouldEnableTabSharedElement(
                tab = VayuDestination.ALBUMS,
                selectedTabRoute = VayuDestination.HOME.route,
                isTabSettled = true,
                isDetailTransitionForThisTab = false,
                hasMultipleMainTabsComposed = false,
            ),
        )

        // During tab switch (multiple tabs composed or not yet settled) -> disabled for both tabs
        assertFalse(
            shouldEnableTabSharedElement(
                tab = VayuDestination.ALBUMS,
                selectedTabRoute = VayuDestination.ALBUMS.route,
                isTabSettled = false,
                isDetailTransitionForThisTab = false,
                hasMultipleMainTabsComposed = true,
            ),
        )
        assertFalse(
            shouldEnableTabSharedElement(
                tab = VayuDestination.HOME,
                selectedTabRoute = VayuDestination.ALBUMS.route,
                isTabSettled = false,
                isDetailTransitionForThisTab = false,
                hasMultipleMainTabsComposed = true,
            ),
        )
        assertFalse(
            shouldEnableTabSharedElement(
                tab = VayuDestination.ALBUMS,
                selectedTabRoute = VayuDestination.ALBUMS.route,
                isTabSettled = false,
                isDetailTransitionForThisTab = false,
                hasMultipleMainTabsComposed = false,
            ),
        )

        // Tab <-> detail flight (single tab composed alongside detail route) -> enabled
        assertTrue(
            shouldEnableTabSharedElement(
                tab = VayuDestination.HOME,
                selectedTabRoute = "album/{albumKey}",
                isTabSettled = false,
                isDetailTransitionForThisTab = true,
                hasMultipleMainTabsComposed = false,
            ),
        )
        // Never enabled if multiple main tabs are composed simultaneously
        assertFalse(
            shouldEnableTabSharedElement(
                tab = VayuDestination.HOME,
                selectedTabRoute = "album/{albumKey}",
                isTabSettled = false,
                isDetailTransitionForThisTab = true,
                hasMultipleMainTabsComposed = true,
            ),
        )
    }
}
