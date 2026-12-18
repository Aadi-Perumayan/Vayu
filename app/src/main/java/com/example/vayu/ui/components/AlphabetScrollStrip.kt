package com.example.vayu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.AlphabetIndexBuilder
import com.example.vayu.core.model.TracksAlphabetIndex
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.launch
import kotlin.math.abs

internal const val ALPHABET_STRIP_RESTING_NORMAL_ALPHA = 0.74f
internal const val ALPHABET_STRIP_EMPTY_SLOT_RELATIVE_ALPHA = 0.38f
internal const val ALPHABET_STRIP_RESTING_EMPTY_ALPHA =
    ALPHABET_STRIP_RESTING_NORMAL_ALPHA * ALPHABET_STRIP_EMPTY_SLOT_RELATIVE_ALPHA
internal const val ALPHABET_STRIP_ACTIVE_ALPHA = 1.0f
internal const val ALPHABET_STRIP_ACTIVE_SCALE = 1.25f
internal const val ALPHABET_STRIP_TAP_HOLD_MS = 400L
internal val ALPHABET_STRIP_WIDTH = 28.dp
internal val ALPHABET_STRIP_MIN_SLOT_HEIGHT = 14.dp
internal val ALPHABET_STRIP_END_INSET = 6.dp
internal val ALPHABET_STRIP_ROW_EXTRA_END_PADDING = 24.dp
internal val ALPHABET_STRIP_SYSTEM_EXCLUSION_MAX_HEIGHT = 200.dp

@Composable
fun AlphabetScrollStrip(
    alphabetIndex: TracksAlphabetIndex,
    listState: LazyListState,
    headerItemCount: Int,
    modifier: Modifier = Modifier,
) {
    AlphabetScrollStripCore(
        alphabetIndex = alphabetIndex,
        firstVisibleItemIndex = { listState.firstVisibleItemIndex },
        scrollToItem = { targetIndex -> listState.scrollToItem(index = targetIndex, scrollOffset = 0) },
        headerItemCount = headerItemCount,
        modifier = modifier,
    )
}

@Composable
fun AlphabetScrollStrip(
    alphabetIndex: TracksAlphabetIndex,
    gridState: LazyGridState,
    headerItemCount: Int,
    modifier: Modifier = Modifier,
) {
    AlphabetScrollStripCore(
        alphabetIndex = alphabetIndex,
        firstVisibleItemIndex = { gridState.firstVisibleItemIndex },
        scrollToItem = { targetIndex -> gridState.scrollToItem(index = targetIndex, scrollOffset = 0) },
        headerItemCount = headerItemCount,
        modifier = modifier,
    )
}

@Composable
private fun AlphabetScrollStripCore(
    alphabetIndex: TracksAlphabetIndex,
    firstVisibleItemIndex: () -> Int,
    scrollToItem: suspend (Int) -> Unit,
    headerItemCount: Int,
    modifier: Modifier = Modifier,
) {
    if (!alphabetIndex.isAvailable) return

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val inwardOrigin = if (isRtl) TransformOrigin(0f, 0.5f) else TransformOrigin(1f, 0.5f)
    val coroutineScope = rememberCoroutineScope()

    val latestIndex by rememberUpdatedState(alphabetIndex)
    val latestHeaderCount by rememberUpdatedState(headerItemCount)

    var isTouching by remember { mutableStateOf(false) }
    var selectedFullIndex by remember { mutableStateOf<Int?>(null) }
    var stripHeightPx by remember { mutableIntStateOf(0) }

    val stripScale = remember { Animatable(1f) }
    val stripAlpha = remember { Animatable(ALPHABET_STRIP_RESTING_NORMAL_ALPHA) }

    LaunchedEffect(motion.reducedMotion) {
        snapshotFlow { isTouching }
            .distinctUntilChanged()
            .dropWhile { active -> !active }
            .collectLatest { active ->
                if (active) {
                    if (motion.reducedMotion) {
                        stripScale.snapTo(ALPHABET_STRIP_ACTIVE_SCALE)
                        stripAlpha.snapTo(ALPHABET_STRIP_ACTIVE_ALPHA)
                    } else {
                        launch {
                            stripScale.animateTo(
                                targetValue = ALPHABET_STRIP_ACTIVE_SCALE,
                                animationSpec = motion.floatSpring(),
                            )
                        }
                        launch {
                            stripAlpha.animateTo(
                                targetValue = ALPHABET_STRIP_ACTIVE_ALPHA,
                                animationSpec = motion.floatSpring(),
                            )
                        }
                    }
                } else {
                    if (motion.reducedMotion) {
                        stripScale.snapTo(1f)
                        stripAlpha.snapTo(ALPHABET_STRIP_RESTING_NORMAL_ALPHA)
                    } else {
                        launch {
                            stripScale.animateTo(
                                targetValue = 1f,
                                animationSpec = motion.floatSpring(),
                            )
                        }
                        launch {
                            stripAlpha.animateTo(
                                targetValue = ALPHABET_STRIP_RESTING_NORMAL_ALPHA,
                                animationSpec = motion.floatSpring(),
                            )
                        }
                    }
                }
            }
    }

    val letterStyle = remember(typography.supportingLabel) {
        typography.supportingLabel.copy(
            fontSize = 11.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }

    val minSlotHeightPx = remember(density) {
        with(density) { ALPHABET_STRIP_MIN_SLOT_HEIGHT.toPx() }
    }
    val maxExclusionHeightPx = remember(density) {
        with(density) { ALPHABET_STRIP_SYSTEM_EXCLUSION_MAX_HEIGHT.toPx() }
    }

    val indexDescription = stringResource(R.string.tracks_alphabet_index_cd)
    val jumpNextLabel = stringResource(R.string.tracks_alphabet_jump_next)
    val jumpPrevLabel = stringResource(R.string.tracks_alphabet_jump_previous)

    BoxWithConstraints(
        modifier = modifier
            .width(ALPHABET_STRIP_WIDTH)
            .fillMaxHeight()
            .onSizeChanged { stripHeightPx = it.height }
            .systemGestureExclusion { coords ->
                val width = coords.size.width.toFloat()
                val height = coords.size.height.toFloat()
                if (height <= maxExclusionHeightPx) {
                    Rect(0f, 0f, width, height)
                } else {
                    val top = (height - maxExclusionHeightPx) * 0.5f
                    Rect(0f, top, width, top + maxExclusionHeightPx)
                }
            }
            .clearAndSetSemantics {
                contentDescription = indexDescription
                customActions = listOf(
                    CustomAccessibilityAction(label = jumpNextLabel) {
                        val currentTrackIndex =
                            (firstVisibleItemIndex() - latestHeaderCount).coerceAtLeast(0)
                        val target = AlphabetIndexBuilder.resolveStepJump(
                            currentTrackIndex = currentTrackIndex,
                            index = latestIndex,
                            direction = 1,
                        )
                        if (target != null) {
                            coroutineScope.launch {
                                scrollToItem(latestHeaderCount + target.trackIndex)
                            }
                            true
                        } else {
                            false
                        }
                    },
                    CustomAccessibilityAction(label = jumpPrevLabel) {
                        val currentTrackIndex =
                            (firstVisibleItemIndex() - latestHeaderCount).coerceAtLeast(0)
                        val target = AlphabetIndexBuilder.resolveStepJump(
                            currentTrackIndex = currentTrackIndex,
                            index = latestIndex,
                            direction = -1,
                        )
                        if (target != null) {
                            coroutineScope.launch {
                                scrollToItem(latestHeaderCount + target.trackIndex)
                            }
                            true
                        } else {
                            false
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                var jumpJob: Job? = null
                var releaseHoldJob: Job? = null
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    releaseHoldJob?.cancel()
                    releaseHoldJob = null
                    isTouching = true
                    var lastFullIndex: Int? = null
                    var didDrag = false
                    val touchSlop = viewConfiguration.touchSlop

                    fun handleTouchY(y: Float) {
                        val idx = latestIndex
                        val rawIndex = AlphabetIndexBuilder.touchYToFullLetterIndex(
                            touchY = y,
                            stripHeightPx = stripHeightPx.toFloat(),
                            fullLetterCount = idx.letters.size,
                        )
                        val jump = AlphabetIndexBuilder.resolveJump(rawIndex, idx)
                        if (jump != null) {
                            selectedFullIndex = jump.fullIndex
                            if (jump.fullIndex != lastFullIndex) {
                                lastFullIndex = jump.fullIndex
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val targetItemIndex = latestHeaderCount + jump.trackIndex
                                jumpJob?.cancel()
                                jumpJob = coroutineScope.launch {
                                    scrollToItem(targetItemIndex)
                                }
                            }
                        }
                    }

                    handleTouchY(down.position.y)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        if (!didDrag &&
                            (abs(change.position.y - down.position.y) > touchSlop ||
                                abs(change.position.x - down.position.x) > touchSlop)
                        ) {
                            didDrag = true
                        }
                        change.consume()
                        handleTouchY(change.position.y)
                    }
                    if (!didDrag) {
                        releaseHoldJob = coroutineScope.launch {
                            delay(ALPHABET_STRIP_TAP_HOLD_MS)
                            isTouching = false
                            selectedFullIndex = null
                        }
                    } else {
                        isTouching = false
                        selectedFullIndex = null
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val availableHeightPx = with(density) { maxHeight.toPx() }
        val displayedSlots = remember(alphabetIndex.letters, availableHeightPx, minSlotHeightPx) {
            AlphabetIndexBuilder.resolveDisplayedSlots(
                fullLetters = alphabetIndex.letters,
                availableHeightPx = availableHeightPx,
                minSlotHeightPx = minSlotHeightPx,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = stripScale.value
                    scaleY = stripScale.value
                    alpha = stripAlpha.value
                    transformOrigin = inwardOrigin
                },
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            for (slot in displayedSlots) {
                val isAvailable = slot.letter in alphabetIndex.letterToTrackIndex
                val distance = selectedFullIndex?.let { abs(slot.fullIndex - it) }
                val targetLetterScale = if (distance != null) {
                    AlphabetIndexBuilder.neighborScaleForDistance(distance)
                } else {
                    1.0f
                }
                val letterScale by animateFloatAsState(
                    targetValue = targetLetterScale,
                    animationSpec = motion.floatSpring(),
                    label = "alphabet_letter_scale_${slot.letter}",
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .heightIn(min = ALPHABET_STRIP_MIN_SLOT_HEIGHT)
                        .graphicsLayer {
                            scaleX = letterScale
                            scaleY = letterScale
                            transformOrigin = inwardOrigin
                            alpha = if (isAvailable) 1f else ALPHABET_STRIP_EMPTY_SLOT_RELATIVE_ALPHA
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    VayuColorText(
                        text = slot.letter,
                        style = letterStyle,
                        color = { colors.secondaryText },
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
