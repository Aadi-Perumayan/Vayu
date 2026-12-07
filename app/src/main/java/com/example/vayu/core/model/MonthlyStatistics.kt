package com.example.vayu.core.model

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

const val REPEAT_GAP_MS: Long = 120_000L
const val OBSESSION_MIN_PLAYS: Int = 2

@Immutable
data class MostActiveDayStats(
    val date: LocalDate,
    val formattedDate: String,
    val totalListenedMs: Long,
    val formattedDuration: String,
)

@Immutable
data class MonthlyListeningStats(
    val hasData: Boolean,
    val totalListenedMs: Long,
    val formattedTotalTime: String,
    val comparisonPercent: Int?,
    val isPreviousMonthPartlyRecorded: Boolean,
    val activeDaysCount: Int,
    val activeDaysDenominator: Int,
    val isCurrentMonth: Boolean,
    val mostActiveDay: MostActiveDayStats?,
)

@Immutable
data class MonthlyObsessionItem(
    val groupKey: String,
    val trackId: Long?,
    val title: String,
    val artist: String,
    val playCount: Int,
    val formattedPeriodLabel: String,
)

@Immutable
data class MonthlyMostLoopedItem(
    val groupKey: String,
    val trackId: Long?,
    val title: String,
    val repeatCount: Int,
)

@Immutable
data class MonthlyObsessionStats(
    val hasData: Boolean,
    val mostPlayedInDay: MonthlyObsessionItem?,
    val mostPlayedInWeek: MonthlyObsessionItem?,
    val totalRepeats: Int,
    val repeatDaysCount: Int,
    val mostLooped: MonthlyMostLoopedItem?,
)

@Immutable
data class MonthlyStatistics(
    val selectedMonth: YearMonth,
    val earliestMonth: YearMonth,
    val latestMonth: YearMonth,
    val isCurrentMonth: Boolean,
    val listening: MonthlyListeningStats,
    val obsession: MonthlyObsessionStats,
)

fun sessionLocalDate(session: StatsPlayHistoryRow): LocalDate =
    LocalDate.ofEpochDay(localCalendarDayKey(session.startedAt, session.utcOffsetMinutes))

fun sessionYearMonth(session: StatsPlayHistoryRow): YearMonth =
    YearMonth.from(sessionLocalDate(session))

fun currentLocalDate(
    nowEpochMs: Long,
    currentUtcOffsetMinutes: Int,
): LocalDate = LocalDate.ofEpochDay(localCalendarDayKey(nowEpochMs, currentUtcOffsetMinutes))

fun currentYearMonth(
    nowEpochMs: Long,
    currentUtcOffsetMinutes: Int,
): YearMonth = YearMonth.from(currentLocalDate(nowEpochMs, currentUtcOffsetMinutes))

fun formatMonthPickerLabel(
    month: YearMonth,
    locale: Locale = Locale.getDefault(),
): String = DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(month)

fun resolveMonthlyRange(
    sessions: List<StatsPlayHistoryRow>,
    currentMonth: YearMonth,
): Pair<YearMonth, YearMonth> {
    if (sessions.isEmpty()) return currentMonth to currentMonth
    val earliestDate = sessions.minOf { sessionLocalDate(it) }
    val earliestMonth = YearMonth.from(earliestDate)
    return minOf(earliestMonth, currentMonth) to currentMonth
}

fun computeMonthOverMonthPercentChange(
    currentListenedMs: Long,
    previousListenedMs: Long,
    hasPreviousMonthSessions: Boolean,
): Int? {
    if (!hasPreviousMonthSessions) return null
    val safeCurrent = currentListenedMs.coerceAtLeast(0L)
    val safePrev = previousListenedMs.coerceAtLeast(0L)
    if (safePrev == 0L) {
        return if (safeCurrent == 0L) 0 else null
    }
    return (((safeCurrent - safePrev).toDouble() * 100.0) / safePrev.toDouble()).roundToInt()
}

private data class MonthlyTrackMeta(
    val groupKey: String,
    val trackId: Long?,
    var title: String,
    var artist: String,
    var latestStartedAt: Long,
    var latestOrder: Int,
    var totalMonthCountedPlays: Int = 0,
)

private data class DayTrackKey(
    val groupKey: String,
    val date: LocalDate,
)

fun computeMonthlyStatistics(
    sessions: List<StatsPlayHistoryRow>,
    selectedMonth: YearMonth,
    nowEpochMs: Long,
    currentUtcOffsetMinutes: Int,
    locale: Locale = Locale.getDefault(),
): MonthlyStatistics {
    val todayDate = currentLocalDate(nowEpochMs, currentUtcOffsetMinutes)
    val currentMonth = YearMonth.from(todayDate)
    val (earliestMonth, latestMonth) = resolveMonthlyRange(sessions, currentMonth)
    val clampedMonth = selectedMonth.coerceIn(earliestMonth, latestMonth)
    val isCurrentMonth = clampedMonth == currentMonth
    val previousMonth = clampedMonth.minusMonths(1)

    val sortedAll = sessions.withIndex()
        .sortedWith(
            compareBy<IndexedValue<StatsPlayHistoryRow>> { it.value.startedAt }
                .thenBy { it.index },
        )
        .map { it.value }

    val earliestLocalDate = sortedAll.minOfOrNull { sessionLocalDate(it) }
    val selectedMonthSessions = ArrayList<Pair<StatsPlayHistoryRow, LocalDate>>()
    var previousMonthListenedMs = 0L
    var hasPreviousMonthSessions = false

    for (session in sortedAll) {
        val date = sessionLocalDate(session)
        val ym = YearMonth.from(date)
        when (ym) {
            clampedMonth -> selectedMonthSessions.add(session to date)
            previousMonth -> {
                hasPreviousMonthSessions = true
                previousMonthListenedMs += session.listenedMs.coerceAtLeast(0L)
            }
        }
    }

    val activeDaysDenominator = if (isCurrentMonth) {
        todayDate.dayOfMonth.coerceAtLeast(1)
    } else {
        clampedMonth.lengthOfMonth()
    }

    if (selectedMonthSessions.isEmpty()) {
        return MonthlyStatistics(
            selectedMonth = clampedMonth,
            earliestMonth = earliestMonth,
            latestMonth = latestMonth,
            isCurrentMonth = isCurrentMonth,
            listening = MonthlyListeningStats(
                hasData = false,
                totalListenedMs = 0L,
                formattedTotalTime = formatRotationMinutes(0L, locale),
                comparisonPercent = null,
                isPreviousMonthPartlyRecorded = false,
                activeDaysCount = 0,
                activeDaysDenominator = activeDaysDenominator,
                isCurrentMonth = isCurrentMonth,
                mostActiveDay = null,
            ),
            obsession = MonthlyObsessionStats(
                hasData = false,
                mostPlayedInDay = null,
                mostPlayedInWeek = null,
                totalRepeats = 0,
                repeatDaysCount = 0,
                mostLooped = null,
            ),
        )
    }

    // Card 1: Listening time, comparison, active days, most active day
    var totalListenedMs = 0L
    val activeDays = HashSet<LocalDate>()
    val dayTotalsMs = HashMap<LocalDate, Long>()

    // Card 2: Obsession tracking
    val trackMetas = HashMap<String, MonthlyTrackMeta>()
    val dayTrackCounts = HashMap<DayTrackKey, Int>()
    val weekTrackCounts = HashMap<DayTrackKey, Int>()

    selectedMonthSessions.forEachIndexed { orderIdx, (session, date) ->
        val listened = session.listenedMs.coerceAtLeast(0L)
        totalListenedMs += listened
        dayTotalsMs[date] = (dayTotalsMs[date] ?: 0L) + listened

        if (session.counted) {
            activeDays.add(date)
        }

        val groupKey = buildTrackGroupKey(session)
        val existingMeta = trackMetas[groupKey]
        if (existingMeta == null) {
            trackMetas[groupKey] = MonthlyTrackMeta(
                groupKey = groupKey,
                trackId = session.trackId,
                title = cleanTrackTitle(session.title),
                artist = cleanTrackArtist(session.artist),
                latestStartedAt = session.startedAt,
                latestOrder = orderIdx,
                totalMonthCountedPlays = if (session.counted) 1 else 0,
            )
        } else {
            if (session.counted) {
                existingMeta.totalMonthCountedPlays += 1
            }
            if (session.startedAt > existingMeta.latestStartedAt ||
                (session.startedAt == existingMeta.latestStartedAt && orderIdx >= existingMeta.latestOrder)
            ) {
                existingMeta.latestStartedAt = session.startedAt
                existingMeta.latestOrder = orderIdx
                existingMeta.title = cleanTrackTitle(session.title)
                existingMeta.artist = cleanTrackArtist(session.artist)
            }
        }

        if (session.counted) {
            val dayKey = DayTrackKey(groupKey = groupKey, date = date)
            dayTrackCounts[dayKey] = (dayTrackCounts[dayKey] ?: 0) + 1

            val weekMonday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weekKey = DayTrackKey(groupKey = groupKey, date = weekMonday)
            weekTrackCounts[weekKey] = (weekTrackCounts[weekKey] ?: 0) + 1
        }
    }

    val comparisonPercent = computeMonthOverMonthPercentChange(
        currentListenedMs = totalListenedMs,
        previousListenedMs = previousMonthListenedMs,
        hasPreviousMonthSessions = hasPreviousMonthSessions,
    )
    val isPreviousMonthPartlyRecorded = comparisonPercent != null &&
        earliestLocalDate != null &&
        previousMonth.atDay(1).isBefore(earliestLocalDate)

    val mediumDateFmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    val shortDateFmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(locale)

    val mostActiveEntry = dayTotalsMs.entries.minWithOrNull(
        compareByDescending<Map.Entry<LocalDate, Long>> { it.value }
            .thenBy { it.key },
    )
    val mostActiveDay = mostActiveEntry?.let { (date, ms) ->
        MostActiveDayStats(
            date = date,
            formattedDate = mediumDateFmt.format(date),
            totalListenedMs = ms,
            formattedDuration = formatRotationMinutes(ms, locale),
        )
    }

    fun pickObsessionWinner(
        counts: Map<DayTrackKey, Int>,
        dateFormatter: DateTimeFormatter,
    ): MonthlyObsessionItem? {
        val winner = counts.entries
            .filter { it.value >= OBSESSION_MIN_PLAYS }
            .minWithOrNull { a, b ->
                val countCmp = b.value.compareTo(a.value)
                if (countCmp != 0) return@minWithOrNull countCmp

                val metaA = trackMetas.getValue(a.key.groupKey)
                val metaB = trackMetas.getValue(b.key.groupKey)

                val totalCmp = metaB.totalMonthCountedPlays.compareTo(metaA.totalMonthCountedPlays)
                if (totalCmp != 0) return@minWithOrNull totalCmp

                val titleCmp = metaA.title.lowercase(Locale.ROOT).compareTo(metaB.title.lowercase(Locale.ROOT))
                if (titleCmp != 0) return@minWithOrNull titleCmp

                val idCmp = (metaA.trackId ?: Long.MAX_VALUE).compareTo(metaB.trackId ?: Long.MAX_VALUE)
                if (idCmp != 0) return@minWithOrNull idCmp

                val keyCmp = metaA.groupKey.compareTo(metaB.groupKey)
                if (keyCmp != 0) return@minWithOrNull keyCmp

                a.key.date.compareTo(b.key.date)
            } ?: return null

        val meta = trackMetas.getValue(winner.key.groupKey)
        return MonthlyObsessionItem(
            groupKey = meta.groupKey,
            trackId = meta.trackId,
            title = meta.title,
            artist = meta.artist,
            playCount = winner.value,
            formattedPeriodLabel = dateFormatter.format(winner.key.date),
        )
    }

    // One-track repeat days across sortedAll (so month-boundary chains count in later session's month)
    var totalRepeats = 0
    val repeatDays = HashSet<LocalDate>()
    val repeatCountsByTrack = HashMap<String, Int>()

    for (i in 1 until sortedAll.size) {
        val prev = sortedAll[i - 1]
        val curr = sortedAll[i]
        val currDate = sessionLocalDate(curr)
        if (YearMonth.from(currDate) != clampedMonth) continue

        val prevKey = buildTrackGroupKey(prev)
        val currKey = buildTrackGroupKey(curr)
        if (prevKey != currKey) continue

        val prevEndMs = prev.startedAt + prev.listenedMs.coerceAtLeast(0L)
        val gapMs = curr.startedAt - prevEndMs
        if (gapMs <= REPEAT_GAP_MS) {
            totalRepeats += 1
            repeatDays.add(currDate)
            repeatCountsByTrack[currKey] = (repeatCountsByTrack[currKey] ?: 0) + 1
        }
    }

    val mostLooped = if (totalRepeats > 0) {
        repeatCountsByTrack.entries
            .minWithOrNull { a, b ->
                val countCmp = b.value.compareTo(a.value)
                if (countCmp != 0) return@minWithOrNull countCmp

                val metaA = trackMetas.getValue(a.key)
                val metaB = trackMetas.getValue(b.key)

                val titleCmp = metaA.title.lowercase(Locale.ROOT).compareTo(metaB.title.lowercase(Locale.ROOT))
                if (titleCmp != 0) return@minWithOrNull titleCmp

                val idCmp = (metaA.trackId ?: Long.MAX_VALUE).compareTo(metaB.trackId ?: Long.MAX_VALUE)
                if (idCmp != 0) return@minWithOrNull idCmp

                metaA.groupKey.compareTo(metaB.groupKey)
            }
            ?.let { (key, count) ->
                val meta = trackMetas.getValue(key)
                MonthlyMostLoopedItem(
                    groupKey = meta.groupKey,
                    trackId = meta.trackId,
                    title = meta.title,
                    repeatCount = count,
                )
            }
    } else {
        null
    }

    return MonthlyStatistics(
        selectedMonth = clampedMonth,
        earliestMonth = earliestMonth,
        latestMonth = latestMonth,
        isCurrentMonth = isCurrentMonth,
        listening = MonthlyListeningStats(
            hasData = true,
            totalListenedMs = totalListenedMs,
            formattedTotalTime = formatRotationMinutes(totalListenedMs, locale),
            comparisonPercent = comparisonPercent,
            isPreviousMonthPartlyRecorded = isPreviousMonthPartlyRecorded,
            activeDaysCount = activeDays.size,
            activeDaysDenominator = activeDaysDenominator,
            isCurrentMonth = isCurrentMonth,
            mostActiveDay = mostActiveDay,
        ),
        obsession = MonthlyObsessionStats(
            hasData = true,
            mostPlayedInDay = pickObsessionWinner(dayTrackCounts, mediumDateFmt),
            mostPlayedInWeek = pickObsessionWinner(weekTrackCounts, shortDateFmt),
            totalRepeats = totalRepeats,
            repeatDaysCount = repeatDays.size,
            mostLooped = mostLooped,
        ),
    )
}
