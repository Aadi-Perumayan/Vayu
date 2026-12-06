package com.example.vayu.ui.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.vayu.core.designsystem.VayuIcons

enum class VayuDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val contentDescription: String = label,
) {
    HOME(
        route = "home",
        label = "Home",
        icon = VayuIcons.Home,
    ),
    TRACKS(
        route = "tracks",
        label = "Tracks",
        icon = VayuIcons.Tracks,
    ),
    ALBUMS(
        route = "albums",
        label = "Albums",
        icon = VayuIcons.Albums,
    ),
    STATS(
        route = "stats",
        label = "Stats",
        icon = VayuIcons.Stats,
        contentDescription = "Statistics",
    ),
    PLAYLISTS(
        route = "playlists",
        label = "Playlists",
        icon = VayuIcons.Playlists,
    ),
}
