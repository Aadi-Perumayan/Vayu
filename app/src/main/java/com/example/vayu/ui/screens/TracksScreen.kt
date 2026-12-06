package com.example.vayu.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.LocalVayuDockOverlayMetrics
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.verticalEdgeFade
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.Track
import com.example.vayu.ui.components.ALPHABET_STRIP_END_INSET
import com.example.vayu.ui.components.ALPHABET_STRIP_ROW_EXTRA_END_PADDING
import com.example.vayu.ui.components.ActiveFiltersBannerPill
import com.example.vayu.ui.components.AlphabetScrollStrip
import com.example.vayu.ui.components.EmptyFilteredLibraryContent
import com.example.vayu.ui.components.LibraryCircleIconButton
import com.example.vayu.ui.components.LibraryEmptyContent
import com.example.vayu.ui.components.LibraryFilterIndicator
import com.example.vayu.ui.components.LibraryLoadingSkeletonContent
import com.example.vayu.ui.components.LibraryNoMatchingContent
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
    val dockOverlayMetrics = LocalVayuDockOverlayMetrics.current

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
    val density = LocalDensity.current
    val selectionActive = selection.isActive
    val activeTrackId = uiState.activeTrackId
    val activeFilterSummary = remember(uiState.filterState) {
        formatActiveFiltersSummary(uiState.filterState)
    }
    val hasTracks = displayedTracks.isNotEmpty()
    val isFilterActive = uiState.filterState.isActive
    val activeFilterCount = uiState.filterState.activeCount
    val isScanning = uiState.syncState.isScanning
    val showAlphabetStrip = uiState.alphabetIndex.isAvailable
    val stripExtraEndPadding = if (showAlphabetStrip) ALPHABET_STRIP_ROW_EXTRA_END_PADDING else 0.dp

    var headerHeightPx by remember { mutableIntStateOf(0) }
    var toolRowHeightPx by remember { mutableIntStateOf(0) }

    val hasActiveFilterBanner = !selectionActive && activeFilterSummary.isNotBlank()
    val hasScopeBanner = uiState.bannerState.shouldShow
    val hasScanningBar = isScanning && uiState.totalVisibleTracks > 0
    val hasErrorBanner = uiState.syncState.errorMessage != null
    val headerItemCount =
        (if (!selectionActive) 3 + (if (hasActiveFilterBanner) 1 else 0) else 0) +
            (if (hasScopeBanner) 1 else 0) +
            (if (hasScanningBar) 1 else 0) +
            (if (hasErrorBanner) 1 else 0)

    val stripTopPadding = if (selectionActive) {
        spacing.compact
    } else if (headerHeightPx > 0 && toolRowHeightPx > 0) {
        spacing.component + with(density) { (headerHeightPx + toolRowHeightPx).toDp() }
    } else {
        164.dp
    }
    val stripBottomPadding = if (selectionActive) {
        spacing.compact
    } else {
        contentPadding.calculateBottomPadding() + spacing.compact
    }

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

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalEdgeFade(
                        listState = listState,
                        bottomEdgeInsetPx = {
                            if (selectionActive) 0f else dockOverlayMetrics.bottomLineInsetPx(isTabScreen = true)
                        },
                    ),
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
                        Column(
                            modifier = Modifier.onSizeChanged { headerHeightPx = it.height },
                        ) {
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
                    }

                    item(key = "tracks_tool_row", contentType = "tool_row") {
                        Column(
                            modifier = Modifier.onSizeChanged { toolRowHeightPx = it.height },
                        ) {
                            LibraryToolRow(
                                isFilterActive = isFilterActive,
                                activeFilterCount = activeFilterCount,
                                onOpenSort = { showSortSheet = true },
                                onOpenFilters = { showFilterSheet = true },
                                onShuffle = onShuffleAll,
                                shuffleEnabled = hasTracks,
                                modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                            )
                            Spacer(modifier = Modifier.height(spacing.standard))
                        }
                    }

                    item(key = "tracks_search_pill", contentType = "search_pill") {
                        VayuSearchPill(
                            query = uiState.searchQuery,
                            onQueryChange = onSearchQueryChanged,
                            onClear = onClearSearch,
                            placeholder = "Find a song by title or artist",
                            contentDescription = "Find a song by title or artist",
                            modifier = Modifier.padding(
                                start = spacing.screenHorizontal,
                                end = spacing.screenHorizontal + stripExtraEndPadding,
                            ),
                        )
                        Spacer(modifier = Modifier.height(spacing.standard))
                    }

                    if (activeFilterSummary.isNotBlank()) {
                        item(key = "tracks_active_filters", contentType = "active_filters") {
                            ActiveFiltersBannerPill(
                                summary = activeFilterSummary,
                                onClear = onClearAllFilters,
                                onClick = { showFilterSheet = true },
                                modifier = Modifier.padding(
                                    start = spacing.screenHorizontal,
                                    end = spacing.screenHorizontal + stripExtraEndPadding,
                                ),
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
                            modifier = Modifier.padding(end = stripExtraEndPadding),
                        )
                        Spacer(modifier = Modifier.height(spacing.compact))
                    }
                }

                if (isScanning && uiState.totalVisibleTracks > 0) {
                    item(key = "tracks_scanning_bar", contentType = "scanning_bar") {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = spacing.screenHorizontal,
                                    end = spacing.screenHorizontal + stripExtraEndPadding,
                                )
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
                                start = spacing.screenHorizontal,
                                end = spacing.screenHorizontal + stripExtraEndPadding,
                                top = spacing.compact,
                                bottom = spacing.compact,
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
                                LibraryLoadingSkeletonContent()
                            }
                        } else {
                            item(key = "tracks_empty", contentType = "empty_state") {
                                LibraryEmptyContent(onScanClick = onScanLibrary)
                            }
                        }
                    }
                    displayedTracks.isEmpty() && (uiState.searchQuery.isNotBlank() || isFilterActive) -> {
                        item(key = "tracks_no_results", contentType = "empty_state") {
                            LibraryNoMatchingContent()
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
                                modifier = Modifier.padding(end = stripExtraEndPadding),
                            )
                        }
                    }
                }
            }

            if (showAlphabetStrip) {
                AlphabetScrollStrip(
                    alphabetIndex = uiState.alphabetIndex,
                    listState = listState,
                    headerItemCount = headerItemCount,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(
                            top = stripTopPadding,
                            bottom = stripBottomPadding,
                            end = ALPHABET_STRIP_END_INSET,
                        ),
                )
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
