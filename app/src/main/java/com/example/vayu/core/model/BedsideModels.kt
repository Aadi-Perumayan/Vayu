package com.example.vayu.core.model

import java.util.Locale

enum class BedsideBrightness(
    val label: String,
    val windowBrightness: Float,
) {
    LOW(label = "Low", windowBrightness = 0.08f),
    VERY_LOW(label = "Very low", windowBrightness = 0.02f),
}

enum class BedsideClockFormat(
    val label: String,
) {
    SYSTEM(label = "System"),
    H12(label = "12-hour"),
    H24(label = "24-hour"),
}

data class BedsideClockDisplay(
    val timeText: String,
    val amPmLabel: String?,
)

object BedsideDefaults {
    const val TIMER_OFF = 0
    const val TIMER_END_OF_TRACK = -1
    const val DEFAULT_TIMER_MINUTES = 30
    val MINUTE_PRESETS = listOf(15, 30, 45, 60)

    fun clampTimerMinutes(raw: Int): Int = when {
        raw == TIMER_OFF -> TIMER_OFF
        raw == TIMER_END_OF_TRACK -> TIMER_END_OF_TRACK
        else -> raw.coerceIn(1, 720)
    }
}

object BedsideMath {
    const val MAX_BURN_IN_OFFSET_DP = 6

    private val BURN_IN_OFFSETS_DP = listOf(
        0 to 0,
        3 to -3,
        6 to 0,
        3 to 3,
        0 to 6,
        -3 to 3,
        -6 to 0,
        -3 to -3,
        0 to -6,
        4 to -2,
        -4 to 2,
        2 to 5,
    )

    val BURN_IN_PATTERN_SIZE: Int = BURN_IN_OFFSETS_DP.size

    fun msUntilNextMinute(second: Int, millisecond: Int): Long {
        val safeSec = second.coerceIn(0, 59)
        val safeMs = millisecond.coerceIn(0, 999)
        return (((60 - safeSec) * 1000L) - safeMs).coerceAtLeast(100L)
    }

    fun burnInOffsetDp(step: Int): Pair<Int, Int> {
        val safeIdx = ((step % BURN_IN_PATTERN_SIZE) + BURN_IN_PATTERN_SIZE) % BURN_IN_PATTERN_SIZE
        return BURN_IN_OFFSETS_DP[safeIdx]
    }

    fun burnInOffsetForTime(hour24: Int, minute: Int): Pair<Int, Int> {
        val totalMinutes = (hour24.coerceIn(0, 23) * 60) + minute.coerceIn(0, 59)
        return burnInOffsetDp(totalMinutes)
    }

    fun formatClock(
        hour24: Int,
        minute: Int,
        format: BedsideClockFormat,
        systemIs24Hour: Boolean,
        locale: Locale = Locale.getDefault(),
    ): BedsideClockDisplay {
        val safeHour = hour24.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val use24Hour = when (format) {
            BedsideClockFormat.SYSTEM -> systemIs24Hour
            BedsideClockFormat.H12 -> false
            BedsideClockFormat.H24 -> true
        }
        return if (use24Hour) {
            BedsideClockDisplay(
                timeText = String.format(locale, "%02d:%02d", safeHour, safeMinute),
                amPmLabel = null,
            )
        } else {
            val hour12 = when {
                safeHour == 0 -> 12
                safeHour > 12 -> safeHour - 12
                else -> safeHour
            }
            val amPm = if (safeHour < 12) "AM" else "PM"
            BedsideClockDisplay(
                timeText = String.format(locale, "%d:%02d", hour12, safeMinute),
                amPmLabel = amPm,
            )
        }
    }
}

data class BedsideBatteryInfo(
    val percent: Int,
    val isCharging: Boolean,
)

object BedsideBatteryMath {
    const val STATUS_CHARGING = 2
    const val STATUS_FULL = 5

    fun calculatePercent(level: Int, scale: Int): Int? {
        if (level < 0 || scale <= 0) return null
        return ((level * 100L) / scale).toInt().coerceIn(0, 100)
    }

    fun isCharging(status: Int, plugged: Int): Boolean =
        status == STATUS_CHARGING || status == STATUS_FULL || plugged != 0

    fun fromRaw(level: Int, scale: Int, status: Int, plugged: Int): BedsideBatteryInfo? {
        val percent = calculatePercent(level, scale) ?: return null
        return BedsideBatteryInfo(
            percent = percent,
            isCharging = isCharging(status = status, plugged = plugged),
        )
    }

    fun contentDescription(info: BedsideBatteryInfo): String =
        if (info.isCharging) {
            "Battery ${info.percent} percent, charging"
        } else {
            "Battery ${info.percent} percent"
        }
}
