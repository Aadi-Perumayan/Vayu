package com.example.vayu.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.ProgressBarStyle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

internal fun formatRemainingTime(
    positionMs: Long,
    durationMs: Long,
): String {
    val safeDuration = durationMs.coerceAtLeast(0L)
    val safePosition = positionMs.coerceIn(0L, safeDuration)
    val remaining = (safeDuration - safePosition).coerceAtLeast(0L)
    return "-${formatTime(remaining)}"
}

internal fun formatAccessibilityTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

internal fun formatSeekStateDescription(
    positionMs: Long,
    durationMs: Long,
): String {
    if (durationMs <= 0L) {
        return formatAccessibilityTime(0L)
    }
    val clampedPos = positionMs.coerceIn(0L, durationMs)
    return "${formatAccessibilityTime(clampedPos)} of ${formatAccessibilityTime(durationMs)}"
}

fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

@Composable
internal fun NowPlayingSeekControlSection(
    trackId: Long,
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    isPlaying: Boolean,
    isVisible: Boolean,
    manualSeekTick: Long,
    onSeekTo: (Long) -> Unit,
    controlsSize: ControlsSize = ControlsSize.REGULAR,
) {
    val restHeight = when (controlsSize) {
        ControlsSize.REGULAR -> NOW_PLAYING_SEEK_RAIL_REST_HEIGHT_DP
        ControlsSize.COMPACT -> FOCUS_SEEK_RAIL_REST_HEIGHT_DP
    }
    val dragHeight = when (controlsSize) {
        ControlsSize.REGULAR -> NOW_PLAYING_SEEK_RAIL_DRAG_HEIGHT_DP
        ControlsSize.COMPACT -> FOCUS_SEEK_RAIL_DRAG_HEIGHT_DP
    }
    NowPlayingFlatSeekSection(
        trackId = trackId,
        positionMsFlow = positionMsFlow,
        durationMs = durationMs,
        isPlaying = isPlaying,
        isVisible = isVisible,
        manualSeekTick = manualSeekTick,
        onSeekTo = onSeekTo,
        restHeight = restHeight,
        dragHeight = dragHeight,
        trackColorProvider = { NowPlayingSeekTrackWhite },
        activeColorProvider = { NowPlayingPrimaryWhite },
        timeTextColorProvider = { NowPlayingTimesWhite },
    )
}

private val NOW_PLAYING_SEEK_RAIL_REST_HEIGHT_DP = 8.dp
private val NOW_PLAYING_SEEK_RAIL_DRAG_HEIGHT_DP = 12.dp
private val FOCUS_SEEK_RAIL_REST_HEIGHT_DP = 6.dp
private val FOCUS_SEEK_RAIL_DRAG_HEIGHT_DP = 10.dp

@Composable
internal fun NowPlayingFlatSeekSection(
    trackId: Long,
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    isPlaying: Boolean,
    isVisible: Boolean,
    manualSeekTick: Long,
    onSeekTo: (Long) -> Unit,
    restHeight: Dp = SEEK_RAIL_REST_HEIGHT_DP,
    dragHeight: Dp = SEEK_RAIL_DRAG_HEIGHT_DP,
    trackColorProvider: (() -> Color)? = null,
    activeColorProvider: (() -> Color)? = null,
    timeTextColorProvider: (() -> Color)? = null,
) {
    val colors = VayuThemeTokens.colors
    val motion = VayuThemeTokens.motion
    val lifecycleOwner = LocalLifecycleOwner.current
    val safeDurationMs = durationMs.coerceAtLeast(0L)
    val currentDurationMs by rememberUpdatedState(safeDurationMs)

    var isScrubbing by remember(trackId) { mutableStateOf(false) }
    val scrubPositionMsState = remember(trackId) { mutableLongStateOf(0L) }
    val displayedSecondMsState = remember(trackId) {
        mutableLongStateOf(positionMsFlow.value.coerceAtLeast(0L))
    }

    val initialFraction = if (safeDurationMs > 0L) {
        (positionMsFlow.value.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val progressAnimatable = remember(trackId) { Animatable(initialFraction) }

    // Sync immediately on track change, manual seek, or pause state transition without polling when paused/hidden.
    LaunchedEffect(trackId, manualSeekTick, isPlaying, isVisible, safeDurationMs) {
        if (!isScrubbing) {
            val pos = positionMsFlow.value.coerceAtLeast(0L)
            displayedSecondMsState.longValue = pos
            val frac = if (safeDurationMs > 0L) {
                (pos.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            progressAnimatable.snapTo(frac)
        }
    }

    // Observe positionMsFlow only while visible and playing.
    LaunchedEffect(positionMsFlow, lifecycleOwner, trackId, isVisible, isPlaying, motion.reducedMotion) {
        if (!isVisible || !isPlaying) return@LaunchedEffect

        var previousPositionMs: Long? = null
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            positionMsFlow.collectLatest { positionMs ->
                if (isScrubbing) return@collectLatest
                val dur = currentDurationMs
                val clampedPos = positionMs.coerceAtLeast(0L)
                if ((clampedPos / 1000L) != (displayedSecondMsState.longValue / 1000L)) {
                    displayedSecondMsState.longValue = clampedPos
                }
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
                    (clampedPos - prev) <= SEEK_SMOOTH_THRESHOLD_MS

                if (shouldSmooth) {
                    progressAnimatable.animateTo(
                        targetValue = targetFraction,
                        animationSpec = tween(
                            durationMillis = SEEK_SMOOTH_DURATION_MS,
                            easing = LinearEasing,
                        ),
                    )
                } else {
                    progressAnimatable.snapTo(targetFraction)
                }
            }
        }
    }

    val scrubFractionState = remember(trackId) { mutableFloatStateOf(0f) }
    val seekScope = rememberCoroutineScope()

    NowPlayingFlatSeekBar(
        durationMs = safeDurationMs,
        progressFractionProvider = {
            if (isScrubbing) scrubFractionState.floatValue else progressAnimatable.value
        },
        displayPositionMsProvider = {
            if (isScrubbing) scrubPositionMsState.longValue else displayedSecondMsState.longValue
        },
        trackColorProvider = trackColorProvider ?: { colors.rail },
        activeColorProvider = activeColorProvider ?: { colors.accent },
        restHeight = restHeight,
        dragHeight = dragHeight,
        isAnimatingWave = isPlaying && isVisible && !motion.reducedMotion,
        onSeekPreview = { previewMs ->
            isScrubbing = true
            scrubPositionMsState.longValue = previewMs
            scrubFractionState.floatValue = if (safeDurationMs > 0L) {
                (previewMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            displayedSecondMsState.longValue = previewMs
        },
        onSeekFinished = { targetMs ->
            displayedSecondMsState.longValue = targetMs
            val targetFrac = if (safeDurationMs > 0L) {
                (targetMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            scrubPositionMsState.longValue = targetMs
            scrubFractionState.floatValue = targetFrac
            onSeekTo(targetMs)
            seekScope.launch {
                progressAnimatable.snapTo(targetFrac)
                isScrubbing = false
            }
        },
        onSeekCancel = {
            isScrubbing = false
            val pos = positionMsFlow.value.coerceAtLeast(0L)
            displayedSecondMsState.longValue = pos
        },
    )

    SeekTimeLabelsRow(
        displayedPositionMsState = displayedSecondMsState,
        durationMs = safeDurationMs,
        textColorProvider = timeTextColorProvider ?: { colors.secondaryText },
    )
}

@Composable
internal fun NowPlayingFlatSeekBar(
    durationMs: Long,
    progressFractionProvider: () -> Float,
    displayPositionMsProvider: () -> Long,
    trackColorProvider: () -> Color,
    activeColorProvider: () -> Color,
    restHeight: Dp,
    dragHeight: Dp,
    isAnimatingWave: Boolean,
    onSeekPreview: (Long) -> Unit,
    onSeekFinished: (Long) -> Unit,
    onSeekCancel: () -> Unit,
    modifier: Modifier = Modifier,
    seekBarContentDescription: String = "Seek bar",
) {
    val motion = VayuThemeTokens.motion
    val progressBarStyle = VayuThemeTokens.progressBarStyle
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }

    val wavePhaseState = rememberWavyPhaseState(
        isAnimating = progressBarStyle == ProgressBarStyle.WAVY && isAnimatingWave,
    )
    val wavyPath = remember { Path() }

    val railHeightState: State<Dp> = animateDpAsState(
        targetValue = if (isDragging) dragHeight else restHeight,
        animationSpec = motion.dpSpring(),
        label = "seekRailHeight",
    )

    val latestDuration by rememberUpdatedState(durationMs)
    val latestOnPreview by rememberUpdatedState(onSeekPreview)
    val latestOnFinished by rememberUpdatedState(onSeekFinished)
    val latestOnCancel by rememberUpdatedState(onSeekCancel)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                val dur = latestDuration
                val pos = displayPositionMsProvider()
                val frac = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
                contentDescription = seekBarContentDescription
                stateDescription = formatSeekStateDescription(pos, dur)
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = frac,
                    range = 0f..1f,
                )
                setProgress { targetFraction ->
                    if (dur <= 0L) return@setProgress false
                    val targetMs = (targetFraction.coerceIn(0f, 1f) * dur).toLong()
                    latestOnFinished(targetMs)
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val dur = latestDuration
                    if (dur <= 0L || size.width <= 0) return@awaitEachGesture

                    fun xToMs(x: Float): Long {
                        val frac = (x / size.width.toFloat()).coerceIn(0f, 1f)
                        return (frac * dur).toLong()
                    }

                    val touchSlop = viewConfiguration.touchSlop
                    var horizontalDragged = false
                    var cancelled = false
                    var currentMs = xToMs(down.position.x)
                    isDragging = true
                    latestOnPreview(currentMs)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.changedToUpIgnoreConsumed()) {
                            change.consume()
                            break
                        }
                        if (change.isConsumed) {
                            cancelled = true
                            break
                        }

                        val totalDx = abs(change.position.x - down.position.x)
                        val totalDy = abs(change.position.y - down.position.y)

                        if (!horizontalDragged) {
                            if (totalDy > touchSlop && totalDy > totalDx) {
                                cancelled = true
                                break
                            }
                            if (totalDx > touchSlop) {
                                horizontalDragged = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                change.consume()
                                currentMs = xToMs(change.position.x)
                                latestOnPreview(currentMs)
                            }
                        } else {
                            if (change.positionChange() != Offset.Zero) {
                                change.consume()
                                currentMs = xToMs(change.position.x)
                                latestOnPreview(currentMs)
                            }
                        }
                    }

                    isDragging = false
                    if (cancelled) {
                        latestOnCancel()
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnFinished(currentMs)
                    }
                }
            },
    ) {
        val railHeightPx = railHeightState.value.toPx()
        val fraction = progressFractionProvider().coerceIn(0f, 1f)
        if (progressBarStyle == ProgressBarStyle.WAVY) {
            drawWavyProgressBar(
                fraction = fraction,
                trackColor = trackColorProvider(),
                activeColor = activeColorProvider(),
                railHeightPx = railHeightPx,
                amplitudePx = WAVY_SEEK_AMPLITUDE_DP.toPx(),
                wavelengthPx = WAVY_SEEK_WAVELENGTH_DP.toPx(),
                phaseRad = wavePhaseState.value,
                wavyPath = wavyPath,
            )
        } else {
            val top = (size.height - railHeightPx) * 0.5f
            val cornerRadius = CornerRadius(railHeightPx * 0.5f, railHeightPx * 0.5f)
            val width = size.width.coerceAtLeast(0f)

            drawRoundRect(
                color = trackColorProvider(),
                topLeft = Offset(0f, top),
                size = Size(width, railHeightPx),
                cornerRadius = cornerRadius,
            )

            val fillWidth = (width * fraction).coerceIn(0f, width)
            if (fillWidth > 0f) {
                drawRoundRect(
                    color = activeColorProvider(),
                    topLeft = Offset(0f, top),
                    size = Size(fillWidth, railHeightPx),
                    cornerRadius = cornerRadius,
                )
            }
        }
    }
}

@Composable
internal fun rememberWavyPhaseState(isAnimating: Boolean): State<Float> {
    val lifecycleOwner = LocalLifecycleOwner.current
    val phaseState = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isAnimating, lifecycleOwner) {
        if (!isAnimating) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var lastFrameNanos = 0L
            while (coroutineContext.isActive) {
                withFrameNanos { frameNanos ->
                    if (lastFrameNanos != 0L) {
                        val dtSec = (frameNanos - lastFrameNanos).coerceIn(0L, 100_000_000L) / 1_000_000_000f
                        phaseState.floatValue =
                            (phaseState.floatValue + dtSec * WAVY_RADIANS_PER_SEC) % WAVY_TWO_PI
                    }
                    lastFrameNanos = frameNanos
                }
            }
        }
    }
    return phaseState
}

internal fun DrawScope.drawWavyProgressBar(
    fraction: Float,
    trackColor: Color,
    activeColor: Color,
    railHeightPx: Float,
    amplitudePx: Float,
    wavelengthPx: Float,
    phaseRad: Float,
    wavyPath: Path,
) {
    val width = size.width.coerceAtLeast(0f)
    if (width <= 0f) return
    val centerY = size.height * 0.5f
    val top = centerY - railHeightPx * 0.5f
    val cornerRadius = CornerRadius(railHeightPx * 0.5f, railHeightPx * 0.5f)
    val safeFrac = fraction.coerceIn(0f, 1f)
    val fillWidth = (width * safeFrac).coerceIn(0f, width)

    val remainderWidth = (width - fillWidth).coerceAtLeast(0f)
    if (remainderWidth > 0f) {
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(fillWidth, top),
            size = Size(remainderWidth, railHeightPx),
            cornerRadius = cornerRadius,
        )
    }

    if (fillWidth > 0f && wavelengthPx > 0f) {
        wavyPath.reset()
        val stepPx = 2.dp.toPx().coerceAtLeast(2f)
        val firstY = centerY + amplitudePx * sin(-phaseRad)
        wavyPath.moveTo(0f, firstY)
        var x = stepPx
        while (x < fillWidth) {
            val y = centerY + amplitudePx * sin((x / wavelengthPx) * WAVY_TWO_PI - phaseRad)
            wavyPath.lineTo(x, y)
            x += stepPx
        }
        val endY = centerY + amplitudePx * sin((fillWidth / wavelengthPx) * WAVY_TWO_PI - phaseRad)
        wavyPath.lineTo(fillWidth, endY)
        drawPath(
            path = wavyPath,
            color = activeColor,
            style = Stroke(
                width = railHeightPx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

@Composable
private fun SeekTimeLabelsRow(
    displayedPositionMsState: State<Long>,
    durationMs: Long,
    textColorProvider: () -> Color,
) {
    val displayedMs = displayedPositionMsState.value
    val tabularStyle = remember {
        TextStyle(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        VayuColorText(
            text = formatTime(displayedMs),
            style = tabularStyle,
            color = textColorProvider,
            maxLines = 1,
        )
        VayuColorText(
            text = formatRemainingTime(displayedMs, durationMs),
            style = tabularStyle,
            color = textColorProvider,
            maxLines = 1,
        )
    }
}

private const val SEEK_SMOOTH_DURATION_MS = 180
private const val SEEK_SMOOTH_THRESHOLD_MS = 1_200L
private const val WAVY_TWO_PI = (2.0 * PI).toFloat()
private const val WAVY_RADIANS_PER_SEC = 4.2f
private val WAVY_SEEK_AMPLITUDE_DP = 4.dp
private val WAVY_SEEK_WAVELENGTH_DP = 28.dp
private val SEEK_RAIL_REST_HEIGHT_DP = 5.dp
private val SEEK_RAIL_DRAG_HEIGHT_DP = 8.dp
