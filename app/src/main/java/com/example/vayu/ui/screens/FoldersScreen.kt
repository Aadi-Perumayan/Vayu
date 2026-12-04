package com.example.vayu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.FolderItem
import com.example.vayu.core.model.Track
import com.example.vayu.ui.components.EmptyFilteredLibraryContent
import com.example.vayu.ui.components.LibraryFilterIndicator
import com.example.vayu.ui.components.TrackRow

@Composable
fun FoldersScreen(
    contentPadding: PaddingValues,
    onOpenFolder: (String) -> Unit,
    onOpenLibrarySettings: () -> Unit,
    onOpenTrackOptions: (Track, List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FoldersViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val contents = remember(uiState.allTracks) {
        viewModel.folderContents("")
    }

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = spacing.screenHorizontal,
                    end = spacing.screenHorizontal,
                    top = spacing.component,
                    bottom = spacing.compact,
                ),
        ) {
            Text(
                text = "Folders",
                style = typography.screenTitle,
                color = colors.primaryText,
                modifier = Modifier.semantics { heading() },
            )
            val countLabel = when {
                uiState.syncState.isScanning && uiState.allTracks.isEmpty() -> "Scanning library…"
                contents.subfolders.isNotEmpty() -> {
                    val suffix = if (contents.subfolders.size == 1) "folder" else "folders"
                    "${contents.subfolders.size} $suffix"
                }
                else -> "${contents.directTracks.size} tracks"
            }
            Text(
                text = countLabel,
                style = typography.artistMetadata,
                color = colors.secondaryText,
            )
        }

        LibraryFilterIndicator(
            bannerState = uiState.bannerState,
            onClick = onOpenLibrarySettings,
        )

        if (uiState.allTracks.isEmpty()) {
            if (uiState.bannerState.scopeConfig.isFilterActive && !uiState.syncState.isScanning) {
                EmptyFilteredLibraryContent(
                    scopeConfig = uiState.bannerState.scopeConfig,
                    onChangeFolders = onOpenLibrarySettings,
                    onShowAllMusic = viewModel::showAllMusic,
                    bottomPadding = contentPadding.calculateBottomPadding(),
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = spacing.screenHorizontal,
                            end = spacing.screenHorizontal,
                            bottom = contentPadding.calculateBottomPadding(),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = shapes.artwork,
                        color = colors.secondarySurface,
                        modifier = Modifier.size(72.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (uiState.syncState.isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.5.dp,
                                    color = colors.accent,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(spacing.section))
                    Text(
                        text = if (uiState.syncState.isScanning) "Gathering your folders" else "No folders here yet",
                        style = typography.sectionHeading,
                        color = colors.primaryText,
                    )
                    if (!uiState.syncState.isScanning) {
                        Spacer(modifier = Modifier.height(spacing.compact))
                        Text(
                            text = "Scan your device audio to browse your music folders.",
                            style = typography.body,
                            color = colors.secondaryText,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(spacing.section))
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
        } else {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = spacing.compact,
                    bottom = contentPadding.calculateBottomPadding() + spacing.component,
                ),
            ) {
                items(
                    items = contents.subfolders,
                    key = { "folder_${it.path}" },
                    contentType = { "folder" },
                ) { folder ->
                    FolderRow(
                        folder = folder,
                        onClick = { onOpenFolder(folder.path) },
                    )
                }

                itemsIndexed(
                    items = contents.directTracks,
                    key = { _, track -> "root_track_${track.mediaStoreId}" },
                    contentType = { _, _ -> "track" },
                ) { index, track ->
                    TrackRow(
                        track = track,
                        isCurrentTrack = track.mediaStoreId == uiState.activeTrackId,
                        onClick = { viewModel.playTracks(contents.directTracks, index) },
                        onMoreClick = { onOpenTrackOptions(track, contents.directTracks) },
                    )
                }
            }
        }
    }
}

@Composable
fun FolderDetailScreen(
    folderPath: String,
    contentPadding: PaddingValues,
    onNavigateBack: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenTrackOptions: (Track, List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FoldersViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val contents = remember(uiState.allTracks, folderPath) {
        viewModel.folderContents(folderPath)
    }

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.compact, vertical = spacing.compact),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.size(spacing.minTouchTarget),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.primaryText,
                )
            }
            Spacer(modifier = Modifier.width(spacing.compact))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contents.displayName,
                    style = typography.sectionHeading,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = contents.currentPath.ifBlank { "Device root" },
                    style = typography.supportingLabel,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (contents.allTracksRecursive.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = contentPadding.calculateBottomPadding()),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No audio files in this folder",
                    style = typography.sectionHeading,
                    color = colors.secondaryText,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = spacing.compact,
                    bottom = contentPadding.calculateBottomPadding() + spacing.component,
                ),
            ) {
                item(key = "folder_actions") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.compact),
                        horizontalArrangement = Arrangement.spacedBy(spacing.standard),
                    ) {
                        Button(
                            onClick = { viewModel.playTracks(contents.allTracksRecursive, 0) },
                            shape = shapes.smallButton,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = spacing.minTouchTarget),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(spacing.compact))
                            Text("Play all", style = typography.trackTitle)
                        }
                        OutlinedButton(
                            onClick = { viewModel.shuffleTracks(contents.allTracksRecursive) },
                            shape = shapes.smallButton,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = spacing.minTouchTarget),
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = colors.primaryText, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(spacing.compact))
                            Text("Shuffle", style = typography.trackTitle, color = colors.primaryText)
                        }
                    }
                    Spacer(modifier = Modifier.height(spacing.compact))
                }

                items(
                    items = contents.subfolders,
                    key = { "subfolder_${it.path}" },
                    contentType = { "folder" },
                ) { folder ->
                    FolderRow(
                        folder = folder,
                        onClick = { onOpenFolder(folder.path) },
                    )
                }

                itemsIndexed(
                    items = contents.directTracks,
                    key = { _, track -> "folder_track_${track.mediaStoreId}" },
                    contentType = { _, _ -> "track" },
                ) { index, track ->
                    TrackRow(
                        track = track,
                        isCurrentTrack = track.mediaStoreId == uiState.activeTrackId,
                        onClick = { viewModel.playTracks(contents.directTracks, index) },
                        onMoreClick = { onOpenTrackOptions(track, contents.directTracks) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderRow(
    folder: FolderItem,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.compact),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = shapes.thumbnail,
            color = colors.secondarySurface,
            modifier = Modifier.size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(spacing.standard))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = folder.name,
                style = typography.trackTitle,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val countLabel = if (folder.trackCount == 1) "1 audio file" else "${folder.trackCount} audio files"
            Text(
                text = countLabel,
                style = typography.artistMetadata,
                color = colors.secondaryText,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.secondaryText,
        )
    }
}
