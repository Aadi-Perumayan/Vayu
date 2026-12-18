package com.example.vayu.core.model

import kotlin.math.log10
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

data class ReplayGainTags(
    val trackGainDb: Float? = null,
    val trackPeak: Float? = null,
    val albumGainDb: Float? = null,
    val albumPeak: Float? = null,
    val opusHeaderGainApplied: Boolean = false,
) {
    val hasAnyGain: Boolean
        get() = trackGainDb != null || albumGainDb != null
}

data class ReplayGainAdjustment(
    val volumeMultiplier: Float = 1f,
    val loudnessGainMillibels: Int = 0,
    val effectiveGainDb: Float = 0f,
    val linearGain: Float = 1f,
)

object ReplayGainParser {
    private const val MIN_REASONABLE_DB = -60f
    private const val MAX_REASONABLE_DB = 60f
    private const val MAX_REASONABLE_PEAK = 100f

    fun parseGainDb(raw: String?): Float? {
        val cleaned = raw?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.replace(Regex("\\s*dB\\s*$", RegexOption.IGNORE_CASE), "")
            ?.trim()
            ?.replace(',', '.')
            ?: return null

        val value = cleaned.toFloatOrNull() ?: return null
        if (!value.isFinite()) return null
        if (value < MIN_REASONABLE_DB || value > MAX_REASONABLE_DB) return null
        return value
    }

    fun parsePeak(raw: String?): Float? {
        val cleaned = raw?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.replace(',', '.')
            ?: return null

        val value = cleaned.toFloatOrNull() ?: return null
        if (!value.isFinite() || value <= 0f || value > MAX_REASONABLE_PEAK) return null
        return value
    }

    /**
     * Parses Opus R128_TRACK_GAIN (signed Q7.8 fixed-point integer relative to -23 LUFS)
     * and converts it to the ReplayGain -18 LUFS reference (+5.0 dB).
     */
    fun parseR128GainDb(raw: String?): Float? {
        val cleaned = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val q78 = cleaned.toIntOrNull() ?: return null
        val gainDb = (q78 / 256.0f) + 5.0f
        if (!gainDb.isFinite() || gainDb < MIN_REASONABLE_DB || gainDb > MAX_REASONABLE_DB) return null
        return gainDb
    }
}

object ReplayGainCalculator {
    fun calculate(
        tags: ReplayGainTags?,
        @Suppress("UNUSED_PARAMETER") mode: ReplayGainMode = ReplayGainMode.TRACK,
        enabled: Boolean,
    ): ReplayGainAdjustment {
        if (!enabled || tags == null || tags.opusHeaderGainApplied) {
            return ReplayGainAdjustment()
        }

        val selectedGainDb = tags.trackGainDb
        val selectedPeak = tags.trackPeak

        if (selectedGainDb == null || !selectedGainDb.isFinite()) {
            return ReplayGainAdjustment()
        }

        val desiredLinear = 10.0.pow(selectedGainDb / 20.0)
        val effectiveLinear = if (selectedPeak != null && selectedPeak > 0f && selectedPeak.isFinite()) {
            val maxSafeLinear = 1.0 / selectedPeak.toDouble()
            min(desiredLinear, maxSafeLinear)
        } else if (selectedGainDb > 0f) {
            // Cap positive gain at 0 dB when there is no peak tag to prevent clipping.
            1.0
        } else {
            desiredLinear
        }

        if (effectiveLinear <= 0.0 || !effectiveLinear.isFinite()) {
            return ReplayGainAdjustment()
        }

        val effectiveDb = 20.0 * log10(effectiveLinear)
        return ReplayGainAdjustment(
            volumeMultiplier = 1f,
            loudnessGainMillibels = 0,
            effectiveGainDb = effectiveDb.toFloat(),
            linearGain = effectiveLinear.toFloat(),
        )
    }
}
