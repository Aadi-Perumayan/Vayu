package com.example.vayu.ui.player

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.palette.CoverColorSample
import com.example.vayu.playback.VisualizerAudioAnalyzer
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

private const val VISUALIZER_FRAME_INTERVAL_NS = 33_333_333L // ~30 fps
private const val VISUALIZER_RING_COUNT = VisualizerAudioAnalyzer.BAND_COUNT
private const val VISUALIZER_WAVE_POINTS = VisualizerAudioAnalyzer.WAVEFORM_POINTS

private val RingBaseFractions = floatArrayOf(0.14f, 0.21f, 0.28f, 0.35f, 0.42f)
private val RingAlphas = floatArrayOf(0.86f, 0.70f, 0.56f, 0.42f, 0.30f)

internal fun resolveVisualizerColors(
    coverColorSample: CoverColorSample?,
): List<Color> {
    if (coverColorSample == null || coverColorSample.isNeutral || coverColorSample.zoneColors.isEmpty()) {
        return List(VISUALIZER_RING_COUNT + 1) { Color.White }
    }
    val zones = coverColorSample.zoneColors
    return List(VISUALIZER_RING_COUNT + 1) { idx ->
        Color(zones[idx % zones.size].argb)
    }
}

@Composable
internal fun CoverVisualizerOverlay(
    isVisible: Boolean,
    isPlaying: Boolean,
    coverShape: Shape,
    coverColorSample: CoverColorSample?,
    onSampleFrame: (outBands: FloatArray, outWaveform: FloatArray, isPlaying: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = VayuThemeTokens.motion.reducedMotion
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember(lifecycleOwner) {
        mutableLongStateOf(
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) 1L else 0L,
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isResumed = if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) 1L else 0L
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val palette = remember(coverColorSample) { resolveVisualizerColors(coverColorSample) }
    val targetBands = remember { FloatArray(VISUALIZER_RING_COUNT) }
    val displayBands = remember { FloatArray(VISUALIZER_RING_COUNT) }
    val targetWave = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val displayWave = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    var frameTick by remember { mutableLongStateOf(0L) }

    val shouldAnimate = isVisible && isPlaying && isResumed == 1L && !reducedMotion

    LaunchedEffect(shouldAnimate) {
        if (!shouldAnimate) {
            targetBands.fill(0f)
            displayBands.fill(0f)
            targetWave.fill(0f)
            displayWave.fill(0f)
            frameTick++
            return@LaunchedEffect
        }
        var lastSampleNs = 0L
        while (true) {
            withFrameNanos { frameTimeNs ->
                if (lastSampleNs == 0L || frameTimeNs - lastSampleNs >= VISUALIZER_FRAME_INTERVAL_NS) {
                    lastSampleNs = frameTimeNs
                    onSampleFrame(targetBands, targetWave, true)
                    for (i in 0 until VISUALIZER_RING_COUNT) {
                        displayBands[i] += (targetBands[i] - displayBands[i]) * 0.55f
                    }
                    for (i in 0 until VISUALIZER_WAVE_POINTS) {
                        displayWave[i] += (targetWave[i] - displayWave[i]) * 0.6f
                    }
                    frameTick++
                }
            }
        }
    }

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .clip(coverShape)
            .drawWithCache {
                val ringStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                val waveStroke = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                val upperWavePath = Path()
                val lowerWavePath = Path()
                val edgeEnvelope = FloatArray(VISUALIZER_WAVE_POINTS) { i ->
                    val t = i.toFloat() / (VISUALIZER_WAVE_POINTS - 1).coerceAtLeast(1)
                    sin(PI * t).toFloat()
                }
                val waveColor = palette[VISUALIZER_RING_COUNT].copy(alpha = 0.90f)

                onDrawBehind {
                    // Read frameTick so Compose invalidates draw phase on each ~30fps step
                    val tick = frameTick
                    if (tick < 0L) return@onDrawBehind

                    val w = size.width
                    val h = size.height
                    val minDim = min(w, h)
                    if (minDim <= 0f) return@onDrawBehind

                    val center = Offset(w * 0.5f, h * 0.5f)
                    val maxRingAmp = minDim * 0.030f

                    for (i in 0 until VISUALIZER_RING_COUNT) {
                        val level = if (reducedMotion || !isPlaying) 0f else displayBands[i]
                        val radius = minDim * RingBaseFractions[i] + level * maxRingAmp
                        drawCircle(
                            color = palette[i].copy(alpha = RingAlphas[i]),
                            radius = radius,
                            center = center,
                            style = ringStroke,
                        )
                    }

                    val centerY = h * 0.5f
                    val maxWaveAmp = minDim * 0.14f
                    val stepX = w / (VISUALIZER_WAVE_POINTS - 1).coerceAtLeast(1)

                    upperWavePath.rewind()
                    lowerWavePath.rewind()
                    for (i in 0 until VISUALIZER_WAVE_POINTS) {
                        val x = i * stepX
                        val sample = if (reducedMotion || !isPlaying) 0f else displayWave[i]
                        val dy = sample * maxWaveAmp * edgeEnvelope[i]
                        val yUpper = centerY - dy
                        val yLower = centerY + dy
                        if (i == 0) {
                            upperWavePath.moveTo(x, yUpper)
                            lowerWavePath.moveTo(x, yLower)
                        } else {
                            upperWavePath.lineTo(x, yUpper)
                            lowerWavePath.lineTo(x, yLower)
                        }
                    }
                    drawPath(path = upperWavePath, color = waveColor, style = waveStroke)
                    drawPath(path = lowerWavePath, color = waveColor.copy(alpha = 0.55f), style = waveStroke)
                }
            },
    )
}
