package com.example.vayu.core.model

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Immutable
data class HeatmapDayCell(
    val date: LocalDate?,
    val listenedMs: Long,
    val intensity: Float,
    val isFuture: Boolean,
    val isToday: Boolean,
    val contentDescription: String?,
)

@Immutable
data class MonthlyHeatmapData(
    val month: YearMonth,
    val monthLabel: String,
    val weekdayHeaders: List<String>,
    val cells: List<HeatmapDayCell>,
    val activeDaysCount: Int,
    val busiestDayMs: Long,
    val summaryDescription: String,
)

fun computeMonthlyHeatmap(
    sessions: List<StatsPlayHistoryRow>,
    month: YearMonth,
    todayDate: LocalDate,
    locale: Locale = Locale.getDefault(),
): MonthlyHeatmapData {
    val firstDayOfWeek = WeekFields.of(locale).firstDayOfWeek
    val weekdayOrder = (0 until 7).map { offset ->
        DayOfWeek.of(((firstDayOfWeek.value - 1 + offset) % 7) + 1)
    }
    val weekdayHeaders = weekdayOrder.map { dow ->
        dow.getDisplayName(TextStyle.NARROW, locale)
    }

    val dailyTotals = HashMap<LocalDate, Long>(31)
    for (session in sessions) {
        val date = sessionLocalDate(session)
        if (YearMonth.from(date) == month) {
            val added = session.listenedMs.coerceAtLeast(0L)
            if (added > 0L) {
                dailyTotals[date] = (dailyTotals[date] ?: 0L) + added
            }
        }
    }

    val busiestDayMs = dailyTotals.values.maxOrNull() ?: 0L
    val firstOfMonth = month.atDay(1)
    val leadingEmpty = ((firstOfMonth.dayOfWeek.value - firstDayOfWeek.value) + 7) % 7
    val daysInMonth = month.lengthOfMonth()
    val totalSlots = ((leadingEmpty + daysInMonth + 6) / 7) * 7

    val dayFormatter = DateTimeFormatter.ofPattern("MMMM d", locale)
    val monthLabel = month.atDay(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))

    val cells = ArrayList<HeatmapDayCell>(totalSlots)
    var activeDaysCount = 0
    for (slot in 0 until totalSlots) {
        val dayNum = slot - leadingEmpty + 1
        if (dayNum !in 1..daysInMonth) {
            cells += HeatmapDayCell(
                date = null,
                listenedMs = 0L,
                intensity = 0f,
                isFuture = false,
                isToday = false,
                contentDescription = null,
            )
        } else {
            val date = month.atDay(dayNum)
            val isFuture = date.isAfter(todayDate)
            val isToday = date == todayDate
            val ms = if (isFuture) 0L else (dailyTotals[date] ?: 0L)
            if (!isFuture && ms > 0L) activeDaysCount++
            val intensity = when {
                isFuture || ms <= 0L || busiestDayMs <= 0L -> 0f
                else -> (0.22f + 0.78f * (ms.toFloat() / busiestDayMs.toFloat())).coerceIn(0.22f, 1f)
            }
            val minutes = (ms / 60_000L).toInt()
            val formattedDate = date.format(dayFormatter)
            val cd = if (isFuture) {
                "$formattedDate, upcoming"
            } else {
                "$formattedDate, $minutes ${if (minutes == 1) "minute" else "minutes"}"
            }
            cells += HeatmapDayCell(
                date = date,
                listenedMs = ms,
                intensity = intensity,
                isFuture = isFuture,
                isToday = isToday,
                contentDescription = cd,
            )
        }
    }

    val summary = "$monthLabel listening heatmap, $activeDaysCount active ${if (activeDaysCount == 1) "day" else "days"}"
    return MonthlyHeatmapData(
        month = month,
        monthLabel = monthLabel,
        weekdayHeaders = weekdayHeaders,
        cells = cells,
        activeDaysCount = activeDaysCount,
        busiestDayMs = busiestDayMs,
        summaryDescription = summary,
    )
}
