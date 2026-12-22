package com.example.vayu.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Locale

class SongPostcardBuilderTest {
    private val utc = ZoneOffset.UTC

    private fun ms(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0): Long =
        LocalDateTime.of(year, month, day, hour, minute).toInstant(utc).toEpochMilli()

    @Test
    fun firstLatestAndTotalPlaysOnSimpleHistory() {
        val t1 = ms(2025, 1, 10, 9)
        val t2 = ms(2025, 1, 12, 10)
        val t3 = ms(2025, 2, 5, 18)
        val otherStart = ms(2025, 1, 1, 8)
        val history = listOf(
            PostcardHistoryRow(startedAt = otherStart, trackId = 99L),
            PostcardHistoryRow(startedAt = t1, trackId = 1L),
            PostcardHistoryRow(startedAt = t2, trackId = 2L),
            PostcardHistoryRow(startedAt = t2 + 60_000L, trackId = 1L),
            PostcardHistoryRow(startedAt = t3, trackId = 1L),
        )

        val result = buildSongPostcard(history, targetTrackId = 1L, zoneId = utc)
        assertTrue(result.hasPlays)
        assertEquals(t1, result.firstPlayMs)
        assertEquals(t3, result.latestPlayMs)
        assertEquals(3, result.totalPlays)
        assertEquals(otherStart, result.historyStartMs)
    }

    @Test
    fun obsessionWindowPicksDensestSevenDaysAndEarliestOnTie() {
        val w1a = ms(2025, 3, 1, 10)
        val w1b = ms(2025, 3, 2, 10)
        val w1c = ms(2025, 3, 3, 10)

        val w2a = ms(2025, 4, 1, 10)
        val w2b = ms(2025, 4, 2, 10)
        val w2c = ms(2025, 4, 3, 10)

        val tiedHistory = listOf(
            PostcardHistoryRow(w1a, 1L),
            PostcardHistoryRow(w1b, 1L),
            PostcardHistoryRow(w1c, 1L),
            PostcardHistoryRow(w2a, 1L),
            PostcardHistoryRow(w2b, 1L),
            PostcardHistoryRow(w2c, 1L),
        )
        val tied = buildSongPostcard(tiedHistory, targetTrackId = 1L, zoneId = utc).obsessionWindow
        assertNotNull(tied)
        assertEquals(3, tied!!.playCount)
        assertEquals(w1a, tied.windowStartMs)
        assertEquals(w1a + POSTCARD_OBSESSION_WINDOW_MS, tied.windowEndMs)

        // Add a 4th play inside the second window so it wins.
        val secondWinsHistory = tiedHistory + PostcardHistoryRow(ms(2025, 4, 4, 10), 1L)
        val secondWins = buildSongPostcard(secondWinsHistory, targetTrackId = 1L, zoneId = utc).obsessionWindow
        assertNotNull(secondWins)
        assertEquals(4, secondWins!!.playCount)
        assertEquals(w2a, secondWins.windowStartMs)
    }

    @Test
    fun obsessionWindowNullUnderThreePlays() {
        val history = listOf(
            PostcardHistoryRow(ms(2025, 3, 1, 10), 1L),
            PostcardHistoryRow(ms(2025, 3, 2, 10), 1L),
        )
        assertNull(buildSongPostcard(history, targetTrackId = 1L, zoneId = utc).obsessionWindow)
    }

    @Test
    fun playStreakCountsConsecutiveRowsAndResetsOnOtherTrack() {
        val base = ms(2025, 5, 1, 10)
        val history = listOf(
            PostcardHistoryRow(base, 1L),
            PostcardHistoryRow(base + 1_000L, 1L),
            PostcardHistoryRow(base + 2_000L, 2L),
            PostcardHistoryRow(base + 3_000L, 1L),
            PostcardHistoryRow(base + 4_000L, 1L),
            PostcardHistoryRow(base + 5_000L, 1L),
            PostcardHistoryRow(base + 6_000L, 3L),
            PostcardHistoryRow(base + 7_000L, 1L),
        )
        assertEquals(3, buildSongPostcard(history, targetTrackId = 1L, zoneId = utc).longestPlayStreak)

        val singleHistory = listOf(
            PostcardHistoryRow(base, 1L),
            PostcardHistoryRow(base + 1_000L, 2L),
            PostcardHistoryRow(base + 2_000L, 1L),
        )
        assertNull(buildSongPostcard(singleHistory, targetTrackId = 1L, zoneId = utc).longestPlayStreak)
    }

    @Test
    fun dayStreakCrossesMonthResetsOnGapDeduplicatesSameDayAndNullUnderTwo() {
        val history = listOf(
            PostcardHistoryRow(ms(2025, 1, 30, 9), 1L),
            PostcardHistoryRow(ms(2025, 1, 30, 21), 1L), // same day dedup
            PostcardHistoryRow(ms(2025, 1, 31, 12), 1L),
            PostcardHistoryRow(ms(2025, 2, 1, 8), 1L),
            PostcardHistoryRow(ms(2025, 2, 2, 15), 1L),
            // gap on Feb 3
            PostcardHistoryRow(ms(2025, 2, 4, 10), 1L),
            PostcardHistoryRow(ms(2025, 2, 5, 10), 1L),
        )
        assertEquals(4, buildSongPostcard(history, targetTrackId = 1L, zoneId = utc).longestDayStreak)

        val oneDayOnly = listOf(
            PostcardHistoryRow(ms(2025, 2, 10, 9), 1L),
            PostcardHistoryRow(ms(2025, 2, 10, 18), 1L),
        )
        assertNull(buildSongPostcard(oneDayOnly, targetTrackId = 1L, zoneId = utc).longestDayStreak)
    }

    @Test
    fun trackWithNoPlaysReturnsEmptyResult() {
        val earliest = ms(2025, 1, 5, 10)
        val history = listOf(
            PostcardHistoryRow(earliest, 2L),
            PostcardHistoryRow(ms(2025, 1, 6, 10), 3L),
        )
        val result = buildSongPostcard(history, targetTrackId = 1L, zoneId = utc)
        assertFalse(result.hasPlays)
        assertNull(result.firstPlayMs)
        assertNull(result.latestPlayMs)
        assertEquals(0, result.totalPlays)
        assertNull(result.obsessionWindow)
        assertNull(result.longestPlayStreak)
        assertNull(result.longestDayStreak)
        assertEquals(earliest, result.historyStartMs)
    }

    @Test
    fun untimestampedRowsAreIgnored() {
        val t1 = ms(2025, 6, 1, 12)
        val history = listOf(
            PostcardHistoryRow(0L, 1L),
            PostcardHistoryRow(-100L, 1L),
            PostcardHistoryRow(t1, 1L),
            PostcardHistoryRow(0L, 2L),
        )
        val result = buildSongPostcard(history, targetTrackId = 1L, zoneId = utc)
        assertEquals(1, result.totalPlays)
        assertEquals(t1, result.firstPlayMs)
        assertEquals(t1, result.latestPlayMs)
        assertEquals(t1, result.historyStartMs)
        assertNull(result.longestPlayStreak)
        assertNull(result.longestDayStreak)
    }

    @Test
    fun formattingHelpersProduceExpectedOutput() {
        val start = LocalDate.of(2025, 3, 3).atStartOfDay(utc).toInstant().toEpochMilli()
        val window = PostcardObsessionWindow(
            windowStartMs = start,
            windowEndMs = start + POSTCARD_OBSESSION_WINDOW_MS,
            playCount = 12,
        )
        assertEquals("12 plays, 3 to 10 Mar", formatPostcardObsessionRange(window, utc, Locale.ENGLISH))
        assertEquals("5 in a row", formatPostcardRepeat(5))
        assertEquals("4 days in a row", formatPostcardDayStreak(4))
        assertEquals("3 Mar 2025", formatPostcardDate(start, utc, Locale.ENGLISH))
        assertEquals("March 2025", formatPostcardGreetingMonth(start, utc, Locale.ENGLISH))
    }
}
