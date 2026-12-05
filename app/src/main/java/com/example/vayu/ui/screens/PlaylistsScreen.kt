@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.vayu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.LibraryScopeFilter
import com.example.vayu.core.model.Playlist
import com.example.vayu.core.model.PlaylistTrackEntry
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.TrackAndAlbumSorter
import com.example.vayu.core.model.TrackFilterState
import com.example.vayu.core.model.TrackSortOption
import com.example.vayu.ui.adaptive.LocalVayuAdaptiveLayout
import com.example.vayu.ui.adaptive.computeAdaptiveGridColumns
import com.example.vayu.ui.components.EditPlaylistDialog
import com.example.vayu.ui.components.MultiDuplicateDialog
import com.example.vayu.ui.components.PlaylistCoverBox
import com.example.vayu.ui.components.PlaylistEditorDialog
import com.example.vayu.ui.components.SelectionActionBar
import com.example.vayu.ui.components.SelectionTopBar
import com.example.vayu.ui.components.SingleDuplicateDialog
import com.example.vayu.ui.components.TrackSortBottomSheet
import com.example.vayu.ui.components.TrackThumbnail
import com.example.vayu.ui.components.VayuModalBottomSheet
import com.example.vayu.ui.components.rememberTrackSelectionState
import com.example.vayu.ui.player.formatTime

@Composable
fun PlaylistsScreen(
    contentPadding: PaddingValues,
    onOpenPlaylist: (Long) -> Unit,
    modifier: Modifier = Modifier,
    selectedPlaylistId: Long? = null,
    viewModel: PlaylistsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val adaptive = LocalVayuAdaptiveLayout.current

    var showCreateDialog by remember { mutableStateOf(false) }
    var playlistToEdit by remember { mutableStateOf<Playlist?>(null) }
    var playlistToDelete by remember { mutableStateOf<Playlist?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = spacing.screenHorizontal,
                    end = spacing.screenHorizontal,
                    top = spacing.component,
                    bottom = spacing.compact,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Playlists",
                    style = typography.screenTitle,
                    color = colors.primaryText,
                    modifier = Modifier.semantics { heading() },
                )
                val countLabel = if (uiState.playlists.size == 1) "1 playlist" else "${uiState.playlists.size} playlists"
                Text(
                    text = countLabel,
                    style = typography.artistMetadata,
                    color = colors.secondaryText,
                )
            }

            Button(
                onClick = { showCreateDialog = true },
                shape = shapes.smallButton,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
                modifier = Modifier.heightIn(min = spacing.minTouchTarget),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(spacing.iconGap))
                Text("Create playlist", style = typography.supportingLabel, fontWeight = FontWeight.SemiBold)
            }
        }

        if (uiState.playlists.isEmpty()) {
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
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = null,
                                tint = colors.secondaryText,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(spacing.section))
                    Text(
                        text = "No playlists yet",
                        style = typography.sectionHeading,
                        color = colors.primaryText,
                    )
                    Spacer(modifier = Modifier.height(spacing.compact))
                    Text(
                        text = "Gather your favorite tracks and albums into local playlists.",
                        style = typography.body,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(spacing.section))
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = shapes.smallButton,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent,
                        ),
                        modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                    ) {
                        Text("Create playlist", style = typography.trackTitle)
                    }
                }
            }
        } else if (adaptive.widthSizeClass == WindowWidthSizeClass.Compact) {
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
                    items = uiState.playlists,
                    key = { it.id },
                    contentType = { "playlist" },
                ) { playlist ->
                    PlaylistRowCard(
                        playlist = playlist,
                        isSelected = selectedPlaylistId != null && playlist.id == selectedPlaylistId,
                        onClick = { onOpenPlaylist(playlist.id) },
                        onEdit = { playlistToEdit = playlist },
                        onDelete = { playlistToDelete = playlist },
                    )
                }
            }
        } else {
            val gridState = rememberLazyGridState()
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val cols = computeAdaptiveGridColumns(
                    availableWidthDp = maxWidth.value.toInt(),
                    horizontalPaddingDp = 40,
                    minCellWidthDp = 260,
                    minColumns = 1,
                )
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(cols),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = spacing.screenHorizontal,
                        end = spacing.screenHorizontal,
                        top = spacing.compact,
                        bottom = contentPadding.calculateBottomPadding() + spacing.component,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(spacing.standard),
                    verticalArrangement = Arrangement.spacedBy(spacing.standard),
                ) {
                    items(
                        items = uiState.playlists,
                        key = { it.id },
                        contentType = { "playlist" },
                    ) { playlist ->
                        Surface(
                            shape = shapes.card,
                            color = if (selectedPlaylistId == playlist.id) {
                                colors.accentContainer.copy(alpha = 0.5f)
                            } else {
                                colors.primarySurface
                            },
                            border = if (selectedPlaylistId == playlist.id) {
                                BorderStroke(1.5.dp, colors.accent)
                            } else {
                                null
                            },
                        ) {
                            PlaylistRowCard(
                                playlist = playlist,
                                isSelected = selectedPlaylistId == playlist.id,
                                useCardInnerPadding = true,
                                onClick = { onOpenPlaylist(playlist.id) },
                                onEdit = { playlistToEdit = playlist },
                                onDelete = { playlistToDelete = playlist },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        PlaylistEditorDialog(
            title = "Create playlist",
            confirmLabel = "Create",
            initialName = "",
            initialDescription = "",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, desc ->
                showCreateDialog = false
                viewModel.createPlaylist(name, desc)
            },
        )
    }

    playlistToEdit?.let { target ->
        EditPlaylistDialog(
            playlist = target,
            onLoadOrientedBitmap = viewModel::loadOrientedCoverBitmap,
            onDismiss = { playlistToEdit = null },
            onConfirm = { name, desc, coverUpdate ->
                playlistToEdit = null
                viewModel.updatePlaylist(target.id, name, desc, coverUpdate)
            },
        )
    }

    playlistToDelete?.let { target ->
        DeletePlaylistDialog(
            playlistName = target.name,
            onDismiss = { playlistToDelete = null },
            onConfirm = {
                playlistToDelete = null
                viewModel.deletePlaylist(target.id)
            },
        )
    }
}

@Composable
private fun PlaylistRowCard(
    playlist: Playlist,
    isSelected: Boolean = false,
    useCardInnerPadding: Boolean = false,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    var menuExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .pressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(
                start = if (useCardInnerPadding) spacing.standard else spacing.screenHorizontal,
                end = spacing.compact,
                top = spacing.compact,
                bottom = spacing.compact,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaylistCoverBox(
            playlist = playlist,
            shape = shapes.thumbnail,
            modifier = Modifier.size(56.dp),
        )

        Spacer(modifier = Modifier.width(spacing.standard))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                style = typography.trackTitle,
                color = if (isSelected) colors.accent else colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val countText = if (playlist.trackCount == 1) "1 track" else "${playlist.trackCount} tracks"
            val subtitle = if (playlist.trackCount > 0) {
                "$countText · ${formatTime(playlist.totalDurationMs)}"
            } else {
                "Empty playlist"
            }
            Text(
                text = subtitle,
                style = typography.artistMetadata,
                color = colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(spacing.minTouchTarget),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Playlist options for ${playlist.name}",
                    tint = colors.secondaryText,
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = colors.primarySurface,
            ) {
                DropdownMenuItem(
                    text = { Text("Edit", color = colors.primaryText) },
                    onClick = {
                        menuExpanded = false
                        onEdit()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Delete", color = colors.error) },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlistId: Long,
    contentPadding: PaddingValues,
    favoriteIds: Set<Long>,
    onNavigateBack: () -> Unit,
    onAddTracksToPlaylist: (List<Track>) -> Unit,
    onSetFavorites: (List<Track>, Boolean) -> Unit,
    onDeleteTracks: (List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    showBackButton: Boolean = true,
    viewModel: PlaylistsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val detailsFlow = remember(playlistId) { viewModel.observePlaylistDetails(playlistId) }
    val details by detailsFlow.collectAsStateWithLifecycle(initialValue = null)

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    var menuExpanded by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showAddTracksSheet by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val rowHeightPx = with(density) { 68.dp.toPx() }

    val isCustomOrder = uiState.detailSortSpec.option == TrackSortOption.CUSTOM_ORDER &&
        uiState.detailSortSpec.ascending

    var isDragging by remember { mutableStateOf(false) }
    var localEntries by remember { mutableStateOf<List<PlaylistTrackEntry>>(emptyList()) }
    val remoteEntries = details?.entries.orEmpty()
    val sortedRemoteEntries = remember(remoteEntries, uiState.detailSortSpec, uiState.playStats) {
        if (uiState.detailSortSpec.option == TrackSortOption.CUSTOM_ORDER) {
            if (uiState.detailSortSpec.ascending) remoteEntries else remoteEntries.asReversed()
        } else {
            val trackOrder = TrackAndAlbumSorter.sortTracks(
                tracks = remoteEntries.map { it.track },
                sortSpec = uiState.detailSortSpec,
                playStats = uiState.playStats,
            )
            val remaining = remoteEntries.toMutableList()
            buildList(remoteEntries.size) {
                for (t in trackOrder) {
                    val idx = remaining.indexOfFirst { it.track.mediaStoreId == t.mediaStoreId }
                    if (idx >= 0) {
                        add(remaining.removeAt(idx))
                    }
                }
                addAll(remaining)
            }
        }
    }
    val displayedEntries = if (isDragging && isCustomOrder) localEntries else sortedRemoteEntries

    val selection = rememberTrackSelectionState()
    val validEntryIds = remember(displayedEntries) { displayedEntries.map { it.entryId }.toSet() }
    LaunchedEffect(validEntryIds) {
        selection.retainValid(validEntryIds)
    }
    BackHandler(enabled = selection.isActive) {
        selection.clear()
    }

    var draggingEntryId by remember { mutableStateOf<Long?>(null) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var dragCurrentIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        if (selection.isActive) {
            SelectionTopBar(
                selectedCount = selection.count,
                allSelected = displayedEntries.isNotEmpty() &&
                    displayedEntries.all { selection.isSelected(it.entryId) },
                onExitSelection = { selection.clear() },
                onToggleSelectAll = {
                    selection.toggleSelectAll(displayedEntries.map { it.entryId })
                },
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.compact, vertical = spacing.compact),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (showBackButton) {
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
                } else {
                    Spacer(modifier = Modifier.size(spacing.compact))
                }

                if (details != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showSortSheet = true },
                            modifier = Modifier.size(spacing.minTouchTarget),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "Sort playlist tracks",
                                tint = colors.primaryText,
                            )
                        }
                        Box {
                            val moreInteractionSource = remember { MutableInteractionSource() }
                            IconButton(
                                onClick = { menuExpanded = true },
                                interactionSource = moreInteractionSource,
                                modifier = Modifier
                                    .size(spacing.minTouchTarget)
                                    .pressScale(moreInteractionSource),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Playlist options",
                                    tint = colors.primaryText,
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                containerColor = colors.primarySurface,
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Add tracks", color = colors.primaryText) },
                                    onClick = {
                                        menuExpanded = false
                                        showAddTracksSheet = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Edit playlist", color = colors.primaryText) },
                                    onClick = {
                                        menuExpanded = false
                                        showEditDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete playlist", color = colors.error) },
                                    onClick = {
                                        menuExpanded = false
                                        showDeleteDialog = true
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        val currentDetails = details
        if (currentDetails == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = contentPadding.calculateBottomPadding()),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Playlist not found",
                    style = typography.sectionHeading,
                    color = colors.secondaryText,
                )
            }
        } else {
            val playlist = currentDetails.playlist
            val tracksList = displayedEntries.map { it.track }
            val availableTracks = tracksList.filter {
                LibraryScopeFilter.isTrackVisible(it.relativePath, it.displayName, uiState.scopeConfig)
            }
            val unavailableCount = tracksList.size - availableTracks.size

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    bottom = if (selection.isActive) spacing.component else contentPadding.calculateBottomPadding() + spacing.component,
                ),
            ) {
                if (!selection.isActive) {
                    item(key = "playlist_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenHorizontal),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        PlaylistCoverBox(
                            playlist = playlist,
                            shape = shapes.artwork,
                            largePlaceholder = true,
                            modifier = Modifier.size(180.dp),
                        )
                        Spacer(modifier = Modifier.height(spacing.section))
                        Text(
                            text = playlist.name,
                            style = typography.nowPlayingTitle,
                            color = colors.primaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() },
                        )
                        playlist.description?.let { desc ->
                            Spacer(modifier = Modifier.height(spacing.iconGap))
                            Text(
                                text = desc,
                                style = typography.body,
                                color = colors.secondaryText,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(modifier = Modifier.height(spacing.iconGap))
                        val countText = if (playlist.trackCount == 1) "1 track" else "${playlist.trackCount} tracks"
                        val meta = buildString {
                            if (playlist.trackCount > 0) {
                                append("$countText · ${formatTime(playlist.totalDurationMs)}")
                                if (unavailableCount > 0) {
                                    append(" · $unavailableCount unavailable")
                                }
                            } else {
                                append("0 tracks")
                            }
                        }
                        Text(
                            text = meta,
                            style = typography.artistMetadata,
                            color = colors.secondaryText,
                        )

                        Spacer(modifier = Modifier.height(spacing.section))

                        if (availableTracks.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.standard),
                            ) {
                                Button(
                                    onClick = { viewModel.playTracks(tracksList, 0) },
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
                                    onClick = { viewModel.shuffleTracks(tracksList) },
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
                            Spacer(modifier = Modifier.height(spacing.standard))
                        }

                        OutlinedButton(
                            onClick = { showAddTracksSheet = true },
                            shape = shapes.smallButton,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = spacing.minTouchTarget),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = colors.accent)
                            Spacer(modifier = Modifier.width(spacing.compact))
                            Text("Add tracks", style = typography.trackTitle, color = colors.primaryText)
                        }
                        Spacer(modifier = Modifier.height(spacing.component))
                    }
                }
                }

                if (displayedEntries.isEmpty()) {
                    item(key = "playlist_empty_tracks") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.section),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "This playlist is empty",
                                style = typography.trackTitle,
                                color = colors.primaryText,
                            )
                            Spacer(modifier = Modifier.height(spacing.iconGap))
                            Text(
                                text = "Tap Add tracks above to build this playlist.",
                                style = typography.artistMetadata,
                                color = colors.secondaryText,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = displayedEntries,
                        key = { _, entry -> entry.entryId },
                        contentType = { _, _ -> "playlist_track" },
                    ) { index, entry ->
                        val isRowDragging = draggingEntryId == entry.entryId
                        val isAvailable = LibraryScopeFilter.isTrackVisible(
                            relativePath = entry.track.relativePath,
                            displayName = entry.track.displayName,
                            config = uiState.scopeConfig,
                        )
                        PlaylistTrackRow(
                            entry = entry,
                            isCurrent = entry.track.mediaStoreId == uiState.activeTrackId,
                            isAvailable = isAvailable,
                            selectionMode = selection.isActive,
                            isSelected = selection.isSelected(entry.entryId),
                            showDragHandle = isCustomOrder && !selection.isActive,
                            dragTranslationY = if (isRowDragging) dragOffsetY else 0f,
                            onTap = {
                                if (selection.isActive) {
                                    selection.toggle(entry.entryId)
                                } else if (isAvailable) {
                                    viewModel.playTracks(tracksList, index)
                                } else {
                                    viewModel.notifyUnavailableTrack()
                                }
                            },
                            onLongClick = { selection.enter(entry.entryId) },
                            onRemove = { viewModel.removeTrack(playlistId, entry.entryId) },
                            onDragStart = {
                                isDragging = true
                                localEntries = remoteEntries
                                draggingEntryId = entry.entryId
                                dragStartIndex = index
                                dragCurrentIndex = index
                                dragOffsetY = 0f
                            },
                            onDragDelta = { delta ->
                                dragOffsetY += delta
                                val curIdx = dragCurrentIndex
                                val mutable = localEntries.toMutableList()
                                if (curIdx in mutable.indices) {
                                    if (dragOffsetY > rowHeightPx * 0.7f && curIdx < mutable.lastIndex) {
                                        val moved = mutable.removeAt(curIdx)
                                        mutable.add(curIdx + 1, moved)
                                        localEntries = mutable
                                        dragCurrentIndex = curIdx + 1
                                        dragOffsetY -= rowHeightPx
                                    } else if (dragOffsetY < -rowHeightPx * 0.7f && curIdx > 0) {
                                        val moved = mutable.removeAt(curIdx)
                                        mutable.add(curIdx - 1, moved)
                                        localEntries = mutable
                                        dragCurrentIndex = curIdx - 1
                                        dragOffsetY += rowHeightPx
                                    }
                                }
                            },
                            onDragEnd = {
                                val from = dragStartIndex
                                val to = dragCurrentIndex
                                isDragging = false
                                draggingEntryId = null
                                dragStartIndex = -1
                                dragCurrentIndex = -1
                                dragOffsetY = 0f
                                if (from >= 0 && to >= 0 && from != to) {
                                    viewModel.moveTrack(playlistId, from, to)
                                }
                            },
                        )
                    }
                }
            }

            if (selection.isActive) {
                val selectedEntries = displayedEntries.filter { selection.isSelected(it.entryId) }
                val selectedTracks = selectedEntries.map { it.track }
                val distinctTracks = selectedTracks.distinctBy { it.mediaStoreId }
                val allFav = distinctTracks.isNotEmpty() && distinctTracks.all { it.mediaStoreId in favoriteIds }
                val selectedEntryIds = selectedEntries.map { it.entryId }.toSet()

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
                        onAddTracksToPlaylist(distinctTracks)
                        selection.clear()
                    },
                    onToggleFavorite = {
                        onSetFavorites(distinctTracks, !allFav)
                        selection.clear()
                    },
                    removeLabel = "Remove from playlist",
                    onRemoveFromContainer = {
                        viewModel.removeTracks(playlistId, selectedEntryIds)
                        selection.clear()
                    },
                    onDeleteFromDevice = {
                        onDeleteTracks(distinctTracks)
                        selection.clear()
                    },
                    modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()),
                )
            }

            if (showSortSheet) {
                TrackSortBottomSheet(
                    screen = SortScreen.PLAYLIST_DETAIL,
                    currentSort = uiState.detailSortSpec,
                    onSelectSort = viewModel::setDetailSortSpec,
                    onDismiss = { showSortSheet = false },
                )
            }

            if (showEditDialog) {
                EditPlaylistDialog(
                    playlist = playlist,
                    onLoadOrientedBitmap = viewModel::loadOrientedCoverBitmap,
                    onDismiss = { showEditDialog = false },
                    onConfirm = { name, desc, coverUpdate ->
                        showEditDialog = false
                        viewModel.updatePlaylist(playlist.id, name, desc, coverUpdate)
                    },
                )
            }

            if (showDeleteDialog) {
                DeletePlaylistDialog(
                    playlistName = playlist.name,
                    onDismiss = { showDeleteDialog = false },
                    onConfirm = {
                        showDeleteDialog = false
                        viewModel.deletePlaylist(playlist.id)
                        onNavigateBack()
                    },
                )
            }
        }
    }

    if (showAddTracksSheet) {
        AddTracksPickerSheet(
            allTracks = uiState.allTracks,
            onDismiss = { showAddTracksSheet = false },
            onAddTracks = { selected ->
                showAddTracksSheet = false
                viewModel.addTracksToPlaylist(playlistId, selected)
            },
        )
    }

    uiState.pendingMultiDuplicate?.let { pending ->
        if (pending.duplicateCount == 1 && pending.selectedTracks.size == 1) {
            SingleDuplicateDialog(
                trackTitle = pending.selectedTracks.first().title,
                onDismiss = viewModel::dismissMultiDuplicatePrompt,
                onAddAnyway = viewModel::confirmAddAllDuplicates,
            )
        } else {
            MultiDuplicateDialog(
                duplicateCount = pending.duplicateCount,
                totalCount = pending.selectedTracks.size,
                onDismiss = viewModel::dismissMultiDuplicatePrompt,
                onAddAll = viewModel::confirmAddAllDuplicates,
                onSkipDuplicates = viewModel::confirmSkipDuplicates,
            )
        }
    }
}

@Composable
private fun PlaylistTrackRow(
    entry: PlaylistTrackEntry,
    isCurrent: Boolean,
    isAvailable: Boolean,
    selectionMode: Boolean,
    isSelected: Boolean,
    showDragHandle: Boolean,
    dragTranslationY: Float,
    onTap: () -> Unit,
    onLongClick: () -> Unit,
    onRemove: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val track = entry.track

    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragDelta by rememberUpdatedState(onDragDelta)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)

    Surface(
        color = when {
            isSelected -> colors.accentContainer.copy(alpha = 0.35f)
            dragTranslationY != 0f -> colors.primarySurface
            else -> Color.Transparent
        },
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (dragTranslationY != 0f) 1f else 0f)
            .graphicsLayer { translationY = dragTranslationY },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .combinedClickable(
                    onClick = onTap,
                    onLongClick = onLongClick,
                )
                .padding(
                    start = spacing.screenHorizontal,
                    end = spacing.compact,
                    top = 6.dp,
                    bottom = 6.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.alpha(if (isAvailable) 1f else 0.45f)) {
                TrackThumbnail(
                    track = track,
                    size = 48.dp,
                    cornerShape = shapes.thumbnail,
                )
            }
            Spacer(modifier = Modifier.width(spacing.standard))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (isAvailable) 1f else 0.55f),
            ) {
                Text(
                    text = track.title,
                    style = typography.trackTitle,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isCurrent) colors.accent else colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isAvailable) {
                        "${track.artist} · ${track.album}"
                    } else {
                        "Unavailable · folder hidden"
                    },
                    style = typography.artistMetadata,
                    color = if (isAvailable) colors.secondaryText else colors.error,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selectionMode) {
                Box(
                    modifier = Modifier.size(spacing.minTouchTarget),
                    contentAlignment = Alignment.Center,
                ) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onTap() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.accent,
                            uncheckedColor = colors.secondaryText,
                            checkmarkColor = colors.onAccent,
                        ),
                    )
                }
            } else {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(spacing.minTouchTarget),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove ${track.title}",
                        tint = colors.secondaryText,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (showDragHandle) {
                    Box(
                        modifier = Modifier
                            .size(spacing.minTouchTarget)
                            .pointerInput(entry.entryId) {
                                detectDragGestures(
                                    onDragStart = { latestOnDragStart() },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        latestOnDragDelta(dragAmount.y)
                                    },
                                    onDragEnd = { latestOnDragEnd() },
                                    onDragCancel = { latestOnDragEnd() },
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragHandle,
                            contentDescription = "Reorder ${track.title}",
                            tint = colors.secondaryText,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddTracksPickerSheet(
    allTracks: List<Track>,
    onDismiss: () -> Unit,
    onAddTracks: (List<Track>) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    var query by remember { mutableStateOf("") }
    val selectedIds = remember { mutableStateListOf<Long>() }
    val filteredTracks = remember(allTracks, query) {
        TrackAndAlbumSorter.filterTracks(allTracks, TrackFilterState(), emptySet(), query)
    }

    VayuModalBottomSheet(
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = spacing.section),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Add tracks",
                    style = typography.sectionHeading,
                    color = colors.primaryText,
                )
                Button(
                    onClick = {
                        val selectedTracks = allTracks.filter { it.mediaStoreId in selectedIds }
                        onAddTracks(selectedTracks)
                    },
                    enabled = selectedIds.isNotEmpty(),
                    shape = shapes.smallButton,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                ) {
                    Text("Add (${selectedIds.size})")
                }
            }

            Spacer(modifier = Modifier.height(spacing.standard))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search tracks", style = typography.artistMetadata) },
                singleLine = true,
                shape = shapes.smallButton,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.divider,
                    focusedTextColor = colors.primaryText,
                    unfocusedTextColor = colors.primaryText,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal),
            )

            Spacer(modifier = Modifier.height(spacing.compact))

            if (filteredTracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (allTracks.isEmpty()) "No tracks in library" else "No matching tracks",
                        style = typography.body,
                        color = colors.secondaryText,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                ) {
                    items(
                        items = filteredTracks,
                        key = { it.mediaStoreId },
                        contentType = { "picker_track" },
                    ) { track ->
                        val isSelected = track.mediaStoreId in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable {
                                    if (isSelected) {
                                        selectedIds.remove(track.mediaStoreId)
                                    } else {
                                        selectedIds.add(track.mediaStoreId)
                                    }
                                }
                                .padding(horizontal = spacing.screenHorizontal, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        if (!isSelected) selectedIds.add(track.mediaStoreId)
                                    } else {
                                        selectedIds.remove(track.mediaStoreId)
                                    }
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = colors.accent,
                                    checkmarkColor = colors.onAccent,
                                ),
                            )
                            Spacer(modifier = Modifier.width(spacing.compact))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = typography.trackTitle,
                                    color = colors.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${track.artist} · ${track.album}",
                                    style = typography.artistMetadata,
                                    color = colors.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeletePlaylistDialog(
    playlistName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.primarySurface,
        title = {
            Text(
                text = "Delete \"$playlistName\"?",
                style = typography.sectionHeading,
                color = colors.primaryText,
            )
        },
        text = {
            Text(
                text = "This removes the playlist from Vayu. Your audio files stay untouched.",
                style = typography.body,
                color = colors.secondaryText,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = colors.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.secondaryText)
            }
        },
    )
}
