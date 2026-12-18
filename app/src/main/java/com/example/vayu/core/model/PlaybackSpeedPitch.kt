package com.example.vayu.core.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure clamping, snapping, semitone-to-ratio conversion, and formatting helpers
 * for independent playback speed and pitch controls.
 */
object PlaybackSpeedPitch {
    const val MIN_SPEED = 0.5f
    const val MAX_SPEED = 2.0f
    const val DEFAULT_SPEED = 1.0f
    const val SPEED_STEP = 0.05f

    const val MIN_PITCH_SEMITONES = -6.0f
    const val MAX_PITCH_SEMITONES = 6.0f
    const val DEFAULT_PITCH_SEMITONES = 0.0f
    const val PITCH_STEP_SEMITONES = 0.5f

    private const val EPSILON = 0.001f

    fun clampSpeed(speed: Float): Float {
        if (!speed.isFinite()) return DEFAULT_SPEED
        return speed.coerceIn(MIN_SPEED, MAX_SPEED)
    }

    fun snapSpeed(speed: Float): Float {
        val clamped = clampSpeed(speed)
        val steps = (clamped / SPEED_STEP).roundToInt()
        return clampSpeed(steps * SPEED_STEP)
    }

    fun clampPitchSemitones(semitones: Float): Float {
        if (!semitones.isFinite()) return DEFAULT_PITCH_SEMITONES
        return semitones.coerceIn(MIN_PITCH_SEMITONES, MAX_PITCH_SEMITONES)
    }

    fun snapPitchSemitones(semitones: Float): Float {
        val clamped = clampPitchSemitones(semitones)
        val steps = (clamped / PITCH_STEP_SEMITONES).roundToInt()
        return clampPitchSemitones(steps * PITCH_STEP_SEMITONES)
    }

    fun semitonesToPitchRatio(semitones: Float): Float {
        val clamped = clampPitchSemitones(semitones)
        if (abs(clamped) < EPSILON) return 1.0f
        return 2.0.pow(clamped / 12.0).toFloat()
    }

    fun isModified(speed: Float, pitchSemitones: Float): Boolean =
        abs(clampSpeed(speed) - DEFAULT_SPEED) > EPSILON ||
            abs(clampPitchSemitones(pitchSemitones) - DEFAULT_PITCH_SEMITONES) > EPSILON

    fun formatSpeed(speed: Float): String {
        val snapped = snapSpeed(speed)
        val hundredths = (snapped * 100f).roundToInt()
        return if (hundredths % 10 == 0) {
            String.format(Locale.US, "%.1fx", snapped)
        } else {
            String.format(Locale.US, "%.2fx", snapped)
        }
    }

    fun formatPitchSemitones(semitones: Float): String {
        val snapped = snapPitchSemitones(semitones)
        if (abs(snapped) < EPSILON) return "0 st"
        val sign = if (snapped > 0f) "+" else "-"
        return "$sign${formatHalfStepNumber(abs(snapped))} st"
    }

    fun formatOptionsButtonStateDescription(speed: Float, pitchSemitones: Float): String? {
        if (!isModified(speed, pitchSemitones)) return null
        val speedText = formatSpeed(speed)
        val snappedPitch = snapPitchSemitones(pitchSemitones)
        val pitchText = when {
            abs(snappedPitch) < EPSILON -> "0"
            snappedPitch > 0f -> "plus ${formatHalfStepNumber(snappedPitch)}"
            else -> "minus ${formatHalfStepNumber(abs(snappedPitch))}"
        }
        return "Speed $speedText, pitch $pitchText"
    }

    private fun formatHalfStepNumber(absValue: Float): String {
        val tenths = (absValue * 10f).roundToInt()
        return if (tenths % 10 == 0) {
            (tenths / 10).toString()
        } else {
            String.format(Locale.US, "%.1f", absValue)
        }
    }
}
