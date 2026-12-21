package com.example.vayu.core.model

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

const val ALL_TIME_LABEL = "All time"

/**
 * Computes `[startEpochMs, endEpochMs)` for a calendar [month] in [zoneId].
 * Start is inclusive (00:00 local on day 1); end is exclusive (00:00 local on day 1 of next month).
 */
fun monthBoundsEpochMs(
    month: YearMonth,
    zoneId: ZoneId = ZoneId.systemDefault(),
): Pair<Long, Long> {
    val startMs = month.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
    val endMs = month.plusMonths(1).atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
    return startMs to endMs
}

fun epochMsToYearMonth(
    epochMs: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
): YearMonth = YearMonth.from(Instant.ofEpochMilli(epochMs).atZone(zoneId))

/**
 * Left arrow is disabled when "All time" is selected (`selected == null`),
 * when there is no recorded play yet (`earliest == null`),
 * or when already on or before [earliest].
 */
fun canGoPrevMonth(
    selected: YearMonth?,
    earliest: YearMonth?,
): Boolean {
    if (selected == null || earliest == null) return false
    return selected.isAfter(earliest)
}

/**
 * Right arrow is disabled when "All time" is selected (`selected == null`),
 * or when already on or after [current].
 */
fun canGoNextMonth(
    selected: YearMonth?,
    current: YearMonth,
): Boolean {
    if (selected == null) return false
    return selected.isBefore(current)
}

/**
 * Formats a nullable [YearMonth] for the Stats month browser bar.
 * Returns "All time" when [month] is null, otherwise e.g. "March 2025" in [locale].
 */
fun formatStatsMonthLabel(
    month: YearMonth?,
    locale: Locale = Locale.getDefault(),
): String {
    if (month == null) return ALL_TIME_LABEL
    return DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(month)
}

/**
 * Parses a saved `"YYYY-MM"` key from SavedStateHandle back into a [YearMonth], or null for All time.
 */
fun parseSavedYearMonth(raw: String?): YearMonth? =
    raw?.takeIf { it.isNotBlank() }?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
