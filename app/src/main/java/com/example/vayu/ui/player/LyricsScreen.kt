package com.example.vayu.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuAlwaysDarkScope
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuColors
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuMeshBackground
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.lyrics.model.LyricsDisplayStatus
import com.example.vayu.lyrics.model.LyricsLine
import com.example.vayu.lyrics.model.LyricsUiState
import com.example.vayu.lyrics.parser.LrcParser
import com.example.vayu.playback.PlaybackUiState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

internal data class LyricsFollowState(
    val trackId: Long,
    val isFollowing: Boolean = true,
)

internal enum class LyricScrollMode {
    INSTANT,
    ANIMATED,
}

internal fun resolveActiveLyricLineIndex(
    lines: List<LyricsLine>,
    positionMs: Long,
): Int = LrcParser.findActiveLineIndex(lines, positionMs)

internal fun reduceLyricsFollowOnUserDrag(state: LyricsFollowState): LyricsFollowState =
    if (state.isFollowing) state.copy(isFollowing = false) else state

internal fun reduceLyricsFollowOnJumpToCurrent(state: LyricsFollowState): LyricsFollowState =
    if (!state.isFollowing) state.copy(isFollowing = true) else state

internal fun reduceLyricsFollowOnTapToSeek(state: LyricsFollowState): LyricsFollowState =
    if (!state.isFollowing) state.copy(isFollowing = true) else state

internal fun reduceLyricsFollowOnTrackChange(
    state: LyricsFollowState,
    newTrackId: Long,
): LyricsFollowState =
    if (state.trackId == newTrackId) state else LyricsFollowState(trackId = newTrackId, isFollowing = true)

internal fun shouldShowJumpToCurrentPill(
    isSynced: Boolean,
    hasLines: Boolean,
    isFollowing: Boolean,
): Boolean = isSynced && hasLines && !isFollowing

internal fun canTapLyricLineToSeek(isSynced: Boolean): Boolean = isSynced

internal fun decideLyricScrollMode(
    reducedMotion: Boolean,
    targetIndex: Int,
    currentAnchorIndex: Int?,
    isInitialOrTrackReset: Boolean = false,
): LyricScrollMode {
    if (reducedMotion || isInitialOrTrackReset || currentAnchorIndex == null) {
        return LyricScrollMode.INSTANT
    }
    return if (abs(targetIndex - currentAnchorIndex) > LARGE_LYRIC_JUMP_THRESHOLD_ITEMS) {
        LyricScrollMode.INSTANT
    } else {
        LyricScrollMode.ANIMATED
    }
}

@Composable
fun LyricsScreen(
    track: Track,
    playbackState: PlaybackUiState,
    lyricsState: LyricsUiState,
    positionMsFlow: StateFlow<Long>,
    dynamicArtworkEnabled: Boolean,
    darkCoverPalette: CoverPalette?,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onRetryLyrics: () -> Unit,
    onChooseAnotherResult: () -> Unit,
    onImportLrc: () -> Unit,
    onPasteLyrics: () -> Unit,
    modifier: Modifier = Modifier,
    isVisible: Boolean = true,
    appColorsOverride: VayuColors? = null,
) {
    VayuAlwaysDarkScope(
        darkCoverPalette = darkCoverPalette,
        dynamicArtworkEnabled = dynamicArtworkEnabled,
    ) { scopedAppColors ->
        val menuColors = appColorsOverride ?: scopedAppColors
        LyricsScreenContent(
            track = track,
            playbackState = playbackState,
            lyricsState = lyricsState,
            positionMsFlow = positionMsFlow,
            dynamicArtworkEnabled = dynamicArtworkEnabled,
            hasDarkPalette = darkCoverPalette != null,
            menuColors = menuColors,
            isVisible = isVisible,
            onCollapse = onCollapse,
            onTogglePlayPause = onTogglePlayPause,
            onSkipNext = onSkipNext,
            onSkipPrevious = onSkipPrevious,
            onSeekTo = onSeekTo,
            onRetryLyrics = onRetryLyrics,
            onChooseAnotherResult = onChooseAnotherResult,
            onImportLrc = onImportLrc,
            onPasteLyrics = onPasteLyrics,
            modifier = modifier,
        )
    }
}

@Composable
private fun LyricsScreenContent(
    track: Track,
    playbackState: PlaybackUiState,
    lyricsState: LyricsUiState,
    positionMsFlow: StateFlow<Long>,
    dynamicArtworkEnabled: Boolean,
    hasDarkPalette: Boolean,
    menuColors: VayuColors,
    isVisible: Boolean,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onRetryLyrics: () -> Unit,
    onChooseAnotherResult: () -> Unit,
    onImportLrc: () -> Unit,
    onPasteLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val safeDurationMs = playbackState.durationMs.coerceAtLeast(0L)
    val currentDurationMs by rememberUpdatedState(safeDurationMs)
    val trackId = track.mediaStoreId

    var toolsMenuExpanded by remember { mutableStateOf(false) }
    var manualSeekTick by remember { mutableLongStateOf(0L) }
    var bottomControlsHeightPx by remember { mutableIntStateOf(0) }

    val observedPositionMsState = remember(trackId) {
        mutableLongStateOf(positionMsFlow.value.coerceAtLeast(0L))
    }
    val displayedSecondMsState = remember(trackId) {
        mutableLongStateOf(positionMsFlow.value.coerceAtLeast(0L))
    }
    val progressAnimatable = remember(trackId) {
        val initialFrac = if (safeDurationMs > 0L) {
            (positionMsFlow.value.coerceAtLeast(0L).toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        Animatable(initialFrac)
    }

    // Sync once on track change, seek, play/pause toggle, or visibility regain without polling when idle/paused.
    LaunchedEffect(trackId, manualSeekTick, playbackState.isPlaying, isVisible, safeDurationMs) {
        val pos = positionMsFlow.value.coerceAtLeast(0L)
        observedPositionMsState.longValue = pos
        displayedSecondMsState.longValue = pos
        val frac = if (safeDurationMs > 0L) {
            (pos.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        progressAnimatable.snapTo(frac)
    }

    // Observe positionMsFlow only while this screen is visible and playing.
    LaunchedEffect(
        positionMsFlow,
        lifecycleOwner,
        trackId,
        isVisible,
        playbackState.isPlaying,
        motion.reducedMotion,
    ) {
        if (!isVisible || !playbackState.isPlaying) return@LaunchedEffect

        var previousPositionMs: Long? = null
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            positionMsFlow.collectLatest { positionMs ->
                val clampedPos = positionMs.coerceAtLeast(0L)
                observedPositionMsState.longValue = clampedPos
                if ((clampedPos / 1000L) != (displayedSecondMsState.longValue / 1000L)) {
                    displayedSecondMsState.longValue = clampedPos
                }
                val dur = currentDurationMs
                val targetFraction = if (dur > 0L) {
                    (clampedPos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val prev = previousPositionMs
                previousPositionMs = clampedPos
                val shouldSmooth = !motion.reducedMotion &&
                    prev != null &&
                    clampedPos > prev &&
                    (clampedPos - prev) <= PROGRESS_SMOOTH_THRESHOLD_MS

                if (shouldSmooth) {
                    progressAnimatable.animateTo(
                        targetValue = targetFraction,
                        animationSpec = tween(
                            durationMillis = PROGRESS_SMOOTH_DURATION_MS,
                            easing = LinearEasing,
                        ),
                    )
                } else {
                    progressAnimatable.snapTo(targetFraction)
                }
            }
        }
    }

    val handleSeekFromLine: (Long) -> Unit = remember(onSeekTo, safeDurationMs) {
        { targetMs ->
            val clamped = targetMs.coerceAtLeast(0L)
            observedPositionMsState.longValue = clamped
            displayedSecondMsState.longValue = clamped
            manualSeekTick++
            onSeekTo(clamped)
        }
    }

    val bottomControlsHeightDp = with(density) { bottomControlsHeightPx.toDp() }
    val listBottomPadding = bottomControlsHeightDp + LIST_BOTTOM_EXTRA_PADDING_DP

    Box(modifier = modifier.fillMaxSize()) {
        VayuMeshBackground(
            isDynamicMeshActive = dynamicArtworkEnabled && hasDarkPalette,
            isDarkAppearance = true,
            dynamicArtworkEnabled = dynamicArtworkEnabled,
            isBedsideVisible = false,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LyricsTopBar(
                track = track,
                toolsMenuExpanded = toolsMenuExpanded,
                menuColors = menuColors,
                onCollapse = onCollapse,
                onOpenMenu = { toolsMenuExpanded = true },
                onDismissMenu = { toolsMenuExpanded = false },
                onRetry = onRetryLyrics,
                onChooseAnotherResult = onChooseAnotherResult,
                onImportLrc = onImportLrc,
                onPasteLyrics = onPasteLyrics,
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = LYRICS_MAX_CONTENT_WIDTH_DP)
                        .fillMaxWidth(),
                ) {
                    when (lyricsState.status) {
                        LyricsDisplayStatus.LOADING -> {
                            LyricsLoadingState(
                                bottomClearance = bottomControlsHeightDp,
                            )
                        }

                        LyricsDisplayStatus.LOADED -> {
                            if (lyricsState.isSynced && lyricsState.syncedLines.isNotEmpty()) {
                                SyncedLyricsBody(
                                    trackId = trackId,
                                    lines = lyricsState.syncedLines,
                                    observedPositionMsState = observedPositionMsState,
                                    listBottomPadding = listBottomPadding,
                                    jumpPillBottomOffset = bottomControlsHeightDp + JUMP_PILL_GAP_ABOVE_CONTROLS_DP,
                                    onSeekToLine = handleSeekFromLine,
                                )
                            } else {
                                PlainLyricsBody(
                                    lines = lyricsState.plainLines,
                                    listBottomPadding = listBottomPadding,
                                )
                            }
                        }

                        LyricsDisplayStatus.INSTRUMENTAL -> {
                            LyricsMessageState(
                                title = stringResource(R.string.lyrics_state_instrumental_title),
                                subtitle = stringResource(R.string.lyrics_state_instrumental_subtitle),
                                showChooseResult = true,
                                bottomClearance = bottomControlsHeightDp,
                                onRetry = onRetryLyrics,
                                onChooseAnotherResult = onChooseAnotherResult,
                                onImportLrc = onImportLrc,
                                onPasteLyrics = onPasteLyrics,
                            )
                        }

                        LyricsDisplayStatus.OFFLINE -> {
                            LyricsMessageState(
                                title = stringResource(R.string.lyrics_state_offline_title),
                                subtitle = stringResource(R.string.lyrics_state_offline_subtitle),
                                showChooseResult = false,
                                bottomClearance = bottomControlsHeightDp,
                                onRetry = onRetryLyrics,
                                onChooseAnotherResult = onChooseAnotherResult,
                                onImportLrc = onImportLrc,
                                onPasteLyrics = onPasteLyrics,
                            )
                        }

                        LyricsDisplayStatus.NOT_FOUND -> {
                            LyricsMessageState(
                                title = stringResource(R.string.lyrics_state_not_found_title),
                                subtitle = stringResource(R.string.lyrics_state_not_found_subtitle),
                                showChooseResult = true,
                                bottomClearance = bottomControlsHeightDp,
                                onRetry = onRetryLyrics,
                                onChooseAnotherResult = onChooseAnotherResult,
                                onImportLrc = onImportLrc,
                                onPasteLyrics = onPasteLyrics,
                            )
                        }

                        LyricsDisplayStatus.IDLE -> {
                            LyricsMessageState(
                                title = stringResource(R.string.lyrics_state_idle_title),
                                subtitle = stringResource(R.string.lyrics_state_idle_subtitle),
                                showChooseResult = true,
                                bottomClearance = bottomControlsHeightDp,
                                onRetry = onRetryLyrics,
                                onChooseAnotherResult = onChooseAnotherResult,
                                onImportLrc = onImportLrc,
                                onPasteLyrics = onPasteLyrics,
                            )
                        }
                    }
                }

                LyricsBottomControlsBar(
                    isPlaying = playbackState.isPlaying,
                    durationMs = safeDurationMs,
                    progressFractionProvider = { progressAnimatable.value },
                    displayedSecondMsState = displayedSecondMsState,
                    onSkipPrevious = onSkipPrevious,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipNext = onSkipNext,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .onSizeChanged { bottomControlsHeightPx = it.height }
                        .drawBehind {
                            drawRect(
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.32f to colors.background.copy(alpha = 0.72f),
                                    1.0f to colors.background.copy(alpha = 0.92f),
                                ),
                            )
                        },
                )
            }
        }
    }
}

@Composable
private fun LyricsTopBar(
    track: Track,
    toolsMenuExpanded: Boolean,
    menuColors: VayuColors,
    onCollapse: () -> Unit,
    onOpenMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onRetry: () -> Unit,
    onChooseAnotherResult: () -> Unit,
    onImportLrc: () -> Unit,
    onPasteLyrics: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val backCd = stringResource(R.string.lyrics_back)
    val moreCd = stringResource(R.string.lyrics_more_options)

    val titleStyle = remember {
        TextStyle(
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val artistStyle = remember {
        TextStyle(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TOP_BAR_HORIZONTAL_PADDING_DP, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LyricsHeaderCircleButton(
            icon = VayuIcons.Back,
            contentDescription = backCd,
            onClick = onCollapse,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            VayuColorText(
                text = track.title,
                style = titleStyle,
                color = { colors.primaryText },
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            VayuColorText(
                text = track.artist,
                style = artistStyle,
                color = { colors.secondaryText },
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box {
            LyricsHeaderCircleButton(
                icon = VayuIcons.More,
                contentDescription = moreCd,
                onClick = onOpenMenu,
            )

            DropdownMenu(
                expanded = toolsMenuExpanded,
                onDismissRequest = onDismissMenu,
                containerColor = menuColors.primarySurface,
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.lyrics_menu_retry),
                            color = menuColors.primaryText,
                        )
                    },
                    onClick = {
                        onDismissMenu()
                        onRetry()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.lyrics_menu_choose_result),
                            color = menuColors.primaryText,
                        )
                    },
                    onClick = {
                        onDismissMenu()
                        onChooseAnotherResult()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.lyrics_menu_import_lrc),
                            color = menuColors.primaryText,
                        )
                    },
                    onClick = {
                        onDismissMenu()
                        onImportLrc()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.lyrics_menu_paste),
                            color = menuColors.primaryText,
                        )
                    },
                    onClick = {
                        onDismissMenu()
                        onPasteLyrics()
                    },
                )
            }
        }
    }
}

@Composable
private fun LyricsHeaderCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Box(
        modifier = modifier
            .size(spacing.minTouchTarget)
            .pressScale(interactionSource, enabled = true)
            .clickable(
                enabled = true,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(HEADER_BUTTON_VISUAL_SIZE_DP)
                .clip(CircleShape)
                .indication(interactionSource, indication)
                .drawBehind {
                    drawCircle(color = colors.primaryText.copy(alpha = 0.10f))
                },
            contentAlignment = Alignment.Center,
        ) {
            VayuTintedIcon(
                imageVector = icon,
                contentDescription = null,
                tint = { colors.primaryText },
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SyncedLyricsBody(
    trackId: Long,
    lines: List<LyricsLine>,
    observedPositionMsState: MutableLongState,
    listBottomPadding: Dp,
    jumpPillBottomOffset: Dp,
    onSeekToLine: (Long) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val motion = VayuThemeTokens.motion
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var followState by remember(trackId) {
        mutableStateOf(LyricsFollowState(trackId = trackId, isFollowing = true))
    }

    LaunchedEffect(trackId) {
        followState = reduceLyricsFollowOnTrackChange(followState, trackId)
    }

    val activeIndex by remember(lines) {
        derivedStateOf {
            resolveActiveLyricLineIndex(lines, observedPositionMsState.longValue)
        }
    }

    // Pause following only on user drag interactions or direct user scroll input, never programmatic scrolls.
    LaunchedEffect(listState.interactionSource, trackId) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                followState = reduceLyricsFollowOnUserDrag(followState)
            }
        }
    }

    val userScrollPauseConnection = remember(trackId) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    followState = reduceLyricsFollowOnUserDrag(followState)
                }
                return Offset.Zero
            }
        }
    }

    var previousHandledTrackId by remember { mutableLongStateOf(-1L) }
    var previousHandledActiveIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(activeIndex, followState.isFollowing, trackId, lines, motion.reducedMotion) {
        val isTrackReset = previousHandledTrackId != trackId
        if (isTrackReset) {
            previousHandledTrackId = trackId
            previousHandledActiveIndex = null
        }

        if (!followState.isFollowing) {
            if (activeIndex >= 0) {
                previousHandledActiveIndex = activeIndex
            }
            return@LaunchedEffect
        }

        if (lines.isEmpty()) return@LaunchedEffect

        val viewportHeight = listState.layoutInfo.viewportSize.height.takeIf { it > 0 }
            ?: snapshotFlow { listState.layoutInfo.viewportSize.height }.first { it > 0 }

        if (activeIndex < 0) {
            if (isTrackReset) {
                listState.scrollToItem(0, 0)
            }
            previousHandledActiveIndex = null
            return@LaunchedEffect
        }

        val anchor = previousHandledActiveIndex ?: listState.firstVisibleItemIndex
        val scrollMode = decideLyricScrollMode(
            reducedMotion = motion.reducedMotion,
            targetIndex = activeIndex,
            currentAnchorIndex = anchor,
            isInitialOrTrackReset = isTrackReset,
        )
        previousHandledActiveIndex = activeIndex

        scrollToLyricLine(
            listState = listState,
            targetIndex = activeIndex,
            viewportHeight = viewportHeight,
            scrollMode = scrollMode,
            motion = motion,
        )
    }

    val lineTextStyle = remember {
        TextStyle(
            fontSize = LYRIC_LINE_FONT_SIZE_SP,
            lineHeight = LYRIC_LINE_LINE_HEIGHT_SP,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Start,
        )
    }
    val currentLineLabel = stringResource(R.string.lyrics_current_line)
    val seekToLineLabel = stringResource(R.string.lyrics_seek_to_line)
    val instrumentalGapLabel = stringResource(R.string.lyrics_instrumental_gap)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(userScrollPauseConnection),
            contentPadding = PaddingValues(
                start = LYRIC_HORIZONTAL_PADDING_DP,
                end = LYRIC_HORIZONTAL_PADDING_DP,
                top = LYRIC_TOP_PADDING_DP,
                bottom = listBottomPadding,
            ),
        ) {
            itemsIndexed(
                items = lines,
                key = { index, line -> "synced_${trackId}_${index}_${line.timeMs}" },
                contentType = { _, _ -> "synced_lyric_line" },
            ) { index, line ->
                val isActive = index == activeIndex
                SyncedLyricLineItem(
                    line = line,
                    isActive = isActive,
                    textStyle = lineTextStyle,
                    currentLineLabel = currentLineLabel,
                    seekToLineLabel = seekToLineLabel,
                    instrumentalGapLabel = instrumentalGapLabel,
                    onClick = {
                        if (canTapLyricLineToSeek(isSynced = true)) {
                            followState = reduceLyricsFollowOnTapToSeek(followState)
                            onSeekToLine(line.timeMs)
                        }
                    },
                )
            }
        }

        val showJumpPill = shouldShowJumpToCurrentPill(
            isSynced = true,
            hasLines = lines.isNotEmpty(),
            isFollowing = followState.isFollowing,
        )
        AnimatedVisibility(
            visible = showJumpPill,
            enter = fadeIn(motion.shortTween(JUMP_PILL_FADE_MS)),
            exit = fadeOut(motion.shortTween(JUMP_PILL_FADE_MS)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = jumpPillBottomOffset),
        ) {
            JumpToCurrentPill(
                onClick = {
                    val anchor = listState.firstVisibleItemIndex
                    followState = reduceLyricsFollowOnJumpToCurrent(followState)
                    coroutineScope.launch {
                        val viewportHeight = listState.layoutInfo.viewportSize.height
                        if (viewportHeight > 0 && lines.isNotEmpty()) {
                            val target = activeIndex.coerceAtLeast(0)
                            val mode = decideLyricScrollMode(
                                reducedMotion = motion.reducedMotion,
                                targetIndex = target,
                                currentAnchorIndex = anchor,
                                isInitialOrTrackReset = false,
                            )
                            scrollToLyricLine(
                                listState = listState,
                                targetIndex = target,
                                viewportHeight = viewportHeight,
                                scrollMode = mode,
                                motion = motion,
                            )
                        }
                    }
                },
            )
        }
    }
}

private suspend fun scrollToLyricLine(
    listState: LazyListState,
    targetIndex: Int,
    viewportHeight: Int,
    scrollMode: LyricScrollMode,
    motion: com.example.vayu.core.designsystem.VayuMotion,
) {
    val visibleItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
    val itemHalfHeight = (visibleItem?.size ?: 0) / 2
    val targetTopFromViewport = (viewportHeight * ACTIVE_LINE_VIEWPORT_FRACTION).roundToInt() - itemHalfHeight
    val scrollOffset = -targetTopFromViewport.coerceAtLeast(0)

    if (scrollMode == LyricScrollMode.INSTANT) {
        listState.scrollToItem(targetIndex, scrollOffset)
        return
    }

    if (visibleItem != null) {
        val delta = (visibleItem.offset - targetTopFromViewport).toFloat()
        if (abs(delta) >= 2f) {
            if ((delta < 0f && listState.canScrollBackward) || (delta > 0f && listState.canScrollForward)) {
                listState.animateScrollBy(
                    value = delta,
                    animationSpec = motion.floatSpring(),
                )
            }
        }
    } else {
        listState.animateScrollToItem(targetIndex, scrollOffset)
    }
}

@Composable
private fun SyncedLyricLineItem(
    line: LyricsLine,
    isActive: Boolean,
    textStyle: TextStyle,
    currentLineLabel: String,
    seekToLineLabel: String,
    instrumentalGapLabel: String,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val motion = VayuThemeTokens.motion
    val shapes = VayuThemeTokens.shapes
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val isPlaceholder = line.text.isBlank()
    val displayText = if (isPlaceholder) INSTRUMENTAL_PLACEHOLDER else line.text

    val targetAlpha = when {
        isPlaceholder && isActive -> 0.75f
        isPlaceholder -> 0.38f
        isActive -> 1.0f
        else -> 0.45f
    }
    val targetScale = if (isActive) ACTIVE_LINE_SCALE else 1.0f

    val animatedAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = motion.floatSpring(),
        label = "lyricLineAlpha",
    )
    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = motion.floatSpring(),
        label = "lyricLineScale",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shapes.smallButton)
            .clickable(
                enabled = canTapLyricLineToSeek(isSynced = true),
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClickLabel = seekToLineLabel,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                selected = isActive
                if (isActive) {
                    stateDescription = currentLineLabel
                }
                if (isPlaceholder) {
                    contentDescription = instrumentalGapLabel
                }
            }
            .padding(vertical = LYRIC_LINE_VERTICAL_PADDING_DP),
        contentAlignment = Alignment.CenterStart,
    ) {
        VayuColorText(
            text = displayText,
            style = textStyle,
            color = { colors.primaryText },
            modifier = Modifier
                .fillMaxWidth(LYRIC_LINE_CONTENT_WIDTH_FRACTION)
                .graphicsLayer {
                    alpha = animatedAlpha
                    scaleX = animatedScale
                    scaleY = animatedScale
                    transformOrigin = LeftCenterTransformOrigin
                },
        )
    }
}

@Composable
private fun JumpToCurrentPill(
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val label = stringResource(R.string.lyrics_jump_to_current)

    val labelStyle = remember {
        TextStyle(
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }

    Box(
        modifier = Modifier
            .height(48.dp)
            .pressScale(interactionSource, enabled = true)
            .clip(CircleShape)
            .indication(interactionSource, indication)
            .drawBehind {
                drawRect(colors.accent)
            }
            .clickable(
                enabled = true,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        VayuColorText(
            text = label,
            style = labelStyle,
            color = { colors.onAccent },
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun PlainLyricsBody(
    lines: List<String>,
    listBottomPadding: Dp,
) {
    val colors = VayuThemeTokens.colors
    val lineTextStyle = remember {
        TextStyle(
            fontSize = LYRIC_LINE_FONT_SIZE_SP,
            lineHeight = LYRIC_LINE_LINE_HEIGHT_SP,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Start,
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = LYRIC_HORIZONTAL_PADDING_DP,
            end = LYRIC_HORIZONTAL_PADDING_DP,
            top = LYRIC_TOP_PADDING_DP,
            bottom = listBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(LYRIC_LINE_VERTICAL_SPACING_DP),
    ) {
        itemsIndexed(
            items = lines,
            key = { index, _ -> "plain_$index" },
            contentType = { _, line -> if (line.isBlank()) "plain_lyric_break" else "plain_lyric_line" },
        ) { _, line ->
            if (line.isBlank()) {
                Spacer(modifier = Modifier.height(PLAIN_PARAGRAPH_BREAK_HEIGHT_DP))
            } else {
                VayuColorText(
                    text = line,
                    style = lineTextStyle,
                    color = { colors.primaryText.copy(alpha = PLAIN_LINE_ALPHA) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun LyricsBottomControlsBar(
    isPlaying: Boolean,
    durationMs: Long,
    progressFractionProvider: () -> Float,
    displayedSecondMsState: MutableLongState,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion

    val playButtonScale = remember { Animatable(1f) }
    var prevIsPlaying by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(isPlaying, motion.reducedMotion) {
        val prev = prevIsPlaying
        prevIsPlaying = isPlaying
        if (prev != null && prev != isPlaying) {
            if (motion.reducedMotion) {
                playButtonScale.snapTo(1f)
            } else {
                playButtonScale.snapTo(1.10f)
                playButtonScale.animateTo(1f, animationSpec = motion.floatSpring())
            }
        }
    }

    val prevCd = stringResource(R.string.now_playing_previous)
    val nextCd = stringResource(R.string.now_playing_next)
    val playPauseCd = stringResource(
        if (isPlaying) R.string.now_playing_pause else R.string.now_playing_play,
    )

    Box(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
            .padding(top = 12.dp, bottom = BOTTOM_CONTROLS_BOTTOM_PADDING_DP),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = LYRICS_MAX_CONTENT_WIDTH_DP)
                .fillMaxWidth()
                .padding(horizontal = BOTTOM_CONTROLS_HORIZONTAL_PADDING_DP),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(PROGRESS_RAIL_HEIGHT_DP)
                    .semantics {
                        val pos = displayedSecondMsState.longValue
                        val frac = if (durationMs > 0L) {
                            (pos.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        progressBarRangeInfo = ProgressBarRangeInfo(
                            current = frac,
                            range = 0f..1f,
                        )
                        stateDescription = formatSeekStateDescription(pos, durationMs)
                    },
            ) {
                val railHeightPx = size.height
                val corner = CornerRadius(railHeightPx * 0.5f, railHeightPx * 0.5f)
                drawRoundRect(
                    color = colors.rail,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = corner,
                )
                val fraction = progressFractionProvider().coerceIn(0f, 1f)
                val fillWidth = (size.width * fraction).coerceIn(0f, size.width)
                if (fillWidth > 0f) {
                    drawRoundRect(
                        color = colors.accent,
                        topLeft = Offset.Zero,
                        size = Size(fillWidth, railHeightPx),
                        cornerRadius = corner,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val prevInteraction = remember { MutableInteractionSource() }
                val prevIndication = LocalIndication.current
                Box(
                    modifier = Modifier
                        .size(spacing.minTouchTarget)
                        .pressScale(prevInteraction, enabled = true)
                        .clip(CircleShape)
                        .clickable(
                            enabled = true,
                            interactionSource = prevInteraction,
                            indication = prevIndication,
                            role = Role.Button,
                            onClick = onSkipPrevious,
                        )
                        .semantics { contentDescription = prevCd },
                    contentAlignment = Alignment.Center,
                ) {
                    VayuTintedIcon(
                        imageVector = VayuIcons.Previous,
                        contentDescription = null,
                        tint = { colors.primaryText },
                        modifier = Modifier.size(26.dp),
                    )
                }

                val playInteraction = remember { MutableInteractionSource() }
                val playIndication = LocalIndication.current
                Box(
                    modifier = Modifier
                        .size(BOTTOM_PLAY_BUTTON_SIZE_DP)
                        .scale(playButtonScale.value)
                        .pressScale(playInteraction, enabled = true)
                        .clip(CircleShape)
                        .indication(playInteraction, playIndication)
                        .drawBehind {
                            drawCircle(color = colors.accent)
                        }
                        .clickable(
                            enabled = true,
                            interactionSource = playInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onTogglePlayPause,
                        )
                        .semantics { contentDescription = playPauseCd },
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = {
                            (fadeIn(motion.shortTween(140)) + scaleIn(
                                initialScale = 0.85f,
                                animationSpec = motion.floatSpring(),
                            )) togetherWith (fadeOut(motion.shortTween(120)) + scaleOut(
                                targetScale = 0.85f,
                                animationSpec = motion.floatSpring(),
                            ))
                        },
                        label = "lyricsPlayPauseIcon",
                    ) { playing ->
                        VayuTintedIcon(
                            imageVector = if (playing) VayuIcons.Pause else VayuIcons.Play,
                            contentDescription = null,
                            tint = { colors.onAccent },
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }

                val nextInteraction = remember { MutableInteractionSource() }
                val nextIndication = LocalIndication.current
                Box(
                    modifier = Modifier
                        .size(spacing.minTouchTarget)
                        .pressScale(nextInteraction, enabled = true)
                        .clip(CircleShape)
                        .clickable(
                            enabled = true,
                            interactionSource = nextInteraction,
                            indication = nextIndication,
                            role = Role.Button,
                            onClick = onSkipNext,
                        )
                        .semantics { contentDescription = nextCd },
                    contentAlignment = Alignment.Center,
                ) {
                    VayuTintedIcon(
                        imageVector = VayuIcons.Next,
                        contentDescription = null,
                        tint = { colors.primaryText },
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LyricsLoadingState(
    bottomClearance: Dp,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = bottomClearance),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = LYRIC_HORIZONTAL_PADDING_DP),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                strokeWidth = 2.5.dp,
                color = colors.accent,
            )
            Spacer(modifier = Modifier.height(spacing.standard))
            VayuColorText(
                text = stringResource(R.string.lyrics_loading_message),
                style = typography.artistMetadata,
                color = { colors.secondaryText },
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LyricsMessageState(
    title: String,
    subtitle: String,
    showChooseResult: Boolean,
    bottomClearance: Dp,
    onRetry: () -> Unit,
    onChooseAnotherResult: () -> Unit,
    onImportLrc: () -> Unit,
    onPasteLyrics: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = bottomClearance),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LYRIC_HORIZONTAL_PADDING_DP, vertical = spacing.component),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            VayuTintedIcon(
                imageVector = VayuIcons.Lyrics,
                contentDescription = null,
                tint = { colors.secondaryText },
                modifier = Modifier.size(40.dp),
            )
            Spacer(modifier = Modifier.height(spacing.standard))
            VayuColorText(
                text = title,
                style = typography.sectionHeading,
                color = { colors.primaryText },
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            VayuColorText(
                text = subtitle,
                style = typography.artistMetadata,
                color = { colors.secondaryText },
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(spacing.component))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.compact, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(spacing.compact),
            ) {
                LyricsStatePillButton(
                    label = stringResource(R.string.lyrics_action_retry),
                    highlighted = true,
                    onClick = onRetry,
                )
                if (showChooseResult) {
                    LyricsStatePillButton(
                        label = stringResource(R.string.lyrics_action_choose_result),
                        highlighted = false,
                        onClick = onChooseAnotherResult,
                    )
                }
                LyricsStatePillButton(
                    label = stringResource(R.string.lyrics_action_import_lrc),
                    highlighted = false,
                    onClick = onImportLrc,
                )
                LyricsStatePillButton(
                    label = stringResource(R.string.lyrics_action_paste),
                    highlighted = false,
                    onClick = onPasteLyrics,
                )
            }
        }
    }
}

@Composable
private fun LyricsStatePillButton(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val labelStyle = remember {
        TextStyle(
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }

    val bgModifier = if (highlighted) {
        Modifier.drawBehind {
            drawRect(colors.accent)
        }
    } else {
        Modifier.drawWithCache {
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
    }

    Box(
        modifier = Modifier
            .heightIn(min = spacing.minTouchTarget)
            .pressScale(interactionSource, enabled = true)
            .clip(CircleShape)
            .then(bgModifier)
            .clickable(
                enabled = true,
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        VayuColorText(
            text = label,
            style = labelStyle,
            color = { if (highlighted) colors.onAccent else colors.primaryText },
            maxLines = 1,
            softWrap = false,
        )
    }
}

private const val ACTIVE_LINE_SCALE = 1.12f
private const val ACTIVE_LINE_VIEWPORT_FRACTION = 0.35f
private const val LYRIC_LINE_CONTENT_WIDTH_FRACTION = 0.88f
private const val PLAIN_LINE_ALPHA = 0.90f
private const val INSTRUMENTAL_PLACEHOLDER = "♪"
private const val LARGE_LYRIC_JUMP_THRESHOLD_ITEMS = 6
private const val JUMP_PILL_FADE_MS = 150
private const val PROGRESS_SMOOTH_DURATION_MS = 180
private const val PROGRESS_SMOOTH_THRESHOLD_MS = 1_200L

private val LYRIC_LINE_FONT_SIZE_SP = 26.sp
private val LYRIC_LINE_LINE_HEIGHT_SP = 33.8.sp
private val LeftCenterTransformOrigin = TransformOrigin(0f, 0.5f)

private val TOP_BAR_HORIZONTAL_PADDING_DP = 12.dp
private val HEADER_BUTTON_VISUAL_SIZE_DP = 44.dp
private val LYRIC_HORIZONTAL_PADDING_DP = 24.dp
private val LYRIC_TOP_PADDING_DP = 20.dp
private val LYRIC_LINE_VERTICAL_PADDING_DP = 7.dp
private val LYRIC_LINE_VERTICAL_SPACING_DP = 14.dp
private val PLAIN_PARAGRAPH_BREAK_HEIGHT_DP = 10.dp
private val LYRICS_MAX_CONTENT_WIDTH_DP = 640.dp
private val BOTTOM_CONTROLS_HORIZONTAL_PADDING_DP = 20.dp
private val BOTTOM_CONTROLS_BOTTOM_PADDING_DP = 12.dp
private val PROGRESS_RAIL_HEIGHT_DP = 3.dp
private val BOTTOM_PLAY_BUTTON_SIZE_DP = 56.dp
private val LIST_BOTTOM_EXTRA_PADDING_DP = 24.dp
private val JUMP_PILL_GAP_ABOVE_CONTROLS_DP = 16.dp
