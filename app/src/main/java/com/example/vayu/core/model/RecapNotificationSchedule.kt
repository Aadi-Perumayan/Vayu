package com.example.vayu.core.model

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

private const val RECAP_NOTIFICATION_HOUR = 10
private const val RECAP_NOTIFICATION_MINUTE = 0

/**
 * Computes the next 10:00 local time on the 1st of the month.
 * If today is already the 1st and 10:00 local has not passed yet, returns today at 10:00 local.
 */
fun computeNextRecapNotificationTimeMs(
    nowEpochMs: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
): Long {
    val nowZoned = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId)
    val today = nowZoned.toLocalDate()
    val targetTime = LocalTime.of(RECAP_NOTIFICATION_HOUR, RECAP_NOTIFICATION_MINUTE)
    val targetDate = if (today.dayOfMonth == 1 && nowZoned.toLocalTime().isBefore(targetTime)) {
        today
    } else {
        today.withDayOfMonth(1).plusMonths(1)
    }
    return targetDate
        .atTime(targetTime)
        .atZone(zoneId)
        .toInstant()
        .toEpochMilli()
}
