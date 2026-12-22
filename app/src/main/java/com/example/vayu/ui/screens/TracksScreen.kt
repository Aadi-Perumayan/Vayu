package com.example.vayu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.GlassStyle
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.LocalVayuDockOverlayMetrics
import com.example.vayu.core.designsystem.SurfaceRole
import com.example.vayu.core.designsystem.VayuBackdropSource
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuGlassSpec
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.computeTopPillGlassAlpha
import com.example.vayu.core.designsystem.glass
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.rememberVayuBackdropSource
import com.example.vayu.core.designsystem.resolveBottomPillGlassAlpha
import com.example.vayu.core.designsystem.resolveTopPillRestGlassAlpha
import com.example.vayu.core.designsystem.vayuBackdropSource
import com.example.vayu.core.designsystem.vayuSurface
import com.example.vayu.core.designsystem.verticalEdgeFade
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.Track
import com.example.vayu.ui.components.ALPHABET_STRIP_END_INSET
import com.example.vayu.ui.components.ALPHABET_STRIP_ROW_EXTRA_END_PADDING
import com.example.vayu.ui.components.ActiveFiltersBannerPill
import com.example.vayu.ui.components.AlphabetScrollStrip
import com.example.vayu.ui.components.EmptyFilteredLibraryContent
import com.example.vayu.ui.components.FloatingPillsRow
import com.example.vayu.ui.components.JUMP_PRIORITY_TAB
import com.example.vayu.ui.components.LibraryCircleIconButton
import com.example.vayu.ui.components.LibraryEmptyContent
import com.example.vayu.ui.components.LibraryFilterIndicator
import com.example.vayu.ui.components.LibraryLoadingSkeletonContent
import com.example.vayu.ui.components.LibraryNoMatchingContent
import com.example.vayu.ui.components.RegisterJumpToCurrentTrackTarget
import com.example.vayu.ui.components.SelectionActionBar
import com.example.vayu.ui.components.SelectionTopBar
import com.example.vayu.ui.components.TrackFilterBottomSheet
import com.example.vayu.ui.components.TrackRow
import com.example.vayu.ui.components.TrackSortBottomSheet
import com.example.vayu.ui.components.formatActiveFiltersSummary
import com.example.vayu.ui.components.rememberCollapsingHeaderConnection
import com.example.vayu.ui.components.rememberCollapsingHeaderState
import com.example.vayu.ui.components.rememberTrackSelectionState
import kotlin.math.max

@Composable
fun TracksScreen(
    contentPadding: PaddingValues,
    favoriteIds: Set<Long>,
    onOpenTrackOptions: (Track, List<Track>) -> Unit,
    onOpenLibrarySettings: () -> Unit,
    onOpenFolders: () -> Unit,
    onAddTracksToPlaylist: (List<Track>) -> Unit,
    onSetFavorites: (List<Track>, Boolean) -> Unit,
    onDeleteTracks: (List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    isFrontScreen: Boolean = true,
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
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current
    val headerState = rememberCollapsingHeaderState()
    val headerConnection = rememberCollapsingHeaderConnection(
        headerState = headerState,
        enabled = !selection.isActive,
        topScrollOffsetPx = {
            if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset else null
        },
    )
    var headerHeightPx by remember { mutableIntStateOf(0) }
    var pillsHeightPx by remember { mutableIntStateOf(0) }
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

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val searchFieldFocusRequester = remember { FocusRequester() }
    val searchButtonFocusRequester = remember { FocusRequester() }
    var wasSearchExpanded by remember { mutableStateOf(uiState.isSearchExpanded) }

    LaunchedEffect(uiState.isSearchExpanded) {
        if (uiState.isSearchExpanded) {
            searchFieldFocusRequester.requestFocus()
            keyboardController?.show()
        } else if (wasSearchExpanded) {
            keyboardController?.hide()
            focusManager.clearFocus()
            searchButtonFocusRequester.requestFocus()
        }
        wasSearchExpanded = uiState.isSearchExpanded
    }

    BackHandler(enabled = !selectionActive && uiState.isSearchExpanded) {
        viewModel.setSearchExpanded(false)
    }

    val hasActiveFilterBanner = !selectionActive && activeFilterSummary.isNotBlank()
    val hasScopeBanner = uiState.bannerState.shouldShow
    val hasScanningBar = isScanning && uiState.totalVisibleTracks > 0
    val hasErrorBanner = uiState.syncState.errorMessage != null
    val headerItemCount =
        (if (hasActiveFilterBanner) 1 else 0) +
            (if (hasScopeBanner) 1 else 0) +
            (if (hasScanningBar) 1 else 0) +
            (if (hasErrorBanner) 1 else 0)

    val stripTopPadding = spacing.compact
    val stripBottomPadding = if (selectionActive) {
        spacing.compact
    } else {
        contentPadding.calculateBottomPadding() + spacing.compact
    }

    val onShuffleAll = remember(viewModel) { viewModel::shuffleAll }
    val onScanLibrary = remember(viewModel) { viewModel::scanLibrary }
    val onShowAllMusic = remember(viewModel) { viewModel::showAllMusic }
    val onSearchQueryChanged = remember(viewModel) { viewModel::onSearchQueryChanged }
    val onClearAllFilters = remember(viewModel) { viewModel::clearAllFilters }
    val onPlayTrackAt = remember(viewModel) { viewModel::playTrackAt }
    val onToggleSelected = remember(selection) { selection::toggle }
    val onEnterSelection = remember(selection) { selection::enter }
    val currentTrackLazyIndex = remember(displayedTracks, activeTrackId, headerItemCount) {
        activeTrackId?.let { id ->
            val idx = displayedTracks.indexOfFirst { it.mediaStoreId == id }
            if (idx >= 0) headerItemCount + idx else null
        }
    }
    RegisterJumpToCurrentTrackTarget(
        listState = listState,
        targetIndex = currentTrackLazyIndex,
        enabled = isFrontScreen && !selectionActive,
        priority = JUMP_PRIORITY_TAB,
        bottomOverlayInsetPx = {
            if (selectionActive) 0f else dockOverlayMetrics.bottomLineInsetPx(isTabScreen = true)
        },
    )
    val sortDescription = remember(uiState.sortSpec) {
        val direction = if (uiState.sortSpec.ascending) "ascending" else "descending"
        "Sort tracks, current: ${uiState.sortSpec.option.label}, $direction"
    }

    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val statusBarTopPx = with(density) { statusBarTopDp.toPx() }
    val topChromeDp = statusBarTopDp + with(density) { (headerHeightPx + pillsHeightPx).toDp() }
    val listBackdropSource = rememberVayuBackdropSource()
    val topPillScrollThresholdPx = with(density) { VayuGlassSpec.TOP_PILL_SCROLL_THRESHOLD_DP.toPx() }
    val topPillAlphaState = remember(listState, topPillScrollThresholdPx, motion.reducedMotion, colors) {
        derivedStateOf {
            val scrollOffsetPx = if (listState.firstVisibleItemIndex > 0) {
                topPillScrollThresholdPx
            } else {
                listState.firstVisibleItemScrollOffset.toFloat()
            }
            computeTopPillGlassAlpha(
                scrollOffsetPx = scrollOffsetPx,
                thresholdPx = topPillScrollThresholdPx,
                restAlpha = resolveTopPillRestGlassAlpha(colors.isLight, colors.isAmoledBlack),
                scrolledAlpha = resolveBottomPillGlassAlpha(colors.isLight, colors.isAmoledBlack),
                reducedMotion = motion.reducedMotion,
            )
        }
    }
    val topPillAlphaProvider: () -> Float = remember(topPillAlphaState) { { topPillAlphaState.value } }

    Column(
        modifier = modifier.fillMaxSize(),
    ) {
        if (selectionActive) {
            SelectionTopBar(
                selectedCount = selection.count,
                allSelected = hasTracks && displayedTracks.all { selection.isSelected(it.mediaStoreId) },
                onExitSelection = { selection.clear() },
                onToggleSelectAll = {
                    selection.toggleSelectAll(displayedTracks.map { it.mediaStoreId })
                },
                modifier = Modifier.statusBarsPadding(),
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .nestedScroll(headerConnection),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .vayuBackdropSource(listBackdropSource)
                    .verticalEdgeFade(
                        listState = listState,
                        topEdgeInsetPx = {
                            if (selectionActive) 0f else statusBarTopPx + headerState.visibleHeightPx + pillsHeightPx.toFloat()
                        },
                        bottomEdgeInsetPx = {
                            if (selectionActive) 0f else dockOverlayMetrics.bottomLineInsetPx(isTabScreen = true)
                        },
                        enableTopFade = false,
                        enableBottomFade = false,
                    ),
                contentPadding = PaddingValues(
                    top = if (selectionActive) spacing.compact else topChromeDp + spacing.compact,
                    bottom = if (selectionActive) {
                        spacing.component
                    } else {
                        contentPadding.calculateBottomPadding() + spacing.component
                    },
                ),
            ) {
                if (!selectionActive && activeFilterSummary.isNotBlank()) {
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
                                showDuration = false,
                                onClick = onRowClick,
                                onLongClick = onRowLongClick,
                                onMoreClick = onRowMoreClick,
                                modifier = Modifier
                                    .padding(end = stripExtraEndPadding)
                                    .then(
                                        if (motion.reducedMotion) {
                                            Modifier
                                        } else {
                                            Modifier.animateItem(
                                                fadeInSpec = motion.shortFade(),
                                                placementSpec = motion.intOffsetSpring(),
                                                fadeOutSpec = motion.shortFade(),
                                            )
                                        },
                                    ),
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
                            top = if (selectionActive) stripTopPadding else topChromeDp + stripTopPadding,
                            bottom = stripBottomPadding,
                            end = ALPHABET_STRIP_END_INSET,
                        ),
                )
            }

            if (!selectionActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(top = statusBarTopDp)
                        .clipToBounds(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { translationY = headerState.offsetPx }
                            .onSizeChanged { size ->
                                if (headerHeightPx != size.height) {
                                    headerHeightPx = size.height
                                }
                                headerState.updateHeight(size.height.toFloat())
                            },
                    ) {
                        Spacer(modifier = Modifier.height(spacing.component))
                        TracksHeader(
                            displayedCount = displayedTracks.size,
                            canShuffleAll = hasTracks,
                            isScanning = isScanning,
                            isFilterActive = isFilterActive,
                            activeFilterCount = activeFilterCount,
                            headerMenuExpanded = headerMenuExpanded,
                            onOpenHeaderMenu = { headerMenuExpanded = true },
                            onDismissHeaderMenu = { headerMenuExpanded = false },
                            onShuffleAll = onShuffleAll,
                            onOpenFilters = { showFilterSheet = true },
                            onScanLibrary = onScanLibrary,
                        )
                        Spacer(modifier = Modifier.height(spacing.standard))
                    }
                }

                TracksControlsRow(
                    searchQuery = uiState.searchQuery,
                    isSearchExpanded = uiState.isSearchExpanded,
                    shuffleEnabled = hasTracks,
                    sortContentDescription = sortDescription,
                    searchFieldFocusRequester = searchFieldFocusRequester,
                    searchButtonFocusRequester = searchButtonFocusRequester,
                    backdrop = listBackdropSource,
                    veilAlphaProvider = topPillAlphaProvider,
                    onShuffle = onShuffleAll,
                    onOpenSort = { showSortSheet = true },
                    onOpenFolders = onOpenFolders,
                    onOpenSearch = { viewModel.setSearchExpanded(true) },
                    onCloseSearch = { viewModel.setSearchExpanded(false) },
                    onSearchQueryChange = onSearchQueryChanged,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .graphicsLayer { translationY = statusBarTopPx + headerState.visibleHeightPx }
                        .onSizeChanged { size ->
                            if (pillsHeightPx != size.height) {
                                pillsHeightPx = size.height
                            }
                        }
                        .padding(bottom = spacing.compact),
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
    isFilterActive: Boolean,
    activeFilterCount: Int,
    headerMenuExpanded: Boolean,
    onOpenHeaderMenu: () -> Unit,
    onDismissHeaderMenu: () -> Unit,
    onShuffleAll: () -> Unit,
    onOpenFilters: () -> Unit,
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
    val filterMenuText = if (isFilterActive && activeFilterCount > 0) {
        "Filter tracks ($activeFilterCount active)"
    } else {
        "Filter tracks"
    }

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

            val surfaceStyle = LocalSurfaceStyle.current
            DropdownMenu(
                expanded = headerMenuExpanded,
                onDismissRequest = onDismissHeaderMenu,
                containerColor = colors.primarySurface,
                shape = VayuThemeTokens.shapes.smallCard,
                tonalElevation = 0.dp,
                shadowElevation = if (surfaceStyle == SurfaceStyle.FLAT) 0.dp else 3.dp,
                border = if (surfaceStyle == SurfaceStyle.FLAT) BorderStroke(1.dp, colors.border) else null,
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
                    text = { Text(filterMenuText, color = colors.primaryText) },
                    onClick = {
                        onDismissHeaderMenu()
                        onOpenFilters()
                    },
                )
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

internal enum class TracksControlsShrinkStage {
    FULL,
    COMPACT_SHUFFLE,
    COMPACT_ALL,
}

internal fun resolveTracksControlsShrinkStage(
    maxWidthPx: Int,
    shufflePillWidthPx: Int,
    sortPillWidthPx: Int,
    iconButtonSizePx: Int,
    gapPx: Int,
    isSearchExpanded: Boolean,
    minSearchPillWidthPx: Int,
): TracksControlsShrinkStage {
    if (isSearchExpanded) {
        val remainingWithSortLabel =
            maxWidthPx - (iconButtonSizePx + sortPillWidthPx + iconButtonSizePx + 3 * gapPx)
        return if (remainingWithSortLabel >= minSearchPillWidthPx) {
            TracksControlsShrinkStage.COMPACT_SHUFFLE
        } else {
            TracksControlsShrinkStage.COMPACT_ALL
        }
    }
    val totalFull = shufflePillWidthPx + sortPillWidthPx + 2 * iconButtonSizePx + 3 * gapPx
    if (totalFull <= maxWidthPx) {
        return TracksControlsShrinkStage.FULL
    }
    val totalCompactShuffle = iconButtonSizePx + sortPillWidthPx + 2 * iconButtonSizePx + 3 * gapPx
    return if (totalCompactShuffle <= maxWidthPx) {
        TracksControlsShrinkStage.COMPACT_SHUFFLE
    } else {
        TracksControlsShrinkStage.COMPACT_ALL
    }
}

@Composable
private fun TracksControlsRow(
    searchQuery: String,
    isSearchExpanded: Boolean,
    shuffleEnabled: Boolean,
    sortContentDescription: String,
    searchFieldFocusRequester: FocusRequester,
    searchButtonFocusRequester: FocusRequester,
    onShuffle: () -> Unit,
    onOpenSort: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    backdrop: VayuBackdropSource,
    veilAlphaProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val pillLabelStyle = remember(typography.trackTitle) {
        typography.trackTitle.copy(
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
        )
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
    ) {
        val maxWidthPx = with(density) { maxWidth.roundToPx() }
        val gapPx = with(density) { spacing.compact.roundToPx() }
        val iconButtonSizePx = with(density) { spacing.minTouchTarget.roundToPx() }
        val minSearchPillWidthPx = with(density) { 136.dp.roundToPx() }
        val pillChromePx = with(density) { (16.dp * 2 + 18.dp + spacing.compact).roundToPx() }

        val shuffleTextWidthPx = remember(textMeasurer, pillLabelStyle, density.fontScale) {
            textMeasurer.measure(text = "Shuffle", style = pillLabelStyle, maxLines = 1).size.width
        }
        val sortTextWidthPx = remember(textMeasurer, pillLabelStyle, density.fontScale) {
            textMeasurer.measure(text = "Sort", style = pillLabelStyle, maxLines = 1).size.width
        }

        val shrinkStage = resolveTracksControlsShrinkStage(
            maxWidthPx = maxWidthPx,
            shufflePillWidthPx = maxOf(iconButtonSizePx, pillChromePx + shuffleTextWidthPx),
            sortPillWidthPx = maxOf(iconButtonSizePx, pillChromePx + sortTextWidthPx),
            iconButtonSizePx = iconButtonSizePx,
            gapPx = gapPx,
            isSearchExpanded = isSearchExpanded,
            minSearchPillWidthPx = minSearchPillWidthPx,
        )

        val showShuffleLabel = shrinkStage == TracksControlsShrinkStage.FULL
        val showSortLabel = shrinkStage != TracksControlsShrinkStage.COMPACT_ALL
        val searchFieldWidth = (maxWidth - 200.dp).coerceIn(160.dp, 320.dp)

        FloatingPillsRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalPaddingDp = 16,
            itemSpacingDp = 8,
        ) {
            TracksControlPill(
                icon = Icons.Rounded.Shuffle,
                label = "Shuffle",
                showLabel = showShuffleLabel,
                contentDescription = "Shuffle",
                labelStyle = pillLabelStyle,
                enabled = shuffleEnabled,
                backdrop = backdrop,
                veilAlphaProvider = veilAlphaProvider,
                onClick = onShuffle,
                modifier = Modifier.animateContentSize(animationSpec = motion.intSizeSpring()),
            )

            TracksControlPill(
                icon = VayuIcons.Sort,
                label = "Sort",
                showLabel = showSortLabel,
                contentDescription = sortContentDescription,
                labelStyle = pillLabelStyle,
                backdrop = backdrop,
                veilAlphaProvider = veilAlphaProvider,
                onClick = onOpenSort,
                modifier = Modifier.animateContentSize(animationSpec = motion.intSizeSpring()),
            )

            LibraryCircleIconButton(
                icon = VayuIcons.Folders,
                contentDescription = "Folders",
                useGlassPill = true,
                glassBackdrop = backdrop,
                glassVeilAlphaProvider = veilAlphaProvider,
                onClick = onOpenFolders,
            )

            if (!isSearchExpanded) {
                LibraryCircleIconButton(
                    icon = VayuIcons.Search,
                    contentDescription = "Search tracks",
                    useGlassPill = true,
                    glassBackdrop = backdrop,
                    glassVeilAlphaProvider = veilAlphaProvider,
                    onClick = onOpenSearch,
                    modifier = Modifier.focusRequester(searchButtonFocusRequester),
                )
            } else {
                TracksInlineSearchField(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onClose = onCloseSearch,
                    focusRequester = searchFieldFocusRequester,
                    backdrop = backdrop,
                    veilAlphaProvider = veilAlphaProvider,
                    modifier = Modifier
                        .width(searchFieldWidth)
                        .animateContentSize(animationSpec = motion.intSizeSpring()),
                )
            }
        }
    }
}

@Composable
private fun TracksControlPill(
    icon: ImageVector,
    label: String,
    showLabel: Boolean,
    contentDescription: String,
    labelStyle: TextStyle,
    backdrop: VayuBackdropSource,
    veilAlphaProvider: () -> Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Row(
        modifier = modifier
            .heightIn(min = spacing.minTouchTarget)
            .widthIn(min = spacing.minTouchTarget)
            .alpha(if (enabled) 1f else 0.45f)
            .pressScale(interactionSource, enabled = enabled)
            .clip(CircleShape)
            .glass(
                style = GlassStyle.Floating,
                shape = CircleShape,
                veilAlphaProvider = veilAlphaProvider,
                surfaceRole = SurfaceRole.PILL,
                backdrop = backdrop,
                blurRadius = VayuGlassSpec.PILL_BLUR_RADIUS,
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
            }
            .padding(
                horizontal = if (showLabel) 16.dp else 0.dp,
                vertical = 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        VayuTintedIcon(
            imageVector = icon,
            contentDescription = null,
            tint = { colors.primaryText },
            modifier = Modifier.size(if (showLabel) 18.dp else 20.dp),
        )
        if (showLabel) {
            Spacer(modifier = Modifier.width(spacing.compact))
            VayuColorText(
                text = label,
                style = labelStyle,
                color = { colors.primaryText },
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun TracksInlineSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    focusRequester: FocusRequester,
    backdrop: VayuBackdropSource,
    veilAlphaProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }

    val inputStyle = typography.body.copy(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        color = colors.primaryText,
    )
    val placeholderStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    Row(
        modifier = modifier
            .heightIn(min = spacing.minTouchTarget)
            .clip(CircleShape)
            .glass(
                style = GlassStyle.Floating,
                shape = CircleShape,
                veilAlphaProvider = veilAlphaProvider,
                surfaceRole = SurfaceRole.PILL,
                borderColorOverride = if (isFocused) {
                    { colors.accent }
                } else {
                    null
                },
                backdrop = backdrop,
                blurRadius = VayuGlassSpec.PILL_BLUR_RADIUS,
            )
            .padding(start = spacing.component),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) {
                VayuColorText(
                    text = "Search",
                    style = placeholderStyle,
                    color = { colors.secondaryText },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = inputStyle,
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    },
                    onDone = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { isFocused = it.isFocused }
                    .semantics {
                        contentDescription = "Search tracks by title or artist"
                    },
            )
        }

        IconButton(
            onClick = onClose,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = Color.Transparent,
                contentColor = Color.Unspecified,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = Color.Unspecified,
            ),
            modifier = Modifier.size(spacing.minTouchTarget),
        ) {
            VayuTintedIcon(
                imageVector = VayuIcons.Close,
                contentDescription = "Close search",
                tint = { colors.primaryText },
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
