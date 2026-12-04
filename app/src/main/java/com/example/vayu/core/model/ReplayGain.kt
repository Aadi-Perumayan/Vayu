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
}

object ReplayGainCalculator {
    private const val MAX_POSITIVE_GAIN_DB_WITHOUT_PEAK = 12.0

    fun calculate(
        tags: ReplayGainTags?,
        mode: ReplayGainMode,
        enabled: Boolean,
    ): ReplayGainAdjustment {
        if (!enabled || tags == null || tags.opusHeaderGainApplied) {
            return ReplayGainAdjustment()
        }

        val (selectedGainDb, selectedPeak) = when (mode) {
            ReplayGainMode.ALBUM -> {
                if (tags.albumGainDb != null) {
                    tags.albumGainDb to tags.albumPeak
                } else {
                    tags.trackGainDb to tags.trackPeak
                }
            }

            ReplayGainMode.TRACK -> {
                if (tags.trackGainDb != null) {
                    tags.trackGainDb to tags.trackPeak
                } else {
                    tags.albumGainDb to tags.albumPeak
                }
            }
        }

        if (selectedGainDb == null || !selectedGainDb.isFinite()) {
            return ReplayGainAdjustment()
        }

        val desiredLinear = 10.0.pow(selectedGainDb / 20.0)
        val effectiveLinear = if (selectedPeak != null && selectedPeak > 0f && selectedPeak.isFinite()) {
            val maxSafeLinear = 1.0 / selectedPeak.toDouble()
            min(desiredLinear, maxSafeLinear)
        } else {
            val maxLinearWithoutPeak = 10.0.pow(MAX_POSITIVE_GAIN_DB_WITHOUT_PEAK / 20.0)
            min(desiredLinear, maxLinearWithoutPeak)
        }

        if (effectiveLinear <= 0.0 || !effectiveLinear.isFinite()) {
            return ReplayGainAdjustment()
        }

        val effectiveDb = 20.0 * log10(effectiveLinear)
        return if (effectiveDb <= 0.0) {
            ReplayGainAdjustment(
                volumeMultiplier = effectiveLinear.toFloat().coerceIn(0f, 1f),
                loudnessGainMillibels = 0,
                effectiveGainDb = effectiveDb.toFloat(),
            )
        } else {
            val millibels = (effectiveDb * 100.0).roundToInt().coerceIn(0, 1200)
            ReplayGainAdjustment(
                volumeMultiplier = 1f,
                loudnessGainMillibels = millibels,
                effectiveGainDb = effectiveDb.toFloat(),
            )
        }
    }
}
