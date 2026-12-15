package com.example.vayu.core.model

import com.example.vayu.playback.SessionEndReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneOffset
import java.util.Locale

class RecapModelsTest {

    private fun localEpochMs(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        offsetMinutes: Int,
    ): Long {
        val ldt = LocalDateTime.of(year, month, day, hour, minute)
        return ldt.toInstant(ZoneOffset.ofTotalSeconds(offsetMinutes * 60)).toEpochMilli()
    }

    private fun countedSession(
        startedAt: Long,
        offsetMinutes: Int = 0,
        title: String = "Track",
        artist: String = "Artist",
        listenedMs: Long = 180_000L,
        counted: Boolean = true,
    ): StatsPlayHistoryRow = StatsPlayHistoryRow(
        trackId = 1L,
        title = title,
        artist = artist,
        genre = "Ambient",
        trackAddedAt = null,
        startedAt = startedAt,
        utcOffsetMinutes = offsetMinutes,
        listenedMs = listenedMs,
        endReason = SessionEndReason.FINISHED,
        counted = counted,
    )

    @Test
    fun readyLogic_resolvesPreviousMonthAndJanuaryYearlyCase() {
        // April 1 -> March
        val april1 = localEpochMs(2026, 4, 1, 0, 5, 330)
        assertEquals(
            RecapPeriod.Month(YearMonth.of(2026, 3)),
            resolveLatestRecapPeriod(april1, 330),
        )

        // January 15 -> Previous year (2025)
        val jan15 = localEpochMs(2026, 1, 15, 12, 0, 0)
        val janTarget = resolveLatestRecapPeriod(jan15, 0)
        assertEquals(RecapPeriod.Year(2025), janTarget)
        assertEquals("2025", janTarget.storageKey)
    }

    @Test
    fun pendingRecap_respectsShownMarkerAndMinimumPlaysGuard() {
        val april2 = localEpochMs(2026, 4, 2, 10, 0, 0)
        val march4Plays = (1..4).map { day ->
            countedSession(localEpochMs(2026, 3, day, 12, 0, 0))
        }
        // Below MIN_RECAP_COUNTED_PLAYS (5) -> null
        assertNull(resolvePendingRecapPeriod(april2, 0, null, march4Plays))

        // Add 5th uncounted play -> still null
        val withUncounted = march4Plays + countedSession(
            localEpochMs(2026, 3, 5, 12, 0, 0),
            counted = false,
        )
        assertNull(resolvePendingRecapPeriod(april2, 0, null, withUncounted))

        // Add 5th counted play -> ready!
        val march5Plays = march4Plays + countedSession(localEpochMs(2026, 3, 5, 12, 0, 0))
        assertEquals(
            RecapPeriod.Month(YearMonth.of(2026, 3)),
            resolvePendingRecapPeriod(april2, 0, null, march5Plays),
        )

        // Already marked shown -> null
        assertNull(resolvePendingRecapPeriod(april2, 0, "2026-03", march5Plays))
    }

    @Test
    fun dateRangeBoundary_includesPlayAt2359LocalOnLastDayUsingUtcOffset() {
        // -05:00 offset: March 31 23:59 local is April 1 04:59 UTC!
        // Must still count toward March 2026 because of its stored utcOffsetMinutes = -300.
        val offsetMin = -300
        val lateMarchPlay = countedSession(
            startedAt = localEpochMs(2026, 3, 31, 23, 59, offsetMin),
            offsetMinutes = offsetMin,
        )
        val fourEarlierPlays = (1..4).map { day ->
            countedSession(
                startedAt = localEpochMs(2026, 3, day, 14, 0, offsetMin),
                offsetMinutes = offsetMin,
            )
        }
        // April 1 00:01 local -> should NOT count toward March
        val aprilPlay = countedSession(
            startedAt = localEpochMs(2026, 4, 1, 0, 1, offsetMin),
            offsetMinutes = offsetMin,
        )

        val allSessions = fourEarlierPlays + lateMarchPlay + aprilPlay
        val stats = computeRecapStatistics(
            period = RecapPeriod.Month(YearMonth.of(2026, 3)),
            sessions = allSessions,
            tracks = emptyList(),
            nowEpochMs = localEpochMs(2026, 4, 2, 10, 0, offsetMin),
            currentUtcOffsetMinutes = offsetMin,
            locale = Locale.US,
        )

        assertNotNull(stats)
        assertEquals(5, stats!!.countedPlaysCount)
    }
}
