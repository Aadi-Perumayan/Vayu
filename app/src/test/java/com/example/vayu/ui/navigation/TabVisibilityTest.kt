package com.example.vayu.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TabVisibilityTest {

    @Test
    fun resolveVisibleTabs_all16CombinationsAlwaysIncludeHomeAndTracksInFixedOrder() {
        val bools = listOf(false, true)
        var combinationsTested = 0
        for (albums in bools) {
            for (artists in bools) {
                for (stats in bools) {
                    for (playlists in bools) {
                        combinationsTested++
                        val config = TabVisibilityConfig(
                            albumsVisible = albums,
                            artistsVisible = artists,
                            statsVisible = stats,
                            playlistsVisible = playlists,
                        )
                        val visible = resolveVisibleTabs(config)

                        assertTrue("Home must always be visible", TabId.HOME in visible)
                        assertTrue("Tracks must always be visible", TabId.TRACKS in visible)
                        assertTrue("At least 2 tabs must remain", visible.size >= 2)
                        assertEquals(albums, TabId.ALBUMS in visible)
                        assertEquals(artists, TabId.ARTISTS in visible)
                        assertEquals(stats, TabId.STATS in visible)
                        assertEquals(playlists, TabId.PLAYLISTS in visible)

                        // Verify fixed order is preserved
                        val ordinals = visible.map { it.ordinal }
                        assertEquals(ordinals.sorted(), ordinals)

                        // Verify position mapping matches 0..size-1
                        val posMap = mapVisibleTabPositions(visible)
                        assertEquals(visible.size, posMap.size)
                        visible.forEachIndexed { idx, tabId ->
                            assertEquals(idx, posMap[tabId])
                            assertEquals(idx, resolveTabPosition(tabId, visible))
                        }

                        // Verify hidden tabs fall back to Home (position 0 / TabId.HOME)
                        for (tabId in TabId.entries) {
                            if (tabId !in visible) {
                                assertEquals(0, resolveTabPosition(tabId, visible))
                                assertEquals(TabId.HOME, resolveSelectedTab(tabId, visible))
                                assertEquals(TabId.HOME, resolveSelectedTabByName(tabId.name, visible))
                            } else {
                                assertEquals(tabId, resolveSelectedTab(tabId, visible))
                                assertEquals(tabId, resolveSelectedTabByName(tabId.name, visible))
                            }
                        }
                    }
                }
            }
        }
        assertEquals(16, combinationsTested)
    }

    @Test
    fun resolveSelectedTab_fallsBackToHomeForNullOrUnknownName() {
        val visible = resolveVisibleTabs(TabVisibilityConfig())
        assertEquals(TabId.HOME, resolveSelectedTab(null, visible))
        assertEquals(TabId.HOME, resolveSelectedTabByName(null, visible))
        assertEquals(TabId.HOME, resolveSelectedTabByName("NON_EXISTENT", visible))
    }

    @Test
    fun defaultConfig_hasArtistsHiddenAndOthersVisible() {
        val defaultVisible = resolveVisibleTabs(TabVisibilityConfig())
        assertEquals(
            listOf(TabId.HOME, TabId.TRACKS, TabId.ALBUMS, TabId.STATS, TabId.PLAYLISTS),
            defaultVisible,
        )
    }
}
