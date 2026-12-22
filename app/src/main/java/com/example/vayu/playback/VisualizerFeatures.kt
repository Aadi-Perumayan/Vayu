package com.example.vayu.playback

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Pure-Kotlin audio feature extractor for the visualizer.
 * Turns each frame of single-sided FFT magnitudes into smoothed 0..1 features with
 * zero per-frame heap allocation (all internal buffers are reused).
 */
class VisualizerFeatures(
    maxBins: Int = DEFAULT_MAX_BINS,
) {
    /** Tunable DSP constants grouped in one place. */
    object Config {
        // Frequency band boundaries (Hz)
        const val KICK_MIN_HZ = 20f
        const val KICK_MAX_HZ = 150f
        const val MIDS_MIN_HZ = 250f
        const val MIDS_MAX_HZ = 4000f
        const val TREBLE_MIN_HZ = 4000f
        const val TREBLE_MAX_HZ = 16000f

        // Brightness (spectral centroid) normalization range (Hz)
        const val CENTROID_MIN_HZ = 150f
        const val CENTROID_MAX_HZ = 10000f

        // Noise gate and silence detection
        const val SILENCE_FLOOR_RMS = 0.003f
        const val BAND_NOISE_GATE = 0.002f
        const val SILENCE_HOLD_MS = 300f
        const val REST_EPSILON = 0.001f

        // Slow auto-gain + soft limiter
        const val AUTO_GAIN_MIN_PEAK = 0.03f
        const val AUTO_GAIN_RISE_TAU_MS = 180f
        const val AUTO_GAIN_DECAY_TAU_MS = 4000f
        const val LOUDNESS_DRIVE = 1.25f
        const val KICK_DRIVE = 1.35f
        const val MIDS_DRIVE = 1.25f
        const val TREBLE_DRIVE = 1.45f

        // Envelope follower time constants (ms) — fast attack, slower release
        const val KICK_ATTACK_TAU_MS = 18f
        const val KICK_RELEASE_TAU_MS = 140f
        const val MIDS_ATTACK_TAU_MS = 22f
        const val MIDS_RELEASE_TAU_MS = 160f
        const val TREBLE_ATTACK_TAU_MS = 16f
        const val TREBLE_RELEASE_TAU_MS = 130f
        const val BRIGHTNESS_ATTACK_TAU_MS = 45f
        const val BRIGHTNESS_RELEASE_TAU_MS = 180f
        const val LOUDNESS_ATTACK_TAU_MS = 35f
        const val LOUDNESS_RELEASE_TAU_MS = 240f
        const val SILENCE_DECAY_TAU_MS = 140f

        // Reduce-motion slower smoothing time constants (ms)
        const val REDUCED_ATTACK_TAU_MS = 110f
        const val REDUCED_RELEASE_TAU_MS = 380f

        // Gentle fingerprint seed fade-out (live analysis takes over fully within a few seconds)
        const val SEED_DECAY_TAU_MS = 2500f
        const val SEED_BLEND_WEIGHT = 0.35f
        const val SEED_GAIN_MIN = 0.75f
        const val SEED_GAIN_MAX = 1.35f

        // Spectral flux onset detectors
        const val FLUX_WINDOW_SIZE = 16
        const val ONSET_MIN_FLUX = 0.08f
        const val ONSET_THRESHOLD_MULT = 1.65f
        const val ONSET_STD_MULT = 1.10f
        const val ONSET_REFRACTORY_MS = 100f
        const val ONSET_DECAY_TAU_MS = 65f // ~13% at 130 ms, ~3% at 220 ms

        const val KICK_ONSET_MIN_FLUX = 0.045f
        const val KICK_ONSET_THRESHOLD_MULT = 1.60f
        const val KICK_ONSET_STD_MULT = 1.00f
        const val KICK_ONSET_REFRACTORY_MS = 100f
        const val KICK_ONSET_DECAY_TAU_MS = 70f

        // Default frame step for callers that omit dtMs
        const val DEFAULT_FRAME_DT_MS = 16.666667f
    }

    private val prevMagnitudes = FloatArray(maxBins.coerceAtLeast(1))
    private val fluxHistory = FloatArray(Config.FLUX_WINDOW_SIZE)
    private val kickFluxHistory = FloatArray(Config.FLUX_WINDOW_SIZE)

    private var fluxWriteIdx = 0
    private var fluxCount = 0
    private var kickFluxWriteIdx = 0
    private var kickFluxCount = 0

    private var prevKickEnergy = 0f
    private var autoGainPeak = Config.AUTO_GAIN_MIN_PEAK
    private var silenceDurationMs = 0f
    private var onsetRefractoryMs = 0f
    private var kickOnsetRefractoryMs = 0f
    private var hasPrevFrame = false

    private var seedBlend = 0f
    private var seedBassGain = 1f
    private var seedMidGain = 1f
    private var seedTrebleGain = 1f

    /** Optional zero-allocation accumulator fed with each frame's raw band energies and onsets. */
    var fingerprintAccumulator: TrackFingerprintAccumulator? = null

    /** Optional callback invoked once when [fingerprintAccumulator] completes its target duration. */
    var onFingerprintComplete: ((TrackFingerprint) -> Unit)? = null

    /** Sub-bass and bass energy (~20–150 Hz), smoothed 0..1. */
    var kick: Float = 0f
        private set

    /** Midrange energy (~250 Hz–4 kHz), smoothed 0..1. */
    var mids: Float = 0f
        private set

    /** Treble energy (~4–16 kHz), smoothed 0..1. */
    var treble: Float = 0f
        private set

    /** Full-band drum-hit pulse from spectral flux, decaying quickly, 0..1. */
    var onset: Float = 0f
        private set

    /** Kick-band onset pulse, decaying quickly, 0..1. */
    var kickOnset: Float = 0f
        private set

    /** Normalized smoothed spectral centroid (0 = dull/smooth, 1 = bright/sharp). */
    var brightness: Float = 0f
        private set

    /** Auto-gained, soft-limited RMS loudness, 0..1. */
    var loudness: Float = 0f
        private set

    /** Gently seeds initial auto-gain and band balance from a stored [TrackFingerprint]. */
    fun seedFromFingerprint(fingerprint: TrackFingerprint) {
        val avg = fingerprint.avgLoudness.coerceIn(Config.AUTO_GAIN_MIN_PEAK, 1f)
        autoGainPeak = avg
        seedBassGain = computeSeedBandGain(fingerprint.bassShare)
        seedMidGain = computeSeedBandGain(fingerprint.midShare)
        seedTrebleGain = computeSeedBandGain(fingerprint.trebleShare)
        seedBlend = 1f
    }

    /** Clears any active fingerprint seeding without resetting live analysis buffers. */
    fun clearSeed() {
        seedBlend = 0f
        seedBassGain = 1f
        seedMidGain = 1f
        seedTrebleGain = 1f
    }

    /** Resets all history and smoothed outputs to calm rest state. */
    fun reset() {
        prevMagnitudes.fill(0f)
        fluxHistory.fill(0f)
        kickFluxHistory.fill(0f)
        fluxWriteIdx = 0
        fluxCount = 0
        kickFluxWriteIdx = 0
        kickFluxCount = 0
        prevKickEnergy = 0f
        autoGainPeak = Config.AUTO_GAIN_MIN_PEAK
        silenceDurationMs = 0f
        onsetRefractoryMs = 0f
        kickOnsetRefractoryMs = 0f
        hasPrevFrame = false
        clearSeed()
        kick = 0f
        mids = 0f
        treble = 0f
        onset = 0f
        kickOnset = 0f
        brightness = 0f
        loudness = 0f
    }

    /** Copies the 7 smoothed features into [out] without allocating. */
    fun copyTo(out: FloatArray) {
        if (out.size >= FEATURE_COUNT) {
            out[INDEX_KICK] = kick
            out[INDEX_MIDS] = mids
            out[INDEX_TREBLE] = treble
            out[INDEX_ONSET] = onset
            out[INDEX_KICK_ONSET] = kickOnset
            out[INDEX_BRIGHTNESS] = brightness
            out[INDEX_LOUDNESS] = loudness
        } else {
            if (out.size > INDEX_KICK) out[INDEX_KICK] = kick
            if (out.size > INDEX_MIDS) out[INDEX_MIDS] = mids
            if (out.size > INDEX_TREBLE) out[INDEX_TREBLE] = treble
            if (out.size > INDEX_ONSET) out[INDEX_ONSET] = onset
            if (out.size > INDEX_KICK_ONSET) out[INDEX_KICK_ONSET] = kickOnset
            if (out.size > INDEX_BRIGHTNESS) out[INDEX_BRIGHTNESS] = brightness
            if (out.size > INDEX_LOUDNESS) out[INDEX_LOUDNESS] = loudness
        }
    }

    /**
     * Advances feature state from one frame of single-sided FFT magnitudes.
     *
     * @param magnitudes Single-sided magnitude bins (`0 until fftSize / 2`).
     * @param sampleRateHz Sample rate in Hz.
     * @param rmsEnergy Optional time-domain RMS of the frame; pass `< 0f` to derive from [magnitudes].
     * @param dtMs Elapsed milliseconds since the previous frame.
     * @param isPlaying When false, all features smoothly decay to rest.
     * @param reducedMotion When true, suppresses onsets and uses slower smoothing.
     * @param fftSize Size of the full FFT corresponding to [magnitudes] (defaults to `magnitudes.size * 2`).
     */
    fun update(
        magnitudes: FloatArray,
        sampleRateHz: Int,
        rmsEnergy: Float = -1f,
        dtMs: Float = Config.DEFAULT_FRAME_DT_MS,
        isPlaying: Boolean = true,
        reducedMotion: Boolean = false,
        fftSize: Int = magnitudes.size * 2,
    ) {
        val safeDt = dtMs.coerceIn(0f, 250f)
        if (safeDt <= 0f) return

        // Always advance refractory timers and decay onset pulses smoothly
        onsetRefractoryMs = max(0f, onsetRefractoryMs - safeDt)
        kickOnsetRefractoryMs = max(0f, kickOnsetRefractoryMs - safeDt)

        if (!isPlaying || magnitudes.isEmpty()) {
            decayToSilence(safeDt, reducedMotion)
            return
        }

        val binCount = min(magnitudes.size, prevMagnitudes.size)
        val safeRate = sampleRateHz.coerceAtLeast(8000).toFloat()
        val safeFftSize = fftSize.coerceAtLeast(binCount * 2).toFloat()
        val binHz = safeRate / safeFftSize

        val kickStart = ((Config.KICK_MIN_HZ * safeFftSize) / safeRate).roundToInt().coerceIn(1, binCount - 1)
        val kickEnd = ((Config.KICK_MAX_HZ * safeFftSize) / safeRate).roundToInt().coerceIn(kickStart, binCount - 1)
        val midsStart = ((Config.MIDS_MIN_HZ * safeFftSize) / safeRate).roundToInt().coerceIn(kickEnd + 1, binCount - 1)
        val midsEnd = ((Config.MIDS_MAX_HZ * safeFftSize) / safeRate).roundToInt().coerceIn(midsStart, binCount - 1)
        val trebleStart = max(
            midsEnd + 1,
            ((Config.TREBLE_MIN_HZ * safeFftSize) / safeRate).roundToInt(),
        ).coerceIn(0, binCount - 1)
        val trebleEnd = ((Config.TREBLE_MAX_HZ * safeFftSize) / safeRate).roundToInt().coerceIn(trebleStart, binCount - 1)

        var kickSumSq = 0.0
        var midsSumSq = 0.0
        var trebleSumSq = 0.0
        var totalSumSq = 0.0
        var centroidNum = 0.0
        var centroidDen = 0.0
        var totalFlux = 0f

        for (bin in 1 until binCount) {
            val rawMag = magnitudes[bin]
            val mag = if (rawMag.isFinite() && rawMag > 0f) rawMag else 0f
            val magSq = mag.toDouble() * mag.toDouble()
            totalSumSq += magSq

            if (bin in kickStart..kickEnd) {
                kickSumSq += magSq
            } else if (bin in midsStart..midsEnd) {
                midsSumSq += magSq
            } else if (bin in trebleStart..trebleEnd) {
                trebleSumSq += magSq
            }

            if (mag > Config.BAND_NOISE_GATE) {
                centroidNum += (bin * binHz).toDouble() * mag.toDouble()
                centroidDen += mag.toDouble()
            }

            val diff = mag - prevMagnitudes[bin]
            if (diff > 0f) {
                totalFlux += diff
            }
            prevMagnitudes[bin] = mag
        }

        val frameRms = if (rmsEnergy >= 0f && rmsEnergy.isFinite()) {
            rmsEnergy
        } else {
            sqrt(totalSumSq).toFloat()
        }

        val kickEnergy = gateEnergy(sqrt(kickSumSq).toFloat())
        val midsEnergy = gateEnergy(sqrt(midsSumSq).toFloat())
        val trebleEnergy = gateEnergy(sqrt(trebleSumSq).toFloat())
        val overallEnergy = gateEnergy(frameRms)

        val kickFlux = if (hasPrevFrame || kickEnergy > 0f) {
            max(0f, kickEnergy - prevKickEnergy)
        } else {
            0f
        }
        prevKickEnergy = kickEnergy
        hasPrevFrame = true

        // Silence detection: hold for ~300 ms before snapping/decaying cleanly to rest
        if (frameRms < Config.SILENCE_FLOOR_RMS) {
            silenceDurationMs += safeDt
            if (silenceDurationMs >= Config.SILENCE_HOLD_MS) {
                onsetRefractoryMs = 0f
                kickOnsetRefractoryMs = 0f
                decayToSilence(safeDt, reducedMotion)
                return
            }
            // During the short pre-silence hold, ease down with zero new onset triggers
            decayOnsets(safeDt, reducedMotion)
            applyEnvelopeTargets(
                targetKick = 0f,
                targetMids = 0f,
                targetTreble = 0f,
                targetBrightness = 0f,
                targetLoudness = 0f,
                dtMs = safeDt,
                reducedMotion = reducedMotion,
            )
            return
        }

        silenceDurationMs = 0f

        // Slow auto-gain reference peak so loud masters don't pin and quiet tracks remain visible
        val peakRef = max(overallEnergy, max(kickEnergy, max(midsEnergy, trebleEnergy)))
        autoGainPeak = if (peakRef > autoGainPeak) {
            follow(autoGainPeak, peakRef, Config.AUTO_GAIN_RISE_TAU_MS, safeDt)
        } else {
            max(Config.AUTO_GAIN_MIN_PEAK, follow(autoGainPeak, peakRef, Config.AUTO_GAIN_DECAY_TAU_MS, safeDt))
        }

        // Decay any gentle fingerprint seed so live analysis takes over fully within a few seconds
        if (seedBlend > 0f) {
            seedBlend = follow(seedBlend, 0f, Config.SEED_DECAY_TAU_MS, safeDt)
            if (seedBlend < 0.01f) {
                clearSeed()
            }
        }
        val activeBassGain = 1f + (seedBassGain - 1f) * seedBlend
        val activeMidGain = 1f + (seedMidGain - 1f) * seedBlend
        val activeTrebleGain = 1f + (seedTrebleGain - 1f) * seedBlend

        val invPeak = 1f / autoGainPeak
        val targetKick = softLimit(kickEnergy * invPeak * Config.KICK_DRIVE * activeBassGain)
        val targetMids = softLimit(midsEnergy * invPeak * Config.MIDS_DRIVE * activeMidGain)
        val targetTreble = softLimit(trebleEnergy * invPeak * Config.TREBLE_DRIVE * activeTrebleGain)
        val targetLoudness = softLimit(overallEnergy * invPeak * Config.LOUDNESS_DRIVE)

        val targetBrightness = if (centroidDen > 0.0) {
            val centroidHz = (centroidNum / centroidDen).toFloat()
            normalizeCentroid(centroidHz)
        } else {
            0f
        }

        applyEnvelopeTargets(
            targetKick = targetKick,
            targetMids = targetMids,
            targetTreble = targetTreble,
            targetBrightness = targetBrightness,
            targetLoudness = targetLoudness,
            dtMs = safeDt,
            reducedMotion = reducedMotion,
        )

        // Onset detection (suppressed when Reduce motion is active)
        var onsetTriggeredThisFrame = false
        if (reducedMotion) {
            onset = 0f
            kickOnset = 0f
            pushFlux(totalFlux)
            pushKickFlux(kickFlux)
        } else {
            val onsetThreshold = computeAdaptiveThreshold(
                history = fluxHistory,
                count = fluxCount,
                minThreshold = Config.ONSET_MIN_FLUX,
                meanMult = Config.ONSET_THRESHOLD_MULT,
                stdMult = Config.ONSET_STD_MULT,
            )
            val kickThreshold = computeAdaptiveThreshold(
                history = kickFluxHistory,
                count = kickFluxCount,
                minThreshold = Config.KICK_ONSET_MIN_FLUX,
                meanMult = Config.KICK_ONSET_THRESHOLD_MULT,
                stdMult = Config.KICK_ONSET_STD_MULT,
            )

            // Decay existing pulses before checking for a new hit
            decayOnsets(safeDt, reducedMotion = false)

            if (onsetRefractoryMs <= 0f && totalFlux > onsetThreshold) {
                onset = 1f
                onsetRefractoryMs = Config.ONSET_REFRACTORY_MS
                onsetTriggeredThisFrame = true
            }
            if (kickOnsetRefractoryMs <= 0f && kickFlux > kickThreshold) {
                kickOnset = 1f
                kickOnsetRefractoryMs = Config.KICK_ONSET_REFRACTORY_MS
            }

            // Record flux after threshold comparison so the spike does not mask itself
            pushFlux(totalFlux)
            pushKickFlux(kickFlux)
        }

        val accumulator = fingerprintAccumulator
        if (accumulator != null) {
            val completed = accumulator.onFrame(
                bassEnergy = kickEnergy,
                midEnergy = midsEnergy,
                trebleEnergy = trebleEnergy,
                rawLoudness = overallEnergy,
                dtMs = safeDt,
                onsetTriggered = onsetTriggeredThisFrame,
                isSilent = false,
            )
            if (completed) {
                accumulator.buildFingerprint()?.let { fingerprint ->
                    onFingerprintComplete?.invoke(fingerprint)
                }
            }
        }
    }

    private fun decayToSilence(dtMs: Float, reducedMotion: Boolean) {
        val tau = if (reducedMotion) Config.REDUCED_RELEASE_TAU_MS else Config.SILENCE_DECAY_TAU_MS
        kick = snapZero(follow(kick, 0f, tau, dtMs))
        mids = snapZero(follow(mids, 0f, tau, dtMs))
        treble = snapZero(follow(treble, 0f, tau, dtMs))
        brightness = snapZero(follow(brightness, 0f, tau, dtMs))
        loudness = snapZero(follow(loudness, 0f, tau, dtMs))
        decayOnsets(dtMs, reducedMotion)
        if (kick == 0f && mids == 0f && treble == 0f && loudness == 0f) {
            prevKickEnergy = 0f
            hasPrevFrame = false
            prevMagnitudes.fill(0f)
        }
    }

    private fun decayOnsets(dtMs: Float, reducedMotion: Boolean) {
        if (reducedMotion) {
            onset = 0f
            kickOnset = 0f
            return
        }
        onset = snapZero(follow(onset, 0f, Config.ONSET_DECAY_TAU_MS, dtMs))
        kickOnset = snapZero(follow(kickOnset, 0f, Config.KICK_ONSET_DECAY_TAU_MS, dtMs))
    }

    private fun applyEnvelopeTargets(
        targetKick: Float,
        targetMids: Float,
        targetTreble: Float,
        targetBrightness: Float,
        targetLoudness: Float,
        dtMs: Float,
        reducedMotion: Boolean,
    ) {
        kick = followAsymmetric(
            current = kick,
            target = targetKick,
            attackTauMs = if (reducedMotion) Config.REDUCED_ATTACK_TAU_MS else Config.KICK_ATTACK_TAU_MS,
            releaseTauMs = if (reducedMotion) Config.REDUCED_RELEASE_TAU_MS else Config.KICK_RELEASE_TAU_MS,
            dtMs = dtMs,
        )
        mids = followAsymmetric(
            current = mids,
            target = targetMids,
            attackTauMs = if (reducedMotion) Config.REDUCED_ATTACK_TAU_MS else Config.MIDS_ATTACK_TAU_MS,
            releaseTauMs = if (reducedMotion) Config.REDUCED_RELEASE_TAU_MS else Config.MIDS_RELEASE_TAU_MS,
            dtMs = dtMs,
        )
        treble = followAsymmetric(
            current = treble,
            target = targetTreble,
            attackTauMs = if (reducedMotion) Config.REDUCED_ATTACK_TAU_MS else Config.TREBLE_ATTACK_TAU_MS,
            releaseTauMs = if (reducedMotion) Config.REDUCED_RELEASE_TAU_MS else Config.TREBLE_RELEASE_TAU_MS,
            dtMs = dtMs,
        )
        brightness = followAsymmetric(
            current = brightness,
            target = targetBrightness,
            attackTauMs = if (reducedMotion) Config.REDUCED_ATTACK_TAU_MS else Config.BRIGHTNESS_ATTACK_TAU_MS,
            releaseTauMs = if (reducedMotion) Config.REDUCED_RELEASE_TAU_MS else Config.BRIGHTNESS_RELEASE_TAU_MS,
            dtMs = dtMs,
        )
        loudness = followAsymmetric(
            current = loudness,
            target = targetLoudness,
            attackTauMs = if (reducedMotion) Config.REDUCED_ATTACK_TAU_MS else Config.LOUDNESS_ATTACK_TAU_MS,
            releaseTauMs = if (reducedMotion) Config.REDUCED_RELEASE_TAU_MS else Config.LOUDNESS_RELEASE_TAU_MS,
            dtMs = dtMs,
        )
    }

    private fun pushFlux(value: Float) {
        fluxHistory[fluxWriteIdx] = value
        fluxWriteIdx = (fluxWriteIdx + 1) % fluxHistory.size
        if (fluxCount < fluxHistory.size) fluxCount++
    }

    private fun pushKickFlux(value: Float) {
        kickFluxHistory[kickFluxWriteIdx] = value
        kickFluxWriteIdx = (kickFluxWriteIdx + 1) % kickFluxHistory.size
        if (kickFluxCount < kickFluxHistory.size) kickFluxCount++
    }

    private fun computeAdaptiveThreshold(
        history: FloatArray,
        count: Int,
        minThreshold: Float,
        meanMult: Float,
        stdMult: Float,
    ): Float {
        if (count <= 0) return minThreshold
        var sum = 0f
        for (i in 0 until count) {
            sum += history[i]
        }
        val mean = sum / count.toFloat()
        var varSum = 0f
        for (i in 0 until count) {
            val d = history[i] - mean
            varSum += d * d
        }
        val std = sqrt(varSum / count.toFloat())
        return max(minThreshold, mean * meanMult + std * stdMult)
    }

    private fun gateEnergy(raw: Float): Float =
        if (raw <= Config.BAND_NOISE_GATE) 0f else raw - Config.BAND_NOISE_GATE

    private fun followAsymmetric(
        current: Float,
        target: Float,
        attackTauMs: Float,
        releaseTauMs: Float,
        dtMs: Float,
    ): Float {
        val tau = if (target > current) attackTauMs else releaseTauMs
        return snapZero(follow(current, target, tau, dtMs).coerceIn(0f, 1f))
    }

    private fun follow(current: Float, target: Float, tauMs: Float, dtMs: Float): Float {
        if (tauMs <= 0f) return target
        val alpha = (1f - exp((-dtMs / tauMs).toDouble()).toFloat()).coerceIn(0f, 1f)
        return current + (target - current) * alpha
    }

    private fun snapZero(value: Float): Float =
        if (abs(value) < Config.REST_EPSILON) 0f else value

    companion object {
        const val DEFAULT_MAX_BINS = 512

        const val FEATURE_COUNT = 7
        const val INDEX_KICK = 0
        const val INDEX_MIDS = 1
        const val INDEX_TREBLE = 2
        const val INDEX_ONSET = 3
        const val INDEX_KICK_ONSET = 4
        const val INDEX_BRIGHTNESS = 5
        const val INDEX_LOUDNESS = 6

        private val LOG_CENTROID_RANGE = ln(Config.CENTROID_MAX_HZ / Config.CENTROID_MIN_HZ)

        /** Soft tanh-style limiter keeping any non-negative input strictly within 0..1. */
        fun softLimit(value: Float): Float {
            if (!value.isFinite() || value <= 0f) return 0f
            return tanh(value.toDouble()).toFloat().coerceIn(0f, 1f)
        }

        /** Maps spectral centroid frequency logarithmically into 0..1. */
        fun normalizeCentroid(centroidHz: Float): Float {
            if (!centroidHz.isFinite() || centroidHz <= Config.CENTROID_MIN_HZ) return 0f
            if (centroidHz >= Config.CENTROID_MAX_HZ) return 1f
            return (ln(centroidHz / Config.CENTROID_MIN_HZ) / LOG_CENTROID_RANGE).coerceIn(0f, 1f)
        }

        private fun computeSeedBandGain(share: Float): Float {
            if (!share.isFinite() || share <= 0.01f) return 1f
            val targetBalance = ((1f / 3f) / share).coerceIn(0.6f, 1.8f)
            return (1f + (targetBalance - 1f) * Config.SEED_BLEND_WEIGHT)
                .coerceIn(Config.SEED_GAIN_MIN, Config.SEED_GAIN_MAX)
        }
    }
}
