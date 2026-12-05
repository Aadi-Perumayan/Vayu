package com.example.vayu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.LocalIndication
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.Track
import com.example.vayu.ui.components.ActiveFiltersBannerPill
import com.example.vayu.ui.components.EmptyFilteredLibraryContent
import com.example.vayu.ui.components.LibraryCircleIconButton
import com.example.vayu.ui.components.LibraryFilterIndicator
import com.example.vayu.ui.components.LibraryToolRow
import com.example.vayu.ui.components.SelectionActionBar
import com.example.vayu.ui.components.SelectionTopBar
import com.example.vayu.ui.components.TrackFilterBottomSheet
import com.example.vayu.ui.components.TrackRow
import com.example.vayu.ui.components.TrackSortBottomSheet
import com.example.vayu.ui.components.VayuSearchPill
import com.example.vayu.ui.components.formatActiveFiltersSummary
import com.example.vayu.ui.components.rememberTrackSelectionState

@Composable
fun TracksScreen(
    contentPadding: PaddingValues,
    favoriteIds: Set<Long>,
    onOpenTrackOptions: (Track, List<Track>) -> Unit,
    onOpenLibrarySettings: () -> Unit,
    onAddTracksToPlaylist: (List<Track>) -> Unit,
    onSetFavorites: (List<Track>, Boolean) -> Unit,
    onDeleteTracks: (List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TracksViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    var headerMenuExpanded by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val selection = rememberTrackSelectionState()
    val displayedTracks = uiState.displayedTracks
    val validIds = remember(displayedTracks) {
        displayedTracks.map { it.mediaStoreId }.toSet()
    }
    LaunchedEffect(validIds) {
        selection.retainValid(validIds)
    }

    BackHandler(enabled = selection.isActive) {
        selection.clear()
    }

    val listState = rememberLazyListState()
    val selectionActive = selection.isActive
    val activeTrackId = uiState.activeTrackId
    val activeFilterSummary = remember(uiState.filterState) {
        formatActiveFiltersSummary(uiState.filterState)
    }
    val hasTracks = displayedTracks.isNotEmpty()
    val isFilterActive = uiState.filterState.isActive
    val activeFilterCount = uiState.filterState.activeCount
    val isScanning = uiState.syncState.isScanning

    val onPlayAll = remember(viewModel) { { viewModel.playTrackAt(0) } }
    val onShuffleAll = remember(viewModel) { viewModel::shuffleAll }
    val onScanLibrary = remember(viewModel) { viewModel::scanLibrary }
    val onShowAllMusic = remember(viewModel) { viewModel::showAllMusic }
    val onSearchQueryChanged = remember(viewModel) { viewModel::onSearchQueryChanged }
    val onClearSearch = remember(viewModel) { viewModel::clearSearch }
    val onClearAllFilters = remember(viewModel) { viewModel::clearAllFilters }
    val onPlayTrackAt = remember(viewModel) { viewModel::playTrackAt }
    val onToggleSelected = remember(selection) { selection::toggle }
    val onEnterSelection = remember(selection) { selection::enter }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        if (selectionActive) {
            SelectionTopBar(
                selectedCount = selection.count,
                allSelected = hasTracks && displayedTracks.all { selection.isSelected(it.mediaStoreId) },
                onExitSelection = { selection.clear() },
                onToggleSelectAll = {
                    selection.toggleSelectAll(displayedTracks.map { it.mediaStoreId })
                },
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                top = if (selectionActive) spacing.compact else spacing.component,
                bottom = if (selectionActive) {
                    spacing.component
                } else {
                    contentPadding.calculateBottomPadding() + spacing.component
                },
            ),
        ) {
            if (!selectionActive) {
                item(key = "tracks_header", contentType = "header") {
                    TracksHeader(
                        displayedCount = displayedTracks.size,
                        canShuffleAll = hasTracks,
                        isScanning = isScanning,
                        headerMenuExpanded = headerMenuExpanded,
                        onOpenHeaderMenu = { headerMenuExpanded = true },
                        onDismissHeaderMenu = { headerMenuExpanded = false },
                        onShuffleAll = onShuffleAll,
                        onScanLibrary = onScanLibrary,
                    )
                    Spacer(modifier = Modifier.height(spacing.standard))
                }

                item(key = "tracks_tool_row", contentType = "tool_row") {
                    LibraryToolRow(
                        isPlaying = false,
                        isFilterActive = isFilterActive,
                        activeFilterCount = activeFilterCount,
                        onTogglePlayPause = onPlayAll,
                        onOpenSort = { showSortSheet = true },
                        onOpenFilters = { showFilterSheet = true },
                        playEnabled = hasTracks,
                        onShuffle = onShuffleAll,
                        shuffleEnabled = hasTracks,
                        modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                    )
                    Spacer(modifier = Modifier.height(spacing.standard))
                }

                item(key = "tracks_search_pill", contentType = "search_pill") {
                    VayuSearchPill(
                        query = uiState.searchQuery,
                        onQueryChange = onSearchQueryChanged,
                        onClear = onClearSearch,
                        placeholder = "Find a song by title or artist",
                        contentDescription = "Find a song by title or artist",
                        modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                    )
                    Spacer(modifier = Modifier.height(spacing.standard))
                }

                if (activeFilterSummary.isNotBlank()) {
                    item(key = "tracks_active_filters", contentType = "active_filters") {
                        ActiveFiltersBannerPill(
                            summary = activeFilterSummary,
                            onClear = onClearAllFilters,
                            onClick = { showFilterSheet = true },
                            modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                        )
                        Spacer(modifier = Modifier.height(spacing.compact))
                    }
                }
            }

            if (uiState.bannerState.shouldShow) {
                item(key = "tracks_library_scope_banner", contentType = "scope_banner") {
                    LibraryFilterIndicator(
                        bannerState = uiState.bannerState,
                        onClick = onOpenLibrarySettings,
                    )
                    Spacer(modifier = Modifier.height(spacing.compact))
                }
            }

            if (isScanning && uiState.totalVisibleTracks > 0) {
                item(key = "tracks_scanning_bar", contentType = "scanning_bar") {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenHorizontal)
                            .height(2.dp),
                        color = colors.accent,
                        trackColor = colors.divider,
                    )
                    Spacer(modifier = Modifier.height(spacing.compact))
                }
            }

            val error = uiState.syncState.errorMessage
            if (error != null) {
                item(key = "tracks_error", contentType = "error") {
                    VayuColorText(
                        text = error,
                        style = typography.artistMetadata,
                        color = { colors.error },
                        modifier = Modifier.padding(
                            horizontal = spacing.screenHorizontal,
                            vertical = spacing.compact,
                        ),
                    )
                }
            }

            when {
                uiState.totalVisibleTracks == 0 -> {
                    if (uiState.bannerState.scopeConfig.isFilterActive && !isScanning) {
                        item(key = "tracks_empty_scoped", contentType = "empty_state") {
                            EmptyFilteredLibraryContent(
                                scopeConfig = uiState.bannerState.scopeConfig,
                                onChangeFolders = onOpenLibrarySettings,
                                onShowAllMusic = onShowAllMusic,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = spacing.section),
                            )
                        }
                    } else if (isScanning) {
                        item(key = "tracks_loading", contentType = "loading_state") {
                            TracksLoadingSkeletonContent()
                        }
                    } else {
                        item(key = "tracks_empty", contentType = "empty_state") {
                            TracksEmptyLibraryContent(onScanClick = onScanLibrary)
                        }
                    }
                }
                displayedTracks.isEmpty() && (uiState.searchQuery.isNotBlank() || isFilterActive) -> {
                    item(key = "tracks_no_results", contentType = "empty_state") {
                        TracksNoMatchingContent()
                    }
                }
                else -> {
                    itemsIndexed(
                        items = displayedTracks,
                        key = { _, track -> track.mediaStoreId },
                        contentType = { _, _ -> "track" },
                    ) { index, track ->
                        val isCurrentTrack = track.mediaStoreId == activeTrackId
                        val isSelected = selectionActive && selection.isSelected(track.mediaStoreId)
                        val onRowClick = remember(track.mediaStoreId, index, selectionActive) {
                            {
                                if (selectionActive) {
                                    onToggleSelected(track.mediaStoreId)
                                } else {
                                    onPlayTrackAt(index)
                                }
                            }
                        }
                        val onRowLongClick = remember(track.mediaStoreId) {
                            { onEnterSelection(track.mediaStoreId) }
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
            }
        }

        if (selectionActive) {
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

    if (showSortSheet) {
        TrackSortBottomSheet(
            screen = SortScreen.TRACKS,
            currentSort = uiState.sortSpec,
            onSelectSort = viewModel::setSortSpec,
            onDismiss = { showSortSheet = false },
        )
    }

    if (showFilterSheet) {
        TrackFilterBottomSheet(
            filterState = uiState.filterState,
            availableGenres = uiState.availableGenres,
            availableFolders = uiState.availableFolders,
            onToggleFormat = viewModel::toggleFormatFilter,
            onToggleGenre = viewModel::toggleGenreFilter,
            onToggleFolder = viewModel::toggleFolderFilter,
            onSetFavoritesOnly = viewModel::setFavoritesOnly,
            onSetLosslessOnly = viewModel::setLosslessOnly,
            onClearAll = onClearAllFilters,
            onDismiss = { showFilterSheet = false },
        )
    }
}

@Composable
private fun TracksHeader(
    displayedCount: Int,
    canShuffleAll: Boolean,
    isScanning: Boolean,
    headerMenuExpanded: Boolean,
    onOpenHeaderMenu: () -> Unit,
    onDismissHeaderMenu: () -> Unit,
    onShuffleAll: () -> Unit,
    onScanLibrary: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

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
    val countSuffix = if (displayedCount == 1) "track" else "tracks"
    val subtitleText = "On device · $displayedCount $countSuffix"
    val subtitleAnnouncement = "On device, $displayedCount $countSuffix"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .padding(horizontal = spacing.screenHorizontal),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.standard),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            VayuColorText(
                text = "Tracks",
                style = titleStyle,
                color = { colors.primaryText },
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(2.dp))
            VayuColorText(
                text = subtitleText,
                style = subtitleStyle,
                color = { colors.secondaryText },
                modifier = Modifier.semantics {
                    contentDescription = subtitleAnnouncement
                    liveRegion = LiveRegionMode.Polite
                },
            )
        }

        Box {
            LibraryCircleIconButton(
                icon = VayuIcons.More,
                contentDescription = "More track options",
                onClick = onOpenHeaderMenu,
            )

            DropdownMenu(
                expanded = headerMenuExpanded,
                onDismissRequest = onDismissHeaderMenu,
                containerColor = colors.primarySurface,
            ) {
                if (canShuffleAll) {
                    DropdownMenuItem(
                        text = { Text("Shuffle all", color = colors.primaryText) },
                        onClick = {
                            onDismissHeaderMenu()
                            onShuffleAll()
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text("Scan library", color = colors.primaryText) },
                    enabled = !isScanning,
                    onClick = {
                        onDismissHeaderMenu()
                        onScanLibrary()
                    },
                )
            }
        }
    }
}

@Composable
private fun TracksLoadingSkeletonContent() {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.component,
            ),
        verticalArrangement = Arrangement.spacedBy(spacing.standard),
    ) {
        VayuColorText(
            text = "Scanning library…",
            style = typography.body,
            color = { colors.secondaryText },
        )
        repeat(4) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(CircleShape)
                    .drawBehind {
                        drawRect(colors.selectedFill)
                    },
            )
        }
    }
}

@Composable
private fun TracksEmptyLibraryContent(
    onScanClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.largeSection,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VayuTintedIcon(
            imageVector = VayuIcons.Tracks,
            contentDescription = null,
            tint = { colors.secondaryText },
            modifier = Modifier.size(40.dp),
        )
        Spacer(modifier = Modifier.height(spacing.component))
        VayuColorText(
            text = "Nothing here yet",
            style = typography.sectionHeading,
            color = { colors.primaryText },
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(spacing.compact))
        VayuColorText(
            text = "Music added to your device will appear here.",
            style = typography.body,
            color = { colors.secondaryText },
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(spacing.section))
        Box(
            modifier = Modifier
                .heightIn(min = spacing.minTouchTarget)
                .pressScale(interactionSource)
                .clip(CircleShape)
                .drawBehind {
                    drawRect(colors.glassSurface)
                    drawRect(colors.selectedFill)
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = indication,
                    role = Role.Button,
                    onClick = onScanClick,
                )
                .padding(horizontal = spacing.section, vertical = spacing.standard),
            contentAlignment = Alignment.Center,
        ) {
            VayuColorText(
                text = "Scan library",
                style = typography.trackTitle,
                fontWeight = FontWeight.Bold,
                color = { colors.accentText },
            )
        }
    }
}

@Composable
private fun TracksNoMatchingContent() {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.largeSection,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VayuTintedIcon(
            imageVector = VayuIcons.Tracks,
            contentDescription = null,
            tint = { colors.secondaryText },
            modifier = Modifier.size(40.dp),
        )
        Spacer(modifier = Modifier.height(spacing.component))
        VayuColorText(
            text = "No matching tracks",
            style = typography.sectionHeading,
            color = { colors.primaryText },
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(spacing.compact))
        VayuColorText(
            text = "Try another search or clear your filters.",
            style = typography.body,
            color = { colors.secondaryText },
            textAlign = TextAlign.Center,
        )
    }
}
