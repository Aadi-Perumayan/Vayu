package com.example.vayu.core.model

import com.example.vayu.playback.SessionEndReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

class ListeningStatisticsTest {

    private fun epochMs(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int = 0,
        offsetMinutes: Int = 0,
    ): Long {
        val offset = ZoneOffset.ofTotalSeconds(offsetMinutes * 60)
        return LocalDate.of(year, month, day)
            .atTime(hour, minute, second)
            .toInstant(offset)
            .toEpochMilli()
    }

    private fun session(
        startedAt: Long,
        utcOffsetMinutes: Int = 0,
        listenedMs: Long = 180_000L,
        counted: Boolean = true,
        endReason: SessionEndReason = SessionEndReason.FINISHED,
        trackId: Long? = 1L,
    ): StatsPlayHistoryRow = StatsPlayHistoryRow(
        trackId = trackId,
        title = "Song",
        artist = "Artist",
        genre = "Rock",
        startedAt = startedAt,
        utcOffsetMinutes = utcOffsetMinutes,
        listenedMs = listenedMs,
        endReason = endReason,
        counted = counted,
    )

    @Test
    fun streaks_emptyAndUncountedOnly_lackEnoughData() {
        val today = LocalDate.of(2026, 12, 7).toEpochDay()

        val empty = computeListeningStreaks(emptyList(), todayDayKey = today, locale = Locale.US)
        assertFalse(empty.hasEnoughData)
        assertEquals(0, empty.currentStreak)
        assertEquals(0, empty.bestStreak)
        assertEquals(0, empty.totalListeningDays)
        assertEquals(0, empty.listenedDaysInLast7)
        assertEquals(7, empty.last7Days.size)
        assertEquals(today - 6L, empty.last7Days.first().dayKey)
        assertEquals(today, empty.last7Days.last().dayKey)
        assertTrue(empty.last7Days.last().isToday)

        val uncountedOnly = computeListeningStreaks(
            listOf(
                session(
                    startedAt = epochMs(2026, 12, 7, 10, 0),
                    listenedMs = 5_000L,
                    counted = false,
                    endReason = SessionEndReason.SKIPPED,
                ),
            ),
            todayDayKey = today,
            locale = Locale.US,
        )
        assertFalse(uncountedOnly.hasEnoughData)
        assertEquals(0, uncountedOnly.totalListeningDays)
    }

    @Test
    fun streaks_singleDayAndGapsAndCurrentVsYesterdayVsBroken() {
        val today = LocalDate.of(2026, 12, 7).toEpochDay()

        // Single day on today
        val singleToday = computeListeningStreaks(
            listOf(session(epochMs(2026, 12, 7, 14, 0))),
            todayDayKey = today,
            locale = Locale.US,
        )
        assertTrue(singleToday.hasEnoughData)
        assertEquals(1, singleToday.currentStreak)
        assertEquals(1, singleToday.bestStreak)
        assertEquals(1, singleToday.totalListeningDays)
        assertEquals(1, singleToday.listenedDaysInLast7)
        assertEquals(listOf(false, false, false, false, false, false, true), singleToday.last7Days.map { it.isListeningDay })
        // Dec 7, 2026 is Monday -> last 7 days are Tue..Mon: T W T F S S M
        assertEquals(listOf("T", "W", "T", "F", "S", "S", "M"), singleToday.last7Days.map { it.weekdayInitial })

        // Current streak ending yesterday (today not played yet)
        val yesterdayRun = computeListeningStreaks(
            listOf(
                session(epochMs(2026, 12, 5, 9, 0)),
                session(epochMs(2026, 12, 6, 21, 0)),
            ),
            todayDayKey = today,
            locale = Locale.US,
        )
        assertEquals(2, yesterdayRun.currentStreak)
        assertEquals(2, yesterdayRun.bestStreak)
        assertEquals(2, yesterdayRun.totalListeningDays)

        // Broken streak (most recent counted play was 2 days ago)
        val broken = computeListeningStreaks(
            listOf(
                session(epochMs(2026, 12, 4, 12, 0)),
                session(epochMs(2026, 12, 5, 12, 0)),
            ),
            todayDayKey = today,
            locale = Locale.US,
        )
        assertEquals(0, broken.currentStreak)
        assertEquals(2, broken.bestStreak)
        assertEquals(2, broken.totalListeningDays)

        // Gap + best streak longer than current streak
        val gapAndLongerBest = computeListeningStreaks(
            listOf(
                session(epochMs(2026, 11, 1, 10, 0)),
                session(epochMs(2026, 11, 2, 10, 0)),
                session(epochMs(2026, 11, 3, 10, 0)),
                session(epochMs(2026, 11, 4, 10, 0)),
                session(epochMs(2026, 12, 6, 10, 0)),
                session(epochMs(2026, 12, 7, 10, 0)),
            ),
            todayDayKey = today,
            locale = Locale.US,
        )
        assertEquals(2, gapAndLongerBest.currentStreak)
        assertEquals(4, gapAndLongerBest.bestStreak)
        assertEquals(6, gapAndLongerBest.totalListeningDays)
        assertEquals(2, gapAndLongerBest.listenedDaysInLast7)
    }

    @Test
    fun streaks_multipleSessionsSameDayAndOffsetsCrossingMidnight() {
        // Today in UTC is 2026-12-07
        val today = LocalDate.of(2026, 12, 7).toEpochDay()

        // Positive offset (+05:30 = +330 min): 2026-12-06 20:00 UTC is 2026-12-07 01:30 local -> Dec 7
        val lateUtcPositiveOffset = Instant.parse("2026-12-06T20:00:00Z").toEpochMilli()
        // Negative offset (-05:00 = -300 min): 2026-12-07 02:00 UTC is 2026-12-06 21:00 local -> Dec 6
        val earlyUtcNegativeOffset = Instant.parse("2026-12-07T02:00:00Z").toEpochMilli()

        assertEquals(
            LocalDate.of(2026, 12, 7).toEpochDay(),
            localCalendarDayKey(lateUtcPositiveOffset, utcOffsetMinutes = 330),
        )
        assertEquals(
            LocalDate.of(2026, 12, 6).toEpochDay(),
            localCalendarDayKey(earlyUtcNegativeOffset, utcOffsetMinutes = -300),
        )

        // Same instant with two different offsets lands on two different days
        val sharedInstant = Instant.parse("2026-12-06T21:00:00Z").toEpochMilli()
        val dayPlus = localCalendarDayKey(sharedInstant, utcOffsetMinutes = 330) // Dec 7 02:30
        val dayMinus = localCalendarDayKey(sharedInstant, utcOffsetMinutes = -300) // Dec 6 16:00
        assertEquals(1L, dayPlus - dayMinus)

        val stats = computeListeningStreaks(
            sessions = listOf(
                session(startedAt = sharedInstant, utcOffsetMinutes = 330, counted = true),
                // Multiple sessions on Dec 7, plus an uncounted one
                session(startedAt = lateUtcPositiveOffset, utcOffsetMinutes = 330, counted = true),
                session(startedAt = lateUtcPositiveOffset + 60_000L, utcOffsetMinutes = 330, counted = false),
                // Same instant with negative offset lands on Dec 6
                session(startedAt = sharedInstant, utcOffsetMinutes = -300, counted = true),
            ),
            todayDayKey = today,
            locale = Locale.US,
        )
        assertEquals(2, stats.currentStreak)
        assertEquals(2, stats.bestStreak)
        assertEquals(2, stats.totalListeningDays)
    }

    @Test
    fun peakHours_emptyZeroLengthAndBelowThreshold() {
        val empty = computePeakListeningHours(emptyList(), is24Hour = false, locale = Locale.US)
        assertFalse(empty.hasEnoughData)
        assertEquals(0L, empty.totalListenedMs)
        assertTrue(empty.hourlyMinutes.all { it == 0.0 })

        val zeroAndShort = computePeakListeningHours(
            listOf(
                session(epochMs(2026, 12, 7, 10, 0), listenedMs = 0L, counted = false),
                session(epochMs(2026, 12, 7, 10, 5), listenedMs = MIN_PEAK_HOURS_LISTENED_MS - 1L, counted = true),
            ),
            is24Hour = false,
            locale = Locale.US,
        )
        assertFalse(zeroAndShort.hasEnoughData)
        assertEquals(MIN_PEAK_HOURS_LISTENED_MS - 1L, zeroAndShort.totalListenedMs)
    }

    @Test
    fun peakHours_singleSessionHourBoundaryAndMidnightWrap() {
        // Single session at 14:00 for exactly 10 minutes (threshold boundary)
        val single = computePeakListeningHours(
            listOf(
                session(
                    startedAt = epochMs(2026, 12, 7, 14, 15),
                    listenedMs = MIN_PEAK_HOURS_LISTENED_MS,
                ),
            ),
            is24Hour = false,
            locale = Locale.US,
        )
        assertTrue(single.hasEnoughData)
        assertEquals(14, single.peakHour)
        assertEquals(10.0, single.hourlyMinutes[14], 1e-6)
        assertEquals(ListeningHabitBlock.DAYTIME_LISTENER, single.habitBlock)
        assertEquals("2 pm", single.formattedPeakHour)

        // Crossing hour boundary + midnight wrap:
        // 23:45 for 40.5 minutes (2_430_000 ms) -> 15.0 min in hour 23, 25.5 min in hour 0
        val midnightWrap = computePeakListeningHours(
            listOf(
                session(
                    startedAt = epochMs(2026, 12, 7, 23, 45, offsetMinutes = 120),
                    utcOffsetMinutes = 120,
                    listenedMs = 2_430_000L,
                ),
            ),
            is24Hour = true,
            locale = Locale.US,
        )
        assertTrue(midnightWrap.hasEnoughData)
        assertEquals(15.0, midnightWrap.hourlyMinutes[23], 1e-6)
        assertEquals(25.5, midnightWrap.hourlyMinutes[0], 1e-6)
        assertEquals(0, midnightWrap.peakHour)
        assertEquals("00:00", midnightWrap.formattedPeakHour)
        assertEquals(ListeningHabitBlock.NIGHT_OWL, midnightWrap.habitBlock)

        // Hour boundary inside day: 09:45 for 30 minutes -> 15.0 min in 9, 15.0 min in 10
        val hourCross = computePeakListeningHours(
            listOf(
                session(
                    startedAt = epochMs(2026, 12, 7, 9, 45),
                    listenedMs = 30L * 60_000L,
                ),
            ),
            is24Hour = false,
            locale = Locale.US,
        )
        assertEquals(15.0, hourCross.hourlyMinutes[9], 1e-6)
        assertEquals(15.0, hourCross.hourlyMinutes[10], 1e-6)
        assertEquals(ListeningHabitBlock.EARLY_BIRD, hourCross.habitBlock)
    }

    @Test
    fun peakHours_habitBlockBoundariesAndTies() {
        // Exact block boundaries
        assertEquals(ListeningHabitBlock.NIGHT_OWL, habitBlockForHour(4)) // 04:59
        assertEquals(ListeningHabitBlock.EARLY_BIRD, habitBlockForHour(5)) // 05:00
        assertEquals(ListeningHabitBlock.EARLY_BIRD, habitBlockForHour(10)) // 10:59
        assertEquals(ListeningHabitBlock.DAYTIME_LISTENER, habitBlockForHour(11)) // 11:00
        assertEquals(ListeningHabitBlock.DAYTIME_LISTENER, habitBlockForHour(16)) // 16:59
        assertEquals(ListeningHabitBlock.EVENING_LISTENER, habitBlockForHour(17)) // 17:00
        assertEquals(ListeningHabitBlock.EVENING_LISTENER, habitBlockForHour(21)) // 21:59
        assertEquals(ListeningHabitBlock.NIGHT_OWL, habitBlockForHour(22)) // 22:00

        // Session starting at 04:59 for 10 min -> 1 min in 04 (Night Owl), 9 min in 05 (Early Bird)
        val cross0500 = computePeakListeningHours(
            listOf(session(epochMs(2026, 12, 7, 4, 59), listenedMs = 10L * 60_000L)),
        )
        assertEquals(1.0, cross0500.hourlyMinutes[4], 1e-6)
        assertEquals(9.0, cross0500.hourlyMinutes[5], 1e-6)
        assertEquals(ListeningHabitBlock.EARLY_BIRD, cross0500.habitBlock)

        // Tie breaking: Early Bird > Daytime Listener > Evening Listener > Night Owl
        val allTie = computePeakListeningHours(
            listOf(
                session(epochMs(2026, 12, 7, 6, 0), listenedMs = 10L * 60_000L),
                session(epochMs(2026, 12, 7, 12, 0), listenedMs = 10L * 60_000L),
                session(epochMs(2026, 12, 7, 18, 0), listenedMs = 10L * 60_000L),
                session(epochMs(2026, 12, 7, 23, 0), listenedMs = 10L * 60_000L),
            ),
        )
        assertEquals(ListeningHabitBlock.EARLY_BIRD, allTie.habitBlock)

        val dayVsEveningTie = computePeakListeningHours(
            listOf(
                session(epochMs(2026, 12, 7, 13, 0), listenedMs = 15L * 60_000L),
                session(epochMs(2026, 12, 7, 19, 0), listenedMs = 15L * 60_000L),
            ),
        )
        assertEquals(ListeningHabitBlock.DAYTIME_LISTENER, dayVsEveningTie.habitBlock)

        val eveningVsNightTie = computePeakListeningHours(
            listOf(
                session(epochMs(2026, 12, 7, 20, 0), listenedMs = 15L * 60_000L),
                session(epochMs(2026, 12, 7, 22, 0), listenedMs = 15L * 60_000L),
            ),
        )
        assertEquals(ListeningHabitBlock.EVENING_LISTENER, eveningVsNightTie.habitBlock)
    }

    @Test
    fun peakHours_axisAndPeakFormattingFor12And24Hour() {
        val h12 = computePeakListeningHours(
            listOf(session(epochMs(2026, 12, 7, 22, 0), listenedMs = 15L * 60_000L)),
            is24Hour = false,
            locale = Locale.US,
        )
        assertEquals(listOf("12 am", "6 am", "12 pm", "6 pm"), h12.axisLabels)
        assertEquals("10 pm", h12.formattedPeakHour)

        val h24 = computePeakListeningHours(
            listOf(session(epochMs(2026, 12, 7, 22, 0), listenedMs = 15L * 60_000L)),
            is24Hour = true,
            locale = Locale.US,
        )
        assertEquals(listOf("00:00", "06:00", "12:00", "18:00"), h24.axisLabels)
        assertEquals("22:00", h24.formattedPeakHour)
    }
}
