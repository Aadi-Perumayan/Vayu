package com.example.vayu.ui.navigation

/**
 * Stable identifiers for top-level navigation tabs in their fixed display order.
 * Home and Tracks are always visible and cannot be hidden.
 */
enum class TabId(
    val route: String,
    val alwaysVisible: Boolean = false,
) {
    HOME(route = "home", alwaysVisible = true),
    TRACKS(route = "tracks", alwaysVisible = true),
    ALBUMS(route = "albums"),
    ARTISTS(route = "artists"),
    STATS(route = "stats"),
    PLAYLISTS(route = "playlists"),
}

data class TabVisibilityConfig(
    val albumsVisible: Boolean = true,
    val artistsVisible: Boolean = false,
    val statsVisible: Boolean = true,
    val playlistsVisible: Boolean = true,
) {
    fun isVisible(tabId: TabId): Boolean = when (tabId) {
        TabId.HOME, TabId.TRACKS -> true
        TabId.ALBUMS -> albumsVisible
        TabId.ARTISTS -> artistsVisible
        TabId.STATS -> statsVisible
        TabId.PLAYLISTS -> playlistsVisible
    }
}

/**
 * Returns the ordered list of currently visible top-level tabs.
 * Always contains at least [TabId.HOME] and [TabId.TRACKS].
 */
fun resolveVisibleTabs(config: TabVisibilityConfig): List<TabId> =
    TabId.entries.filter { config.isVisible(it) }

/**
 * Maps each visible [TabId] to its 0-based position in the dock/navigation bar.
 */
fun mapVisibleTabPositions(visibleTabs: List<TabId>): Map<TabId, Int> =
    visibleTabs.withIndex().associate { (index, tabId) -> tabId to index }

/**
 * Returns the 0-based position of [tabId] within [visibleTabs], or `0` ([TabId.HOME]) if hidden.
 */
fun resolveTabPosition(tabId: TabId, visibleTabs: List<TabId>): Int {
    val index = visibleTabs.indexOf(tabId)
    return if (index >= 0) index else 0
}

/**
 * Restores [savedTab] if it is currently visible; otherwise falls back to [TabId.HOME].
 */
fun resolveSelectedTab(savedTab: TabId?, visibleTabs: List<TabId>): TabId =
    if (savedTab != null && savedTab in visibleTabs) savedTab else TabId.HOME

/**
 * Restores a tab by its [TabId.name] if valid and visible; otherwise falls back to [TabId.HOME].
 */
fun resolveSelectedTabByName(savedTabName: String?, visibleTabs: List<TabId>): TabId {
    val parsed = savedTabName?.let { name -> TabId.entries.firstOrNull { it.name == name } }
    return resolveSelectedTab(parsed, visibleTabs)
}
