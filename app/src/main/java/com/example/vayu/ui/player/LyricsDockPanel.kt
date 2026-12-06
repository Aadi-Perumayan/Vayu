package com.example.vayu.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.lyrics.model.LyricsDisplayStatus
import com.example.vayu.lyrics.model.LyricsLine
import com.example.vayu.lyrics.model.LyricsUiState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class LyricsPanelBodyMode {
    SYNCED,
    PLAIN,
    DOTS_LOADING,
    DOTS_STATIC,
}

internal enum class LyricsDotsState(
    val isVisible: Boolean,
    val isAnimated: Boolean,
) {
    HIDDEN(isVisible = false, isAnimated = false),
    LOADING_ANIMATED(isVisible = true, isAnimated = true),
    NOT_FOUND_STATIC(isVisible = true, isAnimated = false),
}

internal fun resolveLyricsPanelBodyMode(lyricsState: LyricsUiState): LyricsPanelBodyMode = when {
    lyricsState.status == LyricsDisplayStatus.LOADING -> LyricsPanelBodyMode.DOTS_LOADING
    lyricsState.status == LyricsDisplayStatus.LOADED &&
        lyricsState.isSynced &&
        lyricsState.syncedLines.isNotEmpty() -> LyricsPanelBodyMode.SYNCED
    lyricsState.status == LyricsDisplayStatus.LOADED &&
        lyricsState.plainLines.isNotEmpty() -> LyricsPanelBodyMode.PLAIN
    else -> LyricsPanelBodyMode.DOTS_STATIC
}

internal fun resolveLyricsDotsState(lyricsState: LyricsUiState): LyricsDotsState =
    when (resolveLyricsPanelBodyMode(lyricsState)) {
        LyricsPanelBodyMode.DOTS_LOADING -> LyricsDotsState.LOADING_ANIMATED
        LyricsPanelBodyMode.DOTS_STATIC -> LyricsDotsState.NOT_FOUND_STATIC
        LyricsPanelBodyMode.SYNCED,
        LyricsPanelBodyMode.PLAIN -> LyricsDotsState.HIDDEN
    }

/**
 * Pure window index selector for a ~5-line synced lyrics window centered on [activeIndex]
 * (fewer lines near the start/end and fewer lines when total lyrics are short).
 * For plain lyrics, returns the leading lines starting at 0.
 */
internal fun selectLyricsWindowIndices(
    totalLines: Int,
    activeIndex: Int,
    isSynced: Boolean = true,
    windowSize: Int = LYRICS_PANEL_TARGET_LINES,
): IntRange {
    if (totalLines <= 0 || windowSize <= 0) return IntRange.EMPTY
    if (!isSynced) {
        return 0 until minOf(totalLines, windowSize)
    }
    val radius = (windowSize - 1) / 2
    if (activeIndex < 0) {
        return 0..minOf(radius, totalLines - 1)
    }
    val clampedCenter = activeIndex.coerceIn(0, totalLines - 1)
    val start = (clampedCenter - radius).coerceAtLeast(0)
    val end = (clampedCenter + radius).coerceAtMost(totalLines - 1)
    return start..end
}

internal const val LYRICS_PANEL_ACTIVE_LINE_ALPHA = 1.0f
internal const val LYRICS_PANEL_DIM_LINE_ALPHA = 0.45f
internal const val LYRICS_PANEL_PLAIN_LINE_ALPHA = 0.90f
private const val LYRICS_PANEL_FONT_SIZE_SP = 18
private const val LYRICS_PANEL_INSTRUMENTAL_GLYPH = "♪"
private const val LYRICS_PANEL_LARGE_JUMP_LINES = 6
private const val LYRICS_PANEL_EXPAND_CIRCLE_ALPHA = 0.12f
private const val LYRICS_PANEL_DOTS_CYCLE_MS = 1_050
private const val LYRICS_PANEL_TRACK_CROSSFADE_IN_MS = 220
private const val LYRICS_PANEL_TRACK_CROSSFADE_OUT_MS = 160

@Composable
internal fun LyricsDockPanel(
    trackId: Long,
    isPlaying: Boolean,
    isVisible: Boolean,
    lyricsState: LyricsUiState,
    positionMsFlow: StateFlow<Long>,
    onCollapse: () -> Unit,
    onExpandToFullScreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = VayuThemeTokens.motion
    val bodyMode = resolveLyricsPanelBodyMode(lyricsState)
    val lifecycleOwner = LocalLifecycleOwner.current

    val observedPositionMsState = remember(trackId) {
        mutableLongStateOf(positionMsFlow.value.coerceAtLeast(0L))
    }

    // Sync immediately when opening or changing tracks without polling when closed or paused.
    LaunchedEffect(trackId, isVisible, isPlaying) {
        if (isVisible) {
            observedPositionMsState.longValue = positionMsFlow.value.coerceAtLeast(0L)
        }
    }

    // Collect playback position ONLY while the Lyrics panel is visible, playing, and displaying synced lyrics.
    LaunchedEffect(
        positionMsFlow,
        lifecycleOwner,
        trackId,
        isVisible,
        isPlaying,
        bodyMode,
    ) {
        if (!isVisible || !isPlaying || bodyMode != LyricsPanelBodyMode.SYNCED) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            positionMsFlow.collectLatest { posMs ->
                observedPositionMsState.longValue = posMs.coerceAtLeast(0L)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(onCollapse) {
                detectTapGestures(onTap = { onCollapse() })
            },
    ) {
        AnimatedContent(
            targetState = trackId to bodyMode,
            transitionSpec = {
                if (motion.reducedMotion) {
                    fadeIn(motion.shortTween(0)) togetherWith fadeOut(motion.shortTween(0))
                } else {
                    fadeIn(motion.shortTween(LYRICS_PANEL_TRACK_CROSSFADE_IN_MS)) togetherWith
                        fadeOut(motion.shortTween(LYRICS_PANEL_TRACK_CROSSFADE_OUT_MS))
                }
            },
            label = "lyricsPanelTrackCrossfade",
            modifier = Modifier.fillMaxSize(),
        ) { (targetTrackId, targetMode) ->
            when (targetMode) {
                LyricsPanelBodyMode.SYNCED -> {
                    SyncedLyricsPanelBody(
                        trackId = targetTrackId,
                        lines = lyricsState.syncedLines,
                        observedPositionMsState = observedPositionMsState,
                    )
                }

                LyricsPanelBodyMode.PLAIN -> {
                    PlainLyricsPanelBody(
                        trackId = targetTrackId,
                        lines = lyricsState.plainLines,
                    )
                }

                LyricsPanelBodyMode.DOTS_LOADING -> {
                    LyricsPanelDotsBody(
                        isLoading = true,
                        isVisible = isVisible,
                    )
                }

                LyricsPanelBodyMode.DOTS_STATIC -> {
                    LyricsPanelDotsBody(
                        isLoading = false,
                        isVisible = isVisible,
                    )
                }
            }
        }

        LyricsPanelExpandButton(
            onClick = onExpandToFullScreen,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp, end = 6.dp),
        )
    }
}

@Composable
private fun SyncedLyricsPanelBody(
    trackId: Long,
    lines: List<LyricsLine>,
    observedPositionMsState: androidx.compose.runtime.MutableLongState,
) {
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current
    val listState = rememberLazyListState()

    val activeIndex by remember(lines) {
        derivedStateOf {
            resolveActiveLyricLineIndex(lines, observedPositionMsState.longValue)
        }
    }

    var previousHandledTrackId by remember { mutableLongStateOf(-1L) }
    var previousHandledActiveIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(activeIndex, trackId, lines, motion.reducedMotion) {
        val isTrackReset = previousHandledTrackId != trackId
        if (isTrackReset) {
            previousHandledTrackId = trackId
            previousHandledActiveIndex = null
        }
        if (lines.isEmpty()) return@LaunchedEffect

        val viewportHeight = listState.layoutInfo.viewportSize.height.takeIf { it > 0 }
            ?: snapshotFlow { listState.layoutInfo.viewportSize.height }.first { it > 0 }

        val targetIdx = activeIndex.coerceAtLeast(0)
        val anchor = previousHandledActiveIndex ?: listState.firstVisibleItemIndex
        val instant = motion.reducedMotion ||
            isTrackReset ||
            previousHandledActiveIndex == null ||
            abs(targetIdx - anchor) > LYRICS_PANEL_LARGE_JUMP_LINES
        previousHandledActiveIndex = targetIdx

        scrollLyricsPanelToCenter(
            listState = listState,
            targetIndex = targetIdx,
            viewportHeight = viewportHeight,
            instant = instant,
            motion = motion,
        )
    }

    val lineTextStyle = remember {
        TextStyle(
            fontSize = LYRICS_PANEL_FONT_SIZE_SP.sp,
            lineHeight = LYRICS_PANEL_LINE_HEIGHT_SP.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Start,
        )
    }
    val currentLineLabel = stringResource(R.string.lyrics_current_line)
    val instrumentalLabel = stringResource(R.string.lyrics_instrumental_gap)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val singleLineDp = (LYRICS_PANEL_LINE_HEIGHT_SP * density.fontScale).dp
        val centerPaddingDp = ((maxHeight - singleLineDp) * 0.5f)
            .coerceAtLeast(LYRICS_PANEL_VERTICAL_PADDING_DP)

        LazyColumn(
            state = listState,
            userScrollEnabled = false,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 58.dp,
                top = centerPaddingDp,
                bottom = centerPaddingDp,
            ),
            verticalArrangement = Arrangement.spacedBy(LYRICS_PANEL_LINE_SPACING_DP),
        ) {
            itemsIndexed(
                items = lines,
                key = { index, line -> "panel_synced_${trackId}_${index}_${line.timeMs}" },
                contentType = { _, _ -> "panel_synced_lyric_line" },
            ) { index, line ->
                val isActive = index == activeIndex
                val isPlaceholder = line.text.isBlank()
                val displayText = if (isPlaceholder) LYRICS_PANEL_INSTRUMENTAL_GLYPH else line.text
                val targetAlpha = when {
                    isPlaceholder && isActive -> 0.75f
                    isActive -> LYRICS_PANEL_ACTIVE_LINE_ALPHA
                    else -> LYRICS_PANEL_DIM_LINE_ALPHA
                }
                val animatedAlpha by animateFloatAsState(
                    targetValue = targetAlpha,
                    animationSpec = motion.floatSpring(),
                    label = "panelLyricLineAlpha",
                )

                Text(
                    text = displayText,
                    style = lineTextStyle,
                    color = NowPlayingPrimaryWhite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = animatedAlpha }
                        .semantics {
                            selected = isActive
                            if (isActive) {
                                stateDescription = currentLineLabel
                            }
                            if (isPlaceholder) {
                                contentDescription = instrumentalLabel
                            }
                        },
                )
            }
        }
    }
}

private suspend fun scrollLyricsPanelToCenter(
    listState: LazyListState,
    targetIndex: Int,
    viewportHeight: Int,
    instant: Boolean,
    motion: com.example.vayu.core.designsystem.VayuMotion,
) {
    val visibleItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
    val itemHalfHeight = (visibleItem?.size ?: 0) / 2
    val targetTopFromViewport = (viewportHeight * 0.5f).roundToInt() - itemHalfHeight
    val scrollOffset = -targetTopFromViewport.coerceAtLeast(0)

    if (instant) {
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
private fun PlainLyricsPanelBody(
    trackId: Long,
    lines: List<String>,
) {
    val listState = remember(trackId) { LazyListState() }
    val lineTextStyle = remember {
        TextStyle(
            fontSize = LYRICS_PANEL_FONT_SIZE_SP.sp,
            lineHeight = LYRICS_PANEL_LINE_HEIGHT_SP.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Start,
        )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 58.dp,
            top = LYRICS_PANEL_VERTICAL_PADDING_DP,
            bottom = LYRICS_PANEL_VERTICAL_PADDING_DP,
        ),
        verticalArrangement = Arrangement.spacedBy(LYRICS_PANEL_LINE_SPACING_DP),
    ) {
        itemsIndexed(
            items = lines,
            key = { index, _ -> "panel_plain_${trackId}_$index" },
            contentType = { _, line -> if (line.isBlank()) "panel_plain_break" else "panel_plain_line" },
        ) { _, line ->
            if (line.isBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
            } else {
                Text(
                    text = line,
                    style = lineTextStyle,
                    color = NowPlayingPrimaryWhite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = LYRICS_PANEL_PLAIN_LINE_ALPHA },
                )
            }
        }
    }
}

@Composable
private fun LyricsPanelDotsBody(
    isLoading: Boolean,
    isVisible: Boolean,
) {
    val motion = VayuThemeTokens.motion
    val lifecycleOwner = LocalLifecycleOwner.current
    val animateDots = isLoading && isVisible && !motion.reducedMotion

    val pulsePhase = remember { Animatable(0f) }
    LaunchedEffect(animateDots, lifecycleOwner) {
        if (!animateDots) {
            pulsePhase.snapTo(0f)
            return@LaunchedEffect
        }
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            pulsePhase.snapTo(0f)
            pulsePhase.animateTo(
                targetValue = 3f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = LYRICS_PANEL_DOTS_CYCLE_MS,
                        easing = LinearEasing,
                    ),
                    repeatMode = RepeatMode.Restart,
                ),
            )
        }
    }

    val cd = stringResource(
        if (isLoading) R.string.lyrics_panel_loading_cd else R.string.lyrics_panel_not_found_cd,
    )
    val dotStyle = remember {
        TextStyle(
            fontSize = 24.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .semantics(mergeDescendants = true) {
                contentDescription = cd
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (dotIndex in 0 until 3) {
                Text(
                    text = "·",
                    style = dotStyle,
                    color = NowPlayingPrimaryWhite,
                    modifier = Modifier.graphicsLayer {
                        alpha = if (!animateDots) {
                            0.55f
                        } else {
                            val phase = pulsePhase.value
                            val dist = abs(phase - (dotIndex + 0.5f)).coerceIn(0f, 1.5f)
                            val emphasis = (1f - (dist / 1.0f)).coerceIn(0f, 1f)
                            0.35f + 0.65f * emphasis
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun LyricsPanelExpandButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val cd = stringResource(R.string.lyrics_panel_expand_cd)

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
            .semantics { contentDescription = cd },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .indication(interactionSource, indication)
                .drawBehind {
                    drawCircle(color = Color.White.copy(alpha = LYRICS_PANEL_EXPAND_CIRCLE_ALPHA))
                },
            contentAlignment = Alignment.Center,
        ) {
            VayuTintedIcon(
                imageVector = VayuIcons.Expand,
                contentDescription = null,
                tint = { NowPlayingPrimaryWhite },
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
