package com.example.vayu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.Track
import com.example.vayu.ui.components.ActiveFilterChipRow
import com.example.vayu.ui.components.EmptyFilteredLibraryContent
import com.example.vayu.ui.components.LibraryFilterIndicator
import com.example.vayu.ui.components.SelectionActionBar
import com.example.vayu.ui.components.SelectionTopBar
import com.example.vayu.ui.components.TrackFilterBottomSheet
import com.example.vayu.ui.components.TrackRow
import com.example.vayu.ui.components.TrackSortBottomSheet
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
    val spacing = VayuThemeTokens.spacing

    var headerMenuExpanded by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    val selection = rememberTrackSelectionState()
    val validIds = remember(uiState.displayedTracks) {
        uiState.displayedTracks.map { it.mediaStoreId }.toSet()
    }
    LaunchedEffect(validIds) {
        selection.retainValid(validIds)
    }

    BackHandler(enabled = selection.isActive) {
        selection.clear()
    }

    LaunchedEffect(uiState.isSearchExpanded) {
        if (uiState.isSearchExpanded) {
            searchFocusRequester.requestFocus()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        TracksHeaderSection(
            uiState = uiState,
            selectionActive = selection.isActive,
            selectedCount = selection.count,
            allSelected = uiState.displayedTracks.isNotEmpty() &&
                uiState.displayedTracks.all { selection.isSelected(it.mediaStoreId) },
            headerMenuExpanded = headerMenuExpanded,
            searchFocusRequester = searchFocusRequester,
            onExitSelection = { selection.clear() },
            onToggleSelectAll = {
                selection.toggleSelectAll(uiState.displayedTracks.map { it.mediaStoreId })
            },
            onOpenSortSheet = { showSortSheet = true },
            onOpenFilterSheet = { showFilterSheet = true },
            onToggleSearch = { viewModel.setSearchExpanded(!uiState.isSearchExpanded) },
            onOpenHeaderMenu = { headerMenuExpanded = true },
            onDismissHeaderMenu = { headerMenuExpanded = false },
            onShuffleAll = viewModel::shuffleAll,
            onScanLibrary = viewModel::scanLibrary,
            onSearchQueryChanged = viewModel::onSearchQueryChanged,
            onClearSearch = viewModel::clearSearch,
            onRemoveFormatFilter = viewModel::toggleFormatFilter,
            onRemoveGenreFilter = viewModel::toggleGenreFilter,
            onRemoveFolderFilter = viewModel::toggleFolderFilter,
            onClearFavoritesFilter = { viewModel.setFavoritesOnly(false) },
            onClearLosslessFilter = { viewModel.setLosslessOnly(false) },
            onClearAllFilters = viewModel::clearAllFilters,
            onOpenLibrarySettings = onOpenLibrarySettings,
        )

        when {
            uiState.totalVisibleTracks == 0 -> {
                if (uiState.bannerState.scopeConfig.isFilterActive && !uiState.syncState.isScanning) {
                    EmptyFilteredLibraryContent(
                        scopeConfig = uiState.bannerState.scopeConfig,
                        onChangeFolders = onOpenLibrarySettings,
                        onShowAllMusic = viewModel::showAllMusic,
                        bottomPadding = contentPadding.calculateBottomPadding(),
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    EmptyLibraryContent(
                        isScanning = uiState.syncState.isScanning,
                        hasCompletedInitialSync = uiState.syncState.hasCompletedInitialSync,
                        skippedUnsupportedCount = uiState.syncState.skippedUnsupportedCount,
                        onScanClick = viewModel::scanLibrary,
                        bottomPadding = contentPadding.calculateBottomPadding(),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            uiState.displayedTracks.isEmpty() && (uiState.searchQuery.isNotBlank() || uiState.filterState.isActive) -> {
                NoMatchingTracksContent(
                    query = uiState.searchQuery,
                    hasFilters = uiState.filterState.isActive,
                    onClear = viewModel::clearSearchAndFilters,
                    bottomPadding = contentPadding.calculateBottomPadding(),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        top = spacing.compact,
                        bottom = if (selection.isActive) spacing.component else contentPadding.calculateBottomPadding() + spacing.component,
                    ),
                ) {
                    itemsIndexed(
                        items = uiState.displayedTracks,
                        key = { _, track -> track.mediaStoreId },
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
                                    viewModel.playTrackAt(index)
                                }
                            },
                            onLongClick = { selection.enter(track.mediaStoreId) },
                            onMoreClick = { onOpenTrackOptions(track, uiState.displayedTracks) },
                        )
                    }
                }

                if (selection.isActive) {
                    val selectedTracks = uiState.displayedTracks.filter { selection.isSelected(it.mediaStoreId) }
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
            onClearAll = viewModel::clearAllFilters,
            onDismiss = { showFilterSheet = false },
        )
    }
}

@Composable
private fun NoMatchingTracksContent(
    query: String,
    hasFilters: Boolean,
    onClear: () -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    val titleText = when {
        query.isNotBlank() && hasFilters -> "No tracks match \"$query\" with current filters"
        query.isNotBlank() -> "No results for \"$query\""
        else -> "No tracks match your filters"
    }
    val actionLabel = when {
        query.isNotBlank() && hasFilters -> "Clear search & filters"
        query.isNotBlank() -> "Clear search"
        else -> "Clear filters"
    }

    Box(
        modifier = modifier.padding(
            start = spacing.screenHorizontal,
            end = spacing.screenHorizontal,
            bottom = bottomPadding,
        ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.SearchOff,
                contentDescription = null,
                tint = colors.secondaryText,
                modifier = Modifier.size(40.dp),
            )
            Spacer(modifier = Modifier.height(spacing.component))
            Text(
                text = titleText,
                style = typography.sectionHeading,
                color = colors.primaryText,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(spacing.compact))
            Text(
                text = "Try adjusting your active filters or search terms.",
                style = typography.body,
                color = colors.secondaryText,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(spacing.section))
            OutlinedButton(
                onClick = onClear,
                shape = shapes.smallButton,
                modifier = Modifier.heightIn(min = spacing.minTouchTarget),
            ) {
                Text(actionLabel, style = typography.trackTitle, color = colors.primaryText)
            }
        }
    }
}

@Composable
private fun EmptyLibraryContent(
    isScanning: Boolean,
    hasCompletedInitialSync: Boolean,
    skippedUnsupportedCount: Int,
    onScanClick: () -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Box(
        modifier = modifier
            .padding(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                bottom = bottomPadding,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                shape = shapes.artwork,
                color = colors.secondarySurface,
                modifier = Modifier.size(72.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.5.dp,
                            color = colors.accent,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.LibraryMusic,
                            contentDescription = null,
                            tint = colors.secondaryText,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.section))

            Text(
                text = if (isScanning && !hasCompletedInitialSync) {
                    "Listening for your music"
                } else {
                    "Nothing in your library yet"
                },
                style = typography.sectionHeading,
                color = colors.primaryText,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(spacing.compact))

            val message = when {
                isScanning -> "Checking your device for FLAC, MP3, M4A, OGG, OPUS, and WAV tracks."
                skippedUnsupportedCount > 0 ->
                    "No supported tracks were found ($skippedUnsupportedCount unsupported audio files skipped)."
                else ->
                    "Vayu is ready whenever you add FLAC, MP3, M4A, OGG, OPUS, or WAV files to your device."
            }
            Text(
                text = message,
                style = typography.body,
                color = colors.secondaryText,
                textAlign = TextAlign.Center,
            )

            if (!isScanning) {
                Spacer(modifier = Modifier.height(spacing.section))
                Button(
                    onClick = onScanClick,
                    shape = shapes.smallButton,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                    modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                ) {
                    Text(
                        text = "Scan library",
                        style = typography.trackTitle,
                    )
                }
            }
        }
    }
}

@Composable
private fun TracksHeaderSection(
    uiState: TracksUiState,
    selectionActive: Boolean,
    selectedCount: Int,
    allSelected: Boolean,
    headerMenuExpanded: Boolean,
    searchFocusRequester: FocusRequester,
    onExitSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onOpenSortSheet: () -> Unit,
    onOpenFilterSheet: () -> Unit,
    onToggleSearch: () -> Unit,
    onOpenHeaderMenu: () -> Unit,
    onDismissHeaderMenu: () -> Unit,
    onShuffleAll: () -> Unit,
    onScanLibrary: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onClearSearch: () -> Unit,
    onRemoveFormatFilter: (com.example.vayu.core.model.AudioFormat) -> Unit,
    onRemoveGenreFilter: (String) -> Unit,
    onRemoveFolderFilter: (String) -> Unit,
    onClearFavoritesFilter: () -> Unit,
    onClearLosslessFilter: () -> Unit,
    onClearAllFilters: () -> Unit,
    onOpenLibrarySettings: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    if (selectionActive) {
        SelectionTopBar(
            selectedCount = selectedCount,
            allSelected = allSelected,
            onExitSelection = onExitSelection,
            onToggleSelectAll = onToggleSelectAll,
        )
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = spacing.screenHorizontal,
                    end = spacing.compact,
                    top = spacing.component,
                    bottom = spacing.compact,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tracks",
                    style = typography.screenTitle,
                    color = colors.primaryText,
                    modifier = Modifier.semantics { heading() },
                )
                val countLabel = when {
                    uiState.searchQuery.isNotBlank() || uiState.filterState.isActive ->
                        "${uiState.displayedTracks.size} of ${uiState.totalVisibleTracks} tracks"
                    uiState.totalVisibleTracks > 0 -> {
                        val suffix = if (uiState.totalVisibleTracks == 1) "track" else "tracks"
                        "${uiState.totalVisibleTracks} $suffix"
                    }
                    uiState.syncState.isScanning -> "Scanning library…"
                    else -> "0 tracks"
                }
                Text(
                    text = countLabel,
                    style = typography.artistMetadata,
                    color = colors.secondaryText,
                )
            }

            val sortInteractionSource = remember { MutableInteractionSource() }
            IconButton(
                onClick = onOpenSortSheet,
                interactionSource = sortInteractionSource,
                modifier = Modifier
                    .size(spacing.minTouchTarget)
                    .pressScale(sortInteractionSource),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                    contentDescription = "Sort tracks",
                    tint = colors.primaryText,
                )
            }

            val filterInteractionSource = remember { MutableInteractionSource() }
            IconButton(
                onClick = onOpenFilterSheet,
                interactionSource = filterInteractionSource,
                modifier = Modifier
                    .size(spacing.minTouchTarget)
                    .pressScale(filterInteractionSource),
            ) {
                if (uiState.filterState.isActive) {
                    BadgedBox(
                        badge = {
                            Badge(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent,
                            ) {
                                Text(uiState.filterState.activeCount.toString())
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = "Filter tracks (${uiState.filterState.activeCount} active)",
                            tint = colors.accent,
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.FilterList,
                        contentDescription = "Filter tracks",
                        tint = colors.primaryText,
                    )
                }
            }

            val searchInteractionSource = remember { MutableInteractionSource() }
            IconButton(
                onClick = onToggleSearch,
                interactionSource = searchInteractionSource,
                modifier = Modifier
                    .size(spacing.minTouchTarget)
                    .pressScale(searchInteractionSource),
            ) {
                Icon(
                    imageVector = if (uiState.isSearchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (uiState.isSearchExpanded) "Close search" else "Search tracks",
                    tint = colors.primaryText,
                )
            }

            Box {
                val moreInteractionSource = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onOpenHeaderMenu,
                    interactionSource = moreInteractionSource,
                    modifier = Modifier
                        .size(spacing.minTouchTarget)
                        .pressScale(moreInteractionSource),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More track options",
                        tint = colors.primaryText,
                    )
                }

                DropdownMenu(
                    expanded = headerMenuExpanded,
                    onDismissRequest = onDismissHeaderMenu,
                    containerColor = colors.primarySurface,
                ) {
                    if (uiState.displayedTracks.isNotEmpty()) {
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
                        enabled = !uiState.syncState.isScanning,
                        onClick = {
                            onDismissHeaderMenu()
                            onScanLibrary()
                        },
                    )
                }
            }
        }
    }

    AnimatedVisibility(visible = uiState.isSearchExpanded && !selectionActive) {
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchQueryChanged,
            placeholder = {
                Text(
                    text = "Search title, artist, album, folder, genre",
                    style = typography.artistMetadata,
                    color = colors.secondaryText,
                )
            },
            singleLine = true,
            shape = shapes.smallButton,
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = onClearSearch) {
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

    ActiveFilterChipRow(
        filterState = uiState.filterState,
        onRemoveFormat = onRemoveFormatFilter,
        onRemoveGenre = onRemoveGenreFilter,
        onRemoveFolder = onRemoveFolderFilter,
        onClearFavorites = onClearFavoritesFilter,
        onClearLossless = onClearLosslessFilter,
        onClearAll = onClearAllFilters,
    )

    AnimatedVisibility(visible = uiState.syncState.isScanning && uiState.totalVisibleTracks > 0) {
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp),
            color = colors.accent,
            trackColor = colors.divider,
        )
    }

    LibraryFilterIndicator(
        bannerState = uiState.bannerState,
        onClick = onOpenLibrarySettings,
    )

    val error = uiState.syncState.errorMessage
    if (error != null) {
        Text(
            text = error,
            style = typography.artistMetadata,
            color = colors.error,
            modifier = Modifier.padding(horizontal = spacing.screenHorizontal, vertical = spacing.compact),
        )
    }
}
