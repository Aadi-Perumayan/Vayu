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
import androidx.compose.ui.graphics.lerp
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

private const val VISUALIZER_FRAME_INTERVAL_NS = CoverVisualizerMath.FRAME_INTERVAL_NS
private const val VISUALIZER_RING_COUNT = CoverVisualizerMath.RING_COUNT
private const val VISUALIZER_RAW_WAVE_POINTS = VisualizerAudioAnalyzer.WAVEFORM_POINTS
private const val VISUALIZER_WAVE_POINTS = CoverVisualizerMath.WAVE_POINT_COUNT

internal data class VisualizerResolvedPalette(
    val ringColors: List<Color>,
    val wavePrimaryColor: Color,
    val waveSecondaryColor: Color,
)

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

internal fun resolveVisualizerPalette(
    coverColorSample: CoverColorSample?,
): VisualizerResolvedPalette {
    val ringColors = resolveVisualizerColors(coverColorSample)
    if (coverColorSample == null || coverColorSample.isNeutral || coverColorSample.zoneColors.isEmpty()) {
        return VisualizerResolvedPalette(
            ringColors = ringColors,
            wavePrimaryColor = Color.White.copy(alpha = 0.90f),
            waveSecondaryColor = Color.White.copy(alpha = 0.55f),
        )
    }
    val zones = coverColorSample.zoneColors
    val primary = Color(zones[0].argb)
    val secondary = if (zones.size > 1) {
        Color(zones[1].argb)
    } else {
        lerp(primary, Color.White, 0.28f)
    }
    return VisualizerResolvedPalette(
        ringColors = ringColors,
        wavePrimaryColor = primary.copy(alpha = 0.90f),
        waveSecondaryColor = secondary.copy(alpha = 0.72f),
    )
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

    val palette = remember(coverColorSample) { resolveVisualizerPalette(coverColorSample) }
    val targetBands = remember { FloatArray(VISUALIZER_RING_COUNT) }
    val bassHistory = remember { CoverVisualizerMath.BassHistoryBuffer() }
    val rawWave = remember { FloatArray(VISUALIZER_RAW_WAVE_POINTS) }
    val targetWave = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val displayWave = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val waveScratch = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val ringRadiiScratch = remember { FloatArray(VISUALIZER_RING_COUNT) }
    val primaryWaveYs = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val secondaryWaveYs = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val phaseState = remember { FloatArray(2) } // [0] = primaryPhase, [1] = secondaryPhase
    val overallLevelState = remember { FloatArray(3) } // [0] = smoothedBass, [1] = overallLevel, [2] = activity
    var frameTick by remember { mutableLongStateOf(0L) }

    val targetActive = isVisible && isPlaying && isResumed == 1L && !reducedMotion

    LaunchedEffect(targetActive, reducedMotion) {
        if (reducedMotion) {
            targetBands.fill(0f)
            bassHistory.clear()
            rawWave.fill(0f)
            targetWave.fill(0f)
            displayWave.fill(0f)
            overallLevelState[0] = 0f
            overallLevelState[1] = 0f
            overallLevelState[2] = 0f
            frameTick++
            return@LaunchedEffect
        }
        if (CoverVisualizerMath.shouldStopVisualizerLoop(
                targetActive = targetActive,
                activity = overallLevelState[2],
                smoothedBass = overallLevelState[0],
                overallLevel = overallLevelState[1],
            )
        ) {
            targetBands.fill(0f)
            bassHistory.clear()
            rawWave.fill(0f)
            targetWave.fill(0f)
            displayWave.fill(0f)
            overallLevelState[0] = 0f
            overallLevelState[1] = 0f
            overallLevelState[2] = 0f
            frameTick++
            return@LaunchedEffect
        }
        var lastSampleNs = 0L
        val targetActivity = if (targetActive) 1f else 0f
        val defaultDtMs = 1000f / CoverVisualizerMath.TARGET_FPS.toFloat()
        while (true) {
            var shouldBreak = false
            withFrameNanos { frameTimeNs ->
                if (lastSampleNs == 0L || frameTimeNs - lastSampleNs >= VISUALIZER_FRAME_INTERVAL_NS) {
                    val dtMs = if (lastSampleNs == 0L) {
                        defaultDtMs
                    } else {
                        ((frameTimeNs - lastSampleNs) / 1_000_000f).coerceIn(1f, 100f)
                    }
                    lastSampleNs = frameTimeNs

                    val nextActivity = CoverVisualizerMath.stepActivity(
                        current = overallLevelState[2],
                        target = targetActivity,
                        dtMs = dtMs,
                    )
                    overallLevelState[2] = nextActivity

                    if (targetActive) {
                        onSampleFrame(targetBands, rawWave, true)
                    } else {
                        for (i in 0 until VISUALIZER_RING_COUNT) {
                            targetBands[i] *= CoverVisualizerMath.RELAX_SIGNAL_DECAY_FACTOR
                        }
                        for (i in 0 until VISUALIZER_RAW_WAVE_POINTS) {
                            rawWave[i] *= CoverVisualizerMath.RELAX_SIGNAL_DECAY_FACTOR
                        }
                    }

                    val shapedBass = CoverVisualizerMath.shapeBassLevel(targetBands)
                    val nextBass = CoverVisualizerMath.smoothBassLevel(overallLevelState[0], shapedBass)
                    overallLevelState[0] = nextBass
                    bassHistory.push(nextBass)

                    var bandSum = 0f
                    for (i in 0 until VISUALIZER_RING_COUNT) {
                        bandSum += targetBands[i]
                    }
                    val targetOverall = (bandSum / VISUALIZER_RING_COUNT.toFloat()).coerceIn(0f, 1f)
                    overallLevelState[1] += (targetOverall - overallLevelState[1]) * CoverVisualizerMath.WAVE_LEVEL_LERP_ALPHA

                    CoverVisualizerMath.decimateAndLowPassWaveform(
                        rawWaveform = rawWave,
                        outPoints = targetWave,
                        scratch = waveScratch,
                    )
                    for (i in 0 until VISUALIZER_WAVE_POINTS) {
                        displayWave[i] += (targetWave[i] - displayWave[i]) * CoverVisualizerMath.WAVE_SAMPLE_LERP_ALPHA
                    }

                    val speedFactor = (overallLevelState[1] * nextActivity).coerceIn(0f, 1f)
                    val phaseStep1 = CoverVisualizerMath.WAVE_PHASE_STEP_PRIMARY_BASE +
                        CoverVisualizerMath.WAVE_PHASE_STEP_PRIMARY_BOOST * speedFactor
                    val phaseStep2 = CoverVisualizerMath.WAVE_PHASE_STEP_SECONDARY_BASE +
                        CoverVisualizerMath.WAVE_PHASE_STEP_SECONDARY_BOOST * speedFactor
                    phaseState[0] = (phaseState[0] + phaseStep1) % (2f * PI.toFloat())
                    phaseState[1] = (phaseState[1] + phaseStep2) % (2f * PI.toFloat())

                    if (CoverVisualizerMath.shouldStopVisualizerLoop(
                            targetActive = targetActive,
                            activity = overallLevelState[2],
                            smoothedBass = overallLevelState[0],
                            overallLevel = overallLevelState[1],
                        )
                    ) {
                        targetBands.fill(0f)
                        bassHistory.clear()
                        rawWave.fill(0f)
                        targetWave.fill(0f)
                        displayWave.fill(0f)
                        overallLevelState[0] = 0f
                        overallLevelState[1] = 0f
                        overallLevelState[2] = 0f
                        shouldBreak = true
                    }
                    frameTick++
                }
            }
            if (shouldBreak) break
        }
    }

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .clip(coverShape)
            .drawWithCache {
                val ringStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                val waveStroke = Stroke(
                    width = 2.75.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                val primaryWavePath = Path()
                val secondaryWavePath = Path()
                val edgeEnvelope = FloatArray(VISUALIZER_WAVE_POINTS) { i ->
                    val t = i.toFloat() / (VISUALIZER_WAVE_POINTS - 1).coerceAtLeast(1)
                    CoverVisualizerMath.waveEdgeEnvelope(t)
                }

                onDrawBehind {
                    // Read frameTick so Compose invalidates draw phase on each ~30fps step
                    val tick = frameTick
                    if (tick < 0L) return@onDrawBehind

                    val w = size.width
                    val h = size.height
                    val minDim = min(w, h)
                    if (minDim <= 0f) return@onDrawBehind

                    val activity = if (reducedMotion) 0f else overallLevelState[2].coerceIn(0f, 1f)
                    val isRest = reducedMotion || activity <= 0f
                    val center = Offset(w * 0.5f, h * 0.5f)
                    CoverVisualizerMath.computeRingRadii(
                        minDim = minDim,
                        bassHistory = bassHistory,
                        isRest = isRest,
                        outRadii = ringRadiiScratch,
                        activity = activity,
                    )

                    for (i in 0 until VISUALIZER_RING_COUNT) {
                        val ringAlpha = CoverVisualizerMath.computeRingAlpha(
                            ringIndex = i,
                            bassHistory = bassHistory,
                            isRest = isRest,
                            activity = activity,
                        )
                        drawCircle(
                            color = palette.ringColors[i].copy(alpha = ringAlpha),
                            radius = ringRadiiScratch[i],
                            center = center,
                            style = ringStroke,
                        )
                    }

                    val centerY = h * 0.5f
                    val maxWaveAmp = h * 0.26f * activity
                    val stepX = w / (VISUALIZER_WAVE_POINTS - 1).coerceAtLeast(1)
                    val overallLevel = if (isRest) 0f else overallLevelState[1]
                    val phase1 = phaseState[0]
                    val phase2 = phaseState[1]

                    for (i in 0 until VISUALIZER_WAVE_POINTS) {
                        if (isRest) {
                            primaryWaveYs[i] = centerY
                            secondaryWaveYs[i] = centerY
                        } else {
                            val t = i.toFloat() / (VISUALIZER_WAVE_POINTS - 1).coerceAtLeast(1)
                            val sample = displayWave[i]
                            val env = edgeEnvelope[i]
                            val carrier1 = sin(t * 2f * PI.toFloat() * 1.75f + phase1)
                            val carrier2 = sin(t * 2f * PI.toFloat() * 2.35f + phase2)
                            val disp1 = (sample * 0.55f + overallLevel * 0.45f * carrier1) * maxWaveAmp * env
                            val disp2 = (-sample * 0.45f + overallLevel * 0.55f * carrier2) * (maxWaveAmp * 0.85f) * env
                            primaryWaveYs[i] = centerY - disp1
                            secondaryWaveYs[i] = centerY + disp2
                        }
                    }

                    buildSmoothWavePath(primaryWavePath, primaryWaveYs, stepX)
                    buildSmoothWavePath(secondaryWavePath, secondaryWaveYs, stepX)

                    drawPath(path = secondaryWavePath, color = palette.waveSecondaryColor, style = waveStroke)
                    drawPath(path = primaryWavePath, color = palette.wavePrimaryColor, style = waveStroke)
                }
            },
    )
}

private fun buildSmoothWavePath(
    path: Path,
    ys: FloatArray,
    stepX: Float,
) {
    path.rewind()
    val count = ys.size
    if (count == 0) return
    path.moveTo(0f, ys[0])
    if (count == 1) return
    for (i in 1 until count) {
        val prevX = (i - 1) * stepX
        val prevY = ys[i - 1]
        val currX = i * stepX
        val currY = ys[i]
        val midX = (prevX + currX) * 0.5f
        val midY = (prevY + currY) * 0.5f
        path.quadraticTo(prevX, prevY, midX, midY)
    }
    val lastX = (count - 1) * stepX
    path.lineTo(lastX, ys[count - 1])
}
