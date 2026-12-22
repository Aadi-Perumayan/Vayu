package com.example.vayu.playback

import kotlin.math.sqrt

/**
 * Immutable audio fingerprint captured over the first ~12 seconds of non-silent
 * visualizer-analysed playback for a track.
 */
data class TrackFingerprint(
    val bassShare: Float,
    val midShare: Float,
    val trebleShare: Float,
    val onsetRate: Float,
    val onsetRegularity: Float,
    val dynamicRange: Float,
    val avgLoudness: Float,
    val version: Int = CURRENT_VERSION,
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

/**
 * Pure-Kotlin, zero-allocation accumulator that summarizes per-frame values already
 * computed by [VisualizerFeatures] into a [TrackFingerprint].
 */
class TrackFingerprintAccumulator(
    private val minDurationMs: Float = DEFAULT_MIN_DURATION_MS,
    private val targetDurationMs: Float = DEFAULT_TARGET_DURATION_MS,
) {
    private val loudnessBins = IntArray(LOUDNESS_BINS)

    private var activeDurationMs = 0f
    private var bassEnergySum = 0.0
    private var midEnergySum = 0.0
    private var trebleEnergySum = 0.0
    private var loudnessSum = 0.0
    private var loudnessSampleCount = 0

    private var onsetCount = 0
    private var lastOnsetTimeMs = -1f
    private var ioiCount = 0
    private var ioiMean = 0.0
    private var ioiM2 = 0.0

    /** True once [targetDurationMs] of non-silent audio has been accumulated. */
    var isComplete: Boolean = false
        private set

    /** True when measurement is enabled for the current track. */
    var isArmed: Boolean = false
        private set

    /** Accumulated duration of non-silent playback in milliseconds. */
    val measuredDurationMs: Float
        get() = activeDurationMs

    /** Arms accumulation for a new measurement cycle, clearing any partial state. */
    fun arm() {
        reset()
        isArmed = true
    }

    /** Disarms accumulation and discards any partial state. */
    fun discard() {
        reset()
        isArmed = false
    }

    /** Clears all accumulated statistics without changing [isArmed]. */
    fun reset() {
        loudnessBins.fill(0)
        activeDurationMs = 0f
        bassEnergySum = 0.0
        midEnergySum = 0.0
        trebleEnergySum = 0.0
        loudnessSum = 0.0
        loudnessSampleCount = 0
        onsetCount = 0
        lastOnsetTimeMs = -1f
        ioiCount = 0
        ioiMean = 0.0
        ioiM2 = 0.0
        isComplete = false
    }

    /**
     * Feeds one frame of already-computed visualizer values.
     * Silence frames (`isSilent == true` or non-positive [rawLoudness]) are ignored.
     * Returns true on the exact frame that reaches [targetDurationMs] and completes.
     */
    fun onFrame(
        bassEnergy: Float,
        midEnergy: Float,
        trebleEnergy: Float,
        rawLoudness: Float,
        dtMs: Float,
        onsetTriggered: Boolean,
        isSilent: Boolean = false,
    ): Boolean {
        if (!isArmed || isComplete || isSilent) return false
        if (!dtMs.isFinite() || dtMs <= 0f) return false
        if (!rawLoudness.isFinite() || rawLoudness <= 0f) return false

        val safeDt = dtMs.coerceAtMost(250f)
        val dtDouble = safeDt.toDouble()

        val safeBass = if (bassEnergy.isFinite() && bassEnergy > 0f) bassEnergy.toDouble() else 0.0
        val safeMid = if (midEnergy.isFinite() && midEnergy > 0f) midEnergy.toDouble() else 0.0
        val safeTreble = if (trebleEnergy.isFinite() && trebleEnergy > 0f) trebleEnergy.toDouble() else 0.0
        val clampedLoudness = rawLoudness.coerceIn(0f, 1f)

        bassEnergySum += safeBass * dtDouble
        midEnergySum += safeMid * dtDouble
        trebleEnergySum += safeTreble * dtDouble
        loudnessSum += clampedLoudness.toDouble() * dtDouble

        val bin = (clampedLoudness * (LOUDNESS_BINS - 1)).toInt().coerceIn(0, LOUDNESS_BINS - 1)
        loudnessBins[bin]++
        loudnessSampleCount++

        activeDurationMs += safeDt

        if (onsetTriggered) {
            onsetCount++
            if (lastOnsetTimeMs >= 0f) {
                val ioi = (activeDurationMs - lastOnsetTimeMs).toDouble()
                ioiCount++
                val delta = ioi - ioiMean
                ioiMean += delta / ioiCount
                val delta2 = ioi - ioiMean
                ioiM2 += delta * delta2
            }
            lastOnsetTimeMs = activeDurationMs
        }

        if (activeDurationMs >= targetDurationMs) {
            isComplete = true
            isArmed = false
            return true
        }
        return false
    }

    /**
     * Builds the [TrackFingerprint] from accumulated state, or returns null if less than
     * [minDurationMs] of non-silent playback was recorded.
     */
    fun buildFingerprint(): TrackFingerprint? {
        if (activeDurationMs < minDurationMs || loudnessSampleCount <= 0) return null

        val totalEnergy = bassEnergySum + midEnergySum + trebleEnergySum
        val bassShare: Float
        val midShare: Float
        val trebleShare: Float
        if (totalEnergy > 0.0) {
            bassShare = (bassEnergySum / totalEnergy).toFloat().coerceIn(0f, 1f)
            midShare = (midEnergySum / totalEnergy).toFloat().coerceIn(0f, 1f)
            trebleShare = (trebleEnergySum / totalEnergy).toFloat().coerceIn(0f, 1f)
        } else {
            bassShare = 1f / 3f
            midShare = 1f / 3f
            trebleShare = 1f / 3f
        }

        val durationSec = activeDurationMs / 1000f
        val onsetRate = if (durationSec > 0f) (onsetCount / durationSec).coerceAtLeast(0f) else 0f

        val onsetRegularity = if (ioiCount >= 2 && ioiMean > 0.0) {
            val variance = (ioiM2 / ioiCount).coerceAtLeast(0.0)
            val cv = sqrt(variance) / ioiMean
            (1.0 - cv).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

        val p10 = histogramPercentile(0.10f)
        val p90 = histogramPercentile(0.90f)
        val dynamicRange = (p90 - p10).coerceIn(0f, 1f)

        val avgLoudness = (loudnessSum / activeDurationMs.toDouble()).toFloat().coerceIn(0f, 1f)

        return TrackFingerprint(
            bassShare = bassShare,
            midShare = midShare,
            trebleShare = trebleShare,
            onsetRate = onsetRate,
            onsetRegularity = onsetRegularity,
            dynamicRange = dynamicRange,
            avgLoudness = avgLoudness,
            version = TrackFingerprint.CURRENT_VERSION,
        )
    }

    private fun histogramPercentile(quantile: Float): Float {
        if (loudnessSampleCount <= 0) return 0f
        val target = (loudnessSampleCount * quantile).coerceIn(1f, loudnessSampleCount.toFloat())
        var cumulative = 0
        for (i in 0 until LOUDNESS_BINS) {
            cumulative += loudnessBins[i]
            if (cumulative >= target) {
                return i.toFloat() / (LOUDNESS_BINS - 1).toFloat()
            }
        }
        return 1f
    }

    companion object {
        const val DEFAULT_MIN_DURATION_MS = 8_000f
        const val DEFAULT_TARGET_DURATION_MS = 12_000f
        const val LOUDNESS_BINS = 64
    }
}
