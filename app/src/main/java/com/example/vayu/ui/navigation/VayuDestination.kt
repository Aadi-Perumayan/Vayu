package com.example.vayu.ui.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.vayu.core.designsystem.VayuIcons

enum class VayuDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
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
    FOLDERS(
        route = "folders",
        label = "Folders",
        icon = VayuIcons.Folders,
    ),
    PLAYLISTS(
        route = "playlists",
        label = "Playlists",
        icon = VayuIcons.Playlists,
    ),
}
