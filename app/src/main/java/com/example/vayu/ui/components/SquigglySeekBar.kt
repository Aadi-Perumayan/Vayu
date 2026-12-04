package com.example.vayu.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuThemeTokens
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun SquigglySeekBar(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    onSeekPreview: (Long) -> Unit,
    onSeekFinished: (Long) -> Unit,
    onSeekCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = VayuThemeTokens.motion
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val safeDuration = durationMs.coerceAtLeast(1L)
    val fraction = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    var isDragging by remember { mutableStateOf(false) }
    var phaseRad by remember { mutableFloatStateOf(0f) }

    val waveAmplitudeScale by animateFloatAsState(
        targetValue = if (isPlaying && !motion.reducedMotion) 1f else 0f,
        animationSpec = if (motion.reducedMotion) snap() else tween(durationMillis = 320),
        label = "squigglyAmplitude",
    )

    val thumbRadiusScale by animateFloatAsState(
        targetValue = if (isDragging) 1.28f else 1f,
        animationSpec = motion.tactileSpring(),
        label = "seekThumbScale",
    )

    LaunchedEffect(isPlaying, motion.reducedMotion, isDragging) {
        if (!isPlaying || motion.reducedMotion || isDragging) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dtSec = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = now
            phaseRad = (phaseRad + dtSec * 3.0f) % (2f * PI.toFloat())
        }
    }

    val latestDuration by rememberUpdatedState(safeDuration)
    val latestOnPreview by rememberUpdatedState(onSeekPreview)
    val latestOnFinished by rememberUpdatedState(onSeekFinished)
    val latestOnCancel by rememberUpdatedState(onSeekCancel)

    val wavePath = remember { Path() }
    val strokeWidthPx = with(density) { 3.2.dp.toPx() }
    val inactiveStrokePx = with(density) { 2.8.dp.toPx() }
    val baseThumbRadiusPx = with(density) { 6.5.dp.toPx() }
    val maxAmplitudePx = with(density) { 3.4.dp.toPx() }
    val wavelengthPx = with(density) { 26.dp.toPx() }
    val stepPx = with(density) { 2.5.dp.toPx() }.coerceAtLeast(2f)

    val activeStroke = remember(strokeWidthPx) {
        Stroke(
            width = strokeWidthPx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = fraction,
                    range = 0f..1f,
                )
                setProgress { targetFraction ->
                    val targetMs = (targetFraction.coerceIn(0f, 1f) * latestDuration).toLong()
                    latestOnFinished(targetMs)
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val usableWidth = (size.width - baseThumbRadiusPx * 2f).coerceAtLeast(1f)
                    fun xToMs(x: Float): Long {
                        val frac = ((x - baseThumbRadiusPx) / usableWidth).coerceIn(0f, 1f)
                        return (frac * latestDuration).toLong()
                    }

                    isDragging = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    var currentMs = xToMs(down.position.x)
                    latestOnPreview(currentMs)

                    val dragged = horizontalDrag(down.id) { change ->
                        change.consume()
                        if (change.positionChange() != Offset.Zero) {
                            currentMs = xToMs(change.position.x)
                            latestOnPreview(currentMs)
                        }
                    }

                    isDragging = false
                    if (dragged) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnFinished(currentMs)
                    } else {
                        latestOnCancel()
                    }
                }
            },
    ) {
        val centerY = size.height / 2f
        val startX = baseThumbRadiusPx
        val endX = (size.width - baseThumbRadiusPx).coerceAtLeast(startX)
        val trackWidth = (endX - startX).coerceAtLeast(1f)
        val handleX = startX + trackWidth * fraction

        // Remaining (unplayed) portion
        if (handleX < endX) {
            drawLine(
                color = inactiveColor,
                start = Offset(handleX, centerY),
                end = Offset(endX, centerY),
                strokeWidth = inactiveStrokePx,
                cap = StrokeCap.Round,
            )
        }

        // Played portion (squiggly waveform or settled line)
        val amp = maxAmplitudePx * waveAmplitudeScale
        if (handleX > startX) {
            if (amp <= 0.15f) {
                drawLine(
                    color = activeColor,
                    start = Offset(startX, centerY),
                    end = Offset(handleX, centerY),
                    strokeWidth = strokeWidthPx,
                    cap = StrokeCap.Round,
                )
            } else {
                wavePath.reset()
                val twoPiOverLambda = (2f * PI.toFloat()) / wavelengthPx
                var x = startX
                val firstFade = ((x - startX) / 14f).coerceIn(0f, 1f)
                val endFade0 = ((handleX - x) / 14f).coerceIn(0f, 1f)
                val y0 = centerY + sin((x - startX) * twoPiOverLambda - phaseRad) * amp * firstFade * endFade0
                wavePath.moveTo(x, y0)

                while (x < handleX) {
                    x = (x + stepPx).coerceAtMost(handleX)
                    val fadeIn = ((x - startX) / 16f).coerceIn(0f, 1f)
                    val fadeOut = ((handleX - x) / 16f).coerceIn(0f, 1f)
                    val y = centerY + sin((x - startX) * twoPiOverLambda - phaseRad) * amp * fadeIn * fadeOut
                    wavePath.lineTo(x, y)
                }
                drawPath(
                    path = wavePath,
                    color = activeColor,
                    style = activeStroke,
                )
            }
        }

        // Tactile handle
        drawCircle(
            color = activeColor,
            radius = baseThumbRadiusPx * thumbRadiusScale,
            center = Offset(handleX, centerY),
        )
    }
}
