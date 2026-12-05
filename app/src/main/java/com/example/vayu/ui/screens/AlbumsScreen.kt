package com.example.vayu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Album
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.AlbumSummary
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.Track
import com.example.vayu.ui.adaptive.LocalVayuAdaptiveLayout
import com.example.vayu.ui.adaptive.computeAdaptiveGridColumns
import com.example.vayu.ui.components.AlbumArtworkBox
import com.example.vayu.ui.components.AlbumSortBottomSheet
import com.example.vayu.ui.components.EmptyFilteredLibraryContent
import com.example.vayu.ui.components.LibraryFilterIndicator
import com.example.vayu.ui.components.SelectionActionBar
import com.example.vayu.ui.components.SelectionTopBar
import com.example.vayu.ui.components.TrackRow
import com.example.vayu.ui.components.TrackSortBottomSheet
import com.example.vayu.ui.components.rememberTrackSelectionState
import com.example.vayu.ui.player.formatTime

@Composable
fun AlbumsScreen(
    contentPadding: PaddingValues,
    onOpenAlbum: (String) -> Unit,
    onOpenLibrarySettings: () -> Unit,
    modifier: Modifier = Modifier,
    selectedAlbumKey: String? = null,
    viewModel: AlbumsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val adaptive = LocalVayuAdaptiveLayout.current
    var showSortSheet by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        AlbumsHeader(
            albumCount = uiState.albums.size,
            isScanningAndEmpty = uiState.syncState.isScanning && uiState.albums.isEmpty(),
            onOpenSort = { showSortSheet = true },
        )

        LibraryFilterIndicator(
            bannerState = uiState.bannerState,
            onClick = onOpenLibrarySettings,
        )

        if (uiState.albums.isEmpty()) {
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
                                        imageVector = Icons.Rounded.Album,
                                        contentDescription = null,
                                        tint = colors.secondaryText,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(spacing.section))
                        Text(
                            text = if (uiState.syncState.isScanning) "Gathering your albums" else "No albums here yet",
                            style = typography.sectionHeading,
                            color = colors.primaryText,
                        )
                        if (!uiState.syncState.isScanning) {
                            Spacer(modifier = Modifier.height(spacing.compact))
                            Text(
                                text = "Scan your device audio to browse your collection by album.",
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
            val gridState = rememberLazyGridState()
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columnCount = if (adaptive.widthSizeClass == WindowWidthSizeClass.Compact) {
                    2
                } else {
                    computeAdaptiveGridColumns(
                        availableWidthDp = maxWidth.value.toInt(),
                        horizontalPaddingDp = 40,
                        minCellWidthDp = 156,
                        minColumns = 2,
                    )
                }
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(columnCount),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = spacing.screenHorizontal,
                        end = spacing.screenHorizontal,
                        top = spacing.standard,
                        bottom = contentPadding.calculateBottomPadding() + spacing.component,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(spacing.component),
                    verticalArrangement = Arrangement.spacedBy(spacing.section),
                ) {
                    items(
                        items = uiState.albums,
                        key = { it.albumKey },
                        contentType = { "album" },
                    ) { album ->
                        AlbumGridCard(
                            album = album,
                            isSelected = selectedAlbumKey != null && album.albumKey == selectedAlbumKey,
                            onClick = { onOpenAlbum(album.albumKey) },
                        )
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        AlbumSortBottomSheet(
            currentSort = uiState.albumSortSpec,
            onSelectSort = viewModel::setAlbumSortSpec,
            onDismiss = { showSortSheet = false },
        )
    }
}

@Composable
private fun AlbumsHeader(
    albumCount: Int,
    isScanningAndEmpty: Boolean,
    onOpenSort: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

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
                text = "Albums",
                style = typography.screenTitle,
                color = colors.primaryText,
                modifier = Modifier.semantics { heading() },
            )
            val countLabel = if (albumCount == 1) "1 album" else "$albumCount albums"
            Text(
                text = if (isScanningAndEmpty) "Scanning library…" else countLabel,
                style = typography.artistMetadata,
                color = colors.secondaryText,
            )
        }

        IconButton(
            onClick = onOpenSort,
            modifier = Modifier.size(spacing.minTouchTarget),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Sort,
                contentDescription = "Sort albums",
                tint = colors.primaryText,
            )
        }
    }
}

@Composable
private fun AlbumGridCard(
    album: AlbumSummary,
    isSelected: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource)
            .clip(shapes.card)
            .drawBehind {
                if (isSelected) {
                    val radius = 24.dp.toPx()
                    drawRoundRect(
                        color = colors.selectedFill,
                        cornerRadius = CornerRadius(radius, radius),
                    )
                    drawRoundRect(
                        color = colors.accent,
                        cornerRadius = CornerRadius(radius, radius),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(if (isSelected) spacing.compact else 0.dp),
    ) {
        AlbumArtworkBox(
            album = album,
            shape = shapes.card,
            largePlaceholder = true,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
        )
        Spacer(modifier = Modifier.height(spacing.compact))
        VayuColorText(
            text = album.title,
            style = typography.trackTitle,
            color = { if (isSelected) colors.accent else colors.primaryText },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        VayuColorText(
            text = album.artist,
            style = typography.artistMetadata,
            color = { colors.secondaryText },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AlbumDetailScreen(
    albumKey: String,
    contentPadding: PaddingValues,
    favoriteIds: Set<Long>,
    onNavigateBack: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenTrackOptions: (Track, List<Track>) -> Unit,
    onAddTracksToPlaylist: (List<Track>) -> Unit,
    onSetFavorites: (List<Track>, Boolean) -> Unit,
    onDeleteTracks: (List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    showBackButton: Boolean = true,
    viewModel: AlbumsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val albumSummary = remember(uiState.albums, albumKey) {
        uiState.albums.firstOrNull { it.albumKey == albumKey }
    }
    val albumTracks = remember(uiState.allTracks, uiState.detailSortSpec, uiState.playStats, albumKey) {
        viewModel.tracksForAlbum(albumKey)
    }

    var showSortSheet by remember { mutableStateOf(false) }
    val selection = rememberTrackSelectionState()
    val validIds = remember(albumTracks) { albumTracks.map { it.mediaStoreId }.toSet() }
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
                allSelected = albumTracks.isNotEmpty() &&
                    albumTracks.all { selection.isSelected(it.mediaStoreId) },
                onExitSelection = { selection.clear() },
                onToggleSelectAll = {
                    selection.toggleSelectAll(albumTracks.map { it.mediaStoreId })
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

                if (albumTracks.isNotEmpty()) {
                    IconButton(
                        onClick = { showSortSheet = true },
                        modifier = Modifier.size(spacing.minTouchTarget),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sort album tracks",
                            tint = colors.primaryText,
                        )
                    }
                }
            }
        }

        if (albumTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = contentPadding.calculateBottomPadding()),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Album not found",
                    style = typography.sectionHeading,
                    color = colors.secondaryText,
                )
            }
        } else {
            val rep = albumSummary?.representativeTrack ?: albumTracks.first()
            val title = albumSummary?.title ?: rep.album
            val artist = albumSummary?.artist ?: rep.artist
            val year = albumSummary?.year ?: albumTracks.maxOfOrNull { it.year } ?: 0
            val totalDurationMs = albumSummary?.totalDurationMs ?: albumTracks.sumOf { it.durationMs }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    bottom = if (selection.isActive) spacing.component else contentPadding.calculateBottomPadding() + spacing.component,
                ),
            ) {
                if (!selection.isActive) {
                    item(key = "album_header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.screenHorizontal),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (albumSummary != null) {
                                AlbumArtworkBox(
                                    album = albumSummary,
                                    shape = shapes.artwork,
                                    largePlaceholder = true,
                                    modifier = Modifier.size(220.dp),
                                )
                            } else {
                                AlbumArtworkBox(
                                    album = AlbumSummary(
                                        albumKey = albumKey,
                                        albumId = rep.albumId,
                                        title = title,
                                        artist = artist,
                                        year = year,
                                        trackCount = albumTracks.size,
                                        totalDurationMs = totalDurationMs,
                                        representativeTrack = rep,
                                        coverTracks = albumTracks.take(12),
                                    ),
                                    shape = shapes.artwork,
                                    largePlaceholder = true,
                                    modifier = Modifier.size(220.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(spacing.section))
                            Text(
                                text = title,
                                style = typography.nowPlayingTitle,
                                color = colors.primaryText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.semantics { heading() },
                            )
                            Spacer(modifier = Modifier.height(spacing.iconGap))
                            Text(
                                text = artist,
                                style = typography.trackTitle,
                                color = colors.accent,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.clickable { onOpenArtist(artist) },
                            )
                            Spacer(modifier = Modifier.height(spacing.iconGap))
                            val metaParts = buildList {
                                if (year > 0) add(year.toString())
                                add(if (albumTracks.size == 1) "1 track" else "${albumTracks.size} tracks")
                                add(formatTime(totalDurationMs))
                            }
                            Text(
                                text = metaParts.joinToString(" · "),
                                style = typography.artistMetadata,
                                color = colors.secondaryText,
                            )
                            Spacer(modifier = Modifier.height(spacing.section))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.standard),
                            ) {
                                Button(
                                    onClick = { viewModel.playTracks(albumTracks, 0) },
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
                                    onClick = { viewModel.shuffleTracks(albumTracks) },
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
                            Spacer(modifier = Modifier.height(spacing.section))
                        }
                    }
                }

                itemsIndexed(
                    items = albumTracks,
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
                                viewModel.playTracks(albumTracks, index)
                            }
                        },
                        onLongClick = { selection.enter(track.mediaStoreId) },
                        onMoreClick = { onOpenTrackOptions(track, albumTracks) },
                    )
                }
            }

            if (selection.isActive) {
                val selectedTracks = albumTracks.filter { selection.isSelected(it.mediaStoreId) }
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
            screen = SortScreen.ALBUM_DETAIL,
            currentSort = uiState.detailSortSpec,
            onSelectSort = viewModel::setDetailSortSpec,
            onDismiss = { showSortSheet = false },
        )
    }
}

@Composable
fun ArtistDetailScreen(
    artistName: String,
    contentPadding: PaddingValues,
    onNavigateBack: () -> Unit,
    onOpenTrackOptions: (Track, List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AlbumsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val artistTracks = remember(uiState.allTracks, artistName) {
        viewModel.tracksForArtist(artistName)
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
        }

        if (artistTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = contentPadding.calculateBottomPadding()),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No tracks found for $artistName",
                    style = typography.sectionHeading,
                    color = colors.secondaryText,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    bottom = contentPadding.calculateBottomPadding() + spacing.component,
                ),
            ) {
                item(key = "artist_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenHorizontal),
                    ) {
                        Text(
                            text = artistName,
                            style = typography.screenTitle,
                            color = colors.primaryText,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(modifier = Modifier.height(spacing.iconGap))
                        val totalDurationMs = artistTracks.sumOf { it.durationMs }
                        val trackLabel = if (artistTracks.size == 1) "1 track" else "${artistTracks.size} tracks"
                        Text(
                            text = "$trackLabel · ${formatTime(totalDurationMs)}",
                            style = typography.artistMetadata,
                            color = colors.secondaryText,
                        )
                        Spacer(modifier = Modifier.height(spacing.section))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.standard),
                        ) {
                            Button(
                                onClick = { viewModel.playTracks(artistTracks, 0) },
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
                                onClick = { viewModel.shuffleTracks(artistTracks) },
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
                        Spacer(modifier = Modifier.height(spacing.section))
                    }
                }

                itemsIndexed(
                    items = artistTracks,
                    key = { _, track -> track.mediaStoreId },
                    contentType = { _, _ -> "track" },
                ) { index, track ->
                    TrackRow(
                        track = track,
                        isCurrentTrack = track.mediaStoreId == uiState.activeTrackId,
                        onClick = { viewModel.playTracks(artistTracks, index) },
                        onMoreClick = { onOpenTrackOptions(track, artistTracks) },
                    )
                }
            }
        }
    }
}
