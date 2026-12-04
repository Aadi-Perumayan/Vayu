package com.example.vayu.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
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
import com.example.vayu.core.model.Track
import com.example.vayu.ui.components.EmptyFilteredLibraryContent
import com.example.vayu.ui.components.LibraryFilterIndicator
import com.example.vayu.ui.components.TrackRow

@Composable
fun TracksScreen(
    contentPadding: PaddingValues,
    onOpenTrackOptions: (Track, List<Track>) -> Unit,
    onOpenLibrarySettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TracksViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    var headerMenuExpanded by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(uiState.isSearchExpanded) {
        if (uiState.isSearchExpanded) {
            searchFocusRequester.requestFocus()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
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
                    uiState.searchQuery.isNotBlank() ->
                        "${uiState.filteredTracks.size} of ${uiState.allTracks.size} tracks"
                    uiState.allTracks.isNotEmpty() -> {
                        val suffix = if (uiState.allTracks.size == 1) "track" else "tracks"
                        "${uiState.allTracks.size} $suffix"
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

            IconButton(
                onClick = { viewModel.setSearchExpanded(!uiState.isSearchExpanded) },
                modifier = Modifier.size(spacing.minTouchTarget),
            ) {
                Icon(
                    imageVector = if (uiState.isSearchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (uiState.isSearchExpanded) "Close search" else "Search tracks",
                    tint = colors.primaryText,
                )
            }

            Box {
                IconButton(
                    onClick = { headerMenuExpanded = true },
                    modifier = Modifier.size(spacing.minTouchTarget),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More track options",
                        tint = colors.primaryText,
                    )
                }

                DropdownMenu(
                    expanded = headerMenuExpanded,
                    onDismissRequest = { headerMenuExpanded = false },
                    containerColor = colors.primarySurface,
                ) {
                    if (uiState.allTracks.isNotEmpty()) {
                        DropdownMenuItem(
                            text = { Text("Shuffle all", color = colors.primaryText) },
                            onClick = {
                                headerMenuExpanded = false
                                viewModel.shuffleAll()
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Scan library", color = colors.primaryText) },
                        enabled = !uiState.syncState.isScanning,
                        onClick = {
                            headerMenuExpanded = false
                            viewModel.scanLibrary()
                        },
                    )
                }
            }
        }

        AnimatedVisibility(visible = uiState.isSearchExpanded) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onSearchQueryChanged,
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

        AnimatedVisibility(visible = uiState.syncState.isScanning && uiState.allTracks.isNotEmpty()) {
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

        when {
            uiState.allTracks.isEmpty() -> {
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
            uiState.filteredTracks.isEmpty() && uiState.searchQuery.isNotBlank() -> {
                NoSearchResultsContent(
                    query = uiState.searchQuery,
                    onClearSearch = viewModel::clearSearch,
                    bottomPadding = contentPadding.calculateBottomPadding(),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = spacing.compact,
                        bottom = contentPadding.calculateBottomPadding() + spacing.component,
                    ),
                ) {
                    itemsIndexed(
                        items = uiState.filteredTracks,
                        key = { _, track -> track.mediaStoreId },
                        contentType = { _, _ -> "track" },
                    ) { index, track ->
                        TrackRow(
                            track = track,
                            isCurrentTrack = track.mediaStoreId == uiState.activeTrackId,
                            onClick = { viewModel.playTrackAt(index) },
                            onMoreClick = { onOpenTrackOptions(track, uiState.filteredTracks) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoSearchResultsContent(
    query: String,
    onClearSearch: () -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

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
                text = "No results for \"$query\"",
                style = typography.sectionHeading,
                color = colors.primaryText,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(spacing.compact))
            Text(
                text = "Try searching a different title, artist, album, folder, or genre.",
                style = typography.body,
                color = colors.secondaryText,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(spacing.section))
            OutlinedButton(
                onClick = onClearSearch,
                shape = shapes.smallButton,
                modifier = Modifier.heightIn(min = spacing.minTouchTarget),
            ) {
                Text("Clear search", style = typography.trackTitle, color = colors.primaryText)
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
