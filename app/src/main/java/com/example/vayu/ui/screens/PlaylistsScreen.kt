@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.vayu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DragHandle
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
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.resolveCoverAppearance
import com.example.vayu.core.model.LibraryScopeFilter
import com.example.vayu.core.model.Playlist
import com.example.vayu.core.model.PlaylistTrackEntry
import com.example.vayu.core.model.SmartPlaylist
import com.example.vayu.core.model.SmartPlaylistType
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.TrackAndAlbumSorter
import com.example.vayu.core.model.TrackFilterState
import com.example.vayu.core.model.TrackSortOption
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPaletteCacheKey
import com.example.vayu.ui.adaptive.LocalVayuAdaptiveLayout
import com.example.vayu.ui.adaptive.computeAdaptiveGridColumns
import com.example.vayu.ui.components.EditPlaylistDialog
import com.example.vayu.ui.components.LibraryLoadingSkeletonContent
import com.example.vayu.ui.components.MultiDuplicateDialog
import com.example.vayu.ui.components.PlaylistCoverBox
import com.example.vayu.ui.components.PlaylistEditorDialog
import com.example.vayu.ui.components.SelectionActionBar
import com.example.vayu.ui.components.SelectionTopBar
import com.example.vayu.ui.components.SingleDuplicateDialog
import com.example.vayu.ui.components.TrackArtworkBox
import com.example.vayu.ui.components.TrackSortBottomSheet
import com.example.vayu.ui.components.TrackThumbnail
import com.example.vayu.ui.components.VayuModalBottomSheet
import com.example.vayu.ui.components.rememberTrackSelectionState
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
    viewModel: PlaylistsViewModel = hiltViewModel(),
) {
    val tabState by viewModel.tabUiState.collectAsStateWithLifecycle()
    val coverAppearance = resolveCoverAppearance(tabState.themeMode)
    val spacing = VayuThemeTokens.spacing
    val adaptive = LocalVayuAdaptiveLayout.current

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

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        PlaylistsHeader(
            playlistCount = playlists.size,
            isScanningAndEmpty = isScanningAndEmpty,
            onCreatePlaylist = { showCreateDialog = true },
        )

        if (isScanningAndEmpty) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = contentPadding.calculateBottomPadding()),
            ) {
                LibraryLoadingSkeletonContent()
            }
        } else if (adaptive.widthSizeClass == WindowWidthSizeClass.Compact) {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = spacing.screenHorizontal,
                    end = spacing.screenHorizontal,
                    top = spacing.compact,
                    bottom = contentPadding.calculateBottomPadding() + spacing.component,
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.standard),
            ) {
                if (smartPlaylists.isNotEmpty()) {
                    item(key = "smart_lists_header", contentType = "section_header") {
                        PlaylistsSectionHeader(title = "Smart lists")
                    }
                    items(
                        items = smartPlaylists,
                        key = { it.id },
                        contentType = { "smart_playlist" },
                    ) { smartPlaylist ->
                        SmartPlaylistRowCard(
                            smartPlaylist = smartPlaylist,
                            isSelected = selectedSmartPlaylistType == smartPlaylist.type,
                            dynamicArtworkEnabled = tabState.dynamicArtworkEnabled,
                            coverAppearance = coverAppearance,
                            resolvePalette = resolveTintPalette,
                            onClick = { onOpenSmartPlaylist(smartPlaylist.type) },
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
                        PlaylistRowCard(
                            playlist = playlist,
                            isSelected = selectedPlaylistId != null && playlist.id == selectedPlaylistId,
                            dynamicArtworkEnabled = tabState.dynamicArtworkEnabled,
                            coverAppearance = coverAppearance,
                            resolvePalette = resolveTintPalette,
                            onClick = { onOpenPlaylist(playlist.id) },
                            onEdit = { playlistToEdit = playlist },
                            onDelete = { playlistToDelete = playlist },
                        )
                    }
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
                    if (smartPlaylists.isNotEmpty()) {
                        item(
                            key = "smart_lists_header",
                            contentType = "section_header",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            PlaylistsSectionHeader(title = "Smart lists")
                        }
                        items(
                            items = smartPlaylists,
                            key = { it.id },
                            contentType = { "smart_playlist" },
                        ) { smartPlaylist ->
                            SmartPlaylistRowCard(
                                smartPlaylist = smartPlaylist,
                                isSelected = selectedSmartPlaylistType == smartPlaylist.type,
                                dynamicArtworkEnabled = tabState.dynamicArtworkEnabled,
                                coverAppearance = coverAppearance,
                                resolvePalette = resolveTintPalette,
                                onClick = { onOpenSmartPlaylist(smartPlaylist.type) },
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
                            PlaylistRowCard(
                                playlist = playlist,
                                isSelected = selectedPlaylistId != null && playlist.id == selectedPlaylistId,
                                dynamicArtworkEnabled = tabState.dynamicArtworkEnabled,
                                coverAppearance = coverAppearance,
                                resolvePalette = resolveTintPalette,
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
private fun PlaylistsHeader(
    playlistCount: Int,
    isScanningAndEmpty: Boolean,
    onCreatePlaylist: () -> Unit,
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
    val actionLabelStyle = remember(typography.trackTitle) {
        typography.trackTitle.copy(
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val countLabel = if (playlistCount == 1) "1 playlist" else "$playlistCount playlists"

    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val gapPx = with(LocalDensity.current) { spacing.standard.roundToPx() }

    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .padding(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = spacing.component,
                bottom = spacing.compact,
            ),
        content = {
            Column {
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

            Row(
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
                        onClick = onCreatePlaylist,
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
        },
    ) { measurables, constraints ->
        val maxWidth = constraints.maxWidth
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val actionPlaceable = measurables[1].measure(childConstraints)
        val fitsSideBySide = maxWidth == Constraints.Infinity ||
            actionPlaceable.width + gapPx < maxWidth * 0.55f

        if (fitsSideBySide && maxWidth != Constraints.Infinity) {
            val titleMaxW = (maxWidth - actionPlaceable.width - gapPx).coerceAtLeast(0)
            val titlePlaceable = measurables[0].measure(
                constraints.copy(minWidth = 0, maxWidth = titleMaxW, minHeight = 0),
            )
            if (titlePlaceable.width + gapPx + actionPlaceable.width <= maxWidth) {
                val height = max(titlePlaceable.height, actionPlaceable.height)
                layout(maxWidth, height) {
                    titlePlaceable.placeRelative(0, (height - titlePlaceable.height) / 2)
                    actionPlaceable.placeRelative(
                        maxWidth - actionPlaceable.width,
                        (height - actionPlaceable.height) / 2,
                    )
                }
            } else {
                val fullTitle = measurables[0].measure(childConstraints)
                val totalHeight = fullTitle.height + gapPx + actionPlaceable.height
                layout(maxWidth, totalHeight) {
                    fullTitle.placeRelative(0, 0)
                    actionPlaceable.placeRelative(0, fullTitle.height + gapPx)
                }
            }
        } else {
            val titlePlaceable = measurables[0].measure(childConstraints)
            val totalWidth = if (maxWidth != Constraints.Infinity) {
                maxWidth
            } else {
                max(titlePlaceable.width, actionPlaceable.width)
            }
            if (maxWidth != Constraints.Infinity &&
                titlePlaceable.width + gapPx + actionPlaceable.width <= maxWidth
            ) {
                val height = max(titlePlaceable.height, actionPlaceable.height)
                layout(totalWidth, height) {
                    titlePlaceable.placeRelative(0, (height - titlePlaceable.height) / 2)
                    actionPlaceable.placeRelative(
                        totalWidth - actionPlaceable.width,
                        (height - actionPlaceable.height) / 2,
                    )
                }
            } else {
                val totalHeight = titlePlaceable.height + gapPx + actionPlaceable.height
                layout(totalWidth, totalHeight) {
                    titlePlaceable.placeRelative(0, 0)
                    actionPlaceable.placeRelative(0, titlePlaceable.height + gapPx)
                }
            }
        }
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
    dynamicArtworkEnabled: Boolean,
    coverAppearance: CoverAppearance,
    resolvePalette: suspend (PlaylistTintSource, CoverAppearance) -> CoverPalette?,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val density = LocalDensity.current
    val coverMaxDimPx = remember(density) {
        with(density) { PLAYLIST_ROW_COVER_SIZE.roundToPx() }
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

    PlaylistCardShell(
        title = playlist.name,
        countText = countText,
        accessibilityLabel = "${playlist.name}, $countText",
        isSelected = isSelected,
        showAutoBadge = false,
        tintSource = tintSource,
        dynamicArtworkEnabled = dynamicArtworkEnabled,
        coverAppearance = coverAppearance,
        resolvePalette = resolvePalette,
        onClick = onClick,
        cover = {
            PlaylistCoverBox(
                playlist = playlist,
                shape = PlaylistCoverShape,
                largePlaceholder = false,
                maxDimensionPx = coverMaxDimPx,
                modifier = Modifier.size(PLAYLIST_ROW_COVER_SIZE),
            )
        },
        trailing = {
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color.Unspecified,
                        disabledContainerColor = Color.Transparent,
                        disabledContentColor = Color.Unspecified,
                    ),
                    modifier = Modifier.size(spacing.minTouchTarget),
                ) {
                    VayuTintedIcon(
                        imageVector = VayuIcons.More,
                        contentDescription = "Playlist options for ${playlist.name}",
                        tint = { colors.secondaryText },
                        modifier = Modifier.size(20.dp),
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
        },
    )
}

@Composable
private fun SmartPlaylistRowCard(
    smartPlaylist: SmartPlaylist,
    isSelected: Boolean = false,
    dynamicArtworkEnabled: Boolean,
    coverAppearance: CoverAppearance,
    resolvePalette: suspend (PlaylistTintSource, CoverAppearance) -> CoverPalette?,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val density = LocalDensity.current
    val coverMaxDimPx = remember(density) {
        with(density) { PLAYLIST_ROW_COVER_SIZE.roundToPx() }
    }
    val coverTrack = smartPlaylist.coverTrack
    val tintSource = remember(coverTrack) {
        coverTrack?.let { PlaylistTintSource.TrackCover(it) }
    }
    val countText = remember(smartPlaylist.trackCount) {
        if (smartPlaylist.trackCount == 1) "1 track" else "${smartPlaylist.trackCount} tracks"
    }

    PlaylistCardShell(
        title = smartPlaylist.title,
        countText = countText,
        accessibilityLabel = "${smartPlaylist.title}, $countText, automatic list",
        isSelected = isSelected,
        showAutoBadge = true,
        tintSource = tintSource,
        dynamicArtworkEnabled = dynamicArtworkEnabled,
        coverAppearance = coverAppearance,
        resolvePalette = resolvePalette,
        onClick = onClick,
        cover = {
            TrackArtworkBox(
                track = coverTrack,
                fallbackSeed = smartPlaylist.title,
                shape = PlaylistCoverShape,
                largePlaceholder = false,
                badgeLabel = null,
                maxDimensionPx = coverMaxDimPx,
                modifier = Modifier.size(PLAYLIST_ROW_COVER_SIZE),
            )
        },
        trailing = {
            Box(
                modifier = Modifier.size(spacing.minTouchTarget),
                contentAlignment = Alignment.Center,
            ) {
                VayuTintedIcon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = { colors.secondaryText },
                    modifier = Modifier.size(20.dp),
                )
            }
        },
    )
}

@Composable
private fun PlaylistCardShell(
    title: String,
    countText: String,
    accessibilityLabel: String,
    isSelected: Boolean,
    showAutoBadge: Boolean,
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
    val isLargeFontScale = LocalDensity.current.fontScale >= PLAYLIST_LARGE_FONT_SCALE_THRESHOLD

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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = PLAYLIST_CARD_MIN_HEIGHT)
            .pressScale(interactionSource)
            .clip(PlaylistCardShape)
            .drawWithCache {
                val strokePx = max(1f, 1.dp.toPx())
                val halfStroke = strokePx * 0.5f
                val outerRadiusPx = PLAYLIST_CARD_CORNER_RADIUS.toPx()
                val innerRadiusPx = (outerRadiusPx - halfStroke).coerceAtLeast(0f)
                val borderCorner = CornerRadius(innerRadiusPx, innerRadiusPx)
                val borderTopLeft = Offset(halfStroke, halfStroke)
                val borderSize = Size(
                    width = (size.width - strokePx).coerceAtLeast(0f),
                    height = (size.height - strokePx).coerceAtLeast(0f),
                )
                val stroke = Stroke(width = strokePx)
                onDrawBehind {
                    val surfaceFill = colors.glassSurface
                    val tintColor = tintState.colorState.value
                    val tintAlpha = tintState.alphaState.value
                    if (tintColor != null && tintAlpha > 0f) {
                        val startColor = tintColor
                            .copy(alpha = PLAYLIST_TINT_MIX_ALPHA * tintAlpha)
                            .compositeOver(surfaceFill)
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(startColor, surfaceFill),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height),
                            ),
                        )
                    } else {
                        drawRect(surfaceFill)
                    }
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
                contentDescription = accessibilityLabel
                if (isSelected) {
                    selected = true
                }
            }
            .padding(PLAYLIST_CARD_INNER_PADDING),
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
                        color = { if (isSelected) colors.accentText else colors.primaryText },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    SmartListAutoBadge(badgeStyle = badgeStyle)
                }
            } else {
                VayuColorText(
                    text = title,
                    style = titleStyle,
                    color = { if (isSelected) colors.accentText else colors.primaryText },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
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
private val PlaylistCardShape = RoundedCornerShape(PLAYLIST_CARD_CORNER_RADIUS)
private val PlaylistCoverShape = RoundedCornerShape(PLAYLIST_CARD_COVER_CORNER_RADIUS)
private const val PLAYLIST_TINT_MIX_ALPHA = 0.25f
private const val PLAYLIST_TINT_FADE_DURATION_MS = 200
private const val PLAYLIST_LARGE_FONT_SCALE_THRESHOLD = 1.5f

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
    smartPlaylistType: SmartPlaylistType? = null,
    viewModel: PlaylistsViewModel = hiltViewModel(),
) {
    val isReadOnly = smartPlaylistType != null
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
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

    var menuExpanded by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showAddTracksSheet by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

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
                            imageVector = VayuIcons.Back,
                            contentDescription = "Back",
                            tint = colors.primaryText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(spacing.compact))
                }

                if (details != null && !isReadOnly) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showSortSheet = true },
                            modifier = Modifier.size(spacing.minTouchTarget),
                        ) {
                            Icon(
                                imageVector = VayuIcons.Sort,
                                contentDescription = "Sort playlist tracks",
                                tint = colors.primaryText,
                                modifier = Modifier.size(20.dp),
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
                                    imageVector = VayuIcons.More,
                                    contentDescription = "Playlist options",
                                    tint = colors.primaryText,
                                    modifier = Modifier.size(20.dp),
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
                            if (isReadOnly) {
                                TrackArtworkBox(
                                    track = playlist.coverTrack,
                                    fallbackSeed = playlist.name,
                                    shape = shapes.artwork,
                                    largePlaceholder = true,
                                    badgeLabel = null,
                                    modifier = Modifier.size(180.dp),
                                )
                            } else {
                                PlaylistCoverBox(
                                    playlist = playlist,
                                    shape = shapes.artwork,
                                    largePlaceholder = true,
                                    modifier = Modifier.size(180.dp),
                                )
                            }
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
                                        Icon(VayuIcons.Play, contentDescription = null, modifier = Modifier.size(20.dp))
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

                            if (!isReadOnly) {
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
                                text = if (isReadOnly) "No tracks" else "This playlist is empty",
                                style = typography.trackTitle,
                                color = colors.primaryText,
                            )
                            Spacer(modifier = Modifier.height(spacing.iconGap))
                            Text(
                                text = if (isReadOnly) {
                                    "Tracks matching this list will appear here automatically."
                                } else {
                                    "Tap Add tracks above to build this playlist."
                                },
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
                            showRemoveButton = !isReadOnly,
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
                    removeLabel = if (isReadOnly) null else "Remove from playlist",
                    onRemoveFromContainer = if (isReadOnly) {
                        null
                    } else {
                        {
                            viewModel.removeTracks(playlistId, selectedEntryIds)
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
    showRemoveButton: Boolean,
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
                if (showRemoveButton) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.size(spacing.minTouchTarget),
                    ) {
                        Icon(
                            imageVector = VayuIcons.Close,
                            contentDescription = "Remove ${track.title}",
                            tint = colors.secondaryText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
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
