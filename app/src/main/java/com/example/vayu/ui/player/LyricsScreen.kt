package com.example.vayu.ui.player

import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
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
import com.example.vayu.core.designsystem.GlassStyle
import com.example.vayu.core.designsystem.GlassSurface
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.VayuAlwaysDarkScope
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuColors
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.model.LyricsTimingNudge
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.resolveControlSurfaceFill
import com.example.vayu.core.designsystem.vayuSurface
import com.example.vayu.core.model.LyricsStyle
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverColorSample
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.share.ShareCardRenderer
import com.example.vayu.lyrics.model.LyricsDisplayStatus
import com.example.vayu.lyrics.model.LyricsLine
import com.example.vayu.lyrics.model.LyricsUiState
import com.example.vayu.lyrics.parser.LrcParser
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.ui.components.ActionGroupDivider
import com.example.vayu.ui.components.ActionRow
import com.example.vayu.ui.components.VayuSheet
import com.example.vayu.ui.navigation.rememberPredictiveBackProgress
import kotlinx.coroutines.delay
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

internal enum class LyricsBackgroundMode {
    COVER_FILL,
    GRADIENT_MESH,
    PLAIN_BLACK,
}

internal fun selectLyricsBackgroundMode(
    setting: NowPlayingBackground,
): LyricsBackgroundMode = when (setting) {
    NowPlayingBackground.COVER_FILL -> LyricsBackgroundMode.COVER_FILL
    NowPlayingBackground.GRADIENT_MESH -> LyricsBackgroundMode.GRADIENT_MESH
    NowPlayingBackground.PLAIN_BLACK -> LyricsBackgroundMode.PLAIN_BLACK
}

internal fun compositeLyricsCoverFillBackdrop(
    backdropColor: Color = Color.White,
    tintAlpha: Float = LYRICS_COVER_FILL_TINT_ALPHA,
): Color {
    val opaqueBackdrop = backdropColor.copy(alpha = 1f)
    return Color.Black.copy(alpha = tintAlpha.coerceIn(0f, 1f)).compositeOver(opaqueBackdrop)
}

internal fun resolveActiveLyricLineIndex(
    lines: List<LyricsLine>,
    positionMs: Long,
    offsetMs: Long = 0L,
): Int = LrcParser.findActiveLineIndex(
    lines,
    LyricsTimingNudge.effectiveLyricsPositionMs(positionMs, offsetMs),
)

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
    largeJumpThreshold: Int = LARGE_LYRIC_JUMP_THRESHOLD_ITEMS,
): LyricScrollMode {
    if (reducedMotion || isInitialOrTrackReset || currentAnchorIndex == null) {
        return LyricScrollMode.INSTANT
    }
    return if (abs(targetIndex - currentAnchorIndex) > largeJumpThreshold) {
        LyricScrollMode.INSTANT
    } else {
        LyricScrollMode.ANIMATED
    }
}

internal data class FancyLyricsCenteringMetrics(
    val visibleHeightPx: Int,
    val targetCenterYInListViewportPx: Int,
    val topPaddingPx: Int,
    val bottomPaddingPx: Int,
)

internal data class LyricCenterScrollTarget(
    val targetCenterOffsetPx: Int,
    val desiredItemOffsetPx: Int,
    val scrollToItemOffsetPx: Int,
    val animateDeltaPx: Float?,
)

internal fun computeCenteredLyricScrollTarget(
    viewportStartOffsetPx: Int,
    viewportEndOffsetPx: Int,
    targetCenterYFromTopPx: Int,
    visibleItemOffsetPx: Int?,
    visibleItemSizePx: Int?,
    defaultHalfHeightPx: Int,
): LyricCenterScrollTarget {
    val safeTargetCenterY = targetCenterYFromTopPx.coerceIn(
        0,
        (viewportEndOffsetPx - viewportStartOffsetPx).coerceAtLeast(0),
    )
    val targetCenterOffsetPx = viewportStartOffsetPx + safeTargetCenterY
    val itemHalfHeightPx = if (visibleItemSizePx != null && visibleItemSizePx > 0) {
        visibleItemSizePx / 2
    } else {
        defaultHalfHeightPx.coerceAtLeast(0)
    }
    val desiredItemOffsetPx = targetCenterOffsetPx - itemHalfHeightPx
    val scrollToItemOffsetPx = -desiredItemOffsetPx
    val animateDeltaPx = if (visibleItemOffsetPx != null) {
        (visibleItemOffsetPx - desiredItemOffsetPx).toFloat()
    } else {
        null
    }
    return LyricCenterScrollTarget(
        targetCenterOffsetPx = targetCenterOffsetPx,
        desiredItemOffsetPx = desiredItemOffsetPx,
        scrollToItemOffsetPx = scrollToItemOffsetPx,
        animateDeltaPx = animateDeltaPx,
    )
}

internal fun computeFancyLyricsCenteringMetrics(
    listViewportHeightPx: Int,
    topOverlayPx: Int = 0,
    bottomOverlayPx: Int = 0,
    anchorFraction: Float = 0.5f,
): FancyLyricsCenteringMetrics {
    val safeViewport = listViewportHeightPx.coerceAtLeast(0)
    val safeTop = topOverlayPx.coerceIn(0, safeViewport)
    val safeBottom = bottomOverlayPx.coerceIn(0, (safeViewport - safeTop).coerceAtLeast(0))
    val visibleHeight = (safeViewport - safeTop - safeBottom).coerceAtLeast(0)
    val clampedAnchor = anchorFraction.coerceIn(0f, 1f)
    val anchorOffset = if (clampedAnchor == 0.5f) {
        visibleHeight / 2
    } else {
        (visibleHeight * clampedAnchor).roundToInt().coerceIn(0, visibleHeight)
    }
    val bottomClearance = visibleHeight - anchorOffset
    return FancyLyricsCenteringMetrics(
        visibleHeightPx = visibleHeight,
        targetCenterYInListViewportPx = safeTop + anchorOffset,
        topPaddingPx = safeTop + anchorOffset,
        bottomPaddingPx = safeBottom + bottomClearance,
    )
}

internal fun resolveFancyLyricAlphaByDistance(
    index: Int,
    activeIndex: Int,
    maxRadius: Int,
    isBrowseMode: Boolean = false,
): Float {
    if (isBrowseMode) {
        return if (index == activeIndex) {
            FANCY_LYRICS_ALPHA_DISTANCE_0
        } else {
            FANCY_LYRICS_BROWSE_DIM_ALPHA
        }
    }
    val distance = abs(index - activeIndex)
    if (distance > maxRadius) return FANCY_LYRICS_ALPHA_HIDDEN
    return when (distance) {
        0 -> FANCY_LYRICS_ALPHA_DISTANCE_0
        1 -> FANCY_LYRICS_ALPHA_DISTANCE_1
        2 -> FANCY_LYRICS_ALPHA_DISTANCE_2
        3 -> FANCY_LYRICS_ALPHA_DISTANCE_3
        else -> FANCY_LYRICS_ALPHA_HIDDEN
    }
}

internal data class FancyLyricsBrowseState(
    val trackId: Long,
    val isFollowing: Boolean = true,
    val interactionRevision: Long = 0L,
    val isTouchOrFlingActive: Boolean = false,
) {
    val shouldRunAutoReturnTimer: Boolean
        get() = !isFollowing && !isTouchOrFlingActive
}

internal fun reduceFancyBrowseOnUserDragStart(
    state: FancyLyricsBrowseState,
): FancyLyricsBrowseState = state.copy(
    isFollowing = false,
    isTouchOrFlingActive = true,
    interactionRevision = state.interactionRevision + 1L,
)

internal fun reduceFancyBrowseOnTouchOrFlingActive(
    state: FancyLyricsBrowseState,
): FancyLyricsBrowseState = if (state.isFollowing) {
    state
} else {
    state.copy(
        isTouchOrFlingActive = true,
        interactionRevision = state.interactionRevision + 1L,
    )
}

internal fun reduceFancyBrowseOnTouchAndFlingSettled(
    state: FancyLyricsBrowseState,
): FancyLyricsBrowseState = if (state.isFollowing || !state.isTouchOrFlingActive) {
    state
} else {
    state.copy(isTouchOrFlingActive = false)
}

internal fun reduceFancyBrowseOnJumpToCurrent(
    state: FancyLyricsBrowseState,
): FancyLyricsBrowseState = state.copy(
    isFollowing = true,
    isTouchOrFlingActive = false,
)

internal fun reduceFancyBrowseOnTapToSeek(
    state: FancyLyricsBrowseState,
): FancyLyricsBrowseState = state.copy(
    isFollowing = true,
    isTouchOrFlingActive = false,
)

internal fun reduceFancyBrowseOnTrackChange(
    state: FancyLyricsBrowseState,
    newTrackId: Long,
): FancyLyricsBrowseState = if (state.trackId == newTrackId) {
    state
} else {
    FancyLyricsBrowseState(trackId = newTrackId, isFollowing = true)
}

internal fun reduceFancyBrowseOnTimeout(
    state: FancyLyricsBrowseState,
    expectedRevision: Long,
): FancyLyricsBrowseState = if (
    !state.isFollowing &&
    !state.isTouchOrFlingActive &&
    state.interactionRevision == expectedRevision
) {
    state.copy(isFollowing = true)
} else {
    state
}

internal data class OptimisticLyricIndexState(
    val trackId: Long,
    val optimisticIndex: Int? = null,
    val targetTimeMs: Long = 0L,
)

internal fun setOptimisticLyricIndex(
    trackId: Long,
    tappedIndex: Int,
    targetTimeMs: Long,
): OptimisticLyricIndexState = OptimisticLyricIndexState(
    trackId = trackId,
    optimisticIndex = tappedIndex,
    targetTimeMs = targetTimeMs,
)

internal fun reconcileOptimisticLyricIndex(
    state: OptimisticLyricIndexState,
    trackId: Long,
    resolvedActiveIndex: Int,
): OptimisticLyricIndexState {
    if (state.trackId != trackId) {
        return OptimisticLyricIndexState(trackId = trackId, optimisticIndex = null)
    }
    if (state.optimisticIndex != null && resolvedActiveIndex == state.optimisticIndex) {
        return state.copy(optimisticIndex = null)
    }
    return state
}

internal fun clearOptimisticLyricIndex(
    state: OptimisticLyricIndexState,
): OptimisticLyricIndexState = if (state.optimisticIndex == null) {
    state
} else {
    state.copy(optimisticIndex = null)
}

internal fun effectiveLyricActiveIndex(
    resolvedActiveIndex: Int,
    optimisticState: OptimisticLyricIndexState,
    trackId: Long,
): Int = if (optimisticState.trackId == trackId && optimisticState.optimisticIndex != null) {
    optimisticState.optimisticIndex
} else {
    resolvedActiveIndex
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
    onStepTimingOffset: (Int) -> Unit = {},
    onResetTimingOffset: () -> Unit = {},
    isVisible: Boolean = true,
    keepScreenOnEnabled: Boolean = true,
    nowPlayingBackground: NowPlayingBackground = NowPlayingBackground.COVER_FILL,
    lyricsStyle: LyricsStyle = LyricsStyle.FANCY,
    coverColorSample: CoverColorSample? = null,
    appColorsOverride: VayuColors? = null,
) {
    KeepScreenOnEffect(
        settingEnabled = keepScreenOnEnabled,
        isPlaying = playbackState.isPlaying,
        isScreenActive = isVisible,
    )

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
            nowPlayingBackground = nowPlayingBackground,
            lyricsStyle = lyricsStyle,
            coverColorSample = coverColorSample,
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
            onStepTimingOffset = onStepTimingOffset,
            onResetTimingOffset = onResetTimingOffset,
            modifier = modifier,
        )
    }
}

internal data class SeekDragHoldState(
    val isDragging: Boolean = false,
    val holdTargetMs: Long? = null,
    val holdStartedAtMs: Long = 0L,
    val dragFraction: Float? = null,
) {
    val isActive: Boolean
        get() = isDragging || holdTargetMs != null
}

internal fun shouldReleaseSeekHold(
    holdTargetMs: Long?,
    holdStartedAtMs: Long,
    playerPositionMs: Long,
    nowElapsedMs: Long,
    toleranceMs: Long = SEEK_HOLD_MATCH_TOLERANCE_MS,
    maxHoldMs: Long = SEEK_HOLD_MAX_DURATION_MS,
): Boolean {
    if (holdTargetMs == null) return false
    if (abs(playerPositionMs - holdTargetMs) <= toleranceMs) return true
    return (nowElapsedMs - holdStartedAtMs) >= maxHoldMs
}

internal const val SEEK_HOLD_MATCH_TOLERANCE_MS = 500L
internal const val SEEK_HOLD_MAX_DURATION_MS = 1_000L

@Composable
private fun LyricsScreenContent(
    track: Track,
    playbackState: PlaybackUiState,
    lyricsState: LyricsUiState,
    positionMsFlow: StateFlow<Long>,
    dynamicArtworkEnabled: Boolean,
    nowPlayingBackground: NowPlayingBackground,
    lyricsStyle: LyricsStyle,
    coverColorSample: CoverColorSample?,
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
    onStepTimingOffset: (Int) -> Unit,
    onResetTimingOffset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val safeDurationMs = playbackState.durationMs.coerceAtLeast(0L)
    val currentDurationMs by rememberUpdatedState(safeDurationMs)
    val trackId = track.mediaStoreId

    var toolsMenuExpanded by remember { mutableStateOf(false) }
    var timingSheetOpen by remember { mutableStateOf(false) }
    var manualSeekTick by remember { mutableLongStateOf(0L) }
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    var bottomPillHeightPx by remember { mutableIntStateOf(0) }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val colors = VayuThemeTokens.colors
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectionState by remember { mutableStateOf(LyricSelectionState()) }
    var isRenderingCard by remember { mutableStateOf(false) }

    val allLyricTexts = remember(lyricsState.isSynced, lyricsState.syncedLines, lyricsState.plainLines) {
        if (lyricsState.isSynced && lyricsState.syncedLines.isNotEmpty()) {
            lyricsState.syncedLines.map { it.text }
        } else {
            lyricsState.plainLines
        }
    }
    val hasSelectableLyrics = remember(lyricsState.status, allLyricTexts) {
        lyricsState.status == LyricsDisplayStatus.LOADED && allLyricTexts.any { isSelectableLyricText(it) }
    }

    LaunchedEffect(trackId) {
        isSelectionMode = false
        selectionState = selectionState.clear()
        isRenderingCard = false
    }

    LaunchedEffect(isVisible) {
        if (!isVisible) {
            isSelectionMode = false
            selectionState = selectionState.clear()
            isRenderingCard = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            isSelectionMode = false
            selectionState = selectionState.clear()
        }
    }

    val exitSelectionMode: () -> Unit = remember {
        {
            isSelectionMode = false
            selectionState = selectionState.clear()
        }
    }

    val handleToggleLineSelection: (Int) -> Unit = remember(allLyricTexts, context) {
        { index ->
            val text = allLyricTexts.getOrNull(index).orEmpty()
            val update = selectionState.toggle(index, text)
            selectionState = update.state
            if (update.result == LyricToggleResult.MAX_REACHED) {
                Toast.makeText(context, R.string.lyrics_share_max_lines, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val handleEnterSelectionWithLine: (Int) -> Unit = remember(allLyricTexts, haptic) {
        { index ->
            val text = allLyricTexts.getOrNull(index).orEmpty()
            if (isSelectableLyricText(text)) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                isSelectionMode = true
                if (!selectionState.isSelected(index)) {
                    selectionState = selectionState.toggle(index, text).state
                }
            }
        }
    }

    val handleShareSelectedLines: () -> Unit = {
        if (!isRenderingCard && !selectionState.isEmpty) {
            val selectedTexts = selectionState.selectedLines(allLyricTexts)
            if (selectedTexts.isNotEmpty()) {
                isRenderingCard = true
                val accentArgb = colors.accent.toArgb()
                val title = track.title
                val artist = track.artist
                val currentTrack = track
                scope.launch {
                    val coverBitmap = loadTrackCoverSoftwareBitmap(context, currentTrack)
                    val file = try {
                        ShareCardRenderer.renderToCache(context) { canvas, width, height ->
                            drawLyricCard(
                                canvas = canvas,
                                width = width,
                                height = height,
                                context = context,
                                lines = selectedTexts,
                                title = title,
                                artist = artist,
                                accentColorArgb = accentArgb,
                                coverBitmap = coverBitmap,
                            )
                        }
                    } finally {
                        coverBitmap?.let {
                            if (!it.isRecycled) {
                                it.recycle()
                            }
                        }
                    }
                    isRenderingCard = false
                    if (file != null) {
                        val shared = ShareCardRenderer.shareImage(context, file)
                        if (shared) {
                            exitSelectionMode()
                        }
                    } else {
                        ShareCardRenderer.showCardError(context)
                    }
                }
            }
        }
    }

    val isScrubbingState = remember(trackId) { mutableStateOf(false) }
    val dragFractionState = remember(trackId) { mutableStateOf<Float?>(null) }
    val scrubPositionMsState = remember(trackId) { mutableLongStateOf(0L) }
    val seekHoldTargetMsState = remember(trackId) { mutableStateOf<Long?>(null) }
    val seekHoldStartedAtMsState = remember(trackId) { mutableLongStateOf(0L) }
    val seekScope = rememberCoroutineScope()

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

    // Sync once on track change, play/pause toggle, or visibility regain without polling when idle/paused.
    LaunchedEffect(trackId, playbackState.isPlaying, isVisible, safeDurationMs) {
        val pos = positionMsFlow.value.coerceAtLeast(0L)
        observedPositionMsState.longValue = pos
        if (!isScrubbingState.value && seekHoldTargetMsState.value == null) {
            displayedSecondMsState.longValue = pos
            val frac = if (safeDurationMs > 0L) {
                (pos.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            progressAnimatable.snapTo(frac)
        }
    }

    // Release post-seek hold after timeout even if player ticks stop (e.g. while paused).
    LaunchedEffect(trackId, seekHoldTargetMsState.value, seekHoldStartedAtMsState.longValue) {
        val targetMs = seekHoldTargetMsState.value ?: return@LaunchedEffect
        val remainingMs = (SEEK_HOLD_MAX_DURATION_MS - (SystemClock.elapsedRealtime() - seekHoldStartedAtMsState.longValue))
            .coerceAtLeast(0L)
        if (remainingMs > 0L) {
            delay(remainingMs)
        }
        if (!isScrubbingState.value && seekHoldTargetMsState.value == targetMs) {
            seekHoldTargetMsState.value = null
            dragFractionState.value = null
        }
    }

    // Snap progress immediately after a manual line tap without overwriting observedPositionMsState with a stale flow value.
    LaunchedEffect(manualSeekTick) {
        if (manualSeekTick <= 0L || isScrubbingState.value || seekHoldTargetMsState.value != null) return@LaunchedEffect
        val pos = observedPositionMsState.longValue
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
                if (isScrubbingState.value) return@collectLatest
                val holdTarget = seekHoldTargetMsState.value
                if (holdTarget != null) {
                    if (shouldReleaseSeekHold(
                            holdTargetMs = holdTarget,
                            holdStartedAtMs = seekHoldStartedAtMsState.longValue,
                            playerPositionMs = clampedPos,
                            nowElapsedMs = SystemClock.elapsedRealtime(),
                        )
                    ) {
                        seekHoldTargetMsState.value = null
                        dragFractionState.value = null
                    } else {
                        return@collectLatest
                    }
                }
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

    val safeDrawingTopDp = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
    val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topBarHeightDp = with(density) { topBarHeightPx.toDp() }
    val bottomPillHeightDp = with(density) { bottomPillHeightPx.toDp() }
    val topOverlayClearanceDp = safeDrawingTopDp + topBarHeightDp
    val bottomClearanceFromScreenEdgeDp = navBarBottomDp + BOTTOM_CONTROLS_BOTTOM_PADDING_DP + bottomPillHeightDp
    val listBottomPadding = bottomClearanceFromScreenEdgeDp + LIST_BOTTOM_EXTRA_PADDING_DP
    val plainTopPadding = topOverlayClearanceDp + LYRIC_TOP_PADDING_DP
    BackHandler(enabled = isVisible && isSelectionMode && !toolsMenuExpanded) {
        if (!isRenderingCard) {
            exitSelectionMode()
        }
    }
    val backProgress = rememberPredictiveBackProgress(
        enabled = isVisible && !toolsMenuExpanded && !isSelectionMode,
        reducedMotion = motion.reducedMotion,
        onCommit = onCollapse,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = backProgress.value
                if (p > 0f && !motion.reducedMotion) {
                    val s = 1f - 0.04f * p
                    scaleX = s
                    scaleY = s
                    alpha = 1f - p
                }
            },
    ) {
        NowPlayingBackgroundLayer(
            track = track,
            nowPlayingBackground = nowPlayingBackground,
            dynamicArtworkEnabled = dynamicArtworkEnabled,
            colorSample = coverColorSample,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                ),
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
                            topClearance = topOverlayClearanceDp,
                            bottomClearance = bottomClearanceFromScreenEdgeDp,
                        )
                    }

                    LyricsDisplayStatus.LOADED -> {
                        if (lyricsState.isSynced && lyricsState.syncedLines.isNotEmpty()) {
                            val topFade = maxOf(16.dp, topOverlayClearanceDp + 12.dp)
                            val bottomFade = maxOf(28.dp, bottomClearanceFromScreenEdgeDp + 12.dp)
                            if (lyricsStyle == LyricsStyle.FANCY) {
                                FancySyncedLyricsBody(
                                    trackId = trackId,
                                    isVisible = isVisible,
                                    lines = lyricsState.syncedLines,
                                    offsetMs = lyricsState.offsetMs,
                                    observedPositionMsState = observedPositionMsState,
                                    topFadeDp = topFade,
                                    bottomFadeDp = bottomFade,
                                    jumpPillBottomOffset = bottomClearanceFromScreenEdgeDp + JUMP_PILL_GAP_ABOVE_CONTROLS_DP,
                                    isSelectionMode = isSelectionMode,
                                    selectedIndices = selectionState.selectedIndices,
                                    onEnterSelectionWithLine = handleEnterSelectionWithLine,
                                    onToggleSelectedLine = handleToggleLineSelection,
                                    onSeekToLine = handleSeekFromLine,
                                )
                            } else {
                                SyncedLyricsBody(
                                    trackId = trackId,
                                    isVisible = isVisible,
                                    lines = lyricsState.syncedLines,
                                    offsetMs = lyricsState.offsetMs,
                                    observedPositionMsState = observedPositionMsState,
                                    topFadeDp = topFade,
                                    bottomFadeDp = bottomFade,
                                    jumpPillBottomOffset = bottomClearanceFromScreenEdgeDp + JUMP_PILL_GAP_ABOVE_CONTROLS_DP,
                                    isSelectionMode = isSelectionMode,
                                    selectedIndices = selectionState.selectedIndices,
                                    onEnterSelectionWithLine = handleEnterSelectionWithLine,
                                    onToggleSelectedLine = handleToggleLineSelection,
                                    onSeekToLine = handleSeekFromLine,
                                )
                            }
                        } else {
                            PlainLyricsBody(
                                lines = lyricsState.plainLines,
                                listTopPadding = plainTopPadding,
                                listBottomPadding = listBottomPadding,
                                topFadeDp = maxOf(16.dp, topOverlayClearanceDp + 12.dp),
                                bottomFadeDp = maxOf(28.dp, bottomClearanceFromScreenEdgeDp + 12.dp),
                                isSelectionMode = isSelectionMode,
                                selectedIndices = selectionState.selectedIndices,
                                onEnterSelectionWithLine = handleEnterSelectionWithLine,
                                onToggleSelectedLine = handleToggleLineSelection,
                            )
                        }
                    }

                    LyricsDisplayStatus.INSTRUMENTAL -> {
                        LyricsMessageState(
                            title = stringResource(R.string.lyrics_state_instrumental_title),
                            subtitle = stringResource(R.string.lyrics_state_instrumental_subtitle),
                            showChooseResult = true,
                            topClearance = topOverlayClearanceDp,
                            bottomClearance = bottomClearanceFromScreenEdgeDp,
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
                            topClearance = topOverlayClearanceDp,
                            bottomClearance = bottomClearanceFromScreenEdgeDp,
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
                            topClearance = topOverlayClearanceDp,
                            bottomClearance = bottomClearanceFromScreenEdgeDp,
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
                            topClearance = topOverlayClearanceDp,
                            bottomClearance = bottomClearanceFromScreenEdgeDp,
                            onRetry = onRetryLyrics,
                            onChooseAnotherResult = onChooseAnotherResult,
                            onImportLrc = onImportLrc,
                            onPasteLyrics = onPasteLyrics,
                        )
                    }
                }
            }

            val isCoverFill = selectLyricsBackgroundMode(nowPlayingBackground) == LyricsBackgroundMode.COVER_FILL
            val isSyncedWithLines = lyricsState.isSynced && lyricsState.syncedLines.isNotEmpty()

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
                contentAlignment = Alignment.TopCenter,
            ) {
                LyricsTopBar(
                    track = track,
                    isCoverFill = isCoverFill,
                    showShareButton = hasSelectableLyrics && !isSelectionMode,
                    toolsMenuExpanded = toolsMenuExpanded,
                    menuColors = menuColors,
                    onCollapse = {
                        if (isSelectionMode) {
                            exitSelectionMode()
                        } else {
                            onCollapse()
                        }
                    },
                    onShareLyrics = { isSelectionMode = true },
                    onOpenMenu = { toolsMenuExpanded = true },
                    onDismissMenu = { toolsMenuExpanded = false },
                    onRetry = onRetryLyrics,
                    onChooseAnotherResult = onChooseAnotherResult,
                    onImportLrc = onImportLrc,
                    onPasteLyrics = onPasteLyrics,
                    modifier = Modifier.onSizeChanged { topBarHeightPx = it.height },
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    .padding(horizontal = BOTTOM_CONTROLS_HORIZONTAL_PADDING_DP)
                    .padding(bottom = BOTTOM_CONTROLS_BOTTOM_PADDING_DP),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = LYRICS_MAX_CONTENT_WIDTH_DP)
                        .fillMaxWidth()
                        .onSizeChanged { bottomPillHeightPx = it.height },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isSelectionMode) {
                        LyricsSelectionBottomBar(
                            selectedCount = selectionState.count,
                            maxCount = selectionState.maxLines,
                            isCreating = isRenderingCard,
                            onCancel = exitSelectionMode,
                            onShare = handleShareSelectedLines,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        if (isSyncedWithLines) {
                            LyricsHeaderCircleButton(
                                icon = VayuIcons.Stopwatch,
                                contentDescription = "Lyrics timing",
                                isCoverFill = isCoverFill,
                                onClick = { timingSheetOpen = true },
                                modifier = Modifier.align(Alignment.End),
                            )
                        }
                        LyricsFloatingGlassPill(
                            isPlaying = playbackState.isPlaying,
                            isVisible = isVisible,
                            durationMs = safeDurationMs,
                            isScrubbingProvider = { isScrubbingState.value },
                            scrubPositionMsProvider = { scrubPositionMsState.longValue },
                            progressFractionProvider = {
                                dragFractionState.value ?: progressAnimatable.value
                            },
                            displayedPositionMsProvider = {
                                if (isScrubbingState.value || seekHoldTargetMsState.value != null) {
                                    scrubPositionMsState.longValue
                                } else {
                                    displayedSecondMsState.longValue
                                }
                            },
                            onSeekPreview = { previewMs ->
                                isScrubbingState.value = true
                                seekHoldTargetMsState.value = null
                                scrubPositionMsState.longValue = previewMs
                                dragFractionState.value = if (safeDurationMs > 0L) {
                                    (previewMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                            },
                            onSeekFinished = { targetMs ->
                                val clamped = targetMs.coerceIn(0L, safeDurationMs)
                                val targetFrac = if (safeDurationMs > 0L) {
                                    (clamped.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                isScrubbingState.value = false
                                scrubPositionMsState.longValue = clamped
                                displayedSecondMsState.longValue = clamped
                                dragFractionState.value = targetFrac
                                seekHoldTargetMsState.value = clamped
                                seekHoldStartedAtMsState.longValue = SystemClock.elapsedRealtime()
                                onSeekTo(clamped)
                                seekScope.launch {
                                    progressAnimatable.snapTo(targetFrac)
                                }
                            },
                            onSeekCancel = {
                                isScrubbingState.value = false
                                seekHoldTargetMsState.value = null
                                dragFractionState.value = null
                                displayedSecondMsState.longValue = observedPositionMsState.longValue
                            },
                            onSkipPrevious = onSkipPrevious,
                            onTogglePlayPause = onTogglePlayPause,
                            onSkipNext = onSkipNext,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        if (timingSheetOpen && lyricsState.isSynced && lyricsState.syncedLines.isNotEmpty()) {
            LyricsTimingNudgeSheet(
                offsetMs = lyricsState.offsetMs,
                onStep = onStepTimingOffset,
                onReset = onResetTimingOffset,
                onDismiss = { timingSheetOpen = false },
            )
        }
    }
}

@Composable
private fun LyricsTimingNudgeSheet(
    offsetMs: Long,
    onStep: (Int) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val formattedOffset = LyricsTimingNudge.formatOffsetSeconds(offsetMs)

    val minusInteraction = remember { MutableInteractionSource() }
    val plusInteraction = remember { MutableInteractionSource() }
    val isMinusPressed by minusInteraction.collectIsPressedAsState()
    val isPlusPressed by plusInteraction.collectIsPressedAsState()
    var minusDidRepeat by remember { mutableStateOf(false) }
    var plusDidRepeat by remember { mutableStateOf(false) }

    LaunchedEffect(isMinusPressed) {
        if (isMinusPressed) {
            minusDidRepeat = false
            delay(350L)
            minusDidRepeat = true
            while (true) {
                onStep(-1)
                delay(90L)
            }
        }
    }

    LaunchedEffect(isPlusPressed) {
        if (isPlusPressed) {
            plusDidRepeat = false
            delay(350L)
            plusDidRepeat = true
            while (true) {
                onStep(+1)
                delay(90L)
            }
        }
    }

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = "Lyrics timing",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.component),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Lyrics timing",
                style = typography.sectionHeading,
                color = colors.primaryText,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { heading() },
            )
            Spacer(modifier = Modifier.height(spacing.compact))
            Text(
                text = formattedOffset,
                style = typography.screenTitle.copy(fontFeatureSettings = "tnum"),
                color = if (offsetMs == 0L) colors.secondaryText else colors.accentText,
                modifier = Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = "Lyrics offset $formattedOffset"
                },
            )
            Spacer(modifier = Modifier.height(spacing.component))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = {
                        if (minusDidRepeat) {
                            minusDidRepeat = false
                        } else {
                            onStep(-1)
                        }
                    },
                    enabled = offsetMs > LyricsTimingNudge.MIN_OFFSET_MS,
                    interactionSource = minusInteraction,
                    shape = shapes.pill,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = spacing.minTouchTarget)
                        .semantics { contentDescription = "Show lyrics 0.1 seconds earlier" },
                ) {
                    Text("−0.1 s", color = colors.primaryText)
                }

                OutlinedButton(
                    onClick = {
                        if (plusDidRepeat) {
                            plusDidRepeat = false
                        } else {
                            onStep(+1)
                        }
                    },
                    enabled = offsetMs < LyricsTimingNudge.MAX_OFFSET_MS,
                    interactionSource = plusInteraction,
                    shape = shapes.pill,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = spacing.minTouchTarget)
                        .semantics { contentDescription = "Show lyrics 0.1 seconds later" },
                ) {
                    Text("+0.1 s", color = colors.primaryText)
                }
            }
            Spacer(modifier = Modifier.height(spacing.compact))
            TextButton(
                onClick = onReset,
                enabled = offsetMs != 0L,
                shape = shapes.pill,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = spacing.minTouchTarget)
                    .semantics { contentDescription = "Reset lyrics timing" },
            ) {
                Text(
                    text = "Reset",
                    color = if (offsetMs != 0L) colors.accentText else colors.secondaryText,
                )
            }
        }
    }
}

@Composable
private fun LyricsTopBar(
    track: Track,
    isCoverFill: Boolean,
    showShareButton: Boolean,
    toolsMenuExpanded: Boolean,
    menuColors: VayuColors,
    onCollapse: () -> Unit,
    onShareLyrics: () -> Unit,
    onOpenMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onRetry: () -> Unit,
    onChooseAnotherResult: () -> Unit,
    onImportLrc: () -> Unit,
    onPasteLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backCd = stringResource(R.string.lyrics_back)
    val shareCd = stringResource(R.string.lyrics_share)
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
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TOP_BAR_HORIZONTAL_PADDING_DP, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LyricsHeaderCircleButton(
            icon = VayuIcons.Back,
            contentDescription = backCd,
            isCoverFill = isCoverFill,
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
                color = { NowPlayingPrimaryWhite },
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            VayuColorText(
                text = track.artist,
                style = artistStyle,
                color = { NowPlayingSecondaryWhite },
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (showShareButton) {
                LyricsHeaderCircleButton(
                    icon = VayuIcons.Share,
                    contentDescription = shareCd,
                    isCoverFill = isCoverFill,
                    onClick = onShareLyrics,
                )
            }
            Box {
                LyricsHeaderCircleButton(
                    icon = VayuIcons.More,
                    contentDescription = moreCd,
                    isCoverFill = isCoverFill,
                    onClick = onOpenMenu,
                )
            }
        }
    }

    if (toolsMenuExpanded) {
        VayuSheet(
            onDismissRequest = onDismissMenu,
            paneTitle = moreCd,
        ) {
            ActionRow(
                icon = VayuIcons.Refresh,
                label = stringResource(R.string.lyrics_menu_retry),
                onClick = {
                    onDismissMenu()
                    onRetry()
                },
            )
            ActionRow(
                icon = VayuIcons.Search,
                label = stringResource(R.string.lyrics_menu_choose_result),
                onClick = {
                    onDismissMenu()
                    onChooseAnotherResult()
                },
            )
            ActionGroupDivider()
            ActionRow(
                icon = VayuIcons.ImportFile,
                label = stringResource(R.string.lyrics_menu_import_lrc),
                onClick = {
                    onDismissMenu()
                    onImportLrc()
                },
            )
            ActionRow(
                icon = VayuIcons.Paste,
                label = stringResource(R.string.lyrics_menu_paste),
                onClick = {
                    onDismissMenu()
                    onPasteLyrics()
                },
            )
        }
    }
}

@Composable
private fun LyricsHeaderCircleButton(
    icon: ImageVector,
    contentDescription: String,
    isCoverFill: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val surfaceStyle = LocalSurfaceStyle.current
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
                    val fill = resolveControlSurfaceFill(
                        colors = colors,
                        surfaceStyle = surfaceStyle,
                        glassFill = if (isCoverFill) {
                            NowPlayingTopBarCircleBlack
                        } else {
                            colors.primaryText.copy(alpha = 0.10f)
                        },
                        immersiveDark = isCoverFill,
                    )
                    drawCircle(color = fill)
                    if (surfaceStyle == SurfaceStyle.FLAT) {
                        drawCircle(
                            color = colors.border,
                            style = Stroke(width = 1.dp.toPx().coerceAtLeast(1f)),
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            VayuTintedIcon(
                imageVector = icon,
                contentDescription = null,
                tint = { if (isCoverFill) NowPlayingPrimaryWhite else colors.primaryText },
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun FancySyncedLyricsBody(
    trackId: Long,
    isVisible: Boolean,
    lines: List<LyricsLine>,
    offsetMs: Long,
    observedPositionMsState: MutableLongState,
    topFadeDp: Dp,
    bottomFadeDp: Dp,
    jumpPillBottomOffset: Dp,
    isSelectionMode: Boolean = false,
    selectedIndices: List<Int> = emptyList(),
    onEnterSelectionWithLine: (Int) -> Unit = {},
    onToggleSelectedLine: (Int) -> Unit = {},
    onSeekToLine: (Long) -> Unit,
) {
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current
    val listState = rememberLazyListState()

    var browseState by remember(trackId) {
        mutableStateOf(FancyLyricsBrowseState(trackId = trackId, isFollowing = true))
    }
    var optimisticState by remember(trackId) {
        mutableStateOf(OptimisticLyricIndexState(trackId = trackId))
    }

    LaunchedEffect(trackId) {
        browseState = reduceFancyBrowseOnTrackChange(browseState, trackId)
        optimisticState = OptimisticLyricIndexState(trackId = trackId)
    }

    val resolvedActiveIndex by remember(lines, offsetMs) {
        derivedStateOf {
            resolveActiveLyricLineIndex(lines, observedPositionMsState.longValue, offsetMs)
        }
    }

    LaunchedEffect(trackId, resolvedActiveIndex) {
        optimisticState = reconcileOptimisticLyricIndex(optimisticState, trackId, resolvedActiveIndex)
    }

    LaunchedEffect(optimisticState.trackId, optimisticState.optimisticIndex) {
        if (optimisticState.optimisticIndex == null) return@LaunchedEffect
        delay(FANCY_OPTIMISTIC_INDEX_TIMEOUT_MS)
        optimisticState = clearOptimisticLyricIndex(optimisticState)
    }

    val activeIndex = effectiveLyricActiveIndex(
        resolvedActiveIndex = resolvedActiveIndex,
        optimisticState = optimisticState,
        trackId = trackId,
    )

    var isPointerDown by remember(trackId) { mutableStateOf(false) }
    var isDragging by remember(trackId) { mutableStateOf(false) }

    LaunchedEffect(listState.interactionSource, trackId) {
        listState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    isDragging = true
                    browseState = reduceFancyBrowseOnUserDragStart(browseState)
                }
                is DragInteraction.Stop,
                is DragInteraction.Cancel -> {
                    isDragging = false
                }
            }
        }
    }

    val userScrollPauseConnection = remember(trackId) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    browseState = reduceFancyBrowseOnUserDragStart(browseState)
                }
                return Offset.Zero
            }
        }
    }

    // Track pointer/drag/fling activity only while in browse mode and visible so the 4s return timer resets on touch.
    LaunchedEffect(trackId, browseState.isFollowing, isVisible) {
        if (browseState.isFollowing || !isVisible) return@LaunchedEffect
        snapshotFlow { isPointerDown || isDragging || listState.isScrollInProgress }
            .collect { active ->
                browseState = if (active) {
                    reduceFancyBrowseOnTouchOrFlingActive(browseState)
                } else {
                    reduceFancyBrowseOnTouchAndFlingSettled(browseState)
                }
            }
    }

    // Single 4s auto-return coroutine: exists only while in browse mode, settled, visible, and not selecting.
    LaunchedEffect(
        isVisible,
        isSelectionMode,
        browseState.trackId,
        browseState.isFollowing,
        browseState.isTouchOrFlingActive,
        browseState.interactionRevision,
    ) {
        if (!isVisible || isSelectionMode || !browseState.shouldRunAutoReturnTimer) return@LaunchedEffect
        val expectedRevision = browseState.interactionRevision
        delay(FANCY_LYRICS_BROWSE_TIMEOUT_MS)
        browseState = reduceFancyBrowseOnTimeout(browseState, expectedRevision = expectedRevision)
    }

    var lastComposedTrackId by remember { mutableLongStateOf(-1L) }
    var lastComposedActiveIndex by remember { mutableStateOf<Int?>(null) }
    val isTrackResetForComposition = lastComposedTrackId != trackId
    val itemTransitionMode = decideLyricScrollMode(
        reducedMotion = motion.reducedMotion,
        targetIndex = activeIndex.coerceAtLeast(0),
        currentAnchorIndex = lastComposedActiveIndex,
        isInitialOrTrackReset = isTrackResetForComposition,
        largeJumpThreshold = FANCY_LARGE_LYRIC_JUMP_THRESHOLD_ITEMS,
    )
    SideEffect {
        lastComposedTrackId = trackId
        lastComposedActiveIndex = activeIndex.coerceAtLeast(0)
    }

    val expansionByIndex = remember(trackId) { mutableStateMapOf<Int, Float>() }
    val textSizeScale = VayuThemeTokens.lyricsTextSize.multiplier

    val lineTextStyle = remember(textSizeScale) {
        TextStyle(
            fontSize = (FANCY_LYRICS_FULLSCREEN_ACTIVE_FONT_SIZE_SP * textSizeScale).sp,
            lineHeight = (FANCY_LYRICS_FULLSCREEN_LINE_HEIGHT_SP * textSizeScale).sp,
            textAlign = TextAlign.Start,
        )
    }
    val currentLineLabel = stringResource(R.string.lyrics_current_line)
    val seekToLineLabel = stringResource(R.string.lyrics_seek_to_line)
    val instrumentalGapLabel = stringResource(R.string.lyrics_instrumental_gap)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewportHeightPx = with(density) { maxHeight.roundToPx() }
        val centeringMetrics = remember(viewportHeightPx) {
            computeFancyLyricsCenteringMetrics(
                listViewportHeightPx = viewportHeightPx,
                topOverlayPx = 0,
                bottomOverlayPx = 0,
                anchorFraction = CURRENT_LINE_ANCHOR_FRACTION,
            )
        }
        val topPaddingDp = with(density) { centeringMetrics.topPaddingPx.toDp() }
        val bottomPaddingDp = with(density) { centeringMetrics.bottomPaddingPx.toDp() }

        var previousHandledTrackId by remember { mutableLongStateOf(-1L) }
        var previousHandledActiveIndex by remember { mutableStateOf<Int?>(null) }
        var previousHandledFollowing by remember { mutableStateOf(true) }
        var previousHandledCenterY by remember { mutableIntStateOf(-1) }
        var previousHandledVisible by remember { mutableStateOf(false) }

        LaunchedEffect(
            activeIndex,
            browseState.isFollowing,
            isSelectionMode,
            trackId,
            lines,
            isVisible,
            motion.reducedMotion,
            centeringMetrics,
        ) {
            val isTrackReset = previousHandledTrackId != trackId
            val becameVisible = isVisible && !previousHandledVisible
            previousHandledVisible = isVisible
            if (isTrackReset) {
                previousHandledTrackId = trackId
                previousHandledActiveIndex = null
                previousHandledFollowing = true
                previousHandledCenterY = -1
            }

            if (!isVisible || isSelectionMode) return@LaunchedEffect

            if (!browseState.isFollowing) {
                previousHandledFollowing = false
                if (activeIndex >= 0) {
                    previousHandledActiveIndex = activeIndex
                }
                return@LaunchedEffect
            }

            if (lines.isEmpty()) return@LaunchedEffect

            val layoutViewportHeight = listState.layoutInfo.viewportSize.height.takeIf { it > 0 }
                ?: snapshotFlow { listState.layoutInfo.viewportSize.height }.first { it > 0 }
            val effectiveMetrics = if (layoutViewportHeight == viewportHeightPx) {
                centeringMetrics
            } else {
                computeFancyLyricsCenteringMetrics(
                    listViewportHeightPx = layoutViewportHeight,
                    topOverlayPx = 0,
                    bottomOverlayPx = 0,
                    anchorFraction = CURRENT_LINE_ANCHOR_FRACTION,
                )
            }

            val targetIdx = activeIndex.coerceAtLeast(0)
            val isReturningFromBrowse = !previousHandledFollowing
            val isLayoutSettleOnly = !isTrackReset &&
                !becameVisible &&
                !isReturningFromBrowse &&
                previousHandledActiveIndex == targetIdx &&
                previousHandledCenterY != effectiveMetrics.targetCenterYInListViewportPx

            val anchor = if (isReturningFromBrowse) {
                resolveCenterVisibleItemIndex(
                    listState,
                    listState.layoutInfo.viewportStartOffset + effectiveMetrics.targetCenterYInListViewportPx,
                ) ?: listState.firstVisibleItemIndex
            } else {
                previousHandledActiveIndex ?: listState.firstVisibleItemIndex
            }

            val scrollMode = if (isLayoutSettleOnly || becameVisible) {
                LyricScrollMode.INSTANT
            } else {
                decideLyricScrollMode(
                    reducedMotion = motion.reducedMotion,
                    targetIndex = targetIdx,
                    currentAnchorIndex = anchor,
                    isInitialOrTrackReset = isTrackReset,
                    largeJumpThreshold = FANCY_LARGE_LYRIC_JUMP_THRESHOLD_ITEMS,
                )
            }

            previousHandledActiveIndex = targetIdx
            previousHandledFollowing = true
            previousHandledCenterY = effectiveMetrics.targetCenterYInListViewportPx

            scrollToFancyLyricLine(
                listState = listState,
                targetIndex = targetIdx,
                targetCenterY = effectiveMetrics.targetCenterYInListViewportPx,
                scrollMode = scrollMode,
                durationMs = FANCY_LYRICS_TRANSITION_DURATION_MS,
                defaultHalfHeightPx = with(density) {
                    (((FANCY_LYRICS_FULLSCREEN_LINE_HEIGHT_SP * textSizeScale).sp.toPx() +
                        FANCY_LYRIC_LINE_VERTICAL_PADDING_DP.toPx() * 2f) * 0.5f).roundToInt()
                },
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .lyricsVerticalEdgeFade(topFadeDp = topFadeDp, bottomFadeDp = bottomFadeDp)
                .nestedScroll(userScrollPauseConnection)
                .pointerInput(trackId) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val anyPressed = event.changes.any { it.pressed }
                            isPointerDown = anyPressed
                            if (anyPressed && !browseState.isFollowing) {
                                browseState = reduceFancyBrowseOnTouchOrFlingActive(browseState)
                            }
                        }
                    }
                },
            contentPadding = PaddingValues(
                start = LYRIC_HORIZONTAL_PADDING_DP,
                end = LYRIC_HORIZONTAL_PADDING_DP,
                top = topPaddingDp,
                bottom = bottomPaddingDp,
            ),
        ) {
            itemsIndexed(
                items = lines,
                key = { index, line -> "fancy_synced_${trackId}_${index}_${line.timeMs}" },
                contentType = { _, _ -> "fancy_synced_lyric_line" },
            ) { index, line ->
                val isActive = index == activeIndex
                val isLineSelectable = isSelectableLyricText(line.text)
                val isLineSelected = isSelectionMode && selectedIndices.contains(index)
                val isBrowseMode = !browseState.isFollowing || isSelectionMode
                val distanceAlpha = if (isSelectionMode) {
                    when {
                        isLineSelected -> FANCY_LYRICS_ALPHA_DISTANCE_0
                        isLineSelectable -> 0.78f
                        else -> 0.35f
                    }
                } else {
                    resolveFancyLyricAlphaByDistance(
                        index = index,
                        activeIndex = activeIndex,
                        maxRadius = FANCY_LYRICS_FULLSCREEN_RADIUS,
                        isBrowseMode = isBrowseMode,
                    )
                }
                val isPlaceholder = line.text.isBlank()
                val targetAlpha = if (isPlaceholder && distanceAlpha > 0f) {
                    minOf(distanceAlpha, FANCY_LYRICS_PLACEHOLDER_MAX_ALPHA)
                } else {
                    distanceAlpha
                }
                val targetScale = if (isActive && !isSelectionMode) {
                    FANCY_LYRICS_ACTIVE_SCALE
                } else {
                    FANCY_LYRICS_FULLSCREEN_INACTIVE_SCALE
                }

                FancySyncedLyricLineItem(
                    trackId = trackId,
                    index = index,
                    line = line,
                    isActive = isActive,
                    isLineSelected = isLineSelected,
                    isSelectionMode = isSelectionMode,
                    targetAlpha = targetAlpha,
                    targetScale = targetScale,
                    inactiveScale = FANCY_LYRICS_FULLSCREEN_INACTIVE_SCALE,
                    isInstantTransition = itemTransitionMode == LyricScrollMode.INSTANT || isSelectionMode,
                    expansionByIndex = expansionByIndex,
                    textStyle = lineTextStyle,
                    verticalPadding = FANCY_LYRIC_LINE_VERTICAL_PADDING_DP,
                    currentLineLabel = currentLineLabel,
                    seekToLineLabel = seekToLineLabel,
                    instrumentalGapLabel = instrumentalGapLabel,
                    onClick = {
                        if (isSelectionMode) {
                            if (isLineSelectable) {
                                onToggleSelectedLine(index)
                            }
                        } else if (canTapLyricLineToSeek(isSynced = true)) {
                            optimisticState = setOptimisticLyricIndex(
                                trackId = trackId,
                                tappedIndex = index,
                                targetTimeMs = line.timeMs,
                            )
                            browseState = reduceFancyBrowseOnTapToSeek(browseState)
                            onSeekToLine(line.timeMs)
                        }
                    },
                    onLongClick = if (isLineSelectable) {
                        {
                            if (isSelectionMode) {
                                onToggleSelectedLine(index)
                            } else {
                                onEnterSelectionWithLine(index)
                            }
                        }
                    } else {
                        null
                    },
                )
            }
        }

        val showJumpPill = !isSelectionMode && shouldShowJumpToCurrentPill(
            isSynced = true,
            hasLines = lines.isNotEmpty(),
            isFollowing = browseState.isFollowing,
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
                    browseState = reduceFancyBrowseOnJumpToCurrent(browseState)
                },
            )
        }
    }
}

internal fun resolveCenterVisibleItemIndex(
    listState: LazyListState,
    centerY: Int,
): Int? {
    val items = listState.layoutInfo.visibleItemsInfo
    if (items.isEmpty()) return null
    return items.minByOrNull { item ->
        val itemCenter = item.offset + item.size / 2
        abs(itemCenter - centerY)
    }?.index
}

internal suspend fun scrollToFancyLyricLine(
    listState: LazyListState,
    targetIndex: Int,
    targetCenterY: Int,
    scrollMode: LyricScrollMode,
    durationMs: Int,
    defaultHalfHeightPx: Int,
) {
    val layoutInfo = listState.layoutInfo
    val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
    val target = computeCenteredLyricScrollTarget(
        viewportStartOffsetPx = layoutInfo.viewportStartOffset,
        viewportEndOffsetPx = layoutInfo.viewportEndOffset,
        targetCenterYFromTopPx = targetCenterY,
        visibleItemOffsetPx = visibleItem?.offset,
        visibleItemSizePx = visibleItem?.size,
        defaultHalfHeightPx = defaultHalfHeightPx,
    )

    if (scrollMode == LyricScrollMode.INSTANT) {
        listState.scrollToItem(targetIndex, target.scrollToItemOffsetPx)
        val settledItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
            ?: snapshotFlow {
                listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
            }.first { it != null } ?: return
        val settledLayout = listState.layoutInfo
        val settledTarget = computeCenteredLyricScrollTarget(
            viewportStartOffsetPx = settledLayout.viewportStartOffset,
            viewportEndOffsetPx = settledLayout.viewportEndOffset,
            targetCenterYFromTopPx = targetCenterY,
            visibleItemOffsetPx = settledItem.offset,
            visibleItemSizePx = settledItem.size,
            defaultHalfHeightPx = defaultHalfHeightPx,
        )
        if (abs(settledItem.offset - settledTarget.desiredItemOffsetPx) >= 2) {
            listState.scrollToItem(targetIndex, settledTarget.scrollToItemOffsetPx)
        }
        return
    }

    val delta = target.animateDeltaPx
    if (delta != null) {
        if (abs(delta) >= 2f) {
            if ((delta < 0f && listState.canScrollBackward) || (delta > 0f && listState.canScrollForward)) {
                listState.animateScrollBy(
                    value = delta,
                    animationSpec = tween(
                        durationMillis = durationMs,
                        easing = FastOutSlowInEasing,
                    ),
                )
            }
        }
    } else {
        listState.animateScrollToItem(targetIndex, target.scrollToItemOffsetPx)
    }

    val settledItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex } ?: return
    val settledLayout = listState.layoutInfo
    val settledTarget = computeCenteredLyricScrollTarget(
        viewportStartOffsetPx = settledLayout.viewportStartOffset,
        viewportEndOffsetPx = settledLayout.viewportEndOffset,
        targetCenterYFromTopPx = targetCenterY,
        visibleItemOffsetPx = settledItem.offset,
        visibleItemSizePx = settledItem.size,
        defaultHalfHeightPx = defaultHalfHeightPx,
    )
    val residual = settledTarget.animateDeltaPx ?: return
    if (abs(residual) >= 2f) {
        if ((residual < 0f && listState.canScrollBackward) || (residual > 0f && listState.canScrollForward)) {
            listState.animateScrollBy(
                value = residual,
                animationSpec = tween(
                    durationMillis = 180,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FancySyncedLyricLineItem(
    trackId: Long,
    index: Int,
    line: LyricsLine,
    isActive: Boolean,
    targetAlpha: Float,
    targetScale: Float,
    inactiveScale: Float,
    isInstantTransition: Boolean,
    expansionByIndex: SnapshotStateMap<Int, Float>,
    textStyle: TextStyle,
    verticalPadding: Dp,
    currentLineLabel: String,
    seekToLineLabel: String,
    instrumentalGapLabel: String,
    onClick: (() -> Unit)?,
    minTouchHeight: Dp = 48.dp,
    centerAligned: Boolean = false,
    isLineSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    val colors = VayuThemeTokens.colors
    val motion = VayuThemeTokens.motion
    val shapes = VayuThemeTokens.shapes
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val isPlaceholder = line.text.isBlank()
    val displayText = if (isPlaceholder) INSTRUMENTAL_PLACEHOLDER else line.text
    val isClickable = onClick != null && (targetAlpha > 0f || isSelectionMode)
    val selectLineLabel = stringResource(
        if (isLineSelected) R.string.lyrics_share_deselect_line else R.string.lyrics_share_select_line,
    )

    val alphaAnim = remember(trackId, index) { Animatable(targetAlpha) }
    val scaleAnim = remember(trackId, index) { Animatable(targetScale) }
    var unscaledTextHeightPx by remember(trackId, index) { mutableIntStateOf(0) }

    val currentIsInstant by rememberUpdatedState(isInstantTransition)
    val currentUnscaledHeightPx by rememberUpdatedState(unscaledTextHeightPx)

    DisposableEffect(trackId, index) {
        onDispose {
            expansionByIndex.remove(index)
        }
    }

    LaunchedEffect(unscaledTextHeightPx, inactiveScale) {
        val exp = (unscaledTextHeightPx * (scaleAnim.value - inactiveScale)).coerceAtLeast(0f)
        if (exp > 0.5f) {
            expansionByIndex[index] = exp
        } else {
            expansionByIndex.remove(index)
        }
    }

    LaunchedEffect(targetAlpha, targetScale, motion.reducedMotion) {
        if (motion.reducedMotion || currentIsInstant) {
            alphaAnim.snapTo(targetAlpha)
            scaleAnim.snapTo(targetScale)
            val exp = (currentUnscaledHeightPx * (scaleAnim.value - inactiveScale)).coerceAtLeast(0f)
            if (exp > 0.5f) {
                expansionByIndex[index] = exp
            } else {
                expansionByIndex.remove(index)
            }
        } else {
            val animSpec = tween<Float>(
                durationMillis = FANCY_LYRICS_TRANSITION_DURATION_MS,
                easing = FastOutSlowInEasing,
            )
            kotlinx.coroutines.coroutineScope {
                launch { alphaAnim.animateTo(targetAlpha, animSpec) }
                launch {
                    scaleAnim.animateTo(targetScale, animSpec) {
                        val exp = (currentUnscaledHeightPx * (value - inactiveScale)).coerceAtLeast(0f)
                        if (exp > 0.5f) {
                            expansionByIndex[index] = exp
                        } else {
                            expansionByIndex.remove(index)
                        }
                    }
                }
            }
        }
    }

    val weightedTextStyle = remember(textStyle, isActive) {
        textStyle.copy(
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
        )
    }

    val clickModifier = if (onClick != null && onLongClick != null) {
        Modifier.combinedClickable(
            enabled = isClickable,
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button,
            onClickLabel = if (isSelectionMode) selectLineLabel else seekToLineLabel,
            onLongClick = onLongClick,
            onClick = onClick,
        )
    } else if (onClick != null) {
        Modifier.clickable(
            enabled = isClickable,
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button,
            onClickLabel = if (isSelectionMode) selectLineLabel else seekToLineLabel,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    val selectionPillModifier = if (isLineSelected) {
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .drawBehind {
                drawRoundRect(
                    color = colors.accent.copy(alpha = 0.24f),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                )
            }
    } else {
        Modifier
    }

    val touchSizeModifier = if (minTouchHeight > 0.dp) {
        Modifier.heightIn(min = minTouchHeight)
    } else {
        Modifier
    }

    val lineAlignment = if (centerAligned) Alignment.Center else Alignment.CenterStart
    val scaleTransformOrigin = if (centerAligned) TransformOrigin.Center else LeftCenterTransformOrigin

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(touchSizeModifier)
            .graphicsLayer {
                var shiftY = 0f
                for ((otherIdx, otherExpansion) in expansionByIndex) {
                    if (otherIdx < index) {
                        shiftY += otherExpansion * 0.5f
                    } else if (otherIdx > index) {
                        shiftY -= otherExpansion * 0.5f
                    }
                }
                translationY = shiftY
            }
            .then(selectionPillModifier)
            .then(clickModifier)
            .semantics(mergeDescendants = true) {
                selected = if (isSelectionMode) isLineSelected else isActive
                if (!isSelectionMode && isActive) {
                    stateDescription = currentLineLabel
                }
                if (isPlaceholder) {
                    contentDescription = instrumentalGapLabel
                }
            },
        contentAlignment = lineAlignment,
    ) {
        if (isClickable) {
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shapes.smallButton)
                    .indication(interactionSource, indication),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isLineSelected) 12.dp else 0.dp,
                    vertical = verticalPadding,
                ),
            contentAlignment = lineAlignment,
        ) {
            VayuColorText(
                text = displayText,
                style = weightedTextStyle,
                color = { NowPlayingPrimaryWhite },
                modifier = Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(
                            constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity),
                        )
                        unscaledTextHeightPx = placeable.height
                        val slotHeight = (placeable.height * inactiveScale).roundToInt().coerceAtLeast(1)
                        layout(placeable.width, slotHeight) {
                            val yOffset = (slotHeight - placeable.height) / 2
                            placeable.placeRelative(0, yOffset)
                        }
                    }
                    .graphicsLayer {
                        val s = scaleAnim.value
                        alpha = alphaAnim.value
                        scaleX = s
                        scaleY = s
                        transformOrigin = scaleTransformOrigin
                    },
            )
        }
    }
}

@Composable
private fun SyncedLyricsBody(
    trackId: Long,
    isVisible: Boolean,
    lines: List<LyricsLine>,
    offsetMs: Long,
    observedPositionMsState: MutableLongState,
    topFadeDp: Dp,
    bottomFadeDp: Dp,
    jumpPillBottomOffset: Dp,
    isSelectionMode: Boolean = false,
    selectedIndices: List<Int> = emptyList(),
    onEnterSelectionWithLine: (Int) -> Unit = {},
    onToggleSelectedLine: (Int) -> Unit = {},
    onSeekToLine: (Long) -> Unit,
) {
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current
    val listState = rememberLazyListState()

    var followState by remember(trackId) {
        mutableStateOf(LyricsFollowState(trackId = trackId, isFollowing = true))
    }

    LaunchedEffect(trackId) {
        followState = reduceLyricsFollowOnTrackChange(followState, trackId)
    }

    val activeIndex by remember(lines, offsetMs) {
        derivedStateOf {
            resolveActiveLyricLineIndex(lines, observedPositionMsState.longValue, offsetMs)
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

    val textSizeScale = VayuThemeTokens.lyricsTextSize.multiplier
    val lineTextStyle = remember(textSizeScale) {
        TextStyle(
            fontSize = LYRIC_LINE_FONT_SIZE_SP * textSizeScale,
            lineHeight = LYRIC_LINE_LINE_HEIGHT_SP * textSizeScale,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Start,
        )
    }
    val currentLineLabel = stringResource(R.string.lyrics_current_line)
    val seekToLineLabel = stringResource(R.string.lyrics_seek_to_line)
    val instrumentalGapLabel = stringResource(R.string.lyrics_instrumental_gap)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewportHeightPx = with(density) { maxHeight.roundToPx() }
        val centeringMetrics = remember(viewportHeightPx) {
            computeFancyLyricsCenteringMetrics(
                listViewportHeightPx = viewportHeightPx,
                topOverlayPx = 0,
                bottomOverlayPx = 0,
                anchorFraction = CURRENT_LINE_ANCHOR_FRACTION,
            )
        }
        val topPaddingDp = with(density) { centeringMetrics.topPaddingPx.toDp() }
        val bottomPaddingDp = with(density) { centeringMetrics.bottomPaddingPx.toDp() }

        var previousHandledTrackId by remember { mutableLongStateOf(-1L) }
        var previousHandledActiveIndex by remember { mutableStateOf<Int?>(null) }
        var previousHandledFollowing by remember { mutableStateOf(true) }
        var previousHandledCenterY by remember { mutableIntStateOf(-1) }
        var previousHandledVisible by remember { mutableStateOf(false) }

        LaunchedEffect(
            activeIndex,
            followState.isFollowing,
            isSelectionMode,
            trackId,
            lines,
            isVisible,
            motion.reducedMotion,
            centeringMetrics,
        ) {
            val isTrackReset = previousHandledTrackId != trackId
            val becameVisible = isVisible && !previousHandledVisible
            previousHandledVisible = isVisible
            if (isTrackReset) {
                previousHandledTrackId = trackId
                previousHandledActiveIndex = null
                previousHandledFollowing = true
                previousHandledCenterY = -1
            }

            if (!isVisible || isSelectionMode) return@LaunchedEffect

            if (!followState.isFollowing) {
                previousHandledFollowing = false
                if (activeIndex >= 0) {
                    previousHandledActiveIndex = activeIndex
                }
                return@LaunchedEffect
            }

            if (lines.isEmpty()) return@LaunchedEffect

            val layoutViewportHeight = listState.layoutInfo.viewportSize.height.takeIf { it > 0 }
                ?: snapshotFlow { listState.layoutInfo.viewportSize.height }.first { it > 0 }
            val effectiveMetrics = if (layoutViewportHeight == viewportHeightPx) {
                centeringMetrics
            } else {
                computeFancyLyricsCenteringMetrics(
                    listViewportHeightPx = layoutViewportHeight,
                    topOverlayPx = 0,
                    bottomOverlayPx = 0,
                    anchorFraction = CURRENT_LINE_ANCHOR_FRACTION,
                )
            }

            val targetIdx = activeIndex.coerceAtLeast(0)
            val isReturningFromBrowse = !previousHandledFollowing
            val isLayoutSettleOnly = !isTrackReset &&
                !becameVisible &&
                !isReturningFromBrowse &&
                previousHandledActiveIndex == targetIdx &&
                previousHandledCenterY != effectiveMetrics.targetCenterYInListViewportPx

            val anchor = if (isReturningFromBrowse) {
                resolveCenterVisibleItemIndex(
                    listState,
                    listState.layoutInfo.viewportStartOffset + effectiveMetrics.targetCenterYInListViewportPx,
                ) ?: listState.firstVisibleItemIndex
            } else {
                previousHandledActiveIndex ?: listState.firstVisibleItemIndex
            }

            val scrollMode = if (isLayoutSettleOnly || becameVisible) {
                LyricScrollMode.INSTANT
            } else {
                decideLyricScrollMode(
                    reducedMotion = motion.reducedMotion,
                    targetIndex = targetIdx,
                    currentAnchorIndex = anchor,
                    isInitialOrTrackReset = isTrackReset,
                )
            }
            previousHandledActiveIndex = targetIdx
            previousHandledFollowing = true
            previousHandledCenterY = effectiveMetrics.targetCenterYInListViewportPx

            scrollToFancyLyricLine(
                listState = listState,
                targetIndex = targetIdx,
                targetCenterY = effectiveMetrics.targetCenterYInListViewportPx,
                scrollMode = scrollMode,
                durationMs = FANCY_LYRICS_TRANSITION_DURATION_MS,
                defaultHalfHeightPx = with(density) {
                    (((LYRIC_LINE_LINE_HEIGHT_SP * textSizeScale).toPx() +
                        LYRIC_LINE_VERTICAL_PADDING_DP.toPx() * 2f) * 0.5f).roundToInt()
                },
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .lyricsVerticalEdgeFade(topFadeDp = topFadeDp, bottomFadeDp = bottomFadeDp)
                .nestedScroll(userScrollPauseConnection),
            contentPadding = PaddingValues(
                start = LYRIC_HORIZONTAL_PADDING_DP,
                end = LYRIC_HORIZONTAL_PADDING_DP,
                top = topPaddingDp,
                bottom = bottomPaddingDp,
            ),
        ) {
            itemsIndexed(
                items = lines,
                key = { index, line -> "synced_${trackId}_${index}_${line.timeMs}" },
                contentType = { _, _ -> "synced_lyric_line" },
            ) { index, line ->
                val isActive = index == activeIndex
                val isLineSelectable = isSelectableLyricText(line.text)
                val isLineSelected = isSelectionMode && selectedIndices.contains(index)
                SyncedLyricLineItem(
                    line = line,
                    isActive = isActive,
                    isSelectionMode = isSelectionMode,
                    isLineSelected = isLineSelected,
                    isLineSelectable = isLineSelectable,
                    textStyle = lineTextStyle,
                    currentLineLabel = currentLineLabel,
                    seekToLineLabel = seekToLineLabel,
                    instrumentalGapLabel = instrumentalGapLabel,
                    onClick = {
                        if (isSelectionMode) {
                            if (isLineSelectable) {
                                onToggleSelectedLine(index)
                            }
                        } else if (canTapLyricLineToSeek(isSynced = true)) {
                            followState = reduceLyricsFollowOnTapToSeek(followState)
                            onSeekToLine(line.timeMs)
                        }
                    },
                    onLongClick = if (isLineSelectable) {
                        {
                            if (isSelectionMode) {
                                onToggleSelectedLine(index)
                            } else {
                                onEnterSelectionWithLine(index)
                            }
                        }
                    } else {
                        null
                    },
                )
            }
        }

        val showJumpPill = !isSelectionMode && shouldShowJumpToCurrentPill(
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
                    followState = reduceLyricsFollowOnJumpToCurrent(followState)
                },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SyncedLyricLineItem(
    line: LyricsLine,
    isActive: Boolean,
    isSelectionMode: Boolean,
    isLineSelected: Boolean,
    isLineSelectable: Boolean,
    textStyle: TextStyle,
    currentLineLabel: String,
    seekToLineLabel: String,
    instrumentalGapLabel: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val colors = VayuThemeTokens.colors
    val motion = VayuThemeTokens.motion
    val shapes = VayuThemeTokens.shapes
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val selectLineLabel = stringResource(
        if (isLineSelected) R.string.lyrics_share_deselect_line else R.string.lyrics_share_select_line,
    )

    val isPlaceholder = line.text.isBlank()
    val displayText = if (isPlaceholder) INSTRUMENTAL_PLACEHOLDER else line.text

    val targetAlpha = when {
        isSelectionMode && isLineSelected -> 1.0f
        isSelectionMode && isLineSelectable -> 0.78f
        isSelectionMode -> 0.35f
        isPlaceholder && isActive -> 0.75f
        isActive -> LYRICS_ACTIVE_LINE_ALPHA
        else -> LYRICS_INACTIVE_LINE_ALPHA
    }
    val targetScale = if (isActive && !isSelectionMode) ACTIVE_LINE_SCALE else 1.0f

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

    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(
            enabled = if (isSelectionMode) isLineSelectable else canTapLyricLineToSeek(isSynced = true),
            interactionSource = interactionSource,
            indication = indication,
            role = Role.Button,
            onClickLabel = if (isSelectionMode) selectLineLabel else seekToLineLabel,
            onLongClick = onLongClick,
            onClick = onClick,
        )
    } else {
        Modifier.clickable(
            enabled = if (isSelectionMode) isLineSelectable else canTapLyricLineToSeek(isSynced = true),
            interactionSource = interactionSource,
            indication = indication,
            role = Role.Button,
            onClickLabel = if (isSelectionMode) selectLineLabel else seekToLineLabel,
            onClick = onClick,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(if (isLineSelected) RoundedCornerShape(14.dp) else shapes.smallButton)
            .then(
                if (isLineSelected) {
                    Modifier.drawBehind {
                        drawRoundRect(
                            color = colors.accent.copy(alpha = 0.24f),
                            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                        )
                    }
                } else {
                    Modifier
                },
            )
            .then(clickModifier)
            .semantics(mergeDescendants = true) {
                selected = if (isSelectionMode) isLineSelected else isActive
                if (!isSelectionMode && isActive) {
                    stateDescription = currentLineLabel
                }
                if (isPlaceholder) {
                    contentDescription = instrumentalGapLabel
                }
            }
            .padding(
                horizontal = if (isLineSelected) 12.dp else 0.dp,
                vertical = LYRIC_LINE_VERTICAL_PADDING_DP,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        VayuColorText(
            text = displayText,
            style = textStyle,
            color = { NowPlayingPrimaryWhite },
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlainLyricsBody(
    lines: List<String>,
    listTopPadding: Dp,
    listBottomPadding: Dp,
    topFadeDp: Dp,
    bottomFadeDp: Dp,
    isSelectionMode: Boolean = false,
    selectedIndices: List<Int> = emptyList(),
    onEnterSelectionWithLine: (Int) -> Unit = {},
    onToggleSelectedLine: (Int) -> Unit = {},
) {
    val colors = VayuThemeTokens.colors
    val textSizeScale = VayuThemeTokens.lyricsTextSize.multiplier
    val lineTextStyle = remember(textSizeScale) {
        TextStyle(
            fontSize = LYRIC_LINE_FONT_SIZE_SP * textSizeScale,
            lineHeight = LYRIC_LINE_LINE_HEIGHT_SP * textSizeScale,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Start,
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .lyricsVerticalEdgeFade(topFadeDp = topFadeDp, bottomFadeDp = bottomFadeDp),
        contentPadding = PaddingValues(
            start = LYRIC_HORIZONTAL_PADDING_DP,
            end = LYRIC_HORIZONTAL_PADDING_DP,
            top = listTopPadding,
            bottom = listBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(LYRIC_LINE_VERTICAL_SPACING_DP),
    ) {
        itemsIndexed(
            items = lines,
            key = { index, _ -> "plain_$index" },
            contentType = { _, line -> if (line.isBlank()) "plain_lyric_break" else "plain_lyric_line" },
        ) { index, line ->
            if (line.isBlank()) {
                Spacer(modifier = Modifier.height(PLAIN_PARAGRAPH_BREAK_HEIGHT_DP))
            } else {
                val isLineSelectable = isSelectableLyricText(line)
                val isLineSelected = isSelectionMode && selectedIndices.contains(index)
                val selectLineLabel = stringResource(
                    if (isLineSelected) R.string.lyrics_share_deselect_line else R.string.lyrics_share_select_line,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .then(
                            if (isLineSelected) {
                                Modifier.drawBehind {
                                    drawRoundRect(
                                        color = colors.accent.copy(alpha = 0.24f),
                                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                                    )
                                }
                            } else {
                                Modifier
                            },
                        )
                        .then(
                            if (isLineSelectable) {
                                Modifier.combinedClickable(
                                    onClickLabel = if (isSelectionMode) selectLineLabel else null,
                                    onLongClick = {
                                        if (isSelectionMode) {
                                            onToggleSelectedLine(index)
                                        } else {
                                            onEnterSelectionWithLine(index)
                                        }
                                    },
                                    onClick = {
                                        if (isSelectionMode) {
                                            onToggleSelectedLine(index)
                                        }
                                    },
                                )
                            } else {
                                Modifier
                            },
                        )
                        .semantics(mergeDescendants = true) {
                            if (isSelectionMode) {
                                selected = isLineSelected
                            }
                        }
                        .padding(
                            horizontal = if (isLineSelected) 12.dp else 0.dp,
                            vertical = if (isLineSelected) 6.dp else 0.dp,
                        ),
                ) {
                    VayuColorText(
                        text = line,
                        style = lineTextStyle,
                        color = {
                            val alpha = when {
                                isSelectionMode && isLineSelected -> 1.0f
                                isSelectionMode && isLineSelectable -> 0.78f
                                isSelectionMode -> 0.35f
                                else -> PLAIN_LINE_ALPHA
                            }
                            NowPlayingPrimaryWhite.copy(alpha = alpha)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun LyricsSelectionBottomBar(
    selectedCount: Int,
    maxCount: Int,
    isCreating: Boolean,
    onCancel: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val cancelLabel = stringResource(R.string.action_cancel)
    val shareLabel = stringResource(R.string.lyrics_share_button)
    val creatingLabel = stringResource(R.string.lyrics_share_creating)
    val countLabel = stringResource(R.string.lyrics_share_selected_count, selectedCount, maxCount)
    val shareEnabled = selectedCount > 0 && !isCreating

    GlassSurface(
        style = GlassStyle.Floating,
        shape = RoundedCornerShape(BOTTOM_PILL_CORNER_RADIUS_DP),
        immersiveDark = true,
        veilAlphaOverride = LYRICS_BOTTOM_PILL_VEIL_ALPHA,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            VayuColorText(
                text = if (isCreating) creatingLabel else countLabel,
                style = TextStyle(
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = { NowPlayingPrimaryWhite },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                    },
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    onClick = onCancel,
                    enabled = !isCreating,
                    modifier = Modifier
                        .heightIn(min = spacing.minTouchTarget)
                        .semantics { contentDescription = cancelLabel },
                ) {
                    Text(
                        text = cancelLabel,
                        color = if (isCreating) NowPlayingSecondaryWhite else NowPlayingPrimaryWhite,
                        maxLines = 1,
                    )
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = spacing.minTouchTarget)
                        .clip(CircleShape)
                        .drawBehind {
                            drawRect(
                                if (shareEnabled) {
                                    colors.accent
                                } else {
                                    NowPlayingPrimaryWhite.copy(alpha = 0.16f)
                                },
                            )
                        }
                        .clickable(
                            enabled = shareEnabled,
                            role = Role.Button,
                            onClick = onShare,
                        )
                        .semantics {
                            contentDescription = if (isCreating) creatingLabel else shareLabel
                        }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isCreating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = NowPlayingPrimaryWhite,
                        )
                    } else {
                        Text(
                            text = shareLabel,
                            style = TextStyle(
                                fontSize = 14.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (shareEnabled) colors.onAccent else NowPlayingSecondaryWhite,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

internal fun Modifier.lyricsVerticalEdgeFade(
    topFadeDp: Dp = 16.dp,
    bottomFadeDp: Dp = 28.dp,
): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithCache {
        val h = size.height
        val maskBrush = if (h > 0f) {
            val topFrac = (topFadeDp.toPx() / h).coerceIn(0.01f, 0.25f)
            val bottomStartFrac = (1f - (bottomFadeDp.toPx() / h)).coerceIn(topFrac + 0.01f, 0.99f)
            Brush.verticalGradient(
                0.0f to Color.Transparent,
                topFrac to Color.Black,
                bottomStartFrac to Color.Black,
                1.0f to Color.Transparent,
            )
        } else {
            null
        }
        onDrawWithContent {
            drawContent()
            if (maskBrush != null) {
                drawRect(brush = maskBrush, blendMode = BlendMode.DstIn)
            }
        }
    }

@Composable
private fun LyricsFloatingGlassPill(
    isPlaying: Boolean,
    isVisible: Boolean,
    durationMs: Long,
    isScrubbingProvider: () -> Boolean,
    scrubPositionMsProvider: () -> Long,
    progressFractionProvider: () -> Float,
    displayedPositionMsProvider: () -> Long,
    onSeekPreview: (Long) -> Unit,
    onSeekFinished: (Long) -> Unit,
    onSeekCancel: () -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = VayuThemeTokens.motion
    val playButtonScale = rememberPlayButtonBounceScale(isPlaying)
    val prevCd = stringResource(R.string.now_playing_previous)
    val nextCd = stringResource(R.string.now_playing_next)

    GlassSurface(
        style = GlassStyle.Floating,
        shape = RoundedCornerShape(BOTTOM_PILL_CORNER_RADIUS_DP),
        immersiveDark = true,
        veilAlphaOverride = LYRICS_BOTTOM_PILL_VEIL_ALPHA,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                NowPlayingFlatSeekBar(
                    durationMs = durationMs,
                    progressFractionProvider = progressFractionProvider,
                    displayPositionMsProvider = displayedPositionMsProvider,
                    trackColorProvider = { NowPlayingSeekTrackWhite },
                    activeColorProvider = { NowPlayingPrimaryWhite },
                    restHeight = PROGRESS_RAIL_HEIGHT_DP,
                    dragHeight = PROGRESS_RAIL_DRAG_HEIGHT_DP,
                    isAnimatingWave = isPlaying && isVisible && !motion.reducedMotion,
                    onSeekPreview = onSeekPreview,
                    onSeekFinished = onSeekFinished,
                    onSeekCancel = onSeekCancel,
                    seekBarContentDescription = "Seek bar",
                    modifier = Modifier.fillMaxWidth(),
                )
                LyricsScrubTimeOverlay(
                    isScrubbingProvider = isScrubbingProvider,
                    scrubPositionMsProvider = scrubPositionMsProvider,
                    durationMs = durationMs,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerTransportIconButton(
                    icon = VayuIcons.Previous,
                    contentDescription = prevCd,
                    onClick = onSkipPrevious,
                    touchSize = BOTTOM_PILL_SKIP_TOUCH_SIZE_DP,
                    iconSize = BOTTOM_PILL_SKIP_ICON_SIZE_DP,
                    tintProvider = { NowPlayingPrimaryWhite },
                    rippleColor = NowPlayingPrimaryWhite,
                    rippleAlpha = TRANSPORT_RIPPLE_ALPHA,
                )

                PlayerPlayPauseButton(
                    isPlaying = isPlaying,
                    playButtonScale = playButtonScale,
                    onTogglePlayPause = onTogglePlayPause,
                    buttonSize = BOTTOM_PILL_PLAY_TOUCH_SIZE_DP,
                    iconSize = BOTTOM_PILL_PLAY_ICON_SIZE_DP,
                    containerColorProvider = { Color.Transparent },
                    glyphTintProvider = { NowPlayingPrimaryWhite },
                    rippleColor = NowPlayingPrimaryWhite,
                    rippleAlpha = TRANSPORT_RIPPLE_ALPHA,
                )

                PlayerTransportIconButton(
                    icon = VayuIcons.Next,
                    contentDescription = nextCd,
                    onClick = onSkipNext,
                    touchSize = BOTTOM_PILL_SKIP_TOUCH_SIZE_DP,
                    iconSize = BOTTOM_PILL_SKIP_ICON_SIZE_DP,
                    tintProvider = { NowPlayingPrimaryWhite },
                    rippleColor = NowPlayingPrimaryWhite,
                    rippleAlpha = TRANSPORT_RIPPLE_ALPHA,
                )
            }
        }
    }
}

@Composable
private fun LyricsLoadingState(
    topClearance: Dp,
    bottomClearance: Dp,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topClearance, bottom = bottomClearance),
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
                color = { NowPlayingSecondaryWhite },
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LyricsScrubTimeOverlay(
    isScrubbingProvider: () -> Boolean,
    scrubPositionMsProvider: () -> Long,
    durationMs: Long,
    modifier: Modifier = Modifier,
) {
    if (!isScrubbingProvider()) return
    val scrubMs = scrubPositionMsProvider()
    val tabularTimeStyle = remember {
        TextStyle(
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
        )
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        VayuColorText(
            text = formatTime(scrubMs),
            style = tabularTimeStyle,
            color = { NowPlayingTimesWhite },
            maxLines = 1,
        )
        VayuColorText(
            text = formatRemainingTime(scrubMs, durationMs),
            style = tabularTimeStyle,
            color = { NowPlayingTimesWhite },
            maxLines = 1,
        )
    }
}

@Composable
private fun LyricsMessageState(
    title: String,
    subtitle: String,
    showChooseResult: Boolean,
    topClearance: Dp,
    bottomClearance: Dp,
    onRetry: () -> Unit,
    onChooseAnotherResult: () -> Unit,
    onImportLrc: () -> Unit,
    onPasteLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topClearance, bottom = bottomClearance),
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
                tint = { NowPlayingSecondaryWhite },
                modifier = Modifier.size(40.dp),
            )
            Spacer(modifier = Modifier.height(spacing.standard))
            VayuColorText(
                text = title,
                style = typography.sectionHeading,
                color = { NowPlayingPrimaryWhite },
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            VayuColorText(
                text = subtitle,
                style = typography.artistMetadata,
                color = { NowPlayingSecondaryWhite },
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
    val surfaceStyle = LocalSurfaceStyle.current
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
        Modifier
            .clip(CircleShape)
            .drawBehind {
                drawRect(colors.accent)
            }
    } else {
        Modifier.vayuSurface(
            shape = CircleShape,
            isFloatingOrControl = true,
            showBorder = true,
        )
    }

    Box(
        modifier = Modifier
            .heightIn(min = spacing.minTouchTarget)
            .pressScale(interactionSource, enabled = true)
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

internal const val LYRICS_ACTIVE_LINE_ALPHA = 1.0f
internal const val LYRICS_INACTIVE_LINE_ALPHA = 0.45f
internal const val LYRICS_COVER_FILL_TINT_ALPHA = 0.72f
internal const val LYRICS_BOTTOM_PILL_VEIL_ALPHA = 0.72f

internal const val CURRENT_LINE_ANCHOR_FRACTION = 0.38f

internal const val FANCY_LYRICS_FULLSCREEN_ACTIVE_FONT_SIZE_SP = 28f
internal const val FANCY_LYRICS_FULLSCREEN_INACTIVE_FONT_SIZE_SP = 19f
internal const val FANCY_LYRICS_FULLSCREEN_LINE_HEIGHT_SP = 36f
internal const val FANCY_LYRICS_ACTIVE_SCALE = 1.0f
internal const val FANCY_LYRICS_FULLSCREEN_INACTIVE_SCALE =
    FANCY_LYRICS_FULLSCREEN_INACTIVE_FONT_SIZE_SP / FANCY_LYRICS_FULLSCREEN_ACTIVE_FONT_SIZE_SP

internal const val FANCY_LYRICS_ALPHA_DISTANCE_0 = 1.0f
internal const val FANCY_LYRICS_ALPHA_DISTANCE_1 = 0.70f
internal const val FANCY_LYRICS_ALPHA_DISTANCE_2 = 0.45f
internal const val FANCY_LYRICS_ALPHA_DISTANCE_3 = 0.22f
internal const val FANCY_LYRICS_ALPHA_HIDDEN = 0f
internal const val FANCY_LYRICS_BROWSE_DIM_ALPHA = 0.45f
internal const val FANCY_LYRICS_PLACEHOLDER_MAX_ALPHA = 0.75f
internal const val FANCY_LYRICS_FULLSCREEN_RADIUS = 3
internal const val FANCY_LYRICS_PANEL_RADIUS = 2
internal const val FANCY_LYRICS_TRANSITION_DURATION_MS = 450
internal const val FANCY_LARGE_LYRIC_JUMP_THRESHOLD_ITEMS = 8
internal const val FANCY_LYRICS_BROWSE_TIMEOUT_MS = 4_000L
internal const val FANCY_OPTIMISTIC_INDEX_TIMEOUT_MS = 1_500L

private const val ACTIVE_LINE_SCALE = 1.12f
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
private val FANCY_LYRIC_LINE_VERTICAL_PADDING_DP = 12.dp
private val LYRIC_LINE_VERTICAL_SPACING_DP = 14.dp
private val PLAIN_PARAGRAPH_BREAK_HEIGHT_DP = 10.dp
private val LYRICS_MAX_CONTENT_WIDTH_DP = 640.dp
private val BOTTOM_CONTROLS_HORIZONTAL_PADDING_DP = 20.dp
private val BOTTOM_CONTROLS_BOTTOM_PADDING_DP = 12.dp
private val BOTTOM_PILL_CORNER_RADIUS_DP = 28.dp
private val PROGRESS_RAIL_HEIGHT_DP = 3.dp
private val PROGRESS_RAIL_DRAG_HEIGHT_DP = 8.dp
private val BOTTOM_PILL_SKIP_TOUCH_SIZE_DP = 72.dp
private val BOTTOM_PILL_SKIP_ICON_SIZE_DP = 48.dp
private val BOTTOM_PILL_PLAY_TOUCH_SIZE_DP = 80.dp
private val BOTTOM_PILL_PLAY_ICON_SIZE_DP = 56.dp
private val LIST_BOTTOM_EXTRA_PADDING_DP = 24.dp
private val JUMP_PILL_GAP_ABOVE_CONTROLS_DP = 12.dp
