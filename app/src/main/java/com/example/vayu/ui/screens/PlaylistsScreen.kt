@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.vayu.ui.screens

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.R
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.LocalVayuDockOverlayMetrics
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.LocalShowFormatBadge
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.resolveCoverAppearance
import com.example.vayu.core.designsystem.resolveCoverShape
import com.example.vayu.core.designsystem.vayuSurface
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.derivedStateOf
import com.example.vayu.core.designsystem.GlassStyle
import com.example.vayu.core.designsystem.SurfaceRole
import com.example.vayu.core.designsystem.VayuBackdropSource
import com.example.vayu.core.designsystem.VayuGlassSpec
import com.example.vayu.core.designsystem.computeTopPillGlassAlpha
import com.example.vayu.core.designsystem.glass
import com.example.vayu.core.designsystem.rememberVayuBackdropSource
import com.example.vayu.core.designsystem.resolveBottomPillGlassAlpha
import com.example.vayu.core.designsystem.resolveTopPillRestGlassAlpha
import com.example.vayu.core.designsystem.vayuBackdropSource
import com.example.vayu.core.designsystem.verticalEdgeFade
import com.example.vayu.core.model.LibraryScopeFilter
import com.example.vayu.core.model.Playlist
import com.example.vayu.core.model.PlaylistInfoState
import com.example.vayu.core.model.PlaylistTrackEntry
import com.example.vayu.core.model.formatPlaylistDuration
import com.example.vayu.core.model.SmartPlaylist
import com.example.vayu.core.model.SmartPlaylistType
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.TrackAndAlbumSorter
import com.example.vayu.core.model.TrackFilterState
import com.example.vayu.core.model.TrackSortOption
import com.example.vayu.core.model.TrackSortSpec
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPaletteCacheKey
import com.example.vayu.core.designsystem.CoverGradientBackground
import com.example.vayu.core.designsystem.decorativeGradientsEnabled
import com.example.vayu.playback.EmbeddedArtworkLoader
import com.example.vayu.ui.theme.CoverGradientRoute
import com.example.vayu.ui.theme.rememberCoverGradientStops
import com.example.vayu.ui.theme.resolveCoverGradientSource
import com.example.vayu.ui.adaptive.LocalVayuAdaptiveLayout
import com.example.vayu.ui.adaptive.computeAdaptiveGridColumns
import com.example.vayu.ui.components.ActionGroupDivider
import com.example.vayu.ui.components.ActionRow
import com.example.vayu.ui.components.DetailFloatingTopBar
import com.example.vayu.ui.components.DetailHero
import com.example.vayu.ui.components.DetailHeroImageSource
import com.example.vayu.ui.components.DetailPlayShuffleRow
import com.example.vayu.ui.components.EditPlaylistDialog
import com.example.vayu.ui.components.FloatingPillsRow
import com.example.vayu.ui.components.HERO_COMPACT_BAR_HEIGHT_DP
import com.example.vayu.ui.components.JUMP_PRIORITY_DETAIL
import com.example.vayu.ui.components.JUMP_PRIORITY_TAB
import com.example.vayu.ui.components.LibraryLoadingSkeletonContent
import com.example.vayu.ui.components.AlreadyInPlaylistDialog
import com.example.vayu.ui.components.PlaylistCoverBox
import com.example.vayu.ui.components.PlaylistEditorDialog
import com.example.vayu.ui.components.RegisterJumpToCurrentTrackTarget
import com.example.vayu.ui.components.SelectionActionBar
import com.example.vayu.ui.components.SelectionTopBar
import com.example.vayu.ui.components.TrackArtworkBox
import com.example.vayu.ui.components.TrackFormatBadge
import com.example.vayu.ui.components.TrackSortBottomSheet
import com.example.vayu.ui.components.TrackThumbnail
import com.example.vayu.ui.components.VayuDialog
import com.example.vayu.ui.components.VayuSheet
import com.example.vayu.ui.components.VayuTextField
import com.example.vayu.ui.components.rememberCollapsingHeaderConnection
import com.example.vayu.ui.components.rememberCollapsingHeaderState
import com.example.vayu.ui.components.rememberTrackSelectionState
import com.example.vayu.ui.navigation.SharedCoverType
import com.example.vayu.ui.navigation.buildSharedCoverKey
import com.example.vayu.ui.navigation.sharedCoverBounds
import com.example.vayu.ui.player.formatTime
import com.example.vayu.ui.theme.ThemePaletteCache
import kotlin.math.max

@Composable
fun PlaylistsScreen(
    contentPadding: PaddingValues,
    onOpenPlaylist: (Long) -> Unit,
    modifier: Modifier = Modifier,
    selectedPlaylistId: Long? = null,
    onOpenSmartPlaylist: (SmartPlaylistType) -> Unit = {},
    selectedSmartPlaylistType: SmartPlaylistType? = null,
    enableSharedElement: Boolean = true,
    viewModel: PlaylistsViewModel = hiltViewModel(),
) {
    val tabState by viewModel.tabUiState.collectAsStateWithLifecycle()
    val coverAppearance = resolveCoverAppearance(tabState.themeMode)
    val spacing = VayuThemeTokens.spacing
    val adaptive = LocalVayuAdaptiveLayout.current
    val dockOverlayMetrics = LocalVayuDockOverlayMetrics.current
    val enableSharedCover = enableSharedElement && !adaptive.useTwoPaneMasterDetail
    val compactListState = rememberLazyListState()
    val wideGridState = rememberLazyGridState()
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current
    val isCompact = adaptive.widthSizeClass == WindowWidthSizeClass.Compact
    val headerState = rememberCollapsingHeaderState()
    val headerConnection = rememberCollapsingHeaderConnection(
        headerState = headerState,
        topScrollOffsetPx = {
            if (isCompact) {
                if (compactListState.firstVisibleItemIndex == 0) compactListState.firstVisibleItemScrollOffset else null
            } else {
                if (wideGridState.firstVisibleItemIndex == 0) wideGridState.firstVisibleItemScrollOffset else null
            }
        },
    )
    val colors = VayuThemeTokens.colors
    var headerHeightPx by remember { mutableIntStateOf(0) }
    var pillsHeightPx by remember { mutableIntStateOf(0) }
    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val statusBarTopPx = with(density) { statusBarTopDp.toPx() }
    val topChromeDp = statusBarTopDp + with(density) { (headerHeightPx + pillsHeightPx).toDp() }
    val listBackdropSource = rememberVayuBackdropSource()
    val topPillScrollThresholdPx = with(density) { VayuGlassSpec.TOP_PILL_SCROLL_THRESHOLD_DP.toPx() }
    val topPillAlphaState = remember(
        compactListState,
        wideGridState,
        isCompact,
        topPillScrollThresholdPx,
        motion.reducedMotion,
        colors,
    ) {
        derivedStateOf {
            val scrollOffsetPx = if (isCompact) {
                if (compactListState.firstVisibleItemIndex > 0) {
                    topPillScrollThresholdPx
                } else {
                    compactListState.firstVisibleItemScrollOffset.toFloat()
                }
            } else {
                if (wideGridState.firstVisibleItemIndex > 0) {
                    topPillScrollThresholdPx
                } else {
                    wideGridState.firstVisibleItemScrollOffset.toFloat()
                }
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

    var showCreateDialog by remember { mutableStateOf(false) }
    var playlistToEdit by remember { mutableStateOf<Playlist?>(null) }
    var playlistToDelete by remember { mutableStateOf<Playlist?>(null) }

    val playlists = tabState.playlists
    val smartPlaylists = tabState.smartPlaylists
    val isScanningAndEmpty = tabState.isScanning && smartPlaylists.isEmpty() && playlists.isEmpty()

    val resolveTintPalette: suspend (PlaylistTintSource, CoverAppearance) -> CoverPalette? =
        remember(viewModel) {
            { source, appearance ->
                when (source) {
                    is PlaylistTintSource.CustomFile -> viewModel.resolveCustomCoverPalette(
                        coverPath = source.coverPath,
                        updatedAtMs = source.updatedAtMs,
                        appearance = appearance,
                    )
                    is PlaylistTintSource.TrackCover -> viewModel.resolveTrackCoverPalette(
                        track = source.track,
                        appearance = appearance,
                    )
                }
            }
        }

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(headerConnection),
    ) {
        if (isScanningAndEmpty) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        top = topChromeDp,
                        bottom = contentPadding.calculateBottomPadding(),
                    ),
            ) {
                LibraryLoadingSkeletonContent()
            }
        } else if (isCompact) {
            LazyColumn(
                state = compactListState,
                modifier = Modifier
                    .fillMaxSize()
                    .vayuBackdropSource(listBackdropSource)
                    .verticalEdgeFade(
                        listState = compactListState,
                        topEdgeInsetPx = { statusBarTopPx + headerState.visibleHeightPx + pillsHeightPx.toFloat() },
                        bottomEdgeInsetPx = { dockOverlayMetrics.bottomLineInsetPx(isTabScreen = true) },
                        enableTopFade = false,
                        enableBottomFade = false,
                    ),
                contentPadding = PaddingValues(
                    start = spacing.screenHorizontal,
                    end = spacing.screenHorizontal,
                    top = topChromeDp + spacing.compact,
                    bottom = contentPadding.calculateBottomPadding() + spacing.component,
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.standard),
            ) {
                if (smartPlaylists.isNotEmpty()) {
                    item(key = "smart_pill", contentType = "smart_lists_pill") {
                        SmartListsPill(
                            smartPlaylists = smartPlaylists,
                            expanded = tabState.isSmartListsExpanded,
                            selectedSmartPlaylistType = selectedSmartPlaylistType,
                            enableSharedCover = enableSharedCover,
                            onToggleExpanded = viewModel::toggleSmartListsExpanded,
                            onOpenSmartPlaylist = onOpenSmartPlaylist,
                            onPlaySmartPlaylist = viewModel::playSmartPlaylist,
                            onShuffleSmartPlaylist = viewModel::shuffleSmartPlaylist,
                        )
                    }
                }

                item(key = "playlists_header", contentType = "section_header") {
                    PlaylistsSectionHeader(
                        title = "Playlists",
                        modifier = if (smartPlaylists.isNotEmpty()) {
                            Modifier.padding(top = spacing.compact)
                        } else {
                            Modifier
                        },
                    )
                }

                if (playlists.isEmpty()) {
                    item(key = "playlists_empty", contentType = "empty_state") {
                        PlaylistsEmptySection()
                    }
                } else {
                    items(
                        items = playlists,
                        key = { "playlist:${it.id}" },
                        contentType = { "playlist" },
                    ) { playlist ->
                        val animateItems = !motion.reducedMotion && !compactListState.isScrollInProgress
                        Box(
                            modifier = Modifier.animateItem(
                                fadeInSpec = if (animateItems) motion.shortFade() else null,
                                placementSpec = if (animateItems) motion.intOffsetSpring() else null,
                                fadeOutSpec = if (animateItems) motion.shortFade() else null,
                            ),
                        ) {
                        PlaylistRowCard(
                            playlist = playlist,
                            isSelected = selectedPlaylistId != null && playlist.id == selectedPlaylistId,
                            isActive = isPlaylistCardActive(playlist.id, tabState.activePlaylistId),
                            isPlaying = isPlaylistCardActive(playlist.id, tabState.activePlaylistId) && tabState.isPlaying,
                            enableSharedCover = enableSharedCover,
                            dynamicArtworkEnabled = tabState.dynamicArtworkEnabled,
                            coverAppearance = coverAppearance,
                            resolvePalette = resolveTintPalette,
                            onClick = { onOpenPlaylist(playlist.id) },
                            onPlay = { viewModel.playPlaylist(playlist.id) },
                            onShuffle = { viewModel.shufflePlaylist(playlist.id) },
                            onEdit = { playlistToEdit = playlist },
                            onDelete = { playlistToDelete = playlist },
                            onTogglePin = { viewModel.togglePinPlaylist(playlist) },
                        )
                        }
                    }
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val cols = computeAdaptiveGridColumns(
                    availableWidthDp = maxWidth.value.toInt(),
                    horizontalPaddingDp = 40,
                    minCellWidthDp = 340,
                    minColumns = 1,
                )
                LazyVerticalGrid(
                    state = wideGridState,
                    columns = GridCells.Fixed(cols),
                    modifier = Modifier
                        .fillMaxSize()
                        .vayuBackdropSource(listBackdropSource)
                        .verticalEdgeFade(
                            gridState = wideGridState,
                            topEdgeInsetPx = { statusBarTopPx + headerState.visibleHeightPx + pillsHeightPx.toFloat() },
                            bottomEdgeInsetPx = { dockOverlayMetrics.bottomLineInsetPx(isTabScreen = true) },
                            enableTopFade = false,
                            enableBottomFade = false,
                        ),
                    contentPadding = PaddingValues(
                        start = spacing.screenHorizontal,
                        end = spacing.screenHorizontal,
                        top = topChromeDp + spacing.compact,
                        bottom = contentPadding.calculateBottomPadding() + spacing.component,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(spacing.standard),
                    verticalArrangement = Arrangement.spacedBy(spacing.standard),
                ) {
                    if (smartPlaylists.isNotEmpty()) {
                        item(
                            key = "smart_pill",
                            contentType = "smart_lists_pill",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            SmartListsPill(
                                smartPlaylists = smartPlaylists,
                                expanded = tabState.isSmartListsExpanded,
                                selectedSmartPlaylistType = selectedSmartPlaylistType,
                                enableSharedCover = enableSharedCover,
                                onToggleExpanded = viewModel::toggleSmartListsExpanded,
                                onOpenSmartPlaylist = onOpenSmartPlaylist,
                                onPlaySmartPlaylist = viewModel::playSmartPlaylist,
                                onShuffleSmartPlaylist = viewModel::shuffleSmartPlaylist,
                            )
                        }
                    }

                    item(
                        key = "playlists_header",
                        contentType = "section_header",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        PlaylistsSectionHeader(
                            title = "Playlists",
                            modifier = if (smartPlaylists.isNotEmpty()) {
                                Modifier.padding(top = spacing.compact)
                            } else {
                                Modifier
                            },
                        )
                    }

                    if (playlists.isEmpty()) {
                        item(
                            key = "playlists_empty",
                            contentType = "empty_state",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            PlaylistsEmptySection()
                        }
                    } else {
                        items(
                            items = playlists,
                            key = { "playlist:${it.id}" },
                            contentType = { "playlist" },
                        ) { playlist ->
                            val animateItems = !motion.reducedMotion && !wideGridState.isScrollInProgress
                            Box(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = if (animateItems) motion.shortFade() else null,
                                    placementSpec = if (animateItems) motion.intOffsetSpring() else null,
                                    fadeOutSpec = if (animateItems) motion.shortFade() else null,
                                ),
                            ) {
                            PlaylistRowCard(
                                playlist = playlist,
                                isSelected = selectedPlaylistId != null && playlist.id == selectedPlaylistId,
                                isActive = isPlaylistCardActive(playlist.id, tabState.activePlaylistId),
                                isPlaying = isPlaylistCardActive(playlist.id, tabState.activePlaylistId) && tabState.isPlaying,
                                enableSharedCover = enableSharedCover,
                                dynamicArtworkEnabled = tabState.dynamicArtworkEnabled,
                                coverAppearance = coverAppearance,
                                resolvePalette = resolveTintPalette,
                                onClick = { onOpenPlaylist(playlist.id) },
                                onPlay = { viewModel.playPlaylist(playlist.id) },
                                onShuffle = { viewModel.shufflePlaylist(playlist.id) },
                                onEdit = { playlistToEdit = playlist },
                                onDelete = { playlistToDelete = playlist },
                                onTogglePin = { viewModel.togglePinPlaylist(playlist) },
                            )
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = statusBarTopDp)
                .clipToBounds(),
        ) {
            PlaylistsHeader(
                playlistCount = playlists.size,
                isScanningAndEmpty = isScanningAndEmpty,
                modifier = Modifier
                    .graphicsLayer { translationY = headerState.offsetPx }
                    .onSizeChanged { size ->
                        if (headerHeightPx != size.height) {
                            headerHeightPx = size.height
                        }
                        headerState.updateHeight(size.height.toFloat())
                    },
            )
        }

        FloatingPillsRow(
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
            horizontalPaddingDp = 16,
            itemSpacingDp = 8,
        ) {
            NewPlaylistPill(
                backdrop = listBackdropSource,
                veilAlphaProvider = topPillAlphaProvider,
                onClick = { showCreateDialog = true },
            )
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
private fun PlaylistsHeader(
    playlistCount: Int,
    isScanningAndEmpty: Boolean,
    modifier: Modifier = Modifier,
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
    val countLabel = if (playlistCount == 1) "1 playlist" else "$playlistCount playlists"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .padding(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = spacing.component,
                bottom = spacing.compact,
            ),
    ) {
        VayuColorText(
            text = "Playlists",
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
}

@Composable
private fun NewPlaylistPill(
    backdrop: VayuBackdropSource,
    veilAlphaProvider: () -> Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val actionLabelStyle = remember(typography.trackTitle) {
        typography.trackTitle.copy(
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Row(
        modifier = modifier
            .heightIn(min = spacing.minTouchTarget)
            .pressScale(interactionSource)
            .clip(CircleShape)
            .glass(
                style = GlassStyle.Floating,
                shape = CircleShape,
                veilAlphaProvider = veilAlphaProvider,
                surfaceRole = SurfaceRole.PILL,
                isSelected = true,
                backdrop = backdrop,
                blurRadius = VayuGlassSpec.PILL_BLUR_RADIUS,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = spacing.component, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        VayuTintedIcon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = { colors.accentText },
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(spacing.iconGap))
        VayuColorText(
            text = "New playlist",
            style = actionLabelStyle,
            color = { colors.accentText },
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun PlaylistsSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val headerStyle = remember(typography.sectionHeading) {
        typography.sectionHeading.copy(
            fontSize = 20.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
        )
    }

    VayuColorText(
        text = title,
        style = headerStyle,
        color = { colors.primaryText },
        modifier = modifier
            .fillMaxWidth()
            .semantics { heading() },
    )
}

@Composable
private fun PlaylistsEmptySection(
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Column(
        modifier = modifier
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
            text = "Create a playlist to get started.",
            style = typography.body,
            color = { colors.secondaryText },
            textAlign = TextAlign.Center,
        )
    }
}

@Immutable
private sealed interface PlaylistTintSource {
    data class CustomFile(val coverPath: String, val updatedAtMs: Long) : PlaylistTintSource
    data class TrackCover(val track: Track) : PlaylistTintSource
}

private class PlaylistTintAnimationState(
    val colorState: State<Color?>,
    val alphaState: State<Float>,
)

@Composable
private fun rememberPlaylistTintAnimationState(
    tintSource: PlaylistTintSource?,
    dynamicArtworkEnabled: Boolean,
    coverAppearance: CoverAppearance,
    resolvePalette: suspend (PlaylistTintSource, CoverAppearance) -> CoverPalette?,
): PlaylistTintAnimationState {
    val motion = VayuThemeTokens.motion
    val cacheKey: CoverPaletteCacheKey? = remember(
        tintSource,
        dynamicArtworkEnabled,
        coverAppearance,
    ) {
        if (!dynamicArtworkEnabled || tintSource == null) {
            null
        } else {
            when (tintSource) {
                is PlaylistTintSource.CustomFile -> ThemePaletteCache.buildCustomCoverKey(
                    coverPath = tintSource.coverPath,
                    updatedAtMs = tintSource.updatedAtMs,
                    appearance = coverAppearance,
                )
                is PlaylistTintSource.TrackCover -> ThemePaletteCache.buildKey(
                    track = tintSource.track,
                    appearance = coverAppearance,
                )
            }
        }
    }

    val immediateCachedColor = remember(cacheKey) {
        if (cacheKey == null) {
            null
        } else {
            ThemePaletteCache.getCached(cacheKey)
                ?.takeIf { !it.isFallback }
                ?.let { Color(it.accent) }
        }
    }

    val colorState = remember(cacheKey) { mutableStateOf(immediateCachedColor) }
    val alphaAnimatable = remember(cacheKey) {
        Animatable(if (immediateCachedColor != null) 1f else 0f)
    }

    LaunchedEffect(cacheKey, motion.reducedMotion) {
        if (cacheKey == null || tintSource == null) {
            colorState.value = null
            alphaAnimatable.snapTo(0f)
            return@LaunchedEffect
        }
        val cached = ThemePaletteCache.getCached(cacheKey)
        if (cached != null) {
            val resolvedColor = if (cached.isFallback) null else Color(cached.accent)
            colorState.value = resolvedColor
            alphaAnimatable.snapTo(if (resolvedColor != null) 1f else 0f)
            return@LaunchedEffect
        }
        if (ThemePaletteCache.hasKnownNoArtwork(cacheKey.coverIdentity)) {
            colorState.value = null
            alphaAnimatable.snapTo(0f)
            return@LaunchedEffect
        }

        val extracted = resolvePalette(tintSource, coverAppearance)
        val extractedColor = extracted?.takeIf { !it.isFallback }?.let { Color(it.accent) }
        colorState.value = extractedColor
        if (extractedColor != null) {
            if (motion.reducedMotion) {
                alphaAnimatable.snapTo(1f)
            } else {
                alphaAnimatable.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = PLAYLIST_TINT_FADE_DURATION_MS,
                        easing = EaseOut,
                    ),
                )
            }
        } else {
            alphaAnimatable.snapTo(0f)
        }
    }

    return remember(colorState, alphaAnimatable) {
        PlaylistTintAnimationState(
            colorState = colorState,
            alphaState = alphaAnimatable.asState(),
        )
    }
}

@Composable
private fun PlaylistRowCard(
    playlist: Playlist,
    isSelected: Boolean = false,
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    enableSharedCover: Boolean = true,
    dynamicArtworkEnabled: Boolean,
    coverAppearance: CoverAppearance,
    resolvePalette: suspend (PlaylistTintSource, CoverAppearance) -> CoverPalette?,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePin: () -> Unit = {},
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val listDensity = VayuThemeTokens.listDensity
    val coverShape = resolveCoverShape(VayuThemeTokens.coverShape, PlaylistCoverShape)
    val coverSize = listDensity.playlistRowCoverSize
    val density = LocalDensity.current
    val coverMaxDimPx = remember(density, coverSize) {
        with(density) { coverSize.roundToPx() }
    }
    var menuExpanded by remember { mutableStateOf(false) }

    val customCoverPath = playlist.customCoverPath?.takeIf { it.isNotBlank() }
    val firstTrack = playlist.coverTracks.firstOrNull() ?: playlist.coverTrack
    val tintSource = remember(customCoverPath, playlist.updatedAtMs, firstTrack) {
        when {
            customCoverPath != null -> PlaylistTintSource.CustomFile(
                coverPath = customCoverPath,
                updatedAtMs = playlist.updatedAtMs,
            )
            firstTrack != null -> PlaylistTintSource.TrackCover(firstTrack)
            else -> null
        }
    }

    val countText = remember(playlist.trackCount) {
        if (playlist.trackCount == 1) "1 track" else "${playlist.trackCount} tracks"
    }

    val baseAccessibilityLabel = if (playlist.pinnedAt != null) {
        "Pinned, ${playlist.name}, $countText"
    } else {
        "${playlist.name}, $countText"
    }
    val accessibilityLabel = if (isActive) {
        "$baseAccessibilityLabel, ${if (isPlaying) "playing" else "paused"}"
    } else {
        baseAccessibilityLabel
    }

    PlaylistCardShell(
        title = playlist.name,
        countText = countText,
        accessibilityLabel = accessibilityLabel,
        isSelected = isSelected,
        isActive = isActive,
        isPlaying = isPlaying,
        showAutoBadge = false,
        isPinned = playlist.pinnedAt != null,
        tintSource = tintSource,
        dynamicArtworkEnabled = dynamicArtworkEnabled,
        coverAppearance = coverAppearance,
        resolvePalette = resolvePalette,
        onClick = onClick,
        cover = {
            val sharedCoverKey = remember(enableSharedCover, playlist.id) {
                if (enableSharedCover) {
                    buildSharedCoverKey(SharedCoverType.PLAYLIST, playlist.id.toString())
                } else {
                    null
                }
            }
            PlaylistCoverBox(
                playlist = playlist,
                shape = coverShape,
                largePlaceholder = false,
                maxDimensionPx = coverMaxDimPx,
                sharedCoverKey = sharedCoverKey,
                modifier = Modifier
                    .size(coverSize)
                    .sharedCoverBounds(
                        sharedKey = sharedCoverKey,
                        shape = coverShape,
                        zIndexInOverlay = 0f,
                    ),
            )
        },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlaylistRowActionButtons(
                    playlistName = playlist.name,
                    enabled = playlist.trackCount > 0,
                    onPlay = onPlay,
                    onShuffle = onShuffle,
                )
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.Unspecified,
                            disabledContainerColor = Color.Transparent,
                            disabledContentColor = Color.Unspecified,
                        ),
                        modifier = Modifier
                            .size(spacing.minTouchTarget)
                            .semantics(mergeDescendants = true) {},
                    ) {
                        VayuTintedIcon(
                            imageVector = VayuIcons.More,
                            contentDescription = "Playlist options for ${playlist.name}",
                            tint = { colors.secondaryText },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        },
    )

    if (menuExpanded) {
        VayuSheet(
            onDismissRequest = { menuExpanded = false },
            paneTitle = playlist.name,
        ) {
            ActionRow(
                icon = VayuIcons.Pin,
                label = if (playlist.pinnedAt != null) "Unpin" else "Pin to top",
                onClick = {
                    menuExpanded = false
                    onTogglePin()
                },
            )
            ActionRow(
                icon = VayuIcons.Edit,
                label = "Edit",
                onClick = {
                    menuExpanded = false
                    onEdit()
                },
            )
            ActionGroupDivider()
            ActionRow(
                icon = VayuIcons.Delete,
                label = "Delete",
                isDestructive = true,
                onClick = {
                    menuExpanded = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun SmartListsPill(
    smartPlaylists: List<SmartPlaylist>,
    expanded: Boolean,
    selectedSmartPlaylistType: SmartPlaylistType?,
    enableSharedCover: Boolean,
    onToggleExpanded: () -> Unit,
    onOpenSmartPlaylist: (SmartPlaylistType) -> Unit,
    onPlaySmartPlaylist: (SmartPlaylist) -> Unit,
    onShuffleSmartPlaylist: (SmartPlaylist) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion
    val headerInteractionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val titleStyle = remember(typography.trackTitle) {
        typography.trackTitle.copy(
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val countStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = motion.floatSpring(),
        label = "smart_lists_chevron",
    )

    val titleText = stringResource(R.string.playlists_smart_lists_title)
    val stateDesc = stringResource(
        if (expanded) R.string.playlists_smart_lists_expanded else R.string.playlists_smart_lists_collapsed,
    )
    val headerA11yLabel = if (smartPlaylists.size == 1) {
        stringResource(R.string.playlists_smart_lists_cd_one)
    } else {
        stringResource(R.string.playlists_smart_lists_cd_many, smartPlaylists.size)
    }

    val expandEnter = remember(motion) {
        if (motion.reducedMotion) {
            EnterTransition.None
        } else {
            expandVertically(
                animationSpec = motion.intSizeSpring(),
                expandFrom = Alignment.Top,
            ) + fadeIn(animationSpec = motion.shortTween(180))
        }
    }
    val expandExit = remember(motion) {
        if (motion.reducedMotion) {
            ExitTransition.None
        } else {
            shrinkVertically(
                animationSpec = motion.intSizeSpring(),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(animationSpec = motion.shortTween(140))
        }
    }

    val shapes = VayuThemeTokens.shapes
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shapes.card)
            .drawWithCache {
                val strokePx = max(1f, 1.dp.toPx())
                val halfStroke = strokePx * 0.5f
                val outerRadiusPx = shapes.cardRadiusDp.toPx()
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
                    drawRoundRect(
                        color = colors.border,
                        topLeft = borderTopLeft,
                        size = borderSize,
                        cornerRadius = borderCorner,
                        style = stroke,
                    )
                }
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SMART_LIST_PILL_MIN_HEIGHT)
                .pressScale(headerInteractionSource)
                .clickable(
                    interactionSource = headerInteractionSource,
                    indication = indication,
                    role = Role.Button,
                    onClick = onToggleExpanded,
                )
                .semantics(mergeDescendants = true) {
                    stateDescription = stateDesc
                    contentDescription = headerA11yLabel
                }
                .padding(horizontal = SMART_LIST_PILL_HORIZONTAL_PADDING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VayuColorText(
                text = titleText,
                style = titleStyle,
                color = { colors.primaryText },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(spacing.compact))
            VayuColorText(
                text = smartPlaylists.size.toString(),
                style = countStyle,
                color = { colors.secondaryText },
                maxLines = 1,
                softWrap = false,
            )
            Spacer(modifier = Modifier.weight(1f))
            VayuTintedIcon(
                imageVector = VayuIcons.ChevronDown,
                contentDescription = null,
                tint = { colors.secondaryText },
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = chevronRotation },
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandEnter,
            exit = expandExit,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    color = colors.divider,
                    thickness = 1.dp,
                    modifier = Modifier.padding(horizontal = SMART_LIST_PILL_HORIZONTAL_PADDING),
                )
                smartPlaylists.forEachIndexed { index, smartPlaylist ->
                    key(smartPlaylist.id) {
                        if (index > 0) {
                            HorizontalDivider(
                                color = colors.divider,
                                thickness = 1.dp,
                                modifier = Modifier.padding(horizontal = SMART_LIST_PILL_HORIZONTAL_PADDING),
                            )
                        }
                        SmartListExpandedRow(
                            smartPlaylist = smartPlaylist,
                            isSelected = selectedSmartPlaylistType == smartPlaylist.type,
                            enableSharedCover = enableSharedCover,
                            onClick = { onOpenSmartPlaylist(smartPlaylist.type) },
                            onPlay = { onPlaySmartPlaylist(smartPlaylist) },
                            onShuffle = { onShuffleSmartPlaylist(smartPlaylist) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartListExpandedRow(
    smartPlaylist: SmartPlaylist,
    isSelected: Boolean,
    enableSharedCover: Boolean,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val listDensity = VayuThemeTokens.listDensity
    val coverShape = resolveCoverShape(VayuThemeTokens.coverShape, SmartListRowCoverShape)
    val coverSize = listDensity.smartListRowCoverSize
    val density = LocalDensity.current
    val isLargeFontScale = density.fontScale >= PLAYLIST_LARGE_FONT_SCALE_THRESHOLD
    val coverMaxDimPx = remember(density, coverSize) {
        with(density) { coverSize.roundToPx() }
    }

    val titleStyle = remember(typography.trackTitle) {
        typography.trackTitle.copy(
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val countStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }
    val badgeStyle = remember(typography.supportingLabel) {
        typography.supportingLabel.copy(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.05.em,
        )
    }

    val countText = remember(smartPlaylist.trackCount) {
        if (smartPlaylist.trackCount == 1) "1 track" else "${smartPlaylist.trackCount} tracks"
    }
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val surfaceStyle = LocalSurfaceStyle.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = listDensity.smartListRowMinHeight)
            .drawBehind {
                if (isSelected) {
                    drawRect(colors.selectedFill)
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = "${smartPlaylist.title}, $countText, automatic list"
                if (isSelected) {
                    selected = true
                }
            }
            .padding(
                horizontal = SMART_LIST_PILL_HORIZONTAL_PADDING,
                vertical = spacing.compact,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val sharedCoverKey = remember(enableSharedCover, smartPlaylist.type) {
            if (enableSharedCover) {
                buildSharedCoverKey(SharedCoverType.SMART_PLAYLIST, smartPlaylist.type.routeKey)
            } else {
                null
            }
        }
        TrackArtworkBox(
            track = smartPlaylist.coverTrack,
            fallbackSeed = smartPlaylist.title,
            shape = coverShape,
            largePlaceholder = false,
            badgeLabel = null,
            maxDimensionPx = coverMaxDimPx,
            sharedCoverKey = sharedCoverKey,
            modifier = Modifier
                .size(coverSize)
                .sharedCoverBounds(
                    sharedKey = sharedCoverKey,
                    shape = coverShape,
                    zIndexInOverlay = 0f,
                ),
        )

        Spacer(modifier = Modifier.width(spacing.standard))

        Column(modifier = Modifier.weight(1f)) {
            if (!isLargeFontScale) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                ) {
                    VayuColorText(
                        text = smartPlaylist.title,
                        style = titleStyle,
                        color = { if (isSelected) colors.accentText else colors.primaryText },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    SmartListAutoBadge(badgeStyle = badgeStyle)
                }
            } else {
                VayuColorText(
                    text = smartPlaylist.title,
                    style = titleStyle,
                    color = { if (isSelected) colors.accentText else colors.primaryText },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(spacing.iconGap))
                SmartListAutoBadge(badgeStyle = badgeStyle)
            }
            Spacer(modifier = Modifier.height(2.dp))
            VayuColorText(
                text = countText,
                style = countStyle,
                color = { colors.secondaryText },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(spacing.iconGap))

        PlaylistRowActionButtons(
            playlistName = smartPlaylist.title,
            enabled = smartPlaylist.trackCount > 0,
            onPlay = onPlay,
            onShuffle = onShuffle,
        )
    }
}

@Composable
private fun PlaylistRowActionButtons(
    playlistName: String,
    enabled: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaylistRoundIconButton(
            icon = VayuIcons.Play,
            contentDescription = "Play $playlistName",
            highlighted = true,
            enabled = enabled,
            onClick = onPlay,
        )
        PlaylistRoundIconButton(
            icon = VayuIcons.Shuffle,
            contentDescription = "Shuffle $playlistName",
            highlighted = false,
            enabled = enabled,
            onClick = onShuffle,
        )
    }
}

@Composable
private fun PlaylistRoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    highlighted: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val surfaceStyle = LocalSurfaceStyle.current

    val disabledTapConsumer = if (!enabled) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                while (true) {
                    val event = awaitPointerEvent()
                    event.changes.forEach { it.consume() }
                    if (event.changes.none { it.pressed }) break
                }
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(spacing.minTouchTarget)
            .alpha(if (enabled) 1f else 0.45f)
            .then(disabledTapConsumer)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(PLAYLIST_ROW_ACTION_CIRCLE_SIZE)
                .pressScale(interactionSource, enabled = enabled)
                .clip(CircleShape)
                .indication(interactionSource, indication)
                .drawWithCache {
                    val strokePx = max(1f, 1.dp.toPx())
                    val radius = (minOf(size.width, size.height) - strokePx) * 0.5f
                    val stroke = Stroke(width = strokePx)
                    onDrawBehind {
                        drawRect(colors.glassSurface)
                        if (highlighted) {
                            drawRect(colors.selectedFill)
                        }
                        drawCircle(
                            color = if (highlighted) colors.accent else colors.border,
                            radius = radius.coerceAtLeast(0f),
                            style = stroke,
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            VayuTintedIcon(
                imageVector = icon,
                contentDescription = null,
                tint = { if (highlighted) colors.accentText else colors.primaryText },
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PlaylistCardShell(
    title: String,
    countText: String,
    accessibilityLabel: String,
    isSelected: Boolean,
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    showAutoBadge: Boolean,
    isPinned: Boolean = false,
    tintSource: PlaylistTintSource?,
    dynamicArtworkEnabled: Boolean,
    coverAppearance: CoverAppearance,
    resolvePalette: suspend (PlaylistTintSource, CoverAppearance) -> CoverPalette?,
    onClick: () -> Unit,
    cover: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val listDensity = VayuThemeTokens.listDensity
    val motion = VayuThemeTokens.motion
    val isLargeFontScale = LocalDensity.current.fontScale >= PLAYLIST_LARGE_FONT_SCALE_THRESHOLD
    val highlightProgressState = animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = if (motion.reducedMotion) {
            snap()
        } else {
            tween(durationMillis = ACTIVE_PLAYLIST_HIGHLIGHT_MS, easing = FastOutSlowInEasing)
        },
        label = "activePlaylistHighlight",
    )
    val equalizerMode = resolvePlaylistEqualizerMode(
        isActive = isActive,
        isPlaying = isPlaying,
        reducedMotion = motion.reducedMotion,
    )

    val titleStyle = remember(typography.trackTitle) {
        typography.trackTitle.copy(
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val countStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }
    val badgeStyle = remember(typography.supportingLabel) {
        typography.supportingLabel.copy(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.05.em,
        )
    }

    val tintState = rememberPlaylistTintAnimationState(
        tintSource = tintSource,
        dynamicArtworkEnabled = dynamicArtworkEnabled,
        coverAppearance = coverAppearance,
        resolvePalette = resolvePalette,
    )

    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val surfaceStyle = LocalSurfaceStyle.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = listDensity.playlistRowMinHeight)
            .pressScale(interactionSource)
            .clip(shapes.card)
            .drawWithCache {
                val strokePx = max(1f, 1.dp.toPx())
                val halfStroke = strokePx * 0.5f
                val outerRadiusPx = shapes.cardRadiusDp.toPx()
                val innerRadiusPx = (outerRadiusPx - halfStroke).coerceAtLeast(0f)
                val borderCorner = CornerRadius(innerRadiusPx, innerRadiusPx)
                val borderTopLeft = Offset(halfStroke, halfStroke)
                val borderSize = Size(
                    width = (size.width - strokePx).coerceAtLeast(0f),
                    height = (size.height - strokePx).coerceAtLeast(0f),
                )
                val stroke = Stroke(width = strokePx)
                val activeStrokePx = 1.5.dp.toPx()
                val activeHalfStroke = activeStrokePx * 0.5f
                val activeInnerRadiusPx = (outerRadiusPx - activeHalfStroke).coerceAtLeast(0f)
                val activeBorderCorner = CornerRadius(activeInnerRadiusPx, activeInnerRadiusPx)
                val activeBorderTopLeft = Offset(activeHalfStroke, activeHalfStroke)
                val activeBorderSize = Size(
                    width = (size.width - activeStrokePx).coerceAtLeast(0f),
                    height = (size.height - activeStrokePx).coerceAtLeast(0f),
                )
                val activeStroke = Stroke(width = activeStrokePx)
                val gradientEnd = Offset(size.width, size.height)
                var cachedStartColor = Color.Unspecified
                var cachedSurfaceFill = Color.Unspecified
                var cachedTintBrush: Brush? = null
                onDrawBehind {
                    val gradientsAllowed = decorativeGradientsEnabled(
                        coverGradientEnabled = true,
                        surfaceStyle = surfaceStyle,
                    )
                    val surfaceFill = colors.glassSurface
                    val tintColor = tintState.colorState.value
                    val tintAlpha = tintState.alphaState.value
                    if (gradientsAllowed && tintColor != null && tintAlpha > 0f) {
                        val startColor = tintColor
                            .copy(alpha = PLAYLIST_TINT_MIX_ALPHA * tintAlpha)
                            .compositeOver(surfaceFill)
                        val brush = if (
                            cachedTintBrush != null &&
                            cachedStartColor == startColor &&
                            cachedSurfaceFill == surfaceFill
                        ) {
                            cachedTintBrush!!
                        } else {
                            Brush.linearGradient(
                                colors = listOf(startColor, surfaceFill),
                                start = Offset.Zero,
                                end = gradientEnd,
                            ).also {
                                cachedStartColor = startColor
                                cachedSurfaceFill = surfaceFill
                                cachedTintBrush = it
                            }
                        }
                        drawRect(brush = brush)
                    } else {
                        drawRect(surfaceFill)
                    }
                    if (isSelected) {
                        drawRect(colors.selectedFill)
                    }
                    val highlightProgress = highlightProgressState.value
                    if (highlightProgress > 0.001f) {
                        drawRect(
                            color = colors.accent.copy(
                                alpha = ACTIVE_PLAYLIST_TINT_ALPHA * highlightProgress,
                            ),
                        )
                    }
                    drawRoundRect(
                        color = if (isSelected) colors.accent else colors.border,
                        topLeft = borderTopLeft,
                        size = borderSize,
                        cornerRadius = borderCorner,
                        style = stroke,
                    )
                    if (highlightProgress > 0.001f) {
                        drawRoundRect(
                            color = colors.accent.copy(
                                alpha = ACTIVE_PLAYLIST_BORDER_ALPHA * highlightProgress,
                            ),
                            topLeft = activeBorderTopLeft,
                            size = activeBorderSize,
                            cornerRadius = activeBorderCorner,
                            style = activeStroke,
                        )
                    }
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = accessibilityLabel
                if (isSelected) {
                    selected = true
                }
            }
            .padding(listDensity.playlistCardInnerPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        cover()

        Spacer(modifier = Modifier.width(spacing.standard))

        Column(modifier = Modifier.weight(1f)) {
            if (showAutoBadge && !isLargeFontScale) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                ) {
                    VayuColorText(
                        text = title,
                        style = titleStyle,
                        color = { if (isSelected || isActive) colors.accentText else colors.primaryText },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    SmartListAutoBadge(badgeStyle = badgeStyle)
                }
            } else if (isPinned) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.iconGap),
                ) {
                    VayuTintedIcon(
                        imageVector = VayuIcons.Pin,
                        contentDescription = "Pinned",
                        tint = { colors.accentText },
                        modifier = Modifier.size(14.dp),
                    )
                    VayuColorText(
                        text = title,
                        style = titleStyle,
                        color = { if (isSelected || isActive) colors.accentText else colors.primaryText },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (equalizerMode != PlaylistEqualizerMode.HIDDEN) {
                        PlaylistEqualizerIndicator(mode = equalizerMode)
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.iconGap),
                ) {
                    VayuColorText(
                        text = title,
                        style = titleStyle,
                        color = { if (isSelected || isActive) colors.accentText else colors.primaryText },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (equalizerMode != PlaylistEqualizerMode.HIDDEN) {
                        PlaylistEqualizerIndicator(mode = equalizerMode)
                    }
                }
                if (showAutoBadge) {
                    Spacer(modifier = Modifier.height(spacing.iconGap))
                    SmartListAutoBadge(badgeStyle = badgeStyle)
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            VayuColorText(
                text = countText,
                style = countStyle,
                color = { colors.secondaryText },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(spacing.iconGap))

        trailing()
    }
}

@Composable
private fun SmartListAutoBadge(
    badgeStyle: androidx.compose.ui.text.TextStyle,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    Box(
        modifier = modifier
            .clip(CircleShape)
            .drawBehind { drawRect(colors.selectedFill) }
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        VayuColorText(
            text = "Auto",
            style = badgeStyle,
            color = { colors.accentText },
            maxLines = 1,
            softWrap = false,
        )
    }
}

private val PLAYLIST_CARD_CORNER_RADIUS = 24.dp
private val PLAYLIST_CARD_COVER_CORNER_RADIUS = 16.dp
private val PLAYLIST_CARD_INNER_PADDING = 8.dp
private val PLAYLIST_CARD_MIN_HEIGHT = 96.dp
private val PLAYLIST_ROW_COVER_SIZE = 80.dp
private val PLAYLIST_ROW_ACTION_CIRCLE_SIZE = 38.dp
private val SMART_LIST_PILL_MIN_HEIGHT = 56.dp
private val SMART_LIST_PILL_HORIZONTAL_PADDING = 16.dp
private val SMART_LIST_ROW_MIN_HEIGHT = 72.dp
private val SMART_LIST_ROW_COVER_SIZE = 56.dp
private val SmartListRowCoverShape = RoundedCornerShape(14.dp)
private val PlaylistCardShape = RoundedCornerShape(PLAYLIST_CARD_CORNER_RADIUS)
private val PlaylistCoverShape = RoundedCornerShape(PLAYLIST_CARD_COVER_CORNER_RADIUS)
internal const val ACTIVE_PLAYLIST_TINT_ALPHA = 0.14f
private const val ACTIVE_PLAYLIST_BORDER_ALPHA = 0.70f
private const val ACTIVE_PLAYLIST_HIGHLIGHT_MS = 200
private const val PLAYLIST_TINT_MIX_ALPHA = 0.25f
private const val PLAYLIST_TINT_FADE_DURATION_MS = 200
private const val PLAYLIST_LARGE_FONT_SCALE_THRESHOLD = 1.5f

internal enum class PlaylistEqualizerMode {
    HIDDEN,
    STATIC,
    ANIMATED,
}

internal fun isPlaylistCardActive(
    cardPlaylistId: Long,
    activePlaylistId: Long?,
): Boolean = activePlaylistId != null && activePlaylistId == cardPlaylistId

internal fun resolvePlaylistEqualizerMode(
    isActive: Boolean,
    isPlaying: Boolean,
    reducedMotion: Boolean,
): PlaylistEqualizerMode = when {
    !isActive || reducedMotion -> PlaylistEqualizerMode.HIDDEN
    isPlaying -> PlaylistEqualizerMode.ANIMATED
    else -> PlaylistEqualizerMode.STATIC
}

@Composable
private fun PlaylistEqualizerIndicator(
    mode: PlaylistEqualizerMode,
    modifier: Modifier = Modifier,
) {
    when (mode) {
        PlaylistEqualizerMode.ANIMATED -> AnimatedPlaylistEqualizerBars(modifier = modifier)
        PlaylistEqualizerMode.STATIC -> StaticPlaylistEqualizerBars(modifier = modifier)
        PlaylistEqualizerMode.HIDDEN -> Unit
    }
}

@Composable
private fun AnimatedPlaylistEqualizerBars(
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "activePlaylistEqualizer")
    val bar0 = transition.animateFloat(
        initialValue = 0.30f,
        targetValue = 1.00f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(0),
        ),
        label = "eqBar0",
    )
    val bar1 = transition.animateFloat(
        initialValue = 0.30f,
        targetValue = 1.00f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 710, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(180),
        ),
        label = "eqBar1",
    )
    val bar2 = transition.animateFloat(
        initialValue = 0.30f,
        targetValue = 1.00f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 860, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(340),
        ),
        label = "eqBar2",
    )
    EqualizerBarRow(
        heights = listOf({ bar0.value }, { bar1.value }, { bar2.value }),
        modifier = modifier,
    )
}

@Composable
private fun StaticPlaylistEqualizerBars(
    modifier: Modifier = Modifier,
) {
    EqualizerBarRow(
        heights = listOf({ 0.40f }, { 0.90f }, { 0.60f }),
        modifier = modifier,
    )
}

@Composable
private fun EqualizerBarRow(
    heights: List<() -> Float>,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        for (heightFraction in heights) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleY = heightFraction().coerceIn(0.30f, 1.00f)
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .clip(CircleShape)
                    .drawBehind { drawRect(colors.accent) },
            )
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
    onOpenTrackOptions: (Track, List<Track>, (() -> Unit)?) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier,
    showBackButton: Boolean = true,
    isFrontScreen: Boolean = true,
    smartPlaylistType: SmartPlaylistType? = null,
    coverGradientEnabled: Boolean = true,
    coverGradientStrength: com.example.vayu.core.model.CoverGradientStrength = com.example.vayu.core.model.CoverGradientStrength.NORMAL,
    dynamicArtworkEnabled: Boolean = true,
    isDarkAppearance: Boolean = false,
    embeddedArtworkLoader: EmbeddedArtworkLoader? = null,
    viewModel: PlaylistsViewModel = hiltViewModel(),
) {
    val isReadOnly = smartPlaylistType != null
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val recordListeningHistory by viewModel.recordListeningHistory.collectAsStateWithLifecycle()
    val detailsFlow = remember(playlistId, smartPlaylistType) {
        if (smartPlaylistType != null) {
            viewModel.observeSmartPlaylistDetails(smartPlaylistType)
        } else {
            viewModel.observePlaylistDetails(playlistId)
        }
    }
    val details by detailsFlow.collectAsStateWithLifecycle(initialValue = null)

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val adaptive = LocalVayuAdaptiveLayout.current
    val heroSharedCoverKey = remember(showBackButton, adaptive.useTwoPaneMasterDetail, smartPlaylistType, playlistId) {
        if (showBackButton && !adaptive.useTwoPaneMasterDetail) {
            if (smartPlaylistType != null) {
                buildSharedCoverKey(SharedCoverType.SMART_PLAYLIST, smartPlaylistType.routeKey)
            } else {
                buildSharedCoverKey(SharedCoverType.PLAYLIST, playlistId.toString())
            }
        } else {
            null
        }
    }

    var menuExpanded by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showAddTracksSheet by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var isReorderMode by rememberSaveable(playlistId, smartPlaylistType) { mutableStateOf(false) }

    val density = LocalDensity.current
    val rowHeightPx = with(density) { 68.dp.toPx() }

    val isCustomOrder = !isReadOnly &&
        uiState.detailSortSpec.option == TrackSortOption.CUSTOM_ORDER &&
        uiState.detailSortSpec.ascending

    var isDragging by remember { mutableStateOf(false) }
    var localEntries by remember { mutableStateOf<List<PlaylistTrackEntry>>(emptyList()) }
    val remoteEntries = details?.entries.orEmpty()
    val sortedRemoteEntries = remember(
        isReadOnly,
        remoteEntries,
        uiState.detailSortSpec,
        uiState.playStats,
    ) {
        if (isReadOnly) {
            remoteEntries
        } else if (uiState.detailSortSpec.option == TrackSortOption.CUSTOM_ORDER) {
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
    LaunchedEffect(isReadOnly, selection.isActive, displayedEntries.size, isDragging) {
        if (isReadOnly || selection.isActive || (displayedEntries.size < 2 && !isDragging)) {
            isReorderMode = false
        }
    }
    BackHandler(enabled = selection.isActive) {
        selection.clear()
    }
    BackHandler(enabled = isReorderMode && !selection.isActive) {
        isReorderMode = false
    }

    var draggingEntryId by remember { mutableStateOf<Long?>(null) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var dragCurrentIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val listState = rememberLazyListState()
    val motion = VayuThemeTokens.motion
    val dockOverlayMetrics = LocalVayuDockOverlayMetrics.current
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

    val currentDetails = details
    val coverAppearance = if (isDarkAppearance) CoverAppearance.DARK else CoverAppearance.LIGHT
    val firstTrack = remember(remoteEntries) { remoteEntries.firstOrNull()?.track }
    val gradientSource = remember(
        isReadOnly,
        currentDetails?.playlist?.customCoverPath,
        currentDetails?.playlist?.updatedAtMs,
        firstTrack,
    ) {
        if (currentDetails == null) {
            resolveCoverGradientSource(route = CoverGradientRoute.OTHER)
        } else if (isReadOnly) {
            resolveCoverGradientSource(
                route = CoverGradientRoute.SMART_LIST_DETAIL,
                smartListFirstTrack = firstTrack,
            )
        } else {
            resolveCoverGradientSource(
                route = CoverGradientRoute.PLAYLIST_DETAIL,
                playlistCustomCoverPath = currentDetails.playlist.customCoverPath,
                playlistUpdatedAtMs = currentDetails.playlist.updatedAtMs,
                playlistFirstTrack = firstTrack,
            )
        }
    }
    val gradientStops = rememberCoverGradientStops(
        source = gradientSource,
        enabled = decorativeGradientsEnabled(coverGradientEnabled, LocalSurfaceStyle.current) && showBackButton,
        dynamicArtworkEnabled = dynamicArtworkEnabled,
        appearance = coverAppearance,
        embeddedArtworkLoader = embeddedArtworkLoader,
        strength = coverGradientStrength,
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (showBackButton) {
            CoverGradientBackground(targetStops = gradientStops)
        }
        if (currentDetails == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = contentPadding.calculateBottomPadding()),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Playlist not found",
                    style = typography.sectionHeading,
                    color = colors.secondaryText,
                )
            }
            DetailFloatingTopBar(
                title = "",
                showCompactBar = false,
                showBackButton = showBackButton,
                onBackClick = onNavigateBack,
                moreContentDescription = stringResource(R.string.detail_action_more_playlist),
                showMoreButton = false,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        } else {
            val playlist = currentDetails.playlist
            val tracksList = displayedEntries.map { it.track }
            val heroTracks = remember(remoteEntries) { remoteEntries.map { it.track } }
            val availableTracks = tracksList.filter {
                LibraryScopeFilter.isTrackVisible(it.relativePath, it.displayName, uiState.scopeConfig)
            }
            val smartListSubtitle = if (availableTracks.size == 1) {
                stringResource(R.string.detail_hero_subtitle_smart_list_one)
            } else {
                stringResource(R.string.detail_hero_subtitle_smart_list_other, availableTracks.size)
            }

            val detailHeaderCount = if (selection.isActive) 0 else 2
            val currentTrackLazyIndex = remember(displayedEntries, uiState.activeTrackId, detailHeaderCount, isDragging) {
                if (isDragging) {
                    null
                } else {
                    uiState.activeTrackId?.let { id ->
                        val idx = displayedEntries.indexOfFirst { it.track.mediaStoreId == id }
                        if (idx >= 0) detailHeaderCount + idx else null
                    }
                }
            }
            RegisterJumpToCurrentTrackTarget(
                listState = listState,
                targetIndex = currentTrackLazyIndex,
                enabled = isFrontScreen && !selection.isActive && !isDragging,
                priority = if (showBackButton) JUMP_PRIORITY_DETAIL else JUMP_PRIORITY_TAB,
                bottomOverlayInsetPx = {
                    if (selection.isActive) 0f else dockOverlayMetrics.bottomLineInsetPx(isTabScreen = !showBackButton)
                },
            )

            Column(modifier = Modifier.fillMaxSize()) {
                if (selection.isActive) {
                    SelectionTopBar(
                        selectedCount = selection.count,
                        allSelected = displayedEntries.isNotEmpty() &&
                            displayedEntries.all { selection.isSelected(it.entryId) },
                        onExitSelection = { selection.clear() },
                        onToggleSelectAll = {
                            selection.toggleSelectAll(displayedEntries.map { it.entryId })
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
                                enableTopFade = false,
                                enableBottomFade = false,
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
                                badgeLabel = stringResource(
                                    if (isReadOnly) {
                                        R.string.detail_hero_badge_smart_list
                                    } else {
                                        R.string.detail_hero_badge_playlist
                                    },
                                ),
                                title = playlist.name,
                                subtitle = if (isReadOnly) {
                                    smartListSubtitle
                                } else {
                                    stringResource(R.string.detail_hero_subtitle_playlist)
                                },
                                imageSource = DetailHeroImageSource.PlaylistOrSmartList(
                                    playlistId = playlist.id,
                                    customCoverPath = if (isReadOnly) null else playlist.customCoverPath,
                                    updatedAtMs = playlist.updatedAtMs,
                                    tracks = heroTracks,
                                ),
                                sharedCoverKey = heroSharedCoverKey,
                            )
                        }

                        item(key = "detail_actions", contentType = "detail_actions") {
                            DetailPlayShuffleRow(
                                onPlayAll = {
                                    viewModel.playTracks(
                                        tracksList,
                                        0,
                                        shuffleEnabled = false,
                                        sourcePlaylistId = if (!isReadOnly) playlistId else null,
                                    )
                                },
                                onShuffle = {
                                    viewModel.shuffleTracks(
                                        tracksList,
                                        sourcePlaylistId = if (!isReadOnly) playlistId else null,
                                    )
                                },
                                enabled = availableTracks.isNotEmpty() && !isReorderMode,
                                modifier = Modifier.padding(
                                    top = spacing.component,
                                    bottom = spacing.component,
                                ),
                            )
                        }

                        item(key = "playlist_info_block", contentType = "playlist_info_block") {
                            PlaylistInfoBlock(
                                infoState = details?.infoState ?: PlaylistInfoState(),
                                modifier = Modifier.padding(bottom = spacing.component),
                            )
                        }

                        if (smartPlaylistType?.isHistoryDriven == true && !recordListeningHistory) {
                            item(key = "history_recording_off_note", contentType = "history_note") {
                                Text(
                                    text = stringResource(R.string.smart_list_history_recording_off),
                                    style = typography.artistMetadata,
                                    color = colors.secondaryText,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = spacing.screenHorizontal,
                                            vertical = spacing.compact,
                                        ),
                                )
                            }
                        }
                    }

                    if (displayedEntries.isEmpty()) {
                        item(key = "playlist_empty_tracks", contentType = "empty_state") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.section),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                val emptyBody = if (isReadOnly) {
                                    if (smartPlaylistType == SmartPlaylistType.NEVER_PLAYED) {
                                        stringResource(R.string.smart_list_empty_never_played)
                                    } else {
                                        stringResource(R.string.smart_list_empty_default)
                                    }
                                } else {
                                    "Open the menu to add songs."
                                }
                                Text(
                                    text = if (isReadOnly) "No tracks" else "This playlist is empty",
                                    style = typography.trackTitle,
                                    color = colors.primaryText,
                                )
                                Spacer(modifier = Modifier.height(spacing.iconGap))
                                Text(
                                    text = emptyBody,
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
                            val animateItems = !motion.reducedMotion && !listState.isScrollInProgress
                            val isAvailable = LibraryScopeFilter.isTrackVisible(
                                relativePath = entry.track.relativePath,
                                displayName = entry.track.displayName,
                                config = uiState.scopeConfig,
                            )
                            Box(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = if (animateItems) motion.shortFade() else null,
                                    placementSpec = if (animateItems && !isRowDragging) motion.intOffsetSpring() else null,
                                    fadeOutSpec = if (animateItems) motion.shortFade() else null,
                                ),
                            ) {
                            PlaylistTrackRow(
                                entry = entry,
                                isCurrent = entry.track.mediaStoreId == uiState.activeTrackId,
                                isAvailable = isAvailable,
                                selectionMode = selection.isActive,
                                isSelected = selection.isSelected(entry.entryId),
                                isReorderMode = isReorderMode,
                                showDragHandle = isReorderMode && isCustomOrder && !selection.isActive,
                                dragTranslationY = if (isRowDragging) dragOffsetY else 0f,
                                onTap = {
                                    if (isReorderMode) {
                                        return@PlaylistTrackRow
                                    }
                                    if (selection.isActive) {
                                        selection.toggle(entry.entryId)
                                    } else if (isAvailable) {
                                        viewModel.playTracks(
                                            tracksList,
                                            index,
                                            sourcePlaylistId = if (!isReadOnly) playlistId else null,
                                        )
                                    } else {
                                        viewModel.notifyUnavailableTrack()
                                    }
                                },
                                onLongClick = {
                                    if (!isReorderMode) {
                                        selection.enter(entry.entryId)
                                    }
                                },
                                onMoreClick = {
                                    onOpenTrackOptions(
                                        entry.track,
                                        tracksList,
                                        if (!isReadOnly) {
                                            { viewModel.removeTrackWithUndo(playlistId, entry) }
                                        } else {
                                            null
                                        },
                                    )
                                },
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
                            viewModel.playTracks(
                                selectedTracks,
                                0,
                                sourcePlaylistId = if (!isReadOnly) playlistId else null,
                            )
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
                        removeLabel = if (isReadOnly) null else "Remove from playlist",
                        onRemoveFromContainer = if (isReadOnly) {
                            null
                        } else {
                            {
                                viewModel.removeTracksWithUndo(playlistId, selectedEntries)
                                selection.clear()
                            }
                        },
                        onDeleteFromDevice = {
                            onDeleteTracks(distinctTracks)
                            selection.clear()
                        },
                        modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()),
                    )
                }
            }

            if (!selection.isActive) {
                DetailFloatingTopBar(
                    title = playlist.name,
                    showCompactBar = showCompactBar,
                    showBackButton = showBackButton,
                    onBackClick = onNavigateBack,
                    moreContentDescription = stringResource(R.string.detail_action_more_playlist),
                    showMoreButton = !isReadOnly,
                    isReorderMode = isReorderMode,
                    onDoneReorder = { isReorderMode = false },
                    onOpenMenu = { menuExpanded = true },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }

            if (!isReadOnly && menuExpanded) {
                VayuSheet(
                    onDismissRequest = { menuExpanded = false },
                    paneTitle = stringResource(R.string.detail_action_more_playlist),
                ) {
                    ActionRow(
                        icon = VayuIcons.Add,
                        label = stringResource(R.string.detail_menu_add_songs),
                        onClick = {
                            menuExpanded = false
                            showAddTracksSheet = true
                        },
                    )
                    ActionRow(
                        icon = VayuIcons.Reorder,
                        label = stringResource(R.string.detail_menu_reorder),
                        enabled = displayedEntries.size > 1,
                        onClick = {
                            menuExpanded = false
                            if (!isCustomOrder) {
                                viewModel.setDetailSortSpec(
                                    TrackSortSpec(
                                        option = TrackSortOption.CUSTOM_ORDER,
                                        ascending = true,
                                    ),
                                )
                            }
                            isReorderMode = true
                        },
                    )
                    ActionRow(
                        icon = VayuIcons.Sort,
                        label = stringResource(R.string.detail_menu_sort),
                        onClick = {
                            menuExpanded = false
                            showSortSheet = true
                        },
                    )
                    ActionGroupDivider()
                    ActionRow(
                        icon = VayuIcons.Edit,
                        label = stringResource(R.string.detail_menu_rename),
                        onClick = {
                            menuExpanded = false
                            showEditDialog = true
                        },
                    )
                    ActionRow(
                        icon = VayuIcons.Image,
                        label = stringResource(R.string.detail_menu_change_cover),
                        onClick = {
                            menuExpanded = false
                            showEditDialog = true
                        },
                    )
                    ActionGroupDivider()
                    ActionRow(
                        icon = VayuIcons.Delete,
                        label = stringResource(R.string.detail_menu_delete_playlist),
                        isDestructive = true,
                        onClick = {
                            menuExpanded = false
                            showDeleteDialog = true
                        },
                    )
                }
            }

            if (!isReadOnly && showSortSheet) {
                TrackSortBottomSheet(
                    screen = SortScreen.PLAYLIST_DETAIL,
                    currentSort = uiState.detailSortSpec,
                    onSelectSort = viewModel::setDetailSortSpec,
                    onDismiss = { showSortSheet = false },
                )
            }

            if (!isReadOnly && showEditDialog) {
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

            if (!isReadOnly && showDeleteDialog) {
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

    if (!isReadOnly && showAddTracksSheet) {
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
        AlreadyInPlaylistDialog(
            duplicateCount = pending.duplicateCount,
            totalCount = pending.selectedTracks.size,
            onDismiss = viewModel::dismissMultiDuplicatePrompt,
            onAddAnyway = viewModel::confirmAddAllDuplicates,
            onSkipDuplicates = viewModel::confirmSkipDuplicates,
        )
    }
}

@Composable
private fun PlaylistInfoBlock(
    infoState: PlaylistInfoState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    val sizeText = remember(infoState.totalSizeBytes, context) {
        if (infoState.totalSizeBytes <= 0L) "0 B" else Formatter.formatFileSize(context, infoState.totalSizeBytes)
    }
    val lengthText = remember(infoState.totalDurationMs) {
        formatPlaylistDuration(infoState.totalDurationMs)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max)
            .padding(horizontal = spacing.screenHorizontal),
        horizontalArrangement = Arrangement.spacedBy(spacing.compact),
    ) {
        PlaylistInfoStatCard(
            label = "Songs",
            value = infoState.songCount.toString(),
            shape = shapes.smallCard,
            modifier = Modifier.weight(1f),
        )
        PlaylistInfoStatCard(
            label = "Length",
            value = lengthText,
            shape = shapes.smallCard,
            modifier = Modifier.weight(1f),
        )
        PlaylistInfoStatCard(
            label = "Size",
            value = sizeText,
            shape = shapes.smallCard,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PlaylistInfoStatCard(
    label: String,
    value: String,
    shape: androidx.compose.ui.graphics.Shape,
    modifier: Modifier = Modifier,
    highlightAccent: Boolean = false,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Column(
        modifier = modifier
            .fillMaxHeight()
            .vayuSurface(shape = shape)
            .semantics(mergeDescendants = true) {
                contentDescription = "$label: $value"
            }
            .padding(horizontal = spacing.standard, vertical = spacing.compact),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            style = typography.supportingLabel,
            color = colors.secondaryText,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = typography.body.copy(fontWeight = FontWeight.SemiBold),
            color = if (highlightAccent) colors.accentText else colors.primaryText,
            maxLines = 1,
        )
    }
}

@Composable
private fun PlaylistTrackRow(
    entry: PlaylistTrackEntry,
    isCurrent: Boolean,
    isAvailable: Boolean,
    selectionMode: Boolean,
    isSelected: Boolean,
    isReorderMode: Boolean,
    showDragHandle: Boolean,
    dragTranslationY: Float,
    onTap: () -> Unit,
    onLongClick: () -> Unit,
    onMoreClick: () -> Unit,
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
                    enabled = !isReorderMode,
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
                    color = if (isCurrent) colors.accentText else colors.primaryText,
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
            if (isAvailable && LocalShowFormatBadge.current) {
                Spacer(modifier = Modifier.width(spacing.compact))
                TrackFormatBadge(track = track)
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
                } else {
                    IconButton(
                        onClick = onMoreClick,
                        modifier = Modifier.size(spacing.minTouchTarget),
                    ) {
                        VayuTintedIcon(
                            imageVector = VayuIcons.More,
                            contentDescription = "Track options for ${track.title}",
                            tint = { colors.secondaryText },
                            modifier = Modifier.size(20.dp),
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

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = "Add tracks",
        scrollable = false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = spacing.compact),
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
                    shape = shapes.pill,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                    modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                ) {
                    Text("Add (${selectedIds.size})")
                }
            }

            Spacer(modifier = Modifier.height(spacing.standard))

            VayuTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search tracks",
                singleLine = true,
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
                                .toggleable(
                                    value = isSelected,
                                    role = Role.Checkbox,
                                    onValueChange = { checked ->
                                        if (checked) {
                                            if (!isSelected) selectedIds.add(track.mediaStoreId)
                                        } else {
                                            selectedIds.remove(track.mediaStoreId)
                                        }
                                    },
                                )
                                .padding(horizontal = spacing.screenHorizontal, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = null,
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
    VayuDialog(
        title = stringResource(R.string.dialog_delete_playlist_title, playlistName),
        body = stringResource(R.string.dialog_delete_playlist_body),
        confirmLabel = stringResource(R.string.action_delete),
        dismissLabel = stringResource(R.string.action_cancel),
        isDestructive = true,
        onDismissRequest = onDismiss,
        onConfirm = onConfirm,
    )
}
