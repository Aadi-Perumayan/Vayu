package com.example.vayu.core.model

import com.example.vayu.playback.SessionEndReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.util.Locale

class MonthlyStatisticsTest {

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
        trackId: Long? = 1L,
        title: String? = "Song",
        artist: String? = "Artist",
        utcOffsetMinutes: Int = 0,
        listenedMs: Long = 180_000L,
        counted: Boolean = true,
        endReason: SessionEndReason = SessionEndReason.FINISHED,
        trackAddedAt: Long? = null,
    ): StatsPlayHistoryRow = StatsPlayHistoryRow(
        trackId = trackId,
        title = title,
        artist = artist,
        genre = "Rock",
        startedAt = startedAt,
        utcOffsetMinutes = utcOffsetMinutes,
        listenedMs = listenedMs,
        endReason = endReason,
        counted = counted,
        trackAddedAt = trackAddedAt,
    )

    @Test
    fun percentageChange_upDownZeroPrevZeroAndRounding() {
        assertEquals(
            15,
            computeMonthOverMonthPercentChange(
                currentListenedMs = 115L * 60_000L,
                previousListenedMs = 100L * 60_000L,
                hasPreviousMonthSessions = true,
            ),
        )
        assertEquals(
            -8,
            computeMonthOverMonthPercentChange(
                currentListenedMs = 92L * 60_000L,
                previousListenedMs = 100L * 60_000L,
                hasPreviousMonthSessions = true,
            ),
        )
        assertEquals(
            0,
            computeMonthOverMonthPercentChange(
                currentListenedMs = 100L * 60_000L,
                previousListenedMs = 100L * 60_000L,
                hasPreviousMonthSessions = true,
            ),
        )
        assertEquals(
            16,
            computeMonthOverMonthPercentChange(
                currentListenedMs = 1155L,
                previousListenedMs = 1000L,
                hasPreviousMonthSessions = true,
            ),
        )
        assertNull(
            computeMonthOverMonthPercentChange(
                currentListenedMs = 100L,
                previousListenedMs = 0L,
                hasPreviousMonthSessions = false,
            ),
        )
        assertNull(
            computeMonthOverMonthPercentChange(
                currentListenedMs = 100L,
                previousListenedMs = 0L,
                hasPreviousMonthSessions = true,
            ),
        )
        assertEquals(
            0,
            computeMonthOverMonthPercentChange(
                currentListenedMs = 0L,
                previousListenedMs = 0L,
                hasPreviousMonthSessions = true,
            ),
        )
    }

    @Test
    fun listeningCard_partlyRecordedDetection() {
        val now = epochMs(2026, 4, 15, 12, 0)

        // Earliest session on March 10 -> March (previous month for April) is partly recorded
        val partlySessions = listOf(
            session(epochMs(2026, 3, 10, 12, 0), listenedMs = 100L * 60_000L),
            session(epochMs(2026, 4, 5, 12, 0), listenedMs = 115L * 60_000L),
        )
        val aprilPartly = computeMonthlyStatistics(
            sessions = partlySessions,
            selectedMonth = YearMonth.of(2026, 4),
            nowEpochMs = now,
            currentUtcOffsetMinutes = 0,
            locale = Locale.US,
        )
        assertEquals(15, aprilPartly.listening.comparisonPercent)
        assertTrue(aprilPartly.listening.isPreviousMonthPartlyRecorded)

        // Earliest session in February -> March is fully recorded
        val fullSessions = listOf(
            session(epochMs(2026, 2, 20, 12, 0), listenedMs = 50L * 60_000L),
            session(epochMs(2026, 3, 10, 12, 0), listenedMs = 100L * 60_000L),
            session(epochMs(2026, 4, 5, 12, 0), listenedMs = 115L * 60_000L),
        )
        val aprilFull = computeMonthlyStatistics(
            sessions = fullSessions,
            selectedMonth = YearMonth.of(2026, 4),
            nowEpochMs = now,
            currentUtcOffsetMinutes = 0,
            locale = Locale.US,
        )
        assertEquals(15, aprilFull.listening.comparisonPercent)
        assertFalse(aprilFull.listening.isPreviousMonthPartlyRecorded)
    }

    @Test
    fun monthBoundaries_storedOffsetsCrossingInBothDirectionsAndSameInstant() {
        val now = epochMs(2026, 4, 10, 12, 0)
        // Shared instant: 2026-01-31T21:00:00Z
        // With +05:30 (+330) -> 2026-02-01 02:30 -> February 2026
        // With -05:00 (-300) -> 2026-01-31 16:00 -> January 2026
        val sharedInstant = Instant.parse("2026-01-31T21:00:00Z").toEpochMilli()
        // Early UTC Feb 1 pushed back into Jan by -05:00 -> 2026-01-31 20:00
        val earlyFebUtc = Instant.parse("2026-02-01T01:00:00Z").toEpochMilli()

        val sessions = listOf(
            session(sharedInstant, utcOffsetMinutes = 330, listenedMs = 128L * 60_000L),
            session(sharedInstant, utcOffsetMinutes = -300, listenedMs = 60L * 60_000L),
            session(earlyFebUtc, utcOffsetMinutes = -300, listenedMs = 30L * 60_000L),
        )

        val jan = computeMonthlyStatistics(
            sessions = sessions,
            selectedMonth = YearMonth.of(2026, 1),
            nowEpochMs = now,
            currentUtcOffsetMinutes = 0,
            locale = Locale.US,
        )
        assertEquals(YearMonth.of(2026, 1), jan.earliestMonth)
        assertEquals(90L * 60_000L, jan.listening.totalListenedMs)
        assertEquals("90 min", jan.listening.formattedTotalTime)
        assertNull(jan.listening.comparisonPercent)

        val feb = computeMonthlyStatistics(
            sessions = sessions,
            selectedMonth = YearMonth.of(2026, 2),
            nowEpochMs = now,
            currentUtcOffsetMinutes = 0,
            locale = Locale.US,
        )
        assertEquals(128L * 60_000L, feb.listening.totalListenedMs)
        assertEquals("2 hr 8 min", feb.listening.formattedTotalTime)
    }

    @Test
    fun activeDays_28_30_31DayMonthsAndCurrentMonthSoFarDenominator() {
        val sessions = listOf(
            // Feb 2026 (28 days): 2 counted days, 1 uncounted day
            session(epochMs(2026, 2, 1, 10, 0), counted = true),
            session(epochMs(2026, 2, 2, 10, 0), counted = false),
            session(epochMs(2026, 2, 10, 10, 0), counted = true),
            // Mar 2026 (31 days): 1 counted day
            session(epochMs(2026, 3, 5, 10, 0), counted = true),
            // Apr 2026 (30 days): 1 counted day
            session(epochMs(2026, 4, 3, 10, 0), counted = true),
            // Current month May 2026 on May 12: 2 counted days
            session(epochMs(2026, 5, 1, 10, 0), counted = true),
            session(epochMs(2026, 5, 12, 10, 0), counted = true),
        )
        val nowMay12 = epochMs(2026, 5, 12, 18, 0)

        val feb = computeMonthlyStatistics(sessions, YearMonth.of(2026, 2), nowMay12, 0, Locale.US)
        assertFalse(feb.listening.isCurrentMonth)
        assertEquals(2, feb.listening.activeDaysCount)
        assertEquals(28, feb.listening.activeDaysDenominator)

        val mar = computeMonthlyStatistics(sessions, YearMonth.of(2026, 3), nowMay12, 0, Locale.US)
        assertFalse(mar.listening.isCurrentMonth)
        assertEquals(1, mar.listening.activeDaysCount)
        assertEquals(31, mar.listening.activeDaysDenominator)

        val apr = computeMonthlyStatistics(sessions, YearMonth.of(2026, 4), nowMay12, 0, Locale.US)
        assertFalse(apr.listening.isCurrentMonth)
        assertEquals(1, apr.listening.activeDaysCount)
        assertEquals(30, apr.listening.activeDaysDenominator)

        val may = computeMonthlyStatistics(sessions, YearMonth.of(2026, 5), nowMay12, 0, Locale.US)
        assertTrue(may.listening.isCurrentMonth)
        assertEquals(2, may.listening.activeDaysCount)
        assertEquals(12, may.listening.activeDaysDenominator)
    }

    @Test
    fun mostActiveDay_tiesPickEarliestDay_andEmptyMonthHandling() {
        val now = epochMs(2026, 5, 12, 18, 0)
        val sessions = listOf(
            session(epochMs(2026, 3, 5, 9, 0), listenedMs = 30L * 60_000L),
            session(epochMs(2026, 3, 2, 9, 0), listenedMs = 15L * 60_000L),
            session(epochMs(2026, 3, 2, 20, 0), listenedMs = 15L * 60_000L),
            session(epochMs(2026, 3, 8, 9, 0), listenedMs = 20L * 60_000L),
        )

        val mar = computeMonthlyStatistics(sessions, YearMonth.of(2026, 3), now, 0, Locale.US)
        assertEquals(LocalDate.of(2026, 3, 2), mar.listening.mostActiveDay?.date)
        assertEquals("30 min", mar.listening.mostActiveDay?.formattedDuration)

        // Past empty month (April 2026)
        val emptyPast = computeMonthlyStatistics(sessions, YearMonth.of(2026, 4), now, 0, Locale.US)
        assertFalse(emptyPast.listening.hasData)
        assertFalse(emptyPast.obsession.hasData)
        assertFalse(emptyPast.isCurrentMonth)

        // Current empty month (May 2026)
        val emptyCurrent = computeMonthlyStatistics(sessions, YearMonth.of(2026, 5), now, 0, Locale.US)
        assertFalse(emptyCurrent.listening.hasData)
        assertFalse(emptyCurrent.obsession.hasData)
        assertTrue(emptyCurrent.isCurrentMonth)

        // Completely empty history -> picker range is current month only
        val noHistory = computeMonthlyStatistics(emptyList(), YearMonth.of(2026, 5), now, 0, Locale.US)
        assertEquals(YearMonth.of(2026, 5), noHistory.earliestMonth)
        assertEquals(YearMonth.of(2026, 5), noHistory.latestMonth)
        assertFalse(noHistory.listening.hasData)
        assertFalse(noHistory.obsession.hasData)
    }

    @Test
    fun obsession_dayVsWeekWinnersTiesMinimumAndMonthEdgeClipping() {
        val now = epochMs(2026, 12, 20, 12, 0)
        // December 2026: Dec 1 is Tuesday -> Mon Nov 30..Sun Dec 6 is a Mon-Sun week.
        // Dec 31 is Thursday -> Mon Dec 28..Sun Jan 3 is a Mon-Sun week.
        val sessions = listOf(
            // Nov 30 + Dec 2 for Track 10 ("Edge Start"): only 1 play inside Dec -> NOT >= 2 in Dec week
            session(epochMs(2026, 11, 30, 12, 0), trackId = 10L, title = "Edge Start"),
            session(epochMs(2026, 12, 2, 12, 0), trackId = 10L, title = "Edge Start"),
            // Dec 31 + Jan 2 for Track 11 ("Edge End"): only 1 play inside Dec -> NOT >= 2 in Dec week
            session(epochMs(2026, 12, 31, 12, 0), trackId = 11L, title = "Edge End"),
            session(epochMs(2027, 1, 2, 12, 0), trackId = 11L, title = "Edge End"),

            // Track 1 ("Day Spike"): 3 plays on Dec 5, no other plays -> 3 in a day, 3 in that week
            session(epochMs(2026, 12, 5, 10, 0), trackId = 1L, title = "Day Spike", artist = "A1"),
            session(epochMs(2026, 12, 5, 11, 0), trackId = 1L, title = "Day Spike", artist = "A1"),
            session(epochMs(2026, 12, 5, 12, 0), trackId = 1L, title = "Day Spike", artist = "A1"),

            // Track 2 ("Week Champ"): 2 plays on Dec 7, 2 plays on Dec 9 (same Mon Dec 7..Sun Dec 13 week) -> 2 in a day, 4 in a week
            // Also rename on latest session to verify most recent title/artist in month
            session(epochMs(2026, 12, 7, 10, 0), trackId = 2L, title = "Old Week", artist = "Old A2"),
            session(epochMs(2026, 12, 7, 11, 0), trackId = 2L, title = "Old Week", artist = "Old A2"),
            session(epochMs(2026, 12, 9, 10, 0), trackId = 2L, title = "Old Week", artist = "Old A2"),
            session(epochMs(2026, 12, 9, 11, 0), trackId = 2L, title = "Week Champ", artist = "New A2"),
        )

        val dec = computeMonthlyStatistics(sessions, YearMonth.of(2026, 12), now, 0, Locale.US)
        assertTrue(dec.obsession.hasData)
        assertEquals(1L, dec.obsession.mostPlayedInDay?.trackId)
        assertEquals(3, dec.obsession.mostPlayedInDay?.playCount)
        assertEquals("Dec 5, 2026", dec.obsession.mostPlayedInDay?.formattedPeriodLabel)

        assertEquals(2L, dec.obsession.mostPlayedInWeek?.trackId)
        assertEquals("Week Champ", dec.obsession.mostPlayedInWeek?.title)
        assertEquals("New A2", dec.obsession.mostPlayedInWeek?.artist)
        assertEquals(4, dec.obsession.mostPlayedInWeek?.playCount)
        assertEquals("12/7/26", dec.obsession.mostPlayedInWeek?.formattedPeriodLabel)

        // Tie-breaking test & 2-play minimum
        // Both Track 20 and Track 30 have 2 plays on Dec 15:
        // Track 30 has 3 total plays in Dec vs Track 20's 2 -> Track 30 wins.
        // If total plays also tie, title ascending then lowest trackId wins.
        val tieSessions = listOf(
            session(epochMs(2026, 12, 1, 9, 0), trackId = 99L, title = "Only Once", counted = true),
            session(epochMs(2026, 12, 1, 10, 0), trackId = 99L, title = "Only Once", counted = false),
            session(epochMs(2026, 12, 15, 9, 0), trackId = 20L, title = "Alpha"),
            session(epochMs(2026, 12, 15, 10, 0), trackId = 20L, title = "Alpha"),
            session(epochMs(2026, 12, 15, 11, 0), trackId = 30L, title = "Beta"),
            session(epochMs(2026, 12, 15, 12, 0), trackId = 30L, title = "Beta"),
            session(epochMs(2026, 12, 22, 12, 0), trackId = 30L, title = "Beta"),
        )
        val tieDec = computeMonthlyStatistics(tieSessions, YearMonth.of(2026, 12), now, 0, Locale.US)
        assertEquals(30L, tieDec.obsession.mostPlayedInDay?.trackId)

        // Equal total plays -> title ascending, then lowest trackId
        val equalTotalSessions = listOf(
            session(epochMs(2026, 12, 15, 9, 0), trackId = 50L, title = "Same"),
            session(epochMs(2026, 12, 15, 10, 0), trackId = 50L, title = "Same"),
            session(epochMs(2026, 12, 15, 11, 0), trackId = 40L, title = "Same"),
            session(epochMs(2026, 12, 15, 12, 0), trackId = 40L, title = "Same"),
        )
        val equalDec = computeMonthlyStatistics(equalTotalSessions, YearMonth.of(2026, 12), now, 0, Locale.US)
        assertEquals(40L, equalDec.obsession.mostPlayedInDay?.trackId)

        // Below 2-play minimum -> both null
        val belowMinSessions = listOf(
            session(epochMs(2026, 12, 1, 9, 0), trackId = 1L, counted = true),
            session(epochMs(2026, 12, 1, 10, 0), trackId = 1L, counted = false),
        )
        val belowMin = computeMonthlyStatistics(belowMinSessions, YearMonth.of(2026, 12), now, 0, Locale.US)
        assertTrue(belowMin.obsession.hasData)
        assertNull(belowMin.obsession.mostPlayedInDay)
        assertNull(belowMin.obsession.mostPlayedInWeek)
    }

    @Test
    fun repeatDays_gapBoundariesNegativeGapInterleavedTracksNullIdAndMonthBoundary() {
        val now = epochMs(2026, 4, 20, 12, 0)
        val jan31End = epochMs(2026, 1, 31, 23, 58)
        val feb1Start = epochMs(2026, 2, 1, 0, 1) // prevEnd = 23:58 + 3m = 00:01 -> gap = 0 -> counts in Feb

        val d2Start = epochMs(2026, 2, 2, 10, 0)
        val d2End = d2Start + 180_000L

        val d3Start = epochMs(2026, 2, 3, 10, 0)
        val d3End = d3Start + 180_000L

        val d4Start = epochMs(2026, 2, 4, 10, 0)

        val sessions = listOf(
            // Crosses Jan -> Feb boundary: repeat counts in Feb, NOT Jan
            session(jan31End, trackId = 1L, title = "Boundary", listenedMs = 180_000L),
            session(feb1Start, trackId = 1L, title = "Boundary", listenedMs = 180_000L),

            // Day 2: null trackId grouping, exact boundary REPEAT_GAP_MS (120_000) -> counts
            session(d2Start, trackId = null, title = "  Null Track ", artist = " Some Artist ", listenedMs = 180_000L),
            session(d2End + REPEAT_GAP_MS, trackId = null, title = "null track", artist = "some artist", listenedMs = 180_000L),
            // Just over REPEAT_GAP_MS (120_001) -> does NOT count
            session(d2End + REPEAT_GAP_MS + 180_000L + 120_001L, trackId = null, title = "Null Track", artist = "Some Artist", listenedMs = 180_000L),

            // Day 3: negative gap (restart before previous listenedMs ended) -> counts
            session(d3Start, trackId = 2L, title = "Looped", listenedMs = 180_000L),
            session(d3Start + 90_000L, trackId = 2L, title = "Looped", listenedMs = 180_000L),
            // Different track in between -> breaks chain
            session(d3Start + 270_000L, trackId = 3L, title = "Other", listenedMs = 60_000L),
            session(d3Start + 330_000L, trackId = 2L, title = "Looped", listenedMs = 180_000L),
            // One more repeat of Track 2 on Day 4 -> Track 2 has 2 repeats across 2 days (Day 3 & Day 4)
            session(d4Start, trackId = 2L, title = "Looped", listenedMs = 180_000L),
            session(d4Start + 180_000L, trackId = 2L, title = "Looped", listenedMs = 180_000L),
        )

        val jan = computeMonthlyStatistics(sessions, YearMonth.of(2026, 1), now, 0, Locale.US)
        assertEquals(0, jan.obsession.totalRepeats)
        assertEquals(0, jan.obsession.repeatDaysCount)
        assertNull(jan.obsession.mostLooped)

        val feb = computeMonthlyStatistics(sessions, YearMonth.of(2026, 2), now, 0, Locale.US)
        // Feb repeats: 1 (Feb 1 Boundary) + 1 (Feb 2 Null Track) + 1 (Feb 3 Looped) + 1 (Feb 4 Looped) = 4
        assertEquals(4, feb.obsession.totalRepeats)
        assertEquals(4, feb.obsession.repeatDaysCount)
        assertEquals(2L, feb.obsession.mostLooped?.trackId)
        assertEquals("Looped", feb.obsession.mostLooped?.title)
        assertEquals(2, feb.obsession.mostLooped?.repeatCount)
    }
}
