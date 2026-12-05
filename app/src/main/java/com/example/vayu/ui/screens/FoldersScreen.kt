package com.example.vayu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.FolderItem
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.Track
import com.example.vayu.ui.components.EmptyFilteredLibraryContent
import com.example.vayu.ui.components.LibraryFilterIndicator
import com.example.vayu.ui.components.SelectionActionBar
import com.example.vayu.ui.components.SelectionTopBar
import com.example.vayu.ui.components.TrackRow
import com.example.vayu.ui.components.TrackSortBottomSheet
import com.example.vayu.ui.components.rememberTrackSelectionState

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
    favoriteIds: Set<Long>,
    onNavigateBack: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenTrackOptions: (Track, List<Track>) -> Unit,
    onAddTracksToPlaylist: (List<Track>) -> Unit,
    onSetFavorites: (List<Track>, Boolean) -> Unit,
    onDeleteTracks: (List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FoldersViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val contents = remember(
        uiState.allTracks,
        uiState.detailSortSpec,
        uiState.playStats,
        uiState.searchQuery,
        folderPath,
    ) {
        viewModel.folderContents(folderPath)
    }

    val isSearching = uiState.searchQuery.isNotBlank()
    val displayedTracks = if (isSearching) contents.allTracksRecursive else contents.directTracks

    var showSortSheet by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(uiState.isSearchExpanded) {
        if (uiState.isSearchExpanded) {
            searchFocusRequester.requestFocus()
        }
    }

    val selection = rememberTrackSelectionState()
    val validIds = remember(displayedTracks) { displayedTracks.map { it.mediaStoreId }.toSet() }
    LaunchedEffect(validIds) {
        selection.retainValid(validIds)
    }
    BackHandler(enabled = selection.isActive) {
        selection.clear()
    }

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        if (selection.isActive) {
            SelectionTopBar(
                selectedCount = selection.count,
                allSelected = displayedTracks.isNotEmpty() &&
                    displayedTracks.all { selection.isSelected(it.mediaStoreId) },
                onExitSelection = { selection.clear() },
                onToggleSelectAll = {
                    selection.toggleSelectAll(displayedTracks.map { it.mediaStoreId })
                },
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.compact, vertical = spacing.compact),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val backInteractionSource = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onNavigateBack,
                    interactionSource = backInteractionSource,
                    modifier = Modifier
                        .size(spacing.minTouchTarget)
                        .pressScale(backInteractionSource),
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
                IconButton(
                    onClick = { showSortSheet = true },
                    modifier = Modifier.size(spacing.minTouchTarget),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = "Sort folder tracks",
                        tint = colors.primaryText,
                    )
                }
                IconButton(
                    onClick = { viewModel.setSearchExpanded(!uiState.isSearchExpanded) },
                    modifier = Modifier.size(spacing.minTouchTarget),
                ) {
                    Icon(
                        imageVector = if (uiState.isSearchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = if (uiState.isSearchExpanded) "Close folder search" else "Search in folder",
                        tint = colors.primaryText,
                    )
                }
            }
        }

        AnimatedVisibility(visible = uiState.isSearchExpanded && !selection.isActive) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onSearchQueryChanged,
                placeholder = {
                    Text(
                        text = "Search in ${contents.displayName}",
                        style = typography.artistMetadata,
                        color = colors.secondaryText,
                    )
                },
                singleLine = true,
                shape = shapes.smallButton,
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = viewModel::clearSearch) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = colors.secondaryText,
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.primarySurface,
                    unfocusedContainerColor = colors.primarySurface,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.divider,
                    focusedTextColor = colors.primaryText,
                    unfocusedTextColor = colors.primaryText,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.compact)
                    .focusRequester(searchFocusRequester),
            )
        }

        if (contents.allTracksRecursive.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(
                        horizontal = spacing.screenHorizontal,
                        vertical = spacing.component,
                    )
                    .padding(bottom = contentPadding.calculateBottomPadding()),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isSearching) {
                            "No matches for \"${uiState.searchQuery}\" in this folder"
                        } else {
                            "No audio files in this folder"
                        },
                        style = typography.sectionHeading,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                    )
                    if (isSearching) {
                        Spacer(modifier = Modifier.height(spacing.standard))
                        OutlinedButton(
                            onClick = viewModel::clearSearch,
                            shape = shapes.smallButton,
                            modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                        ) {
                            Text("Clear search", style = typography.trackTitle, color = colors.primaryText)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    top = spacing.compact,
                    bottom = if (selection.isActive) spacing.component else contentPadding.calculateBottomPadding() + spacing.component,
                ),
            ) {
                if (!selection.isActive) {
                    item(key = "folder_actions") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.compact),
                            verticalArrangement = Arrangement.spacedBy(spacing.compact),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
                            OutlinedButton(
                                onClick = { viewModel.addTracksToQueue(contents.allTracksRecursive) },
                                shape = shapes.smallButton,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = spacing.minTouchTarget),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(spacing.compact))
                                Text("Add folder to queue", style = typography.trackTitle, color = colors.primaryText)
                            }
                        }
                        Spacer(modifier = Modifier.height(spacing.compact))
                    }

                    if (!isSearching) {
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
                    }
                }

                itemsIndexed(
                    items = displayedTracks,
                    key = { _, track -> "folder_track_${track.mediaStoreId}" },
                    contentType = { _, _ -> "track" },
                ) { index, track ->
                    TrackRow(
                        track = track,
                        isCurrentTrack = track.mediaStoreId == uiState.activeTrackId,
                        selectionMode = selection.isActive,
                        isSelected = selection.isSelected(track.mediaStoreId),
                        onClick = {
                            if (selection.isActive) {
                                selection.toggle(track.mediaStoreId)
                            } else {
                                viewModel.playTracks(displayedTracks, index)
                            }
                        },
                        onLongClick = { selection.enter(track.mediaStoreId) },
                        onMoreClick = { onOpenTrackOptions(track, displayedTracks) },
                    )
                }
            }

            if (selection.isActive) {
                val selectedTracks = displayedTracks.filter { selection.isSelected(it.mediaStoreId) }
                val allFav = selectedTracks.isNotEmpty() && selectedTracks.all { it.mediaStoreId in favoriteIds }
                SelectionActionBar(
                    allSelectedFavorited = allFav,
                    onPlay = {
                        viewModel.playTracks(selectedTracks, 0)
                        selection.clear()
                    },
                    onPlayNext = {
                        viewModel.playNextTracks(selectedTracks)
                        selection.clear()
                    },
                    onAddToQueue = {
                        viewModel.addTracksToQueue(selectedTracks)
                        selection.clear()
                    },
                    onAddToPlaylist = {
                        onAddTracksToPlaylist(selectedTracks)
                        selection.clear()
                    },
                    onToggleFavorite = {
                        onSetFavorites(selectedTracks, !allFav)
                        selection.clear()
                    },
                    onDeleteFromDevice = {
                        onDeleteTracks(selectedTracks)
                        selection.clear()
                    },
                    modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()),
                )
            }
        }
    }

    if (showSortSheet) {
        TrackSortBottomSheet(
            screen = SortScreen.FOLDER_DETAIL,
            currentSort = uiState.detailSortSpec,
            onSelectSort = viewModel::setDetailSortSpec,
            onDismiss = { showSortSheet = false },
        )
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
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .pressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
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
