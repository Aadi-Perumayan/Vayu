package com.example.vayu.core.model

import androidx.compose.runtime.Immutable
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

const val MIN_RECAP_COUNTED_PLAYS: Int = 5

sealed interface RecapPeriod {
    val storageKey: String
    val startDate: LocalDate
    val endDate: LocalDate

    data class Month(val yearMonth: YearMonth) : RecapPeriod {
        override val storageKey: String = yearMonth.toString() // e.g. "2026-03"
        override val startDate: LocalDate = yearMonth.atDay(1)
        override val endDate: LocalDate = yearMonth.atEndOfMonth()
    }

    data class Year(val year: Int) : RecapPeriod {
        override val storageKey: String = year.toString() // e.g. "2026"
        override val startDate: LocalDate = LocalDate.of(year, 1, 1)
        override val endDate: LocalDate = LocalDate.of(year, 12, 31)
    }
}

@Immutable
data class RecapRankedItem(
    val title: String,
    val subtitle: String?,
    val playCount: Int,
    val totalListenedMs: Long,
)

@Immutable
data class RecapActiveMonth(
    val yearMonth: YearMonth,
    val formattedMonth: String,
    val totalListenedMs: Long,
    val formattedDuration: String,
)

@Immutable
data class RecapStatistics(
    val period: RecapPeriod,
    val isPreview: Boolean,
    val countedPlaysCount: Int,
    val totalListenedMs: Long,
    val formattedTotalTime: String,
    val songsAddedCount: Int,
    val topTracks: List<RecapRankedItem>,
    val topArtists: List<RecapRankedItem>,
    val listening: MonthlyListeningStats,
    val obsession: MonthlyObsessionStats,
    val freshAndDiscovery: MonthlyFreshAndDiscoveryStats,
    val weekendAndMovers: MonthlyWeekendAndMoversStats,
    val mostActiveMonth: RecapActiveMonth?,
    val bestStreakDays: Int,
    val periodSessions: List<StatsPlayHistoryRow>,
    val referenceTodayDate: LocalDate,
)

/**
 * Resolves the latest completed recap period for the current local date.
 * In January, this is the previous calendar year; in Feb–Dec, the previous calendar month.
 */
fun resolveLatestRecapPeriod(
    nowEpochMs: Long,
    utcOffsetMinutes: Int,
): RecapPeriod {
    val today = currentLocalDate(nowEpochMs, utcOffsetMinutes)
    return if (today.monthValue == 1) {
        RecapPeriod.Year(today.year - 1)
    } else {
        RecapPeriod.Month(YearMonth.from(today).minusMonths(1))
    }
}

/**
 * Returns the pending [RecapPeriod] if it has not yet been marked shown in [lastShownPeriodKey]
 * and has at least [MIN_RECAP_COUNTED_PLAYS] counted plays in [sessions].
 */
fun resolvePendingRecapPeriod(
    nowEpochMs: Long,
    utcOffsetMinutes: Int,
    lastShownPeriodKey: String?,
    sessions: List<StatsPlayHistoryRow>,
): RecapPeriod? {
    val target = resolveLatestRecapPeriod(nowEpochMs, utcOffsetMinutes)
    if (lastShownPeriodKey == target.storageKey) return null
    return if (hasEnoughRecapPlays(target, sessions)) target else null
}

fun hasEnoughRecapPlays(
    period: RecapPeriod,
    sessions: List<StatsPlayHistoryRow>,
): Boolean {
    var counted = 0
    for (session in sessions) {
        if (!session.counted) continue
        val date = sessionLocalDate(session)
        if (!date.isBefore(period.startDate) && !date.isAfter(period.endDate)) {
            counted++
            if (counted >= MIN_RECAP_COUNTED_PLAYS) return true
        }
    }
    return false
}

/**
 * Computes milliseconds from [nowEpochMs] until the next local month start (00:00:00 on the 1st).
 */
fun millisUntilNextLocalMonthStart(
    nowEpochMs: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
): Long {
    val nowZoned = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId)
    val nextMonthStart = nowZoned.toLocalDate()
        .withDayOfMonth(1)
        .plusMonths(1)
        .atStartOfDay(zoneId)
        .toInstant()
        .toEpochMilli()
    return (nextMonthStart - nowEpochMs).coerceAtLeast(1_000L)
}

fun computeRecapStatistics(
    period: RecapPeriod,
    sessions: List<StatsPlayHistoryRow>,
    tracks: List<StatsTrackRow>,
    nowEpochMs: Long,
    currentUtcOffsetMinutes: Int,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
    isPreview: Boolean = false,
): RecapStatistics? {
    val todayDate = currentLocalDate(nowEpochMs, currentUtcOffsetMinutes)
    val sortedAll = sessions.withIndex()
        .sortedWith(
            compareBy<IndexedValue<StatsPlayHistoryRow>> { it.value.startedAt }
                .thenBy { it.index },
        )
        .map { it.value }

    val periodSessionsWithDate = ArrayList<Pair<StatsPlayHistoryRow, LocalDate>>()
    val periodSessions = ArrayList<StatsPlayHistoryRow>()
    var countedPlays = 0
    var totalListenedMs = 0L

    for (session in sortedAll) {
        val date = sessionLocalDate(session)
        if (!date.isBefore(period.startDate) && !date.isAfter(period.endDate)) {
            periodSessionsWithDate += session to date
            periodSessions += session
            if (session.counted) countedPlays++
            totalListenedMs += session.listenedMs.coerceAtLeast(0L)
        }
    }

    if (!isPreview && countedPlays < MIN_RECAP_COUNTED_PLAYS) {
        return null
    }
    if (isPreview && periodSessions.isEmpty()) {
        return null
    }

    val songsAddedCount = tracks.count { track ->
        val addedYm = dateAddedMsToYearMonth(normalizeDateAddedSecToMs(track.dateAddedSec), zoneId)
        if (addedYm == null) {
            false
        } else {
            val startYm = YearMonth.from(period.startDate)
            val endYm = YearMonth.from(period.endDate)
            !addedYm.isBefore(startYm) && !addedYm.isAfter(endYm)
        }
    }

    val topTracks = computeRecapTopTracks(periodSessions)
    val topArtists = computeRecapTopArtists(periodSessions)
    val bestStreakDays = computeBestStreakDays(periodSessionsWithDate)

    val referenceMonth = when (period) {
        is RecapPeriod.Month -> period.yearMonth
        is RecapPeriod.Year -> YearMonth.of(period.year, 12)
    }

    val monthlyEquivalent = computeMonthlyStatistics(
        sessions = if (period is RecapPeriod.Month) {
            sortedAll
        } else {
            // For yearly recap, reuse monthly stat helpers over all sessions mapped into the period
            sortedAll
        },
        selectedMonth = referenceMonth,
        nowEpochMs = nowEpochMs,
        currentUtcOffsetMinutes = currentUtcOffsetMinutes,
        locale = locale,
        tracks = tracks,
        zoneId = zoneId,
    )

    val listeningStats = if (period is RecapPeriod.Month) {
        monthlyEquivalent.listening
    } else {
        val yearPeriod = period as RecapPeriod.Year
        val activeDates = periodSessionsWithDate
            .filter { it.first.listenedMs > 0L }
            .groupBy { it.second }
        val busiest = activeDates.maxByOrNull { (_, list) -> list.sumOf { it.first.listenedMs.coerceAtLeast(0L) } }
        val dayFmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        val denominator = if (isPreview && todayDate.year == yearPeriod.year) {
            todayDate.dayOfYear.coerceAtLeast(1)
        } else {
            if (LocalDate.of(yearPeriod.year, 1, 1).isLeapYear) 366 else 365
        }
        MonthlyListeningStats(
            hasData = periodSessions.isNotEmpty(),
            totalListenedMs = totalListenedMs,
            formattedTotalTime = formatRecapDuration(totalListenedMs, locale),
            comparisonPercent = null,
            isPreviousMonthPartlyRecorded = false,
            activeDaysCount = activeDates.size,
            activeDaysDenominator = denominator,
            isCurrentMonth = isPreview,
            mostActiveDay = busiest?.let { (date, list) ->
                val ms = list.sumOf { it.first.listenedMs.coerceAtLeast(0L) }
                MostActiveDayStats(
                    date = date,
                    formattedDate = date.format(dayFmt),
                    totalListenedMs = ms,
                    formattedDuration = formatRecapDuration(ms, locale),
                )
            },
        )
    }

    val mostActiveMonth = if (period is RecapPeriod.Year) {
        val byMonth = periodSessionsWithDate.groupBy { YearMonth.from(it.second) }
        val best = byMonth.maxByOrNull { (_, list) -> list.sumOf { it.first.listenedMs.coerceAtLeast(0L) } }
        best?.let { (ym, list) ->
            val ms = list.sumOf { it.first.listenedMs.coerceAtLeast(0L) }
            RecapActiveMonth(
                yearMonth = ym,
                formattedMonth = ym.atDay(1).format(DateTimeFormatter.ofPattern("MMMM", locale)),
                totalListenedMs = ms,
                formattedDuration = formatRecapDuration(ms, locale),
            )
        }
    } else {
        null
    }

    return RecapStatistics(
        period = period,
        isPreview = isPreview,
        countedPlaysCount = countedPlays,
        totalListenedMs = totalListenedMs,
        formattedTotalTime = formatRecapDuration(totalListenedMs, locale),
        songsAddedCount = songsAddedCount,
        topTracks = topTracks,
        topArtists = topArtists,
        listening = listeningStats,
        obsession = monthlyEquivalent.obsession,
        freshAndDiscovery = monthlyEquivalent.freshAndDiscovery.copy(freshCount = songsAddedCount),
        weekendAndMovers = monthlyEquivalent.weekendAndMovers,
        mostActiveMonth = mostActiveMonth,
        bestStreakDays = bestStreakDays,
        periodSessions = periodSessions,
        referenceTodayDate = if (isPreview) todayDate else period.endDate,
    )
}

private fun computeRecapTopTracks(
    sessions: List<StatsPlayHistoryRow>,
    limit: Int = 5,
): List<RecapRankedItem> {
    val grouped = LinkedHashMap<String, MutableList<StatsPlayHistoryRow>>()
    for (s in sessions) {
        if (!s.counted) continue
        val title = s.title?.trim().orEmpty()
        if (title.isEmpty()) continue
        val artist = s.artist?.trim().orEmpty()
        val key = "${s.trackId ?: -1L}|${title.lowercase()}|${artist.lowercase()}"
        grouped.getOrPut(key) { mutableListOf() }.add(s)
    }
    return grouped.values
        .map { rows ->
            val first = rows.first()
            RecapRankedItem(
                title = first.title.orEmpty(),
                subtitle = first.artist?.takeIf { it.isNotBlank() },
                playCount = rows.size,
                totalListenedMs = rows.sumOf { it.listenedMs.coerceAtLeast(0L) },
            )
        }
        .sortedWith(compareByDescending<RecapRankedItem> { it.playCount }.thenByDescending { it.totalListenedMs })
        .take(limit)
}

private fun computeRecapTopArtists(
    sessions: List<StatsPlayHistoryRow>,
    limit: Int = 5,
): List<RecapRankedItem> {
    val grouped = LinkedHashMap<String, MutableList<StatsPlayHistoryRow>>()
    for (s in sessions) {
        if (!s.counted) continue
        val artist = s.artist?.trim().orEmpty()
        if (artist.isEmpty()) continue
        grouped.getOrPut(artist.lowercase()) { mutableListOf() }.add(s)
    }
    return grouped.values
        .map { rows ->
            RecapRankedItem(
                title = rows.first().artist.orEmpty(),
                subtitle = null,
                playCount = rows.size,
                totalListenedMs = rows.sumOf { it.listenedMs.coerceAtLeast(0L) },
            )
        }
        .sortedWith(compareByDescending<RecapRankedItem> { it.playCount }.thenByDescending { it.totalListenedMs })
        .take(limit)
}

private fun computeBestStreakDays(
    sessionsWithDate: List<Pair<StatsPlayHistoryRow, LocalDate>>,
): Int {
    val uniqueDates = sessionsWithDate
        .asSequence()
        .filter { it.first.counted }
        .map { it.second }
        .distinct()
        .sorted()
        .toList()
    if (uniqueDates.isEmpty()) return 0
    var best = 1
    var current = 1
    for (i in 1 until uniqueDates.size) {
        if (ChronoUnit.DAYS.between(uniqueDates[i - 1], uniqueDates[i]) == 1L) {
            current++
            if (current > best) best = current
        } else {
            current = 1
        }
    }
    return best
}

private fun formatRecapDuration(ms: Long, locale: Locale): String {
    val totalMinutes = (ms / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return if (hours > 0L) {
        String.format(locale, "%dh %dm", hours, mins)
    } else {
        String.format(locale, "%dm", mins)
    }
}
