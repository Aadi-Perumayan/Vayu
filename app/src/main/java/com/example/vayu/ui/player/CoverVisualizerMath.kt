package com.example.vayu.ui.player

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal object CoverVisualizerMath {

    const val TARGET_FPS = 60
    const val FRAME_INTERVAL_NS = 16_666_667L // ~60 fps
    const val RING_COUNT = 5
    const val WAVE_POINT_COUNT = 48
    const val BASS_HISTORY_CAPACITY = 16
    const val RING_DELAY_FRAMES = 1 // ~16.7 ms per ring at 60 fps so outer rings clear before next kick

    const val BASS_PRE_GAIN = 1.45f
    const val BASS_ATTACK_ALPHA = 0.88f
    const val BASS_RELEASE_ALPHA = 0.34f
    const val WAVE_LEVEL_LERP_ALPHA = 0.55f
    const val WAVE_SAMPLE_LERP_ALPHA = 0.58f
    const val WAVE_PHASE_STEP_PRIMARY_BASE = 0.065f
    const val WAVE_PHASE_STEP_PRIMARY_BOOST = 0.085f
    const val WAVE_PHASE_STEP_SECONDARY_BASE = -0.090f
    const val WAVE_PHASE_STEP_SECONDARY_BOOST = -0.110f

    const val ACTIVITY_EASE_IN_TAU_MS = 90f // ~400 ms to reach 1
    const val ACTIVITY_RELAX_TAU_MS = 180f // ~800 ms to reach 0
    const val ACTIVITY_REST_EPSILON = 0.002f
    const val RELAX_SIGNAL_DECAY_FACTOR = 0.85f
    const val RING_ALPHA_BOOST = 0.16f

    val RING_BASE_FRACTIONS = floatArrayOf(0.14f, 0.21f, 0.28f, 0.35f, 0.42f)
    val RING_AMP_FRACTIONS = floatArrayOf(0.060f, 0.052f, 0.044f, 0.036f, 0.028f)
    val RING_ALPHAS = floatArrayOf(0.86f, 0.70f, 0.56f, 0.42f, 0.30f)

    private const val MIN_RING_GAP_FRACTION = 0.012f

    /**
     * Combines the lowest band with a small share of the second band, applies pre-gain,
     * and applies a gentle sqrt curve so quiet and moderate bass still move visibly.
     */
    fun shapeBassLevel(bands: FloatArray): Float {
        if (bands.isEmpty()) return 0f
        val b0 = bands[0].coerceIn(0f, 1f)
        val b1 = if (bands.size > 1) bands[1].coerceIn(0f, 1f) else 0f
        val combined = ((0.85f * b0 + 0.15f * b1) * BASS_PRE_GAIN).coerceIn(0f, 1f)
        return sqrt(combined)
    }

    /**
     * Exponentially eases [current] activity (0..1) toward [target] (0 or 1) over [dtMs].
     * Ease-in completes in ~400 ms; relax-to-rest completes in ~800 ms without overshoot.
     */
    fun stepActivity(current: Float, target: Float, dtMs: Float): Float {
        val clampedCurrent = current.coerceIn(0f, 1f)
        val clampedTarget = target.coerceIn(0f, 1f)
        if (dtMs <= 0f) return clampedCurrent
        val tauMs = if (clampedTarget > clampedCurrent) ACTIVITY_EASE_IN_TAU_MS else ACTIVITY_RELAX_TAU_MS
        val alpha = (1f - exp((-dtMs / tauMs).toDouble()).toFloat()).coerceIn(0f, 1f)
        val next = clampedCurrent + (clampedTarget - clampedCurrent) * alpha
        return if (abs(clampedTarget - next) <= ACTIVITY_REST_EPSILON) {
            clampedTarget
        } else {
            next.coerceIn(0f, 1f)
        }
    }

    /**
     * Returns true once the visualizer is inactive and all smoothed levels + activity
     * have settled within [ACTIVITY_REST_EPSILON] of rest, so the frame loop can stop.
     */
    fun shouldStopVisualizerLoop(
        targetActive: Boolean,
        activity: Float,
        smoothedBass: Float,
        overallLevel: Float,
    ): Boolean {
        if (targetActive) return false
        return activity <= ACTIVITY_REST_EPSILON &&
            smoothedBass <= ACTIVITY_REST_EPSILON &&
            overallLevel <= ACTIVITY_REST_EPSILON
    }

    /**
     * Fast-attack, slower-release smoothing for bass level.
     */
    fun smoothBassLevel(current: Float, target: Float): Float {
        val alpha = if (target > current) BASS_ATTACK_ALPHA else BASS_RELEASE_ALPHA
        return (current + (target - current) * alpha).coerceIn(0f, 1f)
    }

    /**
     * Fixed-size ring buffer for recent bass levels so outer rings ripple outward
     * with ~60 ms delay per ring without per-frame allocations.
     */
    class BassHistoryBuffer(
        val capacity: Int = BASS_HISTORY_CAPACITY,
    ) {
        private val buffer = FloatArray(capacity)
        private var writeCursor = 0

        fun push(value: Float) {
            writeCursor = (writeCursor + 1) % capacity
            buffer[writeCursor] = value.coerceIn(0f, 1f)
        }

        fun getDelayed(delayFrames: Int): Float {
            val clampedDelay = delayFrames.coerceIn(0, capacity - 1)
            val idx = (writeCursor - clampedDelay + capacity) % capacity
            return buffer[idx]
        }

        fun clear() {
            buffer.fill(0f)
            writeCursor = 0
        }
    }

    /**
     * Computes the 5 ring radii from rest fractions, delayed bass levels scaled by [activity],
     * and amplitudes, guaranteeing strict ordering: outRadii[i] < outRadii[i + 1].
     */
    fun computeRingRadii(
        minDim: Float,
        bassHistory: BassHistoryBuffer,
        isRest: Boolean,
        outRadii: FloatArray,
        activity: Float = 1f,
    ) {
        val count = min(RING_COUNT, outRadii.size)
        if (minDim <= 0f || count <= 0) {
            outRadii.fill(0f)
            return
        }
        val clampedActivity = if (isRest) 0f else activity.coerceIn(0f, 1f)
        for (i in 0 until count) {
            val delayedBass = if (clampedActivity <= 0f) {
                0f
            } else {
                bassHistory.getDelayed(i * RING_DELAY_FRAMES) * clampedActivity
            }
            outRadii[i] = minDim * RING_BASE_FRACTIONS[i] + delayedBass * (minDim * RING_AMP_FRACTIONS[i])
        }
        val minGap = minDim * MIN_RING_GAP_FRACTION
        for (i in 0 until count - 1) {
            if (outRadii[i + 1] < outRadii[i] + minGap) {
                outRadii[i + 1] = outRadii[i] + minGap
            }
        }
    }

    /**
     * Computes ring alpha with a subtle boost from delayed bass scaled by [activity].
     */
    fun computeRingAlpha(
        ringIndex: Int,
        bassHistory: BassHistoryBuffer,
        isRest: Boolean,
        activity: Float,
    ): Float {
        val base = RING_ALPHAS[ringIndex.coerceIn(0, RING_ALPHAS.lastIndex)]
        if (isRest || activity <= 0f) return base
        val delayedBass = bassHistory.getDelayed(ringIndex * RING_DELAY_FRAMES)
        return (base + RING_ALPHA_BOOST * delayedBass * activity.coerceIn(0f, 1f)).coerceIn(0f, 1f)
    }

    /**
     * Tapered horizontal wave envelope: 0 at left/right edges (t = 0, 1), 1 at centre (t = 0.5).
     */
    fun waveEdgeEnvelope(t: Float): Float {
        val clamped = t.coerceIn(0f, 1f)
        return sin(PI * clamped).toFloat().coerceAtLeast(0f).pow(1.4f)
    }

    /**
     * Decimates [rawWaveform] into [outPoints] and applies a two-pass 3-tap low-pass filter
     * ([0.25, 0.5, 0.25]) into [scratch] -> [outPoints] with zero allocations.
     */
    fun decimateAndLowPassWaveform(
        rawWaveform: FloatArray,
        outPoints: FloatArray,
        scratch: FloatArray,
    ) {
        val outSize = outPoints.size
        if (outSize <= 0) return
        if (rawWaveform.isEmpty()) {
            outPoints.fill(0f)
            return
        }
        val inSize = rawWaveform.size
        if (inSize == 1 || outSize == 1) {
            outPoints.fill(rawWaveform[0].coerceIn(-1f, 1f))
            return
        }
        for (i in 0 until outSize) {
            val srcPos = i.toFloat() * (inSize - 1) / (outSize - 1)
            val idx0 = srcPos.toInt().coerceIn(0, inSize - 1)
            val idx1 = (idx0 + 1).coerceIn(0, inSize - 1)
            val frac = srcPos - idx0
            val sample = rawWaveform[idx0] + (rawWaveform[idx1] - rawWaveform[idx0]) * frac
            outPoints[i] = sample.coerceIn(-1f, 1f)
        }

        if (outSize < 3 || scratch.size < outSize) return
        // Three-pass [0.25, 0.5, 0.25] low-pass filter for smooth flowing curves
        repeat(3) {
            scratch[0] = outPoints[0] * 0.5f + outPoints[1] * 0.5f
            for (i in 1 until outSize - 1) {
                scratch[i] = outPoints[i - 1] * 0.25f + outPoints[i] * 0.5f + outPoints[i + 1] * 0.25f
            }
            scratch[outSize - 1] = outPoints[outSize - 2] * 0.5f + outPoints[outSize - 1] * 0.5f
            for (i in 0 until outSize) {
                outPoints[i] = scratch[i].coerceIn(-1f, 1f)
            }
        }
    }
}
