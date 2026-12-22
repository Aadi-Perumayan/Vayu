package com.example.vayu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.LocalVayuDockOverlayMetrics
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.verticalEdgeFade
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.Track
import com.example.vayu.ui.components.EmptyFilteredLibraryContent
import com.example.vayu.ui.components.FolderRow
import com.example.vayu.ui.components.LibraryCircleIconButton
import com.example.vayu.ui.components.LibraryEmptyContent
import com.example.vayu.ui.components.LibraryFilterIndicator
import com.example.vayu.ui.components.LibraryLoadingSkeletonContent
import com.example.vayu.ui.components.LibraryNoMatchingContent
import com.example.vayu.ui.components.LibraryPlayPausePill
import com.example.vayu.ui.components.LibraryShufflePill
import com.example.vayu.ui.components.SelectionActionBar
import com.example.vayu.ui.components.SelectionTopBar
import com.example.vayu.ui.components.TrackRow
import com.example.vayu.ui.components.TrackSortBottomSheet
import com.example.vayu.ui.components.VayuSearchPill
import com.example.vayu.ui.components.rememberTrackSelectionState
import kotlin.math.max

@Composable
fun FoldersScreen(
    contentPadding: PaddingValues,
    onNavigateBack: () -> Unit,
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
    val dockOverlayMetrics = LocalVayuDockOverlayMetrics.current
    val listState = rememberLazyListState()

    val titleStyle = remember(typography.screenTitle) {
        typography.screenTitle.copy(
            fontSize = 32.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.05).em,
        )
    }
    val subtitleStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }
    val countLabel = when {
        uiState.syncState.isScanning && uiState.allTracks.isEmpty() -> "Scanning library…"
        contents.subfolders.isNotEmpty() -> {
            val suffix = if (contents.subfolders.size == 1) "folder" else "folders"
            "${contents.subfolders.size} $suffix"
        }
        else -> {
            val suffix = if (contents.directTracks.size == 1) "track" else "tracks"
            "${contents.directTracks.size} $suffix"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp)
                .padding(
                    start = spacing.screenHorizontal,
                    end = spacing.screenHorizontal,
                    top = spacing.compact,
                    bottom = spacing.compact,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.standard),
        ) {
            LibraryCircleIconButton(
                icon = VayuIcons.Back,
                contentDescription = "Back",
                onClick = onNavigateBack,
            )
            Column(modifier = Modifier.weight(1f)) {
                VayuColorText(
                    text = "Folders",
                    style = titleStyle,
                    color = { colors.primaryText },
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(modifier = Modifier.height(2.dp))
                VayuColorText(
                    text = countLabel,
                    style = subtitleStyle,
                    color = { colors.secondaryText },
                    modifier = Modifier.semantics {
                        liveRegion = LiveRegionMode.Polite
                    },
                )
            }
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
            } else if (uiState.syncState.isScanning) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = contentPadding.calculateBottomPadding()),
                ) {
                    LibraryLoadingSkeletonContent()
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = maxHeight)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = contentPadding.calculateBottomPadding()),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        LibraryEmptyContent(onScanClick = viewModel::scanLibrary)
                    }
                }
            }
        } else {
            val activeTrackId = uiState.activeTrackId
            val directTracks = contents.directTracks
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalEdgeFade(
                        listState = listState,
                        bottomEdgeInsetPx = { dockOverlayMetrics.bottomLineInsetPx(isTabScreen = false) },
                        enableBottomFade = false,
                    ),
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
                    val onFolderClick = remember(folder.path, onOpenFolder) {
                        { onOpenFolder(folder.path) }
                    }
                    FolderRow(
                        folder = folder,
                        onClick = onFolderClick,
                    )
                }

                itemsIndexed(
                    items = directTracks,
                    key = { _, track -> "root_track_${track.mediaStoreId}" },
                    contentType = { _, _ -> "track" },
                ) { index, track ->
                    val onTrackClick = remember(directTracks, index, viewModel) {
                        { viewModel.playTracks(directTracks, index) }
                    }
                    val onTrackMoreClick = remember(track, directTracks, onOpenTrackOptions) {
                        { onOpenTrackOptions(track, directTracks) }
                    }
                    TrackRow(
                        track = track,
                        isCurrentTrack = track.mediaStoreId == activeTrackId,
                        onClick = onTrackClick,
                        onMoreClick = onTrackMoreClick,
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
    val motion = VayuThemeTokens.motion
    val isLargeFontScale = LocalDensity.current.fontScale >= FOLDERS_LARGE_FONT_SCALE_THRESHOLD
    val listState = rememberLazyListState()

    val detailTitleStyle = remember(typography.sectionHeading) {
        typography.sectionHeading.copy(
            fontSize = 20.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val detailSubtitleStyle = remember(typography.supportingLabel) {
        typography.supportingLabel.copy(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Normal,
        )
    }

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
                    .heightIn(min = 76.dp)
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.compact),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.compact),
            ) {
                LibraryCircleIconButton(
                    icon = VayuIcons.Back,
                    contentDescription = "Back",
                    onClick = onNavigateBack,
                )
                Column(modifier = Modifier.weight(1f)) {
                    VayuColorText(
                        text = contents.displayName,
                        style = detailTitleStyle,
                        color = { colors.primaryText },
                        maxLines = if (isLargeFontScale) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    VayuColorText(
                        text = contents.currentPath.ifBlank { "Device root" },
                        style = detailSubtitleStyle,
                        color = { colors.secondaryText },
                        maxLines = if (isLargeFontScale) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                LibraryCircleIconButton(
                    icon = VayuIcons.Sort,
                    contentDescription = "Sort folder tracks",
                    onClick = { showSortSheet = true },
                )
                LibraryCircleIconButton(
                    icon = if (uiState.isSearchExpanded) VayuIcons.Close else VayuIcons.Search,
                    contentDescription = if (uiState.isSearchExpanded) "Close folder search" else "Search in folder",
                    isHighlighted = uiState.isSearchExpanded,
                    onClick = { viewModel.setSearchExpanded(!uiState.isSearchExpanded) },
                )
            }
        }

        AnimatedVisibility(
            visible = uiState.isSearchExpanded && !selection.isActive,
            enter = if (motion.reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
            exit = if (motion.reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
        ) {
            VayuSearchPill(
                query = uiState.searchQuery,
                onQueryChange = viewModel::onSearchQueryChanged,
                onClear = viewModel::clearSearch,
                placeholder = "Search in ${contents.displayName}",
                contentDescription = "Search in ${contents.displayName}",
                focusRequester = searchFocusRequester,
                modifier = Modifier.padding(horizontal = spacing.screenHorizontal, vertical = spacing.compact),
            )
        }

        if (contents.allTracksRecursive.isEmpty()) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = maxHeight)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = contentPadding.calculateBottomPadding()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (isSearching) {
                        LibraryNoMatchingContent(
                            title = "No matches for \"${uiState.searchQuery}\" in this folder",
                            subtitle = "Try another search term.",
                            icon = VayuIcons.Folders,
                        )
                        FolderSecondaryPillButton(
                            label = "Clear search",
                            onClick = viewModel::clearSearch,
                            modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                        )
                    } else {
                        LibraryNoMatchingContent(
                            title = "No audio files in this folder",
                            subtitle = "Audio files in this folder will appear here.",
                            icon = VayuIcons.Folders,
                        )
                    }
                }
            }
        } else {
            val activeTrackId = uiState.activeTrackId
            val selectionActive = selection.isActive
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    top = spacing.compact,
                    bottom = if (selectionActive) spacing.component else contentPadding.calculateBottomPadding() + spacing.component,
                ),
            ) {
                if (!selectionActive) {
                    item(key = "folder_actions", contentType = "folder_actions") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.compact),
                            verticalArrangement = Arrangement.spacedBy(spacing.compact),
                        ) {
                            if (isLargeFontScale) {
                                LibraryPlayPausePill(
                                    isPlaying = false,
                                    playLabel = "Play all",
                                    onClick = { viewModel.playTracks(contents.allTracksRecursive, 0) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                LibraryShufflePill(
                                    onClick = { viewModel.shuffleTracks(contents.allTracksRecursive) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.standard),
                                ) {
                                    LibraryPlayPausePill(
                                        isPlaying = false,
                                        playLabel = "Play all",
                                        onClick = { viewModel.playTracks(contents.allTracksRecursive, 0) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    LibraryShufflePill(
                                        onClick = { viewModel.shuffleTracks(contents.allTracksRecursive) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            FolderSecondaryPillButton(
                                label = "Add folder to queue",
                                icon = VayuIcons.Queue,
                                onClick = { viewModel.addTracksToQueue(contents.allTracksRecursive) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Spacer(modifier = Modifier.height(spacing.compact))
                    }

                    if (!isSearching) {
                        items(
                            items = contents.subfolders,
                            key = { "subfolder_${it.path}" },
                            contentType = { "folder" },
                        ) { folder ->
                            val onSubfolderClick = remember(folder.path, onOpenFolder) {
                                { onOpenFolder(folder.path) }
                            }
                            FolderRow(
                                folder = folder,
                                onClick = onSubfolderClick,
                            )
                        }
                    }
                }

                itemsIndexed(
                    items = displayedTracks,
                    key = { _, track -> "folder_track_${track.mediaStoreId}" },
                    contentType = { _, _ -> "track" },
                ) { index, track ->
                    val isCurrentTrack = track.mediaStoreId == activeTrackId
                    val isSelected = selectionActive && selection.isSelected(track.mediaStoreId)
                    val onRowClick = remember(track.mediaStoreId, displayedTracks, index, selectionActive, viewModel) {
                        {
                            if (selectionActive) {
                                selection.toggle(track.mediaStoreId)
                            } else {
                                viewModel.playTracks(displayedTracks, index)
                            }
                        }
                    }
                    val onRowLongClick = remember(track.mediaStoreId, selection) {
                        { selection.enter(track.mediaStoreId) }
                    }
                    val onRowMoreClick = remember(track, displayedTracks, onOpenTrackOptions) {
                        { onOpenTrackOptions(track, displayedTracks) }
                    }
                    TrackRow(
                        track = track,
                        isCurrentTrack = isCurrentTrack,
                        selectionMode = selectionActive,
                        isSelected = isSelected,
                        onClick = onRowClick,
                        onLongClick = onRowLongClick,
                        onMoreClick = onRowMoreClick,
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
private fun FolderSecondaryPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion
    val isLargeFontScale = LocalDensity.current.fontScale >= FOLDERS_LARGE_FONT_SCALE_THRESHOLD
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val labelStyle = remember(typography.trackTitle) {
        typography.trackTitle.copy(
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
        )
    }

    Row(
        modifier = modifier
            .heightIn(min = spacing.minTouchTarget)
            .pressScale(interactionSource)
            .clip(CircleShape)
            .drawWithCache {
                val strokePx = max(1f, 1.dp.toPx())
                val halfStroke = strokePx * 0.5f
                val radius = (minOf(size.width, size.height) - strokePx) * 0.5f
                val corner = CornerRadius(radius.coerceAtLeast(0f), radius.coerceAtLeast(0f))
                val topLeft = Offset(halfStroke, halfStroke)
                val borderSize = Size(
                    width = (size.width - strokePx).coerceAtLeast(0f),
                    height = (size.height - strokePx).coerceAtLeast(0f),
                )
                val stroke = Stroke(width = strokePx)
                onDrawBehind {
                    drawRect(colors.glassSurface)
                    drawRoundRect(
                        color = colors.border,
                        topLeft = topLeft,
                        size = borderSize,
                        cornerRadius = corner,
                        style = stroke,
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            VayuTintedIcon(
                imageVector = icon,
                contentDescription = null,
                tint = { colors.accentText },
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(spacing.compact))
        }
        VayuColorText(
            text = label,
            style = labelStyle,
            color = { colors.primaryText },
            maxLines = if (isLargeFontScale) 2 else 1,
            softWrap = isLargeFontScale,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val FOLDERS_LARGE_FONT_SCALE_THRESHOLD = 1.5f
