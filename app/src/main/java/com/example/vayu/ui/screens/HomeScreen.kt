package com.example.vayu.ui.screens

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.Track
import com.example.vayu.ui.components.EmptyFilteredLibraryContent
import com.example.vayu.ui.components.LibraryFilterIndicator
import com.example.vayu.ui.components.TrackArtworkBox
import com.example.vayu.ui.components.TrackRow
import java.util.Calendar

@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    onOpenSettings: () -> Unit,
    onOpenLibrarySettings: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenTrackOptions: (Track, List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    val greeting = remember { timeOfDayGreeting() }
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            top = spacing.component,
            bottom = contentPadding.calculateBottomPadding() + spacing.component,
        ),
    ) {
        item(key = "home_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = typography.screenTitle,
                        color = colors.primaryText,
                        modifier = Modifier.semantics { heading() },
                    )
                    val trackLabel = when {
                        uiState.trackCount > 0 -> {
                            val suffix = if (uiState.trackCount == 1) "track" else "tracks"
                            "${uiState.trackCount} $suffix on device"
                        }
                        uiState.syncState.isScanning -> "Scanning your library…"
                        else -> "Your local music sanctuary"
                    }
                    Text(
                        text = trackLabel,
                        style = typography.artistMetadata,
                        color = colors.secondaryText,
                    )
                }

                val settingsInteractionSource = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onOpenSettings,
                    interactionSource = settingsInteractionSource,
                    modifier = Modifier
                        .size(spacing.minTouchTarget)
                        .pressScale(settingsInteractionSource),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = colors.primaryText,
                    )
                }
            }
            Spacer(modifier = Modifier.height(spacing.compact))
        }

        if (uiState.bannerState.shouldShow) {
            item(key = "home_filter_indicator") {
                LibraryFilterIndicator(
                    bannerState = uiState.bannerState,
                    onClick = onOpenLibrarySettings,
                )
                Spacer(modifier = Modifier.height(spacing.standard))
            }
        } else {
            item(key = "home_header_spacer") {
                Spacer(modifier = Modifier.height(spacing.standard))
            }
        }

        if (!uiState.isLibraryLoaded) {
            // Wait for Room's initial emission so Home does not flash the empty card on frame 1.
        } else if (uiState.trackCount == 0) {
            item(key = "home_empty") {
                if (uiState.bannerState.scopeConfig.isFilterActive && !uiState.syncState.isScanning) {
                    EmptyFilteredLibraryContent(
                        scopeConfig = uiState.bannerState.scopeConfig,
                        onChangeFolders = onOpenLibrarySettings,
                        onShowAllMusic = viewModel::showAllMusic,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.component),
                    )
                } else {
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenHorizontal),
                    ) {
                        Column(
                            modifier = Modifier.padding(spacing.section),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (uiState.syncState.isScanning && !uiState.syncState.hasCompletedInitialSync) {
                                CircularProgressIndicator(
                                    color = colors.accent,
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.5.dp,
                                )
                                Spacer(modifier = Modifier.height(spacing.standard))
                                Text(
                                    text = "Scanning your library…",
                                    style = typography.trackTitle,
                                    color = colors.primaryText,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.LibraryMusic,
                                    contentDescription = null,
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(32.dp),
                                )
                                Spacer(modifier = Modifier.height(spacing.standard))
                                Text(
                                    text = "No music indexed yet",
                                    style = typography.trackTitle,
                                    color = colors.primaryText,
                                )
                                Spacer(modifier = Modifier.height(spacing.iconGap))
                                Text(
                                    text = "Scan your device to gather your FLAC, MP3, M4A, OGG, OPUS, and WAV collection.",
                                    style = typography.artistMetadata,
                                    color = colors.secondaryText,
                                )
                                Spacer(modifier = Modifier.height(spacing.component))
                                Button(
                                    onClick = viewModel::scanLibrary,
                                    shape = shapes.smallButton,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accent,
                                        contentColor = colors.onAccent,
                                    ),
                                    modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                                ) {
                                    Text("Scan library", style = typography.trackTitle)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "home_shuffle_all") {
                val shuffleInteractionSource = remember { MutableInteractionSource() }
                Button(
                    onClick = viewModel::shuffleAll,
                    interactionSource = shuffleInteractionSource,
                    shape = shapes.card,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                    contentPadding = PaddingValues(
                        horizontal = spacing.section,
                        vertical = spacing.component,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal)
                        .pressScale(shuffleInteractionSource)
                        .heightIn(min = 56.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(spacing.standard))
                    Text(
                        text = "Shuffle all",
                        style = typography.trackTitle,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(modifier = Modifier.height(spacing.standard))
            }

            item(key = "home_quick_entries") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(spacing.standard),
                ) {
                    HomeQuickEntryTile(
                        icon = Icons.Rounded.Favorite,
                        title = "Favorites",
                        subtitle = if (uiState.favoriteCount == 1) "1 track" else "${uiState.favoriteCount} tracks",
                        onClick = onOpenFavorites,
                        modifier = Modifier.weight(1f),
                    )
                    HomeQuickEntryTile(
                        icon = Icons.Rounded.History,
                        title = "History",
                        subtitle = "Songs & albums",
                        onClick = onOpenHistory,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(spacing.largeSection))
            }

            item(key = "home_recent_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = spacing.screenHorizontal, end = spacing.compact),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Recently played",
                        style = typography.sectionHeading,
                        color = colors.primaryText,
                        modifier = Modifier.semantics { heading() },
                    )
                    TextButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                    ) {
                        Text(
                            text = "History",
                            style = typography.supportingLabel,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(spacing.compact))
            }

            if (uiState.recentTracks.isEmpty()) {
                item(key = "home_recent_empty") {
                    Text(
                        text = "Tracks you listen to will appear here.",
                        style = typography.body,
                        color = colors.secondaryText,
                        modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                    )
                    Spacer(modifier = Modifier.height(spacing.largeSection))
                }
            } else {
                item(key = "home_recent_carousel") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(spacing.standard),
                    ) {
                        itemsIndexed(
                            items = uiState.recentTracks.take(6),
                            key = { _, track -> "recent_card_${track.mediaStoreId}" },
                            contentType = { _, _ -> "recent_card" },
                        ) { index, track ->
                            HomeTrackCard(
                                track = track,
                                isCurrent = track.mediaStoreId == uiState.activeTrackId,
                                onClick = { viewModel.playRecentAt(index) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(spacing.section))
                }

                itemsIndexed(
                    items = uiState.recentTracks,
                    key = { _, track -> "recent_row_${track.mediaStoreId}" },
                    contentType = { _, _ -> "recent_track" },
                ) { index, track ->
                    TrackRow(
                        track = track,
                        isCurrentTrack = track.mediaStoreId == uiState.activeTrackId,
                        onClick = { viewModel.playRecentAt(index) },
                        onMoreClick = { onOpenTrackOptions(track, uiState.recentTracks) },
                    )
                }
            }

            if (uiState.recentlyAddedTracks.isNotEmpty()) {
                item(key = "home_recently_added_header") {
                    Spacer(modifier = Modifier.height(spacing.largeSection))
                    Text(
                        text = "Recently added",
                        style = typography.sectionHeading,
                        color = colors.primaryText,
                        modifier = Modifier
                            .padding(horizontal = spacing.screenHorizontal)
                            .semantics { heading() },
                    )
                    Spacer(modifier = Modifier.height(spacing.standard))
                }
                item(key = "home_recently_added_carousel") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(spacing.standard),
                    ) {
                        itemsIndexed(
                            items = uiState.recentlyAddedTracks,
                            key = { _, track -> "added_card_${track.mediaStoreId}" },
                            contentType = { _, _ -> "added_card" },
                        ) { index, track ->
                            HomeTrackCard(
                                track = track,
                                isCurrent = track.mediaStoreId == uiState.activeTrackId,
                                onClick = { viewModel.playRecentlyAddedAt(index) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeQuickEntryTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Surface(
        shape = shapes.card,
        color = colors.primarySurface,
        modifier = modifier
            .heightIn(min = 60.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.component, vertical = spacing.standard),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(spacing.compact))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = typography.trackTitle,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = typography.supportingLabel,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HomeTrackCard(
    track: Track,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .width(128.dp)
            .pressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
    ) {
        TrackArtworkBox(
            track = track,
            fallbackSeed = track.album + track.artist,
            shape = shapes.card,
            largePlaceholder = true,
            modifier = Modifier.size(128.dp),
        )
        Spacer(modifier = Modifier.height(spacing.compact))
        Text(
            text = track.title,
            style = typography.trackTitle,
            color = if (isCurrent) colors.accent else colors.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = track.artist,
            style = typography.artistMetadata,
            color = colors.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun timeOfDayGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Good night"
    }
}
