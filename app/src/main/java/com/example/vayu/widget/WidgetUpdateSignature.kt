package com.example.vayu.widget

import kotlin.math.roundToInt

data class WidgetUpdateSignature(
    val trackId: Long?,
    val isPlaying: Boolean,
    val colorTheme: String,
    val coverShape: String,
    val themeMode: String,
    val amoledBlack: Boolean,
    val isDark: Boolean,
    val hasCover: Boolean,
    val progressPercent: Int? = null,
    val elapsedSeconds: Long? = null,
)

object WidgetUpdateLogic {
    fun shouldUpdate(
        previous: WidgetUpdateSignature?,
        current: WidgetUpdateSignature,
    ): Boolean = previous != current
}

object WidgetProgressLogic {
    fun computeProgressFraction(
        positionMs: Long,
        durationMs: Long,
        hasTrack: Boolean,
    ): Float? {
        if (!hasTrack || durationMs <= 0L) return null
        return (positionMs.toDouble() / durationMs.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    fun progressBucketPercent(fraction: Float?): Int? {
        if (fraction == null) return null
        return (fraction.coerceIn(0f, 1f) * 100f).roundToInt().coerceIn(0, 100)
    }

    fun elapsedSecondBucket(
        positionMs: Long,
        durationMs: Long,
        hasTrack: Boolean,
    ): Long? {
        if (!hasTrack || durationMs <= 0L) return null
        return positionMs.coerceIn(0L, durationMs) / 1000L
    }

    fun formatTime(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%d:%02d".format(minutes, seconds)
        }
    }

    fun formatTimePair(positionMs: Long, durationMs: Long): Pair<String, String>? {
        if (durationMs <= 0L) return null
        val clampedPos = positionMs.coerceIn(0L, durationMs)
        return formatTime(clampedPos) to formatTime(durationMs)
    }

    fun ringSweepAngleDeg(fraction: Float): Float =
        fraction.coerceIn(0f, 1f) * 360f

    fun shouldTickProgress(
        isPlaying: Boolean,
        isScreenOn: Boolean,
        hasWidgetInstances: Boolean,
    ): Boolean = isPlaying && isScreenOn && hasWidgetInstances
}
