package com.example.vayu.core.model

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

const val REPEAT_GAP_MS: Long = 120_000L
const val OBSESSION_MIN_PLAYS: Int = 2
const val MIN_PLAYS_FOR_RATIO: Int = 5
const val MOVERS_TOP_N: Int = 10
const val MIN_CLIMB: Int = 2
private const val MS_PER_MINUTE_LONG: Long = 60_000L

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
data class FreshAdditionTopTrack(
    val mediaStoreId: Long,
    val title: String,
    val artist: String,
    val playCount: Int,
)

@Immutable
data class MonthlyDiscoveryStats(
    val hasEnoughData: Boolean,
    val discoveryPlays: Int,
    val comfortPlays: Int,
    val discoveryPercentage: Int,
    val comfortPercentage: Int,
)

@Immutable
data class MonthlyFreshAndDiscoveryStats(
    val isCurrentMonth: Boolean,
    val freshCount: Int,
    val mostPlayedNewSong: FreshAdditionTopTrack?,
    val discovery: MonthlyDiscoveryStats,
)

enum class WeekendWeekdayVerdict {
    MORE_ON_WEEKENDS,
    MORE_ON_WEEKDAYS,
    EVENLY_SPLIT,
}

@Immutable
data class DayTypeListeningStats(
    val dayCount: Int,
    val totalListenedMs: Long,
    val averageMsPerDay: Long?,
    val formattedAveragePerDay: String?,
    val barFraction: Float,
    val topArtist: String?,
)

@Immutable
data class MonthlyWeekendWeekdayStats(
    val weekdays: DayTypeListeningStats,
    val weekends: DayTypeListeningStats,
    val verdict: WeekendWeekdayVerdict?,
)

enum class MonthlyMoverKind {
    CLIMBED,
    NEW_ENTRY,
    NO_PREVIOUS_MONTH,
    NONE,
}

@Immutable
data class MonthlyMoverItem(
    val kind: MonthlyMoverKind,
    val groupKey: String? = null,
    val trackId: Long? = null,
    val title: String? = null,
    val artist: String? = null,
    val currentRank: Int? = null,
    val previousRank: Int? = null,
)

@Immutable
data class MonthlyWeekendAndMoversStats(
    val hasData: Boolean,
    val isCurrentMonth: Boolean,
    val weekendWeekday: MonthlyWeekendWeekdayStats,
    val mover: MonthlyMoverItem,
)

@Immutable
data class MonthlyStatistics(
    val selectedMonth: YearMonth,
    val earliestMonth: YearMonth,
    val latestMonth: YearMonth,
    val isCurrentMonth: Boolean,
    val listening: MonthlyListeningStats,
    val obsession: MonthlyObsessionStats,
    val freshAndDiscovery: MonthlyFreshAndDiscoveryStats,
    val weekendAndMovers: MonthlyWeekendAndMoversStats,
)

/** Converts a millisecond date-added timestamp to a [YearMonth] using [zoneId]; non-positive or null values return null. */
fun dateAddedMsToYearMonth(
    dateAddedMs: Long?,
    zoneId: ZoneId = ZoneId.systemDefault(),
): YearMonth? {
    if (dateAddedMs == null || dateAddedMs <= 0L) return null
    return YearMonth.from(Instant.ofEpochMilli(dateAddedMs).atZone(zoneId))
}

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
    var totalMonthListenedMs: Long = 0L,
)

private data class MonthlyArtistAccum(
    val key: String,
    var displayName: String,
    var latestStartedAt: Long,
    var latestOrder: Int,
    var countedPlays: Int = 0,
    var totalListenedMs: Long = 0L,
)

private data class MonthlyRankedTrack(
    val rank: Int,
    val groupKey: String,
    val trackId: Long?,
    val title: String,
    val artist: String,
    val countedPlays: Int,
    val totalListenedMs: Long,
)

private data class DayTrackKey(
    val groupKey: String,
    val date: LocalDate,
)

private fun computeFreshAndDiscoveryStats(
    tracks: List<StatsTrackRow>,
    selectedMonthSessions: List<Pair<StatsPlayHistoryRow, LocalDate>>,
    selectedMonth: YearMonth,
    isCurrentMonth: Boolean,
    zoneId: ZoneId,
): MonthlyFreshAndDiscoveryStats {
    val freshTracks = ArrayList<StatsTrackRow>()
    for (track in tracks) {
        if (!track.isVisible) continue
        val addedMs = normalizeDateAddedSecToMs(track.dateAddedSec) ?: continue
        if (dateAddedMsToYearMonth(addedMs, zoneId) == selectedMonth) {
            freshTracks.add(track)
        }
    }

    val playsByTrackId = HashMap<Long, Int>()
    val listenedMsByTrackId = HashMap<Long, Long>()
    var discoveryPlays = 0
    var comfortPlays = 0

    for ((session, _) in selectedMonthSessions) {
        val tid = session.trackId
        if (tid != null) {
            listenedMsByTrackId[tid] = (listenedMsByTrackId[tid] ?: 0L) + session.listenedMs.coerceAtLeast(0L)
            if (session.counted) {
                playsByTrackId[tid] = (playsByTrackId[tid] ?: 0) + 1
            }
        }
        if (session.counted) {
            val addedMonth = dateAddedMsToYearMonth(session.trackAddedAt, zoneId)
            if (addedMonth != null) {
                if (addedMonth == selectedMonth) {
                    discoveryPlays += 1
                } else {
                    comfortPlays += 1
                }
            }
        }
    }

    val mostPlayedNew = freshTracks
        .asSequence()
        .mapNotNull { track ->
            val plays = playsByTrackId[track.mediaStoreId] ?: 0
            if (plays < 1) return@mapNotNull null
            Triple(
                track,
                plays,
                listenedMsByTrackId[track.mediaStoreId] ?: 0L,
            )
        }
        .minWithOrNull { a, b ->
            val playCmp = b.second.compareTo(a.second)
            if (playCmp != 0) return@minWithOrNull playCmp

            val msCmp = b.third.compareTo(a.third)
            if (msCmp != 0) return@minWithOrNull msCmp

            val titleA = cleanTrackTitle(a.first.title).lowercase(Locale.ROOT)
            val titleB = cleanTrackTitle(b.first.title).lowercase(Locale.ROOT)
            val titleCmp = titleA.compareTo(titleB)
            if (titleCmp != 0) return@minWithOrNull titleCmp

            a.first.mediaStoreId.compareTo(b.first.mediaStoreId)
        }
        ?.let { (track, plays, _) ->
            FreshAdditionTopTrack(
                mediaStoreId = track.mediaStoreId,
                title = cleanTrackTitle(track.title),
                artist = cleanTrackArtist(track.artist),
                playCount = plays,
            )
        }

    val qualifying = discoveryPlays + comfortPlays
    val hasEnoughDiscovery = qualifying >= MIN_PLAYS_FOR_RATIO
    val discoveryStats = if (hasEnoughDiscovery) {
        val pcts = largestRemainderPercentages(listOf(discoveryPlays, comfortPlays))
        MonthlyDiscoveryStats(
            hasEnoughData = true,
            discoveryPlays = discoveryPlays,
            comfortPlays = comfortPlays,
            discoveryPercentage = pcts[0],
            comfortPercentage = pcts[1],
        )
    } else {
        MonthlyDiscoveryStats(
            hasEnoughData = false,
            discoveryPlays = discoveryPlays,
            comfortPlays = comfortPlays,
            discoveryPercentage = 0,
            comfortPercentage = 0,
        )
    }

    return MonthlyFreshAndDiscoveryStats(
        isCurrentMonth = isCurrentMonth,
        freshCount = freshTracks.size,
        mostPlayedNewSong = mostPlayedNew,
        discovery = discoveryStats,
    )
}

private fun isWeekendDay(date: LocalDate): Boolean =
    date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY

private fun pickTopArtist(artists: Map<String, MonthlyArtistAccum>): String? =
    artists.values
        .asSequence()
        .filter { it.countedPlays > 0 }
        .minWithOrNull { a, b ->
            val playCmp = b.countedPlays.compareTo(a.countedPlays)
            if (playCmp != 0) return@minWithOrNull playCmp

            val msCmp = b.totalListenedMs.compareTo(a.totalListenedMs)
            if (msCmp != 0) return@minWithOrNull msCmp

            val nameCmp = a.displayName.lowercase(Locale.ROOT).compareTo(b.displayName.lowercase(Locale.ROOT))
            if (nameCmp != 0) return@minWithOrNull nameCmp

            a.key.compareTo(b.key)
        }
        ?.displayName

private fun computeWeekendWeekdayStats(
    selectedMonthSessions: List<Pair<StatsPlayHistoryRow, LocalDate>>,
    selectedMonth: YearMonth,
    isCurrentMonth: Boolean,
    todayDate: LocalDate,
    locale: Locale,
): MonthlyWeekendWeekdayStats {
    val lastDay = if (isCurrentMonth) {
        todayDate.dayOfMonth.coerceIn(1, selectedMonth.lengthOfMonth())
    } else {
        selectedMonth.lengthOfMonth()
    }
    var weekdayDays = 0
    var weekendDays = 0
    for (day in 1..lastDay) {
        if (isWeekendDay(selectedMonth.atDay(day))) {
            weekendDays += 1
        } else {
            weekdayDays += 1
        }
    }

    var weekdayListenedMs = 0L
    var weekendListenedMs = 0L
    val weekdayArtists = HashMap<String, MonthlyArtistAccum>()
    val weekendArtists = HashMap<String, MonthlyArtistAccum>()

    selectedMonthSessions.forEachIndexed { orderIdx, (session, date) ->
        val listened = session.listenedMs.coerceAtLeast(0L)
        val weekend = isWeekendDay(date)
        if (weekend) {
            weekendListenedMs += listened
        } else {
            weekdayListenedMs += listened
        }

        val trimmedArtist = session.artist?.trim()?.takeIf { it.isNotEmpty() } ?: return@forEachIndexed
        val artistKey = trimmedArtist.lowercase(Locale.ROOT)
        val targetMap = if (weekend) weekendArtists else weekdayArtists
        val existing = targetMap[artistKey]
        val countedDelta = if (session.counted) 1 else 0
        if (existing == null) {
            targetMap[artistKey] = MonthlyArtistAccum(
                key = artistKey,
                displayName = trimmedArtist,
                latestStartedAt = session.startedAt,
                latestOrder = orderIdx,
                countedPlays = countedDelta,
                totalListenedMs = listened,
            )
        } else {
            existing.countedPlays += countedDelta
            existing.totalListenedMs += listened
            if (session.startedAt > existing.latestStartedAt ||
                (session.startedAt == existing.latestStartedAt && orderIdx >= existing.latestOrder)
            ) {
                existing.latestStartedAt = session.startedAt
                existing.latestOrder = orderIdx
                existing.displayName = trimmedArtist
            }
        }
    }

    val weekdayAvgDouble = if (weekdayDays > 0) weekdayListenedMs.toDouble() / weekdayDays.toDouble() else null
    val weekendAvgDouble = if (weekendDays > 0) weekendListenedMs.toDouble() / weekendDays.toDouble() else null
    val maxAvg = listOfNotNull(weekdayAvgDouble, weekendAvgDouble).maxOrNull() ?: 0.0

    fun buildDayTypeStats(
        dayCount: Int,
        totalMs: Long,
        avgDouble: Double?,
        artists: Map<String, MonthlyArtistAccum>,
    ): DayTypeListeningStats {
        val avgMsRounded = avgDouble?.roundToLong()
        val formatted = avgDouble?.let { avg ->
            val roundedMinutes = (avg / MS_PER_MINUTE_LONG.toDouble()).roundToLong()
            formatRotationMinutes(roundedMinutes * MS_PER_MINUTE_LONG, locale)
        }
        val fraction = if (avgDouble != null && maxAvg > 0.0) {
            (avgDouble / maxAvg).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
        return DayTypeListeningStats(
            dayCount = dayCount,
            totalListenedMs = totalMs,
            averageMsPerDay = avgMsRounded,
            formattedAveragePerDay = formatted,
            barFraction = fraction,
            topArtist = pickTopArtist(artists),
        )
    }

    val verdict = if (weekdayAvgDouble != null && weekendAvgDouble != null) {
        val larger = maxOf(weekdayAvgDouble, weekendAvgDouble)
        val diff = abs(weekdayAvgDouble - weekendAvgDouble)
        when {
            diff * 100.0 <= larger * 5.0 -> WeekendWeekdayVerdict.EVENLY_SPLIT
            weekendAvgDouble > weekdayAvgDouble -> WeekendWeekdayVerdict.MORE_ON_WEEKENDS
            else -> WeekendWeekdayVerdict.MORE_ON_WEEKDAYS
        }
    } else {
        null
    }

    return MonthlyWeekendWeekdayStats(
        weekdays = buildDayTypeStats(weekdayDays, weekdayListenedMs, weekdayAvgDouble, weekdayArtists),
        weekends = buildDayTypeStats(weekendDays, weekendListenedMs, weekendAvgDouble, weekendArtists),
        verdict = verdict,
    )
}

private fun rankMonthTracks(sessions: List<StatsPlayHistoryRow>): List<MonthlyRankedTrack> {
    if (sessions.isEmpty()) return emptyList()
    val metas = HashMap<String, MonthlyTrackMeta>()
    sessions.forEachIndexed { idx, session ->
        val groupKey = buildTrackGroupKey(session)
        val listened = session.listenedMs.coerceAtLeast(0L)
        val countedDelta = if (session.counted) 1 else 0
        val existing = metas[groupKey]
        if (existing == null) {
            metas[groupKey] = MonthlyTrackMeta(
                groupKey = groupKey,
                trackId = session.trackId,
                title = cleanTrackTitle(session.title),
                artist = cleanTrackArtist(session.artist),
                latestStartedAt = session.startedAt,
                latestOrder = idx,
                totalMonthCountedPlays = countedDelta,
                totalMonthListenedMs = listened,
            )
        } else {
            existing.totalMonthCountedPlays += countedDelta
            existing.totalMonthListenedMs += listened
            if (session.startedAt > existing.latestStartedAt ||
                (session.startedAt == existing.latestStartedAt && idx >= existing.latestOrder)
            ) {
                existing.latestStartedAt = session.startedAt
                existing.latestOrder = idx
                existing.title = cleanTrackTitle(session.title)
                existing.artist = cleanTrackArtist(session.artist)
            }
        }
    }

    return metas.values
        .asSequence()
        .filter { it.totalMonthCountedPlays >= 1 }
        .sortedWith { a, b ->
            val playCmp = b.totalMonthCountedPlays.compareTo(a.totalMonthCountedPlays)
            if (playCmp != 0) return@sortedWith playCmp

            val msCmp = b.totalMonthListenedMs.compareTo(a.totalMonthListenedMs)
            if (msCmp != 0) return@sortedWith msCmp

            val titleCmp = a.title.lowercase(Locale.ROOT).compareTo(b.title.lowercase(Locale.ROOT))
            if (titleCmp != 0) return@sortedWith titleCmp

            val idCmp = (a.trackId ?: Long.MAX_VALUE).compareTo(b.trackId ?: Long.MAX_VALUE)
            if (idCmp != 0) return@sortedWith idCmp

            a.groupKey.compareTo(b.groupKey)
        }
        .mapIndexed { idx, meta ->
            MonthlyRankedTrack(
                rank = idx + 1,
                groupKey = meta.groupKey,
                trackId = meta.trackId,
                title = meta.title,
                artist = meta.artist,
                countedPlays = meta.totalMonthCountedPlays,
                totalListenedMs = meta.totalMonthListenedMs,
            )
        }
        .toList()
}

private fun computeMonthlyMover(
    selectedMonthSessions: List<StatsPlayHistoryRow>,
    previousMonthSessions: List<StatsPlayHistoryRow>,
): MonthlyMoverItem {
    val previousRanked = rankMonthTracks(previousMonthSessions)
    if (previousRanked.isEmpty()) {
        return MonthlyMoverItem(kind = MonthlyMoverKind.NO_PREVIOUS_MONTH)
    }

    val previousRankByKey = HashMap<String, Int>(previousRanked.size)
    for (entry in previousRanked) {
        previousRankByKey[entry.groupKey] = entry.rank
    }

    val currentRanked = rankMonthTracks(selectedMonthSessions)
    val candidates = currentRanked.filter { it.rank <= MOVERS_TOP_N && it.countedPlays >= 2 }

    val bestClimber = candidates
        .asSequence()
        .mapNotNull { cand ->
            val prevRank = previousRankByKey[cand.groupKey] ?: return@mapNotNull null
            val climb = prevRank - cand.rank
            if (climb < MIN_CLIMB) return@mapNotNull null
            Triple(cand, prevRank, climb)
        }
        .minWithOrNull { a, b ->
            val climbCmp = b.third.compareTo(a.third)
            if (climbCmp != 0) return@minWithOrNull climbCmp

            val rankCmp = a.first.rank.compareTo(b.first.rank)
            if (rankCmp != 0) return@minWithOrNull rankCmp

            val titleCmp = a.first.title.lowercase(Locale.ROOT).compareTo(b.first.title.lowercase(Locale.ROOT))
            if (titleCmp != 0) return@minWithOrNull titleCmp

            val idCmp = (a.first.trackId ?: Long.MAX_VALUE).compareTo(b.first.trackId ?: Long.MAX_VALUE)
            if (idCmp != 0) return@minWithOrNull idCmp

            a.first.groupKey.compareTo(b.first.groupKey)
        }

    if (bestClimber != null) {
        val (item, prevRank, _) = bestClimber
        return MonthlyMoverItem(
            kind = MonthlyMoverKind.CLIMBED,
            groupKey = item.groupKey,
            trackId = item.trackId,
            title = item.title,
            artist = item.artist,
            currentRank = item.rank,
            previousRank = prevRank,
        )
    }

    val bestNewEntry = candidates.firstOrNull { it.groupKey !in previousRankByKey }
    if (bestNewEntry != null) {
        return MonthlyMoverItem(
            kind = MonthlyMoverKind.NEW_ENTRY,
            groupKey = bestNewEntry.groupKey,
            trackId = bestNewEntry.trackId,
            title = bestNewEntry.title,
            artist = bestNewEntry.artist,
            currentRank = bestNewEntry.rank,
        )
    }

    return MonthlyMoverItem(kind = MonthlyMoverKind.NONE)
}

fun computeMonthlyStatistics(
    sessions: List<StatsPlayHistoryRow>,
    selectedMonth: YearMonth,
    nowEpochMs: Long,
    currentUtcOffsetMinutes: Int,
    locale: Locale = Locale.getDefault(),
    tracks: List<StatsTrackRow> = emptyList(),
    zoneId: ZoneId = ZoneId.systemDefault(),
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
    val previousMonthSessions = ArrayList<StatsPlayHistoryRow>()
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
                previousMonthSessions.add(session)
            }
        }
    }

    val activeDaysDenominator = if (isCurrentMonth) {
        todayDate.dayOfMonth.coerceAtLeast(1)
    } else {
        clampedMonth.lengthOfMonth()
    }

    val freshAndDiscovery = computeFreshAndDiscoveryStats(
        tracks = tracks,
        selectedMonthSessions = selectedMonthSessions,
        selectedMonth = clampedMonth,
        isCurrentMonth = isCurrentMonth,
        zoneId = zoneId,
    )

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
            freshAndDiscovery = freshAndDiscovery,
            weekendAndMovers = MonthlyWeekendAndMoversStats(
                hasData = false,
                isCurrentMonth = isCurrentMonth,
                weekendWeekday = MonthlyWeekendWeekdayStats(
                    weekdays = DayTypeListeningStats(0, 0L, null, null, 0f, null),
                    weekends = DayTypeListeningStats(0, 0L, null, null, 0f, null),
                    verdict = null,
                ),
                mover = MonthlyMoverItem(kind = MonthlyMoverKind.NONE),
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

    val weekendWeekday = computeWeekendWeekdayStats(
        selectedMonthSessions = selectedMonthSessions,
        selectedMonth = clampedMonth,
        isCurrentMonth = isCurrentMonth,
        todayDate = todayDate,
        locale = locale,
    )
    val mover = computeMonthlyMover(
        selectedMonthSessions = selectedMonthSessions.map { it.first },
        previousMonthSessions = previousMonthSessions,
    )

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
        freshAndDiscovery = freshAndDiscovery,
        weekendAndMovers = MonthlyWeekendAndMoversStats(
            hasData = true,
            isCurrentMonth = isCurrentMonth,
            weekendWeekday = weekendWeekday,
            mover = mover,
        ),
    )
}
