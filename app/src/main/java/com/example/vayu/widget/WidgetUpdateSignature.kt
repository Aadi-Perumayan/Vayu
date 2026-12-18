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

    fun shouldTickProgress(
        isPlaying: Boolean,
        isScreenOn: Boolean,
        hasWidgetInstances: Boolean,
    ): Boolean = isPlaying && isScreenOn && hasWidgetInstances
}
