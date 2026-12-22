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
import androidx.compose.ui.graphics.Brush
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
import com.example.vayu.playback.VisualizerFeatures
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private const val VISUALIZER_FRAME_INTERVAL_NS = CoverVisualizerMath.FRAME_INTERVAL_NS
private const val VISUALIZER_RING_COUNT = CoverVisualizerMath.RING_COUNT
private const val VISUALIZER_RAW_WAVE_POINTS = VisualizerAudioAnalyzer.WAVEFORM_POINTS
private const val VISUALIZER_WAVE_POINTS = CoverVisualizerMath.WAVE_POINT_COUNT
private const val OUTER_RING_SEGMENTS = CoverVisualizerMath.OUTER_RING_DETAIL_SEGMENTS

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
    onSampleFeatures: ((outBands: FloatArray, outWaveform: FloatArray, outFeatures: FloatArray, isPlaying: Boolean, dtMs: Float, reducedMotion: Boolean) -> Unit)? = null,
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
    val featureValues = remember { FloatArray(VisualizerFeatures.FEATURE_COUNT) }
    val bassHistory = remember { CoverVisualizerMath.BassHistoryBuffer() }
    val ringPulsePool = remember { CoverVisualizerMath.RingPulsePool() }
    val rawWave = remember { FloatArray(VISUALIZER_RAW_WAVE_POINTS) }
    val targetWave = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val displayWave = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val waveScratch = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val ringRadiiScratch = remember { FloatArray(VISUALIZER_RING_COUNT) }
    val primaryWaveYs = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val secondaryWaveYs = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val primaryDisp = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val secondaryDisp = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val primaryGhostDisp = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val secondaryGhostDisp = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val primaryGhostYs = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val secondaryGhostYs = remember { FloatArray(VISUALIZER_WAVE_POINTS) }
    val phaseState = remember { FloatArray(3) } // [0] = primaryPhase, [1] = secondaryPhase, [2] = trebleRipplePhase
    val overallLevelState = remember { FloatArray(4) } // [0] = smoothedKick, [1] = overallMidsLevel, [2] = activity, [3] = prevKickOnset
    val lastDtMsState = remember { FloatArray(1) { 1000f / CoverVisualizerMath.TARGET_FPS.toFloat() } }
    val lastGhostTickState = remember { LongArray(1) { -1L } }
    var frameTick by remember { mutableLongStateOf(0L) }

    // Under Reduce motion, keep reacting calmly while visible & playing (no pulses, bursts, or ghosts).
    val targetActive = isVisible && isPlaying && isResumed == 1L

    LaunchedEffect(targetActive, reducedMotion) {
        if (reducedMotion) {
            ringPulsePool.clear()
            primaryGhostDisp.fill(0f)
            secondaryGhostDisp.fill(0f)
            overallLevelState[3] = 0f
        }
        val maxGhostInit = maxAbs(primaryGhostDisp, secondaryGhostDisp)
        if (CoverVisualizerMath.shouldStopVisualizerLoop(
                targetActive = targetActive,
                activity = overallLevelState[2],
                smoothedBass = overallLevelState[0],
                overallLevel = overallLevelState[1],
                hasLivePulses = ringPulsePool.hasLivePulses(),
                maxGhostDisp = maxGhostInit,
            )
        ) {
            targetBands.fill(0f)
            featureValues.fill(0f)
            bassHistory.clear()
            ringPulsePool.clear()
            rawWave.fill(0f)
            targetWave.fill(0f)
            displayWave.fill(0f)
            primaryDisp.fill(0f)
            secondaryDisp.fill(0f)
            primaryGhostDisp.fill(0f)
            secondaryGhostDisp.fill(0f)
            overallLevelState[0] = 0f
            overallLevelState[1] = 0f
            overallLevelState[2] = 0f
            overallLevelState[3] = 0f
            frameTick++
            return@LaunchedEffect
        }
        var lastSampleNs = 0L
        val targetActivity = if (targetActive) 1f else 0f
        val defaultDtMs = 1000f / CoverVisualizerMath.TARGET_FPS.toFloat()
        val waveLevelAlpha = if (reducedMotion) {
            CoverVisualizerMath.REDUCED_WAVE_LEVEL_LERP_ALPHA
        } else {
            CoverVisualizerMath.WAVE_LEVEL_LERP_ALPHA
        }
        val waveSampleAlpha = if (reducedMotion) {
            CoverVisualizerMath.REDUCED_WAVE_SAMPLE_LERP_ALPHA
        } else {
            CoverVisualizerMath.WAVE_SAMPLE_LERP_ALPHA
        }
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
                    lastDtMsState[0] = dtMs

                    val nextActivity = CoverVisualizerMath.stepActivity(
                        current = overallLevelState[2],
                        target = targetActivity,
                        dtMs = dtMs,
                    )
                    overallLevelState[2] = nextActivity

                    if (targetActive) {
                        if (onSampleFeatures != null) {
                            onSampleFeatures(targetBands, rawWave, featureValues, true, dtMs, reducedMotion)
                        } else {
                            onSampleFrame(targetBands, rawWave, true)
                            fallbackFeaturesFromBands(targetBands, featureValues, reducedMotion)
                        }
                    } else {
                        for (i in 0 until VISUALIZER_RING_COUNT) {
                            targetBands[i] *= CoverVisualizerMath.RELAX_SIGNAL_DECAY_FACTOR
                        }
                        for (i in 0 until VisualizerFeatures.FEATURE_COUNT) {
                            featureValues[i] *= CoverVisualizerMath.RELAX_SIGNAL_DECAY_FACTOR
                        }
                        for (i in 0 until VISUALIZER_RAW_WAVE_POINTS) {
                            rawWave[i] *= CoverVisualizerMath.RELAX_SIGNAL_DECAY_FACTOR
                        }
                    }

                    val kickFeature = if (onSampleFeatures != null) {
                        featureValues[VisualizerFeatures.INDEX_KICK]
                    } else {
                        CoverVisualizerMath.shapeBassLevel(targetBands)
                    }
                    val nextKick = CoverVisualizerMath.smoothBassLevel(
                        current = overallLevelState[0],
                        target = kickFeature,
                        reducedMotion = reducedMotion,
                    )
                    overallLevelState[0] = nextKick
                    bassHistory.push(nextKick)

                    // Trigger ring pulses on kickOnset rising edge (disabled under Reduce motion)
                    val kickOnsetVal = if (reducedMotion || !targetActive) {
                        0f
                    } else {
                        featureValues[VisualizerFeatures.INDEX_KICK_ONSET]
                    }
                    val prevKickOnset = overallLevelState[3]
                    if (!reducedMotion &&
                        targetActive &&
                        kickOnsetVal >= CoverVisualizerMath.KICK_ONSET_TRIGGER_THRESHOLD &&
                        prevKickOnset < CoverVisualizerMath.KICK_ONSET_TRIGGER_THRESHOLD
                    ) {
                        ringPulsePool.emit(kickOnsetVal)
                    }
                    overallLevelState[3] = kickOnsetVal
                    if (!reducedMotion) {
                        ringPulsePool.step(dtMs)
                    } else {
                        ringPulsePool.clear()
                    }

                    val targetMids = featureValues[VisualizerFeatures.INDEX_MIDS].coerceIn(0f, 1f)
                    overallLevelState[1] += (targetMids - overallLevelState[1]) * waveLevelAlpha

                    CoverVisualizerMath.decimateAndLowPassWaveform(
                        rawWaveform = rawWave,
                        outPoints = targetWave,
                        scratch = waveScratch,
                    )
                    for (i in 0 until VISUALIZER_WAVE_POINTS) {
                        displayWave[i] += (targetWave[i] - displayWave[i]) * waveSampleAlpha
                    }

                    val ampScale = if (reducedMotion) CoverVisualizerMath.REDUCED_MOTION_AMPLITUDE else 1f
                    val speedFactor = (overallLevelState[1] * nextActivity * ampScale).coerceIn(0f, 1f)
                    val phaseStep1 = (
                        CoverVisualizerMath.WAVE_PHASE_STEP_PRIMARY_BASE +
                            CoverVisualizerMath.WAVE_PHASE_STEP_PRIMARY_BOOST * speedFactor
                        ) * if (reducedMotion) 0.5f else 1f
                    val phaseStep2 = (
                        CoverVisualizerMath.WAVE_PHASE_STEP_SECONDARY_BASE +
                            CoverVisualizerMath.WAVE_PHASE_STEP_SECONDARY_BOOST * speedFactor
                        ) * if (reducedMotion) 0.5f else 1f
                    val trebleVal = featureValues[VisualizerFeatures.INDEX_TREBLE].coerceIn(0f, 1f)
                    val phaseStepTreble = (0.12f + 0.16f * trebleVal) * if (reducedMotion) 0.4f else 1f
                    val twoPi = 2f * PI.toFloat()
                    phaseState[0] = (phaseState[0] + phaseStep1) % twoPi
                    phaseState[1] = (phaseState[1] + phaseStep2) % twoPi
                    phaseState[2] = (phaseState[2] + phaseStepTreble) % twoPi

                    val maxGhost = maxAbs(primaryGhostDisp, secondaryGhostDisp)
                    if (CoverVisualizerMath.shouldStopVisualizerLoop(
                            targetActive = targetActive,
                            activity = overallLevelState[2],
                            smoothedBass = overallLevelState[0],
                            overallLevel = overallLevelState[1],
                            hasLivePulses = ringPulsePool.hasLivePulses(),
                            maxGhostDisp = maxGhost,
                        )
                    ) {
                        targetBands.fill(0f)
                        featureValues.fill(0f)
                        bassHistory.clear()
                        ringPulsePool.clear()
                        rawWave.fill(0f)
                        targetWave.fill(0f)
                        displayWave.fill(0f)
                        primaryDisp.fill(0f)
                        secondaryDisp.fill(0f)
                        primaryGhostDisp.fill(0f)
                        secondaryGhostDisp.fill(0f)
                        overallLevelState[0] = 0f
                        overallLevelState[1] = 0f
                        overallLevelState[2] = 0f
                        overallLevelState[3] = 0f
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
                val ringStrokeWidthPx = CoverVisualizerMath.RING_STROKE_WIDTH_DP.dp.toPx()
                val ringStroke = Stroke(
                    width = ringStrokeWidthPx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                val pulseStrokeSteps = CoverVisualizerMath.RING_PULSE_STROKE_STEPS
                val pulseMinWidthPx = ringStrokeWidthPx * CoverVisualizerMath.RING_PULSE_MIN_WIDTH_FRACTION
                val pulseStrokes = Array(pulseStrokeSteps) { idx ->
                    val frac = idx.toFloat() / (pulseStrokeSteps - 1).coerceAtLeast(1)
                    Stroke(
                        width = pulseMinWidthPx + (ringStrokeWidthPx - pulseMinWidthPx) * frac,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    )
                }
                val waveStroke = Stroke(
                    width = 2.75.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                val primaryWavePath = Path()
                val secondaryWavePath = Path()
                val trailPath = Path()
                val outerRingPath = Path()
                val cacheCenterY = size.height * 0.5f
                val maxTrailSpanPx = (size.height * CoverVisualizerMath.MAX_WAVE_AMP_HEIGHT_FRACTION).coerceAtLeast(1f)
                val primaryTrailBrush = Brush.verticalGradient(
                    0.0f to palette.wavePrimaryColor.copy(alpha = CoverVisualizerMath.GHOST_TRAIL_ALPHA),
                    0.5f to palette.wavePrimaryColor.copy(alpha = 0f),
                    1.0f to palette.wavePrimaryColor.copy(alpha = CoverVisualizerMath.GHOST_TRAIL_ALPHA),
                    startY = cacheCenterY - maxTrailSpanPx,
                    endY = cacheCenterY + maxTrailSpanPx,
                )
                val secondaryTrailBrush = Brush.verticalGradient(
                    0.0f to palette.waveSecondaryColor.copy(alpha = CoverVisualizerMath.GHOST_TRAIL_ALPHA),
                    0.5f to palette.waveSecondaryColor.copy(alpha = 0f),
                    1.0f to palette.waveSecondaryColor.copy(alpha = CoverVisualizerMath.GHOST_TRAIL_ALPHA),
                    startY = cacheCenterY - maxTrailSpanPx,
                    endY = cacheCenterY + maxTrailSpanPx,
                )
                val edgeEnvelope = FloatArray(VISUALIZER_WAVE_POINTS) { i ->
                    val t = i.toFloat() / (VISUALIZER_WAVE_POINTS - 1).coerceAtLeast(1)
                    CoverVisualizerMath.waveEdgeEnvelope(t)
                }
                val outerCos = FloatArray(OUTER_RING_SEGMENTS) { s ->
                    cos((2.0 * PI * s) / OUTER_RING_SEGMENTS).toFloat()
                }
                val outerSin = FloatArray(OUTER_RING_SEGMENTS) { s ->
                    sin((2.0 * PI * s) / OUTER_RING_SEGMENTS).toFloat()
                }

                onDrawBehind {
                    // Read frameTick so Compose invalidates draw phase on each frame step
                    val tick = frameTick
                    if (tick < 0L) return@onDrawBehind

                    val w = size.width
                    val h = size.height
                    val minDim = min(w, h)
                    if (minDim <= 0f) return@onDrawBehind

                    val activity = overallLevelState[2].coerceIn(0f, 1f)
                    val isRest = activity <= 0f
                    val ampScale = if (reducedMotion) CoverVisualizerMath.REDUCED_MOTION_AMPLITUDE else 1f
                    val loudness = if (isRest) 0f else featureValues[VisualizerFeatures.INDEX_LOUDNESS].coerceIn(0f, 1f)
                    val loudnessScale = CoverVisualizerMath.computeLoudnessScale(loudness)
                    val treble = if (isRest) 0f else featureValues[VisualizerFeatures.INDEX_TREBLE].coerceIn(0f, 1f)
                    val onsetBurst = if (isRest || reducedMotion) 0f else featureValues[VisualizerFeatures.INDEX_ONSET].coerceIn(0f, 1f)
                    val brightness = if (isRest) 0f else featureValues[VisualizerFeatures.INDEX_BRIGHTNESS].coerceIn(0f, 1f)

                    val center = Offset(w * 0.5f, h * 0.5f)
                    val maxRadius = (minDim * CoverVisualizerMath.MAX_RING_RADIUS_FRACTION - ringStrokeWidthPx * 0.5f)
                        .coerceAtLeast(0f)
                    CoverVisualizerMath.computeRingRadii(
                        minDim = minDim,
                        bassHistory = bassHistory,
                        isRest = isRest,
                        outRadii = ringRadiiScratch,
                        activity = activity,
                        loudnessScale = loudnessScale,
                        amplitudeScale = ampScale,
                        outerOnsetFlick = onsetBurst,
                        strokeWidthPx = ringStrokeWidthPx,
                    )

                    // Draw expanding kickOnset ring pulses (disabled under Reduce motion)
                    if (!reducedMotion) {
                        val pulseStartR = minDim * CoverVisualizerMath.RING_PULSE_START_FRACTION
                        val pulseEndR = (minDim * CoverVisualizerMath.RING_PULSE_END_FRACTION)
                            .coerceAtMost(maxRadius)
                        val pulseColorBase = palette.ringColors[0]
                        for (p in 0 until ringPulsePool.capacity) {
                            if (!ringPulsePool.isActive(p)) continue
                            val progress = ringPulsePool.getProgress(p)
                            val strength = ringPulsePool.getStrength(p)
                            val eased = 1f - (1f - progress) * (1f - progress)
                            val radius = (pulseStartR + (pulseEndR - pulseStartR) * eased)
                                .coerceAtMost(maxRadius)
                            val fadeAlpha = ((1f - progress) * (1f - progress) * CoverVisualizerMath.RING_PULSE_ALPHA_BASE * strength)
                                .coerceIn(0f, 1f)
                            if (fadeAlpha > 0.01f) {
                                val strokeIdx = ((1f - progress) * (pulseStrokes.size - 1)).toInt()
                                    .coerceIn(0, pulseStrokes.lastIndex)
                                drawCircle(
                                    color = pulseColorBase.copy(alpha = fadeAlpha),
                                    radius = radius,
                                    center = center,
                                    style = pulseStrokes[strokeIdx],
                                )
                            }
                        }
                    }

                    // Draw 5 concentric rings; outer ring picks up treble ripple detail when active
                    val ripplePhase = phaseState[2]
                    for (i in 0 until VISUALIZER_RING_COUNT) {
                        val ringAlpha = CoverVisualizerMath.computeRingAlpha(
                            ringIndex = i,
                            bassHistory = bassHistory,
                            isRest = isRest,
                            activity = activity * ampScale,
                        )
                        val isOuterWithDetail = i == VISUALIZER_RING_COUNT - 1 && !isRest && treble > 0.02f
                        if (isOuterWithDetail) {
                            val rippleAmp = minDim * CoverVisualizerMath.OUTER_RING_TREBLE_RIPPLE_FRACTION *
                                treble * activity * ampScale * (1f + 0.6f * brightness)
                            buildDetailRingPath(
                                path = outerRingPath,
                                centerX = center.x,
                                centerY = center.y,
                                baseRadius = ringRadiiScratch[i],
                                maxRadius = maxRadius,
                                rippleAmp = rippleAmp,
                                ripplePhase = ripplePhase,
                                brightness = brightness,
                                cosTable = outerCos,
                                sinTable = outerSin,
                            )
                            drawPath(
                                path = outerRingPath,
                                color = palette.ringColors[i].copy(alpha = ringAlpha),
                                style = ringStroke,
                            )
                        } else {
                            drawCircle(
                                color = palette.ringColors[i].copy(alpha = ringAlpha),
                                radius = ringRadiiScratch[i],
                                center = center,
                                style = ringStroke,
                            )
                        }
                    }

                    val centerY = h * 0.5f
                    val boundedScale = (loudnessScale * ampScale).coerceIn(0f, 1.15f)
                    val maxWaveAmp = (h * 0.24f * activity * boundedScale)
                        .coerceAtMost(h * CoverVisualizerMath.MAX_WAVE_AMP_HEIGHT_FRACTION)
                    val stepX = w / (VISUALIZER_WAVE_POINTS - 1).coerceAtLeast(1)
                    val midsLevel = if (isRest) 0f else overallLevelState[1].coerceIn(0f, 1f)
                    val phase1 = phaseState[0]
                    val phase2 = phaseState[1]
                    val peakSharpness = 1f - 0.35f * brightness

                    for (i in 0 until VISUALIZER_WAVE_POINTS) {
                        if (isRest) {
                            primaryDisp[i] = 0f
                            secondaryDisp[i] = 0f
                            primaryWaveYs[i] = centerY
                            secondaryWaveYs[i] = centerY
                        } else {
                            val t = i.toFloat() / (VISUALIZER_WAVE_POINTS - 1).coerceAtLeast(1)
                            val sample = displayWave[i]
                            val env = edgeEnvelope[i]
                            val carrier1 = sin(t * 2f * PI.toFloat() * 1.75f + phase1)
                            val carrier2 = sin(t * 2f * PI.toFloat() * 2.35f + phase2)
                            // Fine treble ripples along waves scaled by treble + brightness
                            val rippleFreq = 7.5f + 5.5f * brightness
                            val ripple1 = sin(t * 2f * PI.toFloat() * rippleFreq + ripplePhase) * treble * (0.16f + 0.14f * brightness)
                            val ripple2 = sin(t * 2f * PI.toFloat() * (rippleFreq + 2f) - ripplePhase * 1.2f) * treble * (0.14f + 0.12f * brightness)
                            // Short onset burst spiking wave peaks outward (damped for horizontal lines only)
                            val burst = onsetBurst * CoverVisualizerMath.HORIZONTAL_KICK_GAIN *
                                0.34f * (0.5f + 0.5f * abs(carrier1))

                            val raw1 = sample * 0.50f + midsLevel * 0.50f * carrier1 + ripple1
                            val raw2 = -sample * 0.42f + midsLevel * 0.58f * carrier2 + ripple2
                            val shaped1 = shapeWaveSample(raw1, peakSharpness)
                            val shaped2 = shapeWaveSample(raw2, peakSharpness)
                            val kneed1 = CoverVisualizerMath.applyHorizontalSoftKnee(
                                shaped1 + if (shaped1 >= 0f) burst else -burst,
                            )
                            val kneed2 = CoverVisualizerMath.applyHorizontalSoftKnee(
                                shaped2 + if (shaped2 >= 0f) burst * 0.8f else -burst * 0.8f,
                            )

                            val maxDispPx = h * CoverVisualizerMath.MAX_WAVE_AMP_HEIGHT_FRACTION
                            val targetD1 = (kneed1 * maxWaveAmp * env)
                                .coerceIn(-maxDispPx, maxDispPx)
                            val targetD2 = (kneed2 * (maxWaveAmp * 0.85f) * env)
                                .coerceIn(-maxDispPx, maxDispPx)

                            val d1 = CoverVisualizerMath.smoothHorizontalDisp(primaryDisp[i], targetD1, reducedMotion)
                            val d2 = CoverVisualizerMath.smoothHorizontalDisp(secondaryDisp[i], targetD2, reducedMotion)

                            primaryDisp[i] = d1
                            secondaryDisp[i] = d2
                            primaryWaveYs[i] = centerY - d1
                            secondaryWaveYs[i] = centerY + d2
                        }
                    }

                    // Soft filled trail bands between wave/trail curve and rest (disabled under Reduce motion)
                    if (!reducedMotion) {
                        if (lastGhostTickState[0] != tick) {
                            lastGhostTickState[0] = tick
                            val dtMs = lastDtMsState[0]
                            CoverVisualizerMath.updateGhostWave(primaryGhostDisp, primaryDisp, dtMs)
                            CoverVisualizerMath.updateGhostWave(secondaryGhostDisp, secondaryDisp, dtMs)
                        }
                        var maxPrimaryBand = 0f
                        var maxSecondaryBand = 0f
                        for (i in 0 until VISUALIZER_WAVE_POINTS) {
                            val pTrail = primaryGhostDisp[i]
                            val sTrail = secondaryGhostDisp[i]
                            val absP = abs(pTrail)
                            val absS = abs(sTrail)
                            if (absP > maxPrimaryBand) maxPrimaryBand = absP
                            if (absS > maxSecondaryBand) maxSecondaryBand = absS
                            primaryGhostYs[i] = centerY - pTrail
                            secondaryGhostYs[i] = centerY + sTrail
                        }
                        if (maxSecondaryBand >= CoverVisualizerMath.TRAIL_MIN_BAND_PX) {
                            buildTrailBandPath(trailPath, secondaryGhostYs, stepX, brightness, centerY)
                            drawPath(path = trailPath, brush = secondaryTrailBrush)
                        }
                        if (maxPrimaryBand >= CoverVisualizerMath.TRAIL_MIN_BAND_PX) {
                            buildTrailBandPath(trailPath, primaryGhostYs, stepX, brightness, centerY)
                            drawPath(path = trailPath, brush = primaryTrailBrush)
                        }
                    }

                    buildBlendedWavePath(primaryWavePath, primaryWaveYs, stepX, brightness)
                    buildBlendedWavePath(secondaryWavePath, secondaryWaveYs, stepX, brightness)

                    drawPath(path = secondaryWavePath, color = palette.waveSecondaryColor, style = waveStroke)
                    drawPath(path = primaryWavePath, color = palette.wavePrimaryColor, style = waveStroke)
                }
            },
    )
}

/** Smooth-to-sharp shaping controlled by brightness (0 = rounded sine, 1 = sharper peaks). */
private fun shapeWaveSample(value: Float, exponent: Float): Float {
    val a = abs(value)
    if (a < 1e-4f) return 0f
    val shaped = a.coerceAtMost(1.2f).pow(exponent)
    return if (value >= 0f) shaped else -shaped
}

/**
 * Builds a horizontal wave path blending continuously between smooth quadratic curves
 * (brightness = 0) and sharper peak segments (brightness = 1). Zero allocation.
 */
private fun buildBlendedWavePath(
    path: Path,
    ys: FloatArray,
    stepX: Float,
    brightness: Float,
) {
    path.rewind()
    val count = ys.size
    if (count == 0) return
    path.moveTo(0f, ys[0])
    if (count == 1) return
    val sharpness = brightness.coerceIn(0f, 1f)
    for (i in 1 until count) {
        val prevX = (i - 1) * stepX
        val prevY = ys[i - 1]
        val currX = i * stepX
        val currY = ys[i]
        if (sharpness >= 0.92f) {
            path.lineTo(currX, currY)
        } else {
            val midX = (prevX + currX) * 0.5f
            val midY = (prevY + currY) * 0.5f
            val endX = midX + (currX - midX) * sharpness
            val endY = midY + (currY - midY) * sharpness
            path.quadraticTo(prevX, prevY, endX, endY)
        }
    }
    val lastX = (count - 1) * stepX
    path.lineTo(lastX, ys[count - 1])
}

/**
 * Builds a closed filled trail band between the wave/trail curve and [restY], following the
 * same horizontal curve blend as [buildBlendedWavePath]. Zero allocation.
 */
private fun buildTrailBandPath(
    path: Path,
    ys: FloatArray,
    stepX: Float,
    brightness: Float,
    restY: Float,
) {
    path.rewind()
    val count = ys.size
    if (count < 2) return
    path.moveTo(0f, ys[0])
    val sharpness = brightness.coerceIn(0f, 1f)
    for (i in 1 until count) {
        val prevX = (i - 1) * stepX
        val prevY = ys[i - 1]
        val currX = i * stepX
        val currY = ys[i]
        if (sharpness >= 0.92f) {
            path.lineTo(currX, currY)
        } else {
            val midX = (prevX + currX) * 0.5f
            val midY = (prevY + currY) * 0.5f
            val endX = midX + (currX - midX) * sharpness
            val endY = midY + (currY - midY) * sharpness
            path.quadraticTo(prevX, prevY, endX, endY)
        }
    }
    val lastX = (count - 1) * stepX
    path.lineTo(lastX, ys[count - 1])
    path.lineTo(lastX, restY)
    path.lineTo(0f, restY)
    path.close()
}

/** Builds a closed outer ring with subtle treble ripples scaled by brightness. Zero allocation. */
private fun buildDetailRingPath(
    path: Path,
    centerX: Float,
    centerY: Float,
    baseRadius: Float,
    maxRadius: Float,
    rippleAmp: Float,
    ripplePhase: Float,
    brightness: Float,
    cosTable: FloatArray,
    sinTable: FloatArray,
) {
    path.rewind()
    val segments = cosTable.size
    if (segments == 0) return
    val harmonic = if (brightness > 0.5f) 16f else 12f
    for (s in 0 until segments) {
        val angle = (2f * PI.toFloat() * s) / segments.toFloat()
        val ripple = sin(angle * harmonic + ripplePhase) * rippleAmp
        val r = (baseRadius + ripple).coerceIn(0f, maxRadius)
        val x = centerX + cosTable[s] * r
        val y = centerY + sinTable[s] * r
        if (s == 0) {
            path.moveTo(x, y)
        } else {
            path.lineTo(x, y)
        }
    }
    path.close()
}

private fun fallbackFeaturesFromBands(
    bands: FloatArray,
    outFeatures: FloatArray,
    reducedMotion: Boolean,
) {
    if (outFeatures.size < VisualizerFeatures.FEATURE_COUNT) return
    val b0 = if (bands.isNotEmpty()) bands[0].coerceIn(0f, 1f) else 0f
    val b1 = if (bands.size > 1) bands[1].coerceIn(0f, 1f) else 0f
    val b2 = if (bands.size > 2) bands[2].coerceIn(0f, 1f) else 0f
    val b3 = if (bands.size > 3) bands[3].coerceIn(0f, 1f) else 0f
    val b4 = if (bands.size > 4) bands[4].coerceIn(0f, 1f) else 0f
    outFeatures[VisualizerFeatures.INDEX_KICK] = CoverVisualizerMath.shapeBassLevel(bands)
    outFeatures[VisualizerFeatures.INDEX_MIDS] = ((b1 + b2 + b3) / 3f).coerceIn(0f, 1f)
    outFeatures[VisualizerFeatures.INDEX_TREBLE] = ((b3 * 0.4f + b4 * 0.6f)).coerceIn(0f, 1f)
    outFeatures[VisualizerFeatures.INDEX_ONSET] = 0f
    outFeatures[VisualizerFeatures.INDEX_KICK_ONSET] = 0f
    outFeatures[VisualizerFeatures.INDEX_BRIGHTNESS] = ((b4 + b3 * 0.5f) / 1.5f).coerceIn(0f, 1f)
    outFeatures[VisualizerFeatures.INDEX_LOUDNESS] = ((b0 + b1 + b2 + b3 + b4) / 5f).coerceIn(0f, 1f)
    if (reducedMotion) {
        outFeatures[VisualizerFeatures.INDEX_ONSET] = 0f
        outFeatures[VisualizerFeatures.INDEX_KICK_ONSET] = 0f
    }
}

private fun maxAbs(a: FloatArray, b: FloatArray): Float {
    var m = 0f
    for (i in a.indices) {
        val v = abs(a[i])
        if (v > m) m = v
    }
    for (i in b.indices) {
        val v = abs(b[i])
        if (v > m) m = v
    }
    return m
}
