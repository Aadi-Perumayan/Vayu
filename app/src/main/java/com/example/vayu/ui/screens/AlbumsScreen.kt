package com.example.vayu.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.R
import com.example.vayu.core.designsystem.CoverGradientBackground
import com.example.vayu.core.designsystem.LocalVayuDockOverlayMetrics
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.verticalEdgeFade
import com.example.vayu.core.model.AlbumSummary
import com.example.vayu.core.model.CoverGradientStrength
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.playback.EmbeddedArtworkLoader
import com.example.vayu.playback.TrackArtworkRequest
import com.example.vayu.ui.theme.CoverGradientRoute
import com.example.vayu.ui.theme.rememberCoverGradientStops
import com.example.vayu.ui.theme.resolveCoverGradientSource
import com.example.vayu.ui.adaptive.LocalVayuAdaptiveLayout
import com.example.vayu.ui.adaptive.computeAdaptiveGridColumns
import com.example.vayu.ui.components.ActionRow
import com.example.vayu.ui.components.AlbumArtworkBox
import com.example.vayu.ui.components.AlbumSortBottomSheet
import com.example.vayu.ui.components.DetailFloatingTopBar
import com.example.vayu.ui.components.DetailHero
import com.example.vayu.ui.components.DetailHeroImageSource
import com.example.vayu.ui.components.DetailPlayShuffleRow
import com.example.vayu.ui.components.EmptyFilteredLibraryContent
import com.example.vayu.ui.components.HERO_COMPACT_BAR_HEIGHT_DP
import com.example.vayu.ui.components.JUMP_PRIORITY_DETAIL
import com.example.vayu.ui.components.JUMP_PRIORITY_TAB
import com.example.vayu.ui.components.LibraryCircleIconButton
import com.example.vayu.ui.components.LibraryEmptyContent
import com.example.vayu.ui.components.LibraryFilterIndicator
import com.example.vayu.ui.components.LibraryLoadingSkeletonContent
import com.example.vayu.ui.components.RegisterJumpToCurrentTrackTarget
import com.example.vayu.ui.components.SelectionActionBar
import com.example.vayu.ui.components.SelectionTopBar
import com.example.vayu.ui.components.TrackRow
import com.example.vayu.ui.components.TrackRowLeading
import com.example.vayu.ui.components.TrackSortBottomSheet
import com.example.vayu.ui.components.VayuSheet
import com.example.vayu.ui.components.rememberTrackSelectionState
import com.example.vayu.ui.navigation.SharedCoverType
import com.example.vayu.ui.navigation.buildSharedCoverKey
import com.example.vayu.ui.navigation.sharedCoverBounds
import com.example.vayu.ui.player.formatTime
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun AlbumsScreen(
    contentPadding: PaddingValues,
    onOpenAlbum: (String) -> Unit,
    onOpenLibrarySettings: () -> Unit,
    modifier: Modifier = Modifier,
    selectedAlbumKey: String? = null,
    enableSharedElement: Boolean = true,
    viewModel: AlbumsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spacing = VayuThemeTokens.spacing
    val adaptive = LocalVayuAdaptiveLayout.current
    val dockOverlayMetrics = LocalVayuDockOverlayMetrics.current
    val enableSharedCover = enableSharedElement && !adaptive.useTwoPaneMasterDetail
    var showSortSheet by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()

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
            val density = LocalDensity.current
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
                val coverWidthDp = (
                    (maxWidth - spacing.screenHorizontal * 2 - spacing.standard * (columnCount - 1)) /
                        columnCount - spacing.compact * 2
                    ).coerceAtLeast(64.dp)
                val coverMaxDimPx = remember(coverWidthDp, density) {
                    with(density) {
                        coverWidthDp.toPx().roundToInt()
                            .coerceIn(TrackArtworkRequest.THUMBNAIL_DIM_PX, TrackArtworkRequest.ALBUM_CARD_DIM_PX)
                    }
                }
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(columnCount),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalEdgeFade(
                            gridState = gridState,
                            bottomEdgeInsetPx = { dockOverlayMetrics.bottomLineInsetPx(isTabScreen = true) },
                        ),
                    contentPadding = PaddingValues(
                        start = spacing.screenHorizontal,
                        end = spacing.screenHorizontal,
                        top = spacing.standard,
                        bottom = contentPadding.calculateBottomPadding() + spacing.component,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(spacing.standard),
                    verticalArrangement = Arrangement.spacedBy(spacing.standard),
                ) {
                    items(
                        items = uiState.albums,
                        key = { it.albumKey },
                        contentType = { "album" },
                    ) { album ->
                        val isSelected = selectedAlbumKey != null && album.albumKey == selectedAlbumKey
                        val onCardClick = remember(album.albumKey, onOpenAlbum) {
                            { onOpenAlbum(album.albumKey) }
                        }
                        AlbumGridCard(
                            album = album,
                            isSelected = isSelected,
                            coverMaxDimPx = coverMaxDimPx,
                            enableSharedCover = enableSharedCover,
                            onClick = onCardClick,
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
    val countLabel = if (albumCount == 1) "1 album" else "$albumCount albums"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .padding(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = spacing.component,
                bottom = spacing.compact,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.standard),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            VayuColorText(
                text = "Albums",
                style = titleStyle,
                color = { colors.primaryText },
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(2.dp))
            VayuColorText(
                text = if (isScanningAndEmpty) "Scanning library…" else countLabel,
                style = subtitleStyle,
                color = { colors.secondaryText },
                modifier = Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                },
            )
        }

        LibraryCircleIconButton(
            icon = VayuIcons.Sort,
            contentDescription = "Sort albums",
            onClick = onOpenSort,
        )
    }
}

@Composable
private fun AlbumGridCard(
    album: AlbumSummary,
    isSelected: Boolean = false,
    coverMaxDimPx: Int = TrackArtworkRequest.ALBUM_CARD_DIM_PX,
    enableSharedCover: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val titleStyle = remember(typography.trackTitle) {
        typography.trackTitle.copy(
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val artistStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("album_card")
            .pressScale(interactionSource)
            .clip(AlbumCardShape)
            .drawWithCache {
                val strokePx = max(1f, 1.dp.toPx())
                val halfStroke = strokePx * 0.5f
                val outerRadiusPx = ALBUM_CARD_CORNER_RADIUS.toPx()
                val innerRadiusPx = (outerRadiusPx - halfStroke).coerceAtLeast(0f)
                val borderCorner = CornerRadius(innerRadiusPx, innerRadiusPx)
                val borderTopLeft = Offset(halfStroke, halfStroke)
                val borderSize = Size(
                    width = (size.width - strokePx).coerceAtLeast(0f),
                    height = (size.height - strokePx).coerceAtLeast(0f),
                )
                val stroke = Stroke(width = strokePx)
                onDrawBehind {
                    drawRect(colors.glassSurface)
                    if (isSelected) {
                        drawRect(colors.selectedFill)
                    }
                    drawRoundRect(
                        color = if (isSelected) colors.accent else colors.border,
                        topLeft = borderTopLeft,
                        size = borderSize,
                        cornerRadius = borderCorner,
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
            .semantics(mergeDescendants = true) {
                if (isSelected) {
                    selected = true
                }
            }
            .padding(spacing.compact),
    ) {
        val sharedCoverKey = remember(enableSharedCover, album.albumKey) {
            if (enableSharedCover) {
                buildSharedCoverKey(SharedCoverType.ALBUM, album.albumKey)
            } else {
                null
            }
        }
        AlbumArtworkBox(
            album = album,
            shape = AlbumCardCoverShape,
            largePlaceholder = true,
            maxDimensionPx = coverMaxDimPx,
            sharedCoverKey = sharedCoverKey,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .sharedCoverBounds(
                    sharedKey = sharedCoverKey,
                    shape = AlbumCardCoverShape,
                    zIndexInOverlay = 0f,
                ),
        )
        Spacer(modifier = Modifier.height(spacing.iconGap))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.iconGap),
        ) {
            VayuColorText(
                text = album.title,
                style = titleStyle,
                color = { if (isSelected) colors.accentText else colors.primaryText },
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            VayuColorText(
                text = album.artist,
                style = artistStyle,
                color = { colors.secondaryText },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val ALBUM_CARD_CORNER_RADIUS = 24.dp
private val AlbumCardShape = RoundedCornerShape(ALBUM_CARD_CORNER_RADIUS)
private val AlbumCardCoverShape = RoundedCornerShape(16.dp)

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
    isFrontScreen: Boolean = true,
    coverGradientEnabled: Boolean = true,
    coverGradientStrength: CoverGradientStrength = CoverGradientStrength.NORMAL,
    dynamicArtworkEnabled: Boolean = true,
    isDarkAppearance: Boolean = false,
    embeddedArtworkLoader: EmbeddedArtworkLoader? = null,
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
    var menuExpanded by remember { mutableStateOf(false) }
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
    val adaptive = LocalVayuAdaptiveLayout.current
    val heroSharedCoverKey = remember(showBackButton, adaptive.useTwoPaneMasterDetail, albumKey) {
        if (showBackButton && !adaptive.useTwoPaneMasterDetail) {
            buildSharedCoverKey(SharedCoverType.ALBUM, albumKey)
        } else {
            null
        }
    }

    val listState = rememberLazyListState()
    val dockOverlayMetrics = LocalVayuDockOverlayMetrics.current
    val density = LocalDensity.current
    val statusBarTopPx = WindowInsets.statusBars.getTop(density)
    val compactBarTitleThresholdPx = remember(density, statusBarTopPx) {
        statusBarTopPx + with(density) { (HERO_COMPACT_BAR_HEIGHT_DP + 28).dp.roundToPx() }
    }
    val showCompactBar by remember(listState, compactBarTitleThresholdPx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                true
            } else {
                val firstVisible = listState.layoutInfo.visibleItemsInfo.firstOrNull()
                firstVisible != null &&
                    firstVisible.index == 0 &&
                    (firstVisible.offset + firstVisible.size) <= compactBarTitleThresholdPx
            }
        }
    }

    val albumCoverTrack = albumSummary?.representativeTrack ?: albumTracks.firstOrNull()
    val coverAppearance = if (isDarkAppearance) CoverAppearance.DARK else CoverAppearance.LIGHT
    val gradientSource = remember(albumCoverTrack) {
        resolveCoverGradientSource(
            route = CoverGradientRoute.ALBUM_DETAIL,
            albumCoverTrack = albumCoverTrack,
        )
    }
    val gradientStops = rememberCoverGradientStops(
        source = gradientSource,
        enabled = coverGradientEnabled && showBackButton,
        dynamicArtworkEnabled = dynamicArtworkEnabled,
        appearance = coverAppearance,
        embeddedArtworkLoader = embeddedArtworkLoader,
        strength = coverGradientStrength,
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (showBackButton) {
            CoverGradientBackground(targetStops = gradientStops)
        }
        if (albumTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = contentPadding.calculateBottomPadding()),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Album not found",
                    style = typography.sectionHeading,
                    color = colors.secondaryText,
                )
            }
            DetailFloatingTopBar(
                title = "",
                showCompactBar = false,
                showBackButton = showBackButton,
                onBackClick = onNavigateBack,
                moreContentDescription = stringResource(R.string.detail_action_more_album),
                showMoreButton = false,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        } else {
            val rep = albumSummary?.representativeTrack ?: albumTracks.first()
            val heroTracks = remember(rep, albumTracks) {
                listOf(rep) + albumTracks.filter { it.mediaStoreId != rep.mediaStoreId }
            }
            val title = albumSummary?.title ?: rep.album
            val artist = albumSummary?.artist ?: rep.artist

            val detailHeaderCount = if (selection.isActive) 0 else 2
            val currentTrackLazyIndex = remember(albumTracks, uiState.activeTrackId, detailHeaderCount) {
                uiState.activeTrackId?.let { id ->
                    val idx = albumTracks.indexOfFirst { it.mediaStoreId == id }
                    if (idx >= 0) detailHeaderCount + idx else null
                }
            }
            RegisterJumpToCurrentTrackTarget(
                listState = listState,
                targetIndex = currentTrackLazyIndex,
                enabled = isFrontScreen && !selection.isActive,
                priority = if (showBackButton) JUMP_PRIORITY_DETAIL else JUMP_PRIORITY_TAB,
                bottomOverlayInsetPx = {
                    if (selection.isActive) 0f else dockOverlayMetrics.bottomLineInsetPx(isTabScreen = !showBackButton)
                },
            )

            Column(modifier = Modifier.fillMaxSize()) {
                if (selection.isActive) {
                    SelectionTopBar(
                        selectedCount = selection.count,
                        allSelected = albumTracks.isNotEmpty() &&
                            albumTracks.all { selection.isSelected(it.mediaStoreId) },
                        onExitSelection = { selection.clear() },
                        onToggleSelectAll = {
                            selection.toggleSelectAll(albumTracks.map { it.mediaStoreId })
                        },
                        modifier = Modifier.statusBarsPadding(),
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
                                topEdgeInsetPx = { if (selection.isActive) 0f else statusBarTopPx.toFloat() },
                                bottomEdgeInsetPx = {
                                    if (selection.isActive) 0f else dockOverlayMetrics.bottomLineInsetPx(isTabScreen = false)
                                },
                            ),
                        contentPadding = PaddingValues(
                            bottom = if (selection.isActive) {
                                spacing.component
                            } else {
                                contentPadding.calculateBottomPadding() + spacing.component
                            },
                        ),
                    ) {
                    if (!selection.isActive) {
                        item(key = "detail_hero", contentType = "detail_hero") {
                            DetailHero(
                                badgeLabel = stringResource(R.string.detail_hero_badge_album),
                                title = title,
                                subtitle = artist,
                                imageSource = DetailHeroImageSource.Album(heroTracks),
                                onSubtitleClick = { onOpenArtist(artist) },
                                sharedCoverKey = heroSharedCoverKey,
                            )
                        }

                        item(key = "detail_actions", contentType = "detail_actions") {
                            DetailPlayShuffleRow(
                                onPlayAll = { viewModel.playTracks(albumTracks, 0) },
                                onShuffle = { viewModel.shuffleTracks(albumTracks) },
                                enabled = albumTracks.isNotEmpty(),
                                modifier = Modifier.padding(
                                    top = spacing.component,
                                    bottom = spacing.component,
                                ),
                            )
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
                            leading = TrackRowLeading.Number(track.trackNumber),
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

            if (!selection.isActive) {
                DetailFloatingTopBar(
                    title = title,
                    showCompactBar = showCompactBar,
                    showBackButton = showBackButton,
                    onBackClick = onNavigateBack,
                    moreContentDescription = stringResource(R.string.detail_action_more_album),
                    showMoreButton = albumTracks.isNotEmpty(),
                    onOpenMenu = { menuExpanded = true },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }
    }

    if (menuExpanded) {
        VayuSheet(
            onDismissRequest = { menuExpanded = false },
            paneTitle = stringResource(R.string.detail_action_more_album),
        ) {
            ActionRow(
                icon = VayuIcons.Sort,
                label = stringResource(R.string.detail_menu_sort),
                onClick = {
                    menuExpanded = false
                    showSortSheet = true
                },
            )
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
    onOpenAlbum: (String) -> Unit = {},
    isFrontScreen: Boolean = true,
    coverGradientEnabled: Boolean = true,
    coverGradientStrength: CoverGradientStrength = CoverGradientStrength.NORMAL,
    dynamicArtworkEnabled: Boolean = true,
    isDarkAppearance: Boolean = false,
    embeddedArtworkLoader: EmbeddedArtworkLoader? = null,
    viewModel: AlbumsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val artistTracks = remember(uiState.allTracks, artistName) {
        viewModel.tracksForArtist(artistName)
    }
    val artistAlbums = remember(artistTracks) {
        viewModel.albumsForArtist(artistTracks)
    }

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val dockOverlayMetrics = LocalVayuDockOverlayMetrics.current
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val statusBarTopPx = WindowInsets.statusBars.getTop(density)
    val heroCollapseThresholdPx = with(density) { 180.dp.toPx() }
    val showCompactBar by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > heroCollapseThresholdPx
        }
    }

    val artistCoverTrack = artistTracks.firstOrNull { it.albumId > 0L } ?: artistTracks.firstOrNull()
    val coverAppearance = if (isDarkAppearance) CoverAppearance.DARK else CoverAppearance.LIGHT
    val gradientSource = remember(artistCoverTrack) {
        resolveCoverGradientSource(
            route = CoverGradientRoute.ALBUM_DETAIL,
            albumCoverTrack = artistCoverTrack,
        )
    }
    val gradientStops = rememberCoverGradientStops(
        source = gradientSource,
        enabled = coverGradientEnabled,
        dynamicArtworkEnabled = dynamicArtworkEnabled,
        appearance = coverAppearance,
        embeddedArtworkLoader = embeddedArtworkLoader,
        strength = coverGradientStrength,
    )

    val headerItemCount = if (artistAlbums.isNotEmpty()) 5 else 3
    val currentTrackLazyIndex = remember(artistTracks, uiState.activeTrackId, headerItemCount) {
        uiState.activeTrackId?.let { id ->
            val idx = artistTracks.indexOfFirst { it.mediaStoreId == id }
            if (idx >= 0) headerItemCount + idx else null
        }
    }
    RegisterJumpToCurrentTrackTarget(
        listState = listState,
        targetIndex = currentTrackLazyIndex,
        enabled = isFrontScreen && artistTracks.isNotEmpty(),
        priority = JUMP_PRIORITY_DETAIL,
        bottomOverlayInsetPx = { dockOverlayMetrics.bottomLineInsetPx(isTabScreen = false) },
    )

    Box(modifier = modifier.fillMaxSize()) {
        CoverGradientBackground(targetStops = gradientStops)

        if (artistTracks.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                DetailFloatingTopBar(
                    title = artistName,
                    showCompactBar = false,
                    showBackButton = true,
                    onBackClick = onNavigateBack,
                    moreContentDescription = "",
                    showMoreButton = false,
                    onOpenMenu = {},
                )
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
            }
        } else {
            val totalDurationMs = remember(artistTracks) { artistTracks.sumOf { it.durationMs } }
            val albumCountLabel = if (artistAlbums.size == 1) "1 album" else "${artistAlbums.size} albums"
            val trackCountLabel = if (artistTracks.size == 1) "1 song" else "${artistTracks.size} songs"
            val subtitle = "$albumCountLabel · $trackCountLabel · ${formatTime(totalDurationMs)}"

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalEdgeFade(
                        listState = listState,
                        topEdgeInsetPx = { statusBarTopPx.toFloat() },
                        bottomEdgeInsetPx = { dockOverlayMetrics.bottomLineInsetPx(isTabScreen = false) },
                    ),
                contentPadding = PaddingValues(
                    bottom = contentPadding.calculateBottomPadding() + spacing.component,
                ),
            ) {
                item(key = "artist_hero", contentType = "detail_hero") {
                    DetailHero(
                        badgeLabel = "ARTIST",
                        title = artistName,
                        subtitle = subtitle,
                        imageSource = DetailHeroImageSource.Album(artistTracks),
                    )
                }

                item(key = "artist_actions", contentType = "detail_actions") {
                    DetailPlayShuffleRow(
                        onPlayAll = { viewModel.playTracks(artistTracks, 0) },
                        onShuffle = { viewModel.shuffleTracks(artistTracks) },
                        enabled = artistTracks.isNotEmpty(),
                        modifier = Modifier.padding(
                            top = spacing.component,
                            bottom = spacing.component,
                        ),
                    )
                }

                if (artistAlbums.isNotEmpty()) {
                    item(key = "artist_albums_header", contentType = "section_header") {
                        Text(
                            text = "Albums",
                            style = typography.sectionHeading,
                            color = colors.primaryText,
                            modifier = Modifier
                                .padding(
                                    start = spacing.screenHorizontal,
                                    end = spacing.screenHorizontal,
                                    top = spacing.compact,
                                    bottom = spacing.compact,
                                )
                                .semantics { heading() },
                        )
                    }
                    item(key = "artist_albums_row", contentType = "albums_shelf") {
                        androidx.compose.foundation.lazy.LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(spacing.standard),
                            modifier = Modifier.padding(bottom = spacing.component),
                        ) {
                            items(
                                items = artistAlbums,
                                key = { it.albumKey },
                                contentType = { "artist_album_card" },
                            ) { album ->
                                val albumClick = remember(album.albumKey, onOpenAlbum) {
                                    { onOpenAlbum(album.albumKey) }
                                }
                                val interactionSource = remember { MutableInteractionSource() }
                                Column(
                                    modifier = Modifier
                                        .width(120.dp)
                                        .pressScale(interactionSource)
                                        .clip(RoundedCornerShape(21.dp))
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = LocalIndication.current,
                                            role = Role.Button,
                                            onClick = albumClick,
                                        )
                                        .padding(bottom = 4.dp),
                                ) {
                                    AlbumArtworkBox(
                                        album = album,
                                        shape = RoundedCornerShape(21.dp),
                                        maxDimensionPx = TrackArtworkRequest.THUMBNAIL_DIM_PX,
                                        modifier = Modifier.size(120.dp),
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = album.title,
                                        style = typography.artistMetadata.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (album.year > 0) {
                                        Text(
                                            text = album.year.toString(),
                                            style = typography.supportingLabel,
                                            color = colors.secondaryText,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "artist_tracks_header", contentType = "section_header") {
                    Text(
                        text = "Tracks",
                        style = typography.sectionHeading,
                        color = colors.primaryText,
                        modifier = Modifier
                            .padding(
                                start = spacing.screenHorizontal,
                                end = spacing.screenHorizontal,
                                top = spacing.compact,
                                bottom = spacing.compact,
                            )
                            .semantics { heading() },
                    )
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

            DetailFloatingTopBar(
                title = artistName,
                showCompactBar = showCompactBar,
                showBackButton = true,
                onBackClick = onNavigateBack,
                moreContentDescription = "",
                showMoreButton = false,
                onOpenMenu = {},
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}
