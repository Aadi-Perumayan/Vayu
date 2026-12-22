package com.example.vayu.core.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

const val POSTCARD_OBSESSION_WINDOW_MS: Long = 7L * 24L * 60L * 60L * 1000L
const val POSTCARD_OBSESSION_MIN_PLAYS: Int = 3
const val POSTCARD_PLAY_STREAK_MIN: Int = 2
const val POSTCARD_DAY_STREAK_MIN: Int = 2

/**
 * Lightweight play-history row for postcard computation.
 * [startedAt] must be epoch milliseconds; values <= 0 are treated as untimestamped and ignored.
 */
data class PostcardHistoryRow(
    val startedAt: Long,
    val trackId: Long?,
)

data class PostcardObsessionWindow(
    val windowStartMs: Long,
    val windowEndMs: Long,
    val playCount: Int,
)

data class SongPostcardStats(
    val trackId: Long,
    val firstPlayMs: Long? = null,
    val latestPlayMs: Long? = null,
    val totalPlays: Int = 0,
    val obsessionWindow: PostcardObsessionWindow? = null,
    val longestPlayStreak: Int? = null,
    val longestDayStreak: Int? = null,
    val historyStartMs: Long? = null,
) {
    val hasPlays: Boolean get() = totalPlays > 0
}

/**
 * Pure Kotlin builder for all-time song postcard statistics.
 * Input [history] is expected ordered by time ascending; if out of order it is sorted once.
 * Ignores rows with `startedAt <= 0L`.
 */
fun buildSongPostcard(
    history: List<PostcardHistoryRow>,
    targetTrackId: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
): SongPostcardStats {
    if (history.isEmpty() || targetTrackId <= 0L) {
        return SongPostcardStats(trackId = targetTrackId)
    }

    var isSorted = true
    var prevTs = Long.MIN_VALUE
    var timestampedCount = 0
    var historyStartMs: Long? = null
    for (row in history) {
        val ts = row.startedAt
        if (ts <= 0L) continue
        if (ts < prevTs) isSorted = false
        prevTs = ts
        timestampedCount++
        if (historyStartMs == null || ts < historyStartMs) {
            historyStartMs = ts
        }
    }

    if (timestampedCount == 0) {
        return SongPostcardStats(trackId = targetTrackId)
    }

    val ordered: List<PostcardHistoryRow> = if (isSorted) {
        history
    } else {
        history.filter { it.startedAt > 0L }.sortedBy { it.startedAt }
    }

    var firstPlayMs: Long? = null
    var latestPlayMs: Long? = null
    var totalPlays = 0
    var currentPlayStreak = 0
    var maxPlayStreak = 0

    // Collect target track timestamps (already non-decreasing because ordered is sorted).
    val targetTimestamps = ArrayList<Long>()

    // Track consecutive calendar days in a single pass.
    var prevEpochDay: Long? = null
    var currentDayStreak = 0
    var maxDayStreak = 0

    for (row in ordered) {
        val ts = row.startedAt
        if (ts <= 0L) continue

        if (row.trackId == targetTrackId) {
            if (firstPlayMs == null) firstPlayMs = ts
            latestPlayMs = ts
            totalPlays++
            targetTimestamps.add(ts)

            currentPlayStreak++
            if (currentPlayStreak > maxPlayStreak) {
                maxPlayStreak = currentPlayStreak
            }

            val epochDay = Instant.ofEpochMilli(ts).atZone(zoneId).toLocalDate().toEpochDay()
            if (prevEpochDay == null) {
                currentDayStreak = 1
                prevEpochDay = epochDay
            } else if (epochDay == prevEpochDay + 1L) {
                currentDayStreak++
                prevEpochDay = epochDay
            } else if (epochDay > prevEpochDay) {
                currentDayStreak = 1
                prevEpochDay = epochDay
            }
            if (currentDayStreak > maxDayStreak) {
                maxDayStreak = currentDayStreak
            }
        } else {
            currentPlayStreak = 0
        }
    }

    if (totalPlays == 0) {
        return SongPostcardStats(
            trackId = targetTrackId,
            historyStartMs = historyStartMs,
        )
    }

    val obsession = findBestObsessionWindow(targetTimestamps)

    return SongPostcardStats(
        trackId = targetTrackId,
        firstPlayMs = firstPlayMs,
        latestPlayMs = latestPlayMs,
        totalPlays = totalPlays,
        obsessionWindow = obsession,
        longestPlayStreak = maxPlayStreak.takeIf { it >= POSTCARD_PLAY_STREAK_MIN },
        longestDayStreak = maxDayStreak.takeIf { it >= POSTCARD_DAY_STREAK_MIN },
        historyStartMs = historyStartMs,
    )
}

/**
 * Sliding 168-hour (7-day) window over ascending play timestamps.
 * Ties pick the earliest window. Returns null if max count < [POSTCARD_OBSESSION_MIN_PLAYS].
 * Window end is defined as `windowStartMs + POSTCARD_OBSESSION_WINDOW_MS`.
 */
internal fun findBestObsessionWindow(sortedTimestamps: List<Long>): PostcardObsessionWindow? {
    val n = sortedTimestamps.size
    if (n < POSTCARD_OBSESSION_MIN_PLAYS) return null

    var bestCount = 0
    var bestStart = 0L
    var left = 0
    for (right in 0 until n) {
        val rightTs = sortedTimestamps[right]
        while (left <= right && rightTs - sortedTimestamps[left] >= POSTCARD_OBSESSION_WINDOW_MS) {
            left++
        }
        val count = right - left + 1
        if (count > bestCount) {
            bestCount = count
            bestStart = sortedTimestamps[left]
        }
    }

    if (bestCount < POSTCARD_OBSESSION_MIN_PLAYS) return null
    return PostcardObsessionWindow(
        windowStartMs = bestStart,
        windowEndMs = bestStart + POSTCARD_OBSESSION_WINDOW_MS,
        playCount = bestCount,
    )
}

fun formatPostcardDate(
    epochMs: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String {
    val date: LocalDate = Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate()
    return DateTimeFormatter.ofPattern("d MMM yyyy", locale).format(date)
}

fun formatPostcardGreetingMonth(
    epochMs: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String {
    val date: LocalDate = Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate()
    return DateTimeFormatter.ofPattern("MMMM yyyy", locale).format(date)
}

fun formatPostcardObsessionRange(
    window: PostcardObsessionWindow,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String {
    val startDate = Instant.ofEpochMilli(window.windowStartMs).atZone(zoneId).toLocalDate()
    val endDate = Instant.ofEpochMilli(window.windowEndMs).atZone(zoneId).toLocalDate()
    val startFmt = if (startDate.month == endDate.month && startDate.year == endDate.year) {
        DateTimeFormatter.ofPattern("d", locale).format(startDate)
    } else if (startDate.year == endDate.year) {
        DateTimeFormatter.ofPattern("d MMM", locale).format(startDate)
    } else {
        DateTimeFormatter.ofPattern("d MMM yyyy", locale).format(startDate)
    }
    val endFmt = if (startDate.year == endDate.year) {
        DateTimeFormatter.ofPattern("d MMM", locale).format(endDate)
    } else {
        DateTimeFormatter.ofPattern("d MMM yyyy", locale).format(endDate)
    }
    return "${window.playCount} plays, $startFmt to $endFmt"
}

fun formatPostcardRepeat(streak: Int): String = "$streak in a row"

fun formatPostcardDayStreak(days: Int): String = "$days days in a row"
