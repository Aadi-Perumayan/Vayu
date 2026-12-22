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
    const val RING_STROKE_WIDTH_BASE_DP = 2.6f // D1 value
    const val RING_STROKE_WIDTH_MULTIPLIER = 1.4f // +40% over D1
    const val RING_STROKE_WIDTH_DP = RING_STROKE_WIDTH_BASE_DP * RING_STROKE_WIDTH_MULTIPLIER // 3.64dp
    const val RING_PULSE_MIN_WIDTH_FRACTION = 0.55f // tapers as pulse fades
    const val RING_PULSE_STROKE_STEPS = 16
    const val WAVE_POINT_COUNT = 48
    const val BASS_HISTORY_CAPACITY = 16
    const val RING_DELAY_FRAMES = 1 // ~16.7 ms per ring at 60 fps so outer rings clear before next kick
    const val MAX_RING_PULSES = 6
    const val RING_PULSE_DURATION_MS = 520f
    const val RING_PULSE_START_FRACTION = 0.14f
    const val RING_PULSE_END_FRACTION = 0.48f
    const val RING_PULSE_ALPHA_BASE = 0.62f
    const val KICK_ONSET_TRIGGER_THRESHOLD = 0.5f

    const val OUTER_RING_DETAIL_SEGMENTS = 72
    const val OUTER_RING_TREBLE_RIPPLE_FRACTION = 0.014f
    const val OUTER_RING_ONSET_FLICK_FRACTION = 0.032f

    const val GHOST_RELAX_TAU_MS = 200f // ~600 ms ease-out back to rest (500-700 ms)
    const val GHOST_TRAIL_ALPHA = 0.20f
    const val TRAIL_MIN_BAND_PX = 1f

    // Horizontal-line kick & motion damping (rings and ring pulses are unaffected)
    const val HORIZONTAL_KICK_GAIN = 0.6f
    const val HORIZONTAL_ATTACK_ALPHA = 0.38f // ~1.5x slower than WAVE_SAMPLE_LERP_ALPHA (0.58f)
    const val HORIZONTAL_RELEASE_ALPHA = 0.23f // ~1.5x slower than BASS_RELEASE_ALPHA (0.34f)
    const val HORIZONTAL_SOFT_KNEE_START = 0.72f
    const val HORIZONTAL_SOFT_KNEE_MAX = 0.96f

    const val REDUCED_MOTION_AMPLITUDE = 0.40f
    const val REDUCED_WAVE_SAMPLE_LERP_ALPHA = 0.22f
    const val REDUCED_WAVE_LEVEL_LERP_ALPHA = 0.20f
    const val REDUCED_BASS_ATTACK_ALPHA = 0.28f
    const val REDUCED_BASS_RELEASE_ALPHA = 0.14f

    const val BASS_PRE_GAIN = 1.45f
    const val BASS_ATTACK_ALPHA = 0.88f
    const val BASS_RELEASE_ALPHA = 0.34f
    const val WAVE_LEVEL_LERP_ALPHA = 0.55f
    const val WAVE_SAMPLE_LERP_ALPHA = 0.58f
    const val WAVE_PHASE_STEP_PRIMARY_BASE = 0.065f
    const val WAVE_PHASE_STEP_PRIMARY_BOOST = 0.085f
    const val WAVE_PHASE_STEP_SECONDARY_BASE = -0.090f
    const val WAVE_PHASE_STEP_SECONDARY_BOOST = -0.110f

    const val MAX_RING_RADIUS_FRACTION = 0.49f
    const val MAX_WAVE_AMP_HEIGHT_FRACTION = 0.34f
    const val LOUDNESS_SCALE_BASE = 0.78f
    const val LOUDNESS_SCALE_BOOST = 0.32f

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
        hasLivePulses: Boolean = false,
        maxGhostDisp: Float = 0f,
    ): Boolean {
        if (targetActive || hasLivePulses) return false
        return activity <= ACTIVITY_REST_EPSILON &&
            smoothedBass <= ACTIVITY_REST_EPSILON &&
            overallLevel <= ACTIVITY_REST_EPSILON &&
            maxGhostDisp <= ACTIVITY_REST_EPSILON
    }

    /**
     * Fast-attack, slower-release smoothing for bass level.
     */
    fun smoothBassLevel(
        current: Float,
        target: Float,
        reducedMotion: Boolean = false,
    ): Float {
        val alpha = if (reducedMotion) {
            if (target > current) REDUCED_BASS_ATTACK_ALPHA else REDUCED_BASS_RELEASE_ALPHA
        } else {
            if (target > current) BASS_ATTACK_ALPHA else BASS_RELEASE_ALPHA
        }
        return (current + (target - current) * alpha).coerceIn(0f, 1f)
    }

    /**
     * Fixed-size preallocated pool for kick-onset ring pulses (zero per-frame allocation).
     */
    class RingPulsePool(
        val capacity: Int = MAX_RING_PULSES,
    ) {
        private val progress = FloatArray(capacity)
        private val strength = FloatArray(capacity)
        private val active = BooleanArray(capacity)
        private var nextCursor = 0

        fun emit(pulseStrength: Float) {
            if (capacity <= 0) return
            val clamped = pulseStrength.coerceIn(0.25f, 1f)
            // Prefer an inactive slot; otherwise recycle the oldest cursor slot
            var slot = -1
            for (i in 0 until capacity) {
                val idx = (nextCursor + i) % capacity
                if (!active[idx]) {
                    slot = idx
                    break
                }
            }
            if (slot == -1) slot = nextCursor
            active[slot] = true
            progress[slot] = 0f
            strength[slot] = clamped
            nextCursor = (slot + 1) % capacity
        }

        fun step(dtMs: Float, durationMs: Float = RING_PULSE_DURATION_MS) {
            if (dtMs <= 0f || durationMs <= 0f) return
            val delta = dtMs / durationMs
            for (i in 0 until capacity) {
                if (!active[i]) continue
                val next = progress[i] + delta
                if (next >= 1f) {
                    active[i] = false
                    progress[i] = 0f
                    strength[i] = 0f
                } else {
                    progress[i] = next
                }
            }
        }

        fun isActive(index: Int): Boolean = active[index]

        fun getProgress(index: Int): Float = progress[index]

        fun getStrength(index: Int): Float = strength[index]

        fun hasLivePulses(): Boolean {
            for (i in 0 until capacity) {
                if (active[i]) return true
            }
            return false
        }

        fun clear() {
            active.fill(false)
            progress.fill(0f)
            strength.fill(0f)
            nextCursor = 0
        }
    }

    /**
     * Updates a preallocated trail displacement array: follows [liveDisplacements] instantly
     * when moving away from rest (|live| >= |trail|), and eases back slowly (~500-700 ms,
     * ease-out) monotonically toward rest/live without overshoot. Zero allocation.
     */
    fun updateGhostWave(
        ghostDisplacements: FloatArray,
        liveDisplacements: FloatArray,
        dtMs: Float,
        tauMs: Float = GHOST_RELAX_TAU_MS,
    ) {
        val count = min(ghostDisplacements.size, liveDisplacements.size)
        if (count <= 0) return
        val alpha = if (dtMs <= 0f || tauMs <= 0f) {
            0f
        } else {
            (1f - exp((-dtMs / tauMs).toDouble()).toFloat()).coerceIn(0f, 1f)
        }
        for (i in 0 until count) {
            val live = liveDisplacements[i]
            val trail = ghostDisplacements[i]
            val sameSideOrZero = live * trail >= 0f
            ghostDisplacements[i] = if (sameSideOrZero && abs(live) >= abs(trail)) {
                live
            } else {
                val target = if (sameSideOrZero) live else 0f
                val eased = trail + (target - trail) * alpha
                val clamped = if (trail >= 0f) {
                    eased.coerceIn(target, trail)
                } else {
                    eased.coerceIn(trail, target)
                }
                if (abs(clamped) < 0.05f) 0f else clamped
            }
        }
    }

    /**
     * Soft-knee compression for horizontal-line normalized peaks so single kicks do not spike.
     */
    fun applyHorizontalSoftKnee(value: Float): Float {
        val magnitude = abs(value)
        if (magnitude <= HORIZONTAL_SOFT_KNEE_START) return value
        val excess = magnitude - HORIZONTAL_SOFT_KNEE_START
        val headroom = (HORIZONTAL_SOFT_KNEE_MAX - HORIZONTAL_SOFT_KNEE_START).coerceAtLeast(0.01f)
        val compressed = HORIZONTAL_SOFT_KNEE_START + headroom * (excess / (excess + headroom))
        return if (value >= 0f) compressed else -compressed
    }

    /**
     * Smooths horizontal-line displacement with slower attack/release than rings.
     */
    fun smoothHorizontalDisp(
        current: Float,
        target: Float,
        reducedMotion: Boolean,
    ): Float {
        val movingAway = abs(target) > abs(current)
        val alpha = if (reducedMotion) {
            if (movingAway) REDUCED_WAVE_SAMPLE_LERP_ALPHA else REDUCED_BASS_RELEASE_ALPHA
        } else {
            if (movingAway) HORIZONTAL_ATTACK_ALPHA else HORIZONTAL_RELEASE_ALPHA
        }
        return current + (target - current) * alpha
    }

    /**
     * Softly scales amplitude by loudness while guaranteeing outputs stay within bounds.
     */
    fun computeLoudnessScale(loudness: Float): Float {
        return (LOUDNESS_SCALE_BASE + LOUDNESS_SCALE_BOOST * loudness.coerceIn(0f, 1f))
            .coerceIn(0.6f, 1.15f)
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
        loudnessScale: Float = 1f,
        amplitudeScale: Float = 1f,
        outerOnsetFlick: Float = 0f,
        strokeWidthPx: Float = 0f,
    ) {
        val count = min(RING_COUNT, outRadii.size)
        if (minDim <= 0f || count <= 0) {
            outRadii.fill(0f)
            return
        }
        val clampedActivity = if (isRest) 0f else activity.coerceIn(0f, 1f)
        val clampedAmp = amplitudeScale.coerceIn(0f, 1f)
        val maxRadius = (minDim * MAX_RING_RADIUS_FRACTION - strokeWidthPx * 0.5f).coerceAtLeast(0f)
        val clampedLoud = loudnessScale.coerceIn(0.6f, 1.15f)
        for (i in 0 until count) {
            val delayedBass = if (clampedActivity <= 0f) {
                0f
            } else {
                bassHistory.getDelayed(i * RING_DELAY_FRAMES) * clampedActivity * clampedAmp
            }
            val spreadScale = if (clampedActivity <= 0f) 1f else 1f + (clampedLoud - 1f) * clampedActivity * clampedAmp
            val baseR = minDim * RING_BASE_FRACTIONS[i] * spreadScale
            val flick = if (i == count - 1 && !isRest) {
                outerOnsetFlick.coerceIn(0f, 1f) * minDim * OUTER_RING_ONSET_FLICK_FRACTION * clampedActivity
            } else {
                0f
            }
            outRadii[i] = (baseR + delayedBass * (minDim * RING_AMP_FRACTIONS[i]) + flick)
                .coerceAtMost(maxRadius)
        }
        val minGap = minDim * MIN_RING_GAP_FRACTION
        for (i in 0 until count - 1) {
            if (outRadii[i + 1] < outRadii[i] + minGap) {
                outRadii[i + 1] = outRadii[i] + minGap
            }
        }
        // Clamp from outer back inward so nothing clips outside cover bounds while staying ordered
        if (outRadii[count - 1] > maxRadius) {
            outRadii[count - 1] = maxRadius
            for (i in count - 2 downTo 0) {
                val maxAllowed = outRadii[i + 1] - minGap
                if (outRadii[i] > maxAllowed) {
                    outRadii[i] = maxAllowed.coerceAtLeast(0f)
                }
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
