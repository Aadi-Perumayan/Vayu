package com.example.vayu.ui.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.vayu.core.designsystem.VayuIcons

enum class VayuDestination(
    val tabId: TabId,
    val route: String,
    val label: String,
    val icon: ImageVector,
    val contentDescription: String = label,
) {
    HOME(
        tabId = TabId.HOME,
        route = "home",
        label = "Home",
        icon = VayuIcons.Home,
    ),
    TRACKS(
        tabId = TabId.TRACKS,
        route = "tracks",
        label = "Tracks",
        icon = VayuIcons.Tracks,
    ),
    ALBUMS(
        tabId = TabId.ALBUMS,
        route = "albums",
        label = "Albums",
        icon = VayuIcons.Albums,
    ),
    ARTISTS(
        tabId = TabId.ARTISTS,
        route = "artists",
        label = "Artists",
        icon = VayuIcons.Artists,
    ),
    STATS(
        tabId = TabId.STATS,
        route = "stats",
        label = "Stats",
        icon = VayuIcons.Stats,
        contentDescription = "Statistics",
    ),
    PLAYLISTS(
        tabId = TabId.PLAYLISTS,
        route = "playlists",
        label = "Playlists",
        icon = VayuIcons.Playlists,
    ),
}

fun visibleVayuDestinations(config: TabVisibilityConfig): List<VayuDestination> =
    VayuDestination.entries.filter { config.isVisible(it.tabId) }
