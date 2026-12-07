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
import java.time.ZoneId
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

    private fun trackRow(
        id: Long,
        title: String = "Track $id",
        artist: String = "Artist $id",
        dateAddedSec: Long = 0L,
        isVisible: Boolean = true,
    ): StatsTrackRow = StatsTrackRow(
        mediaStoreId = id,
        title = title,
        artist = artist,
        albumId = 1L,
        album = "Album",
        albumArtist = null,
        year = 2024,
        durationMs = 180_000L,
        sizeBytes = 5_000_000L,
        bitrateBps = 320_000,
        mimeType = "audio/flac",
        format = "FLAC",
        displayName = "$title.flac",
        dateAddedSec = dateAddedSec,
        isVisible = isVisible,
    )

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

    @Test
    fun freshAdditions_monthBoundaryInTwoZones_excludesUnknownAndInvisible_andMostPlayedTies() {
        val now = epochMs(2026, 4, 15, 12, 0)
        // 2026-04-01T02:00:00Z ->
        //   In Asia/Tokyo (+09:00): 2026-04-01 11:00 -> April 2026
        //   In America/New_York (-04:00): 2026-03-31 22:00 -> March 2026
        val boundarySec = Instant.parse("2026-04-01T02:00:00Z").epochSecond
        val aprilMidSec = Instant.parse("2026-04-10T12:00:00Z").epochSecond

        val tracks = listOf(
            trackRow(id = 1L, title = "Boundary", artist = "A", dateAddedSec = boundarySec),
            trackRow(id = 2L, title = "Beta", artist = "B", dateAddedSec = aprilMidSec),
            trackRow(id = 3L, title = "Alpha", artist = "C", dateAddedSec = aprilMidSec),
            trackRow(id = 4L, title = "Alpha", artist = "D", dateAddedSec = aprilMidSec),
            trackRow(id = 5L, title = "UnknownZero", dateAddedSec = 0L),
            trackRow(id = 6L, title = "UnknownNeg", dateAddedSec = -100L),
            trackRow(id = 7L, title = "Hidden", dateAddedSec = aprilMidSec, isVisible = false),
        )

        val tokyoZone = ZoneId.of("Asia/Tokyo")
        val nyZone = ZoneId.of("America/New_York")

        // Empty month still computes fresh count from library
        val tokyoAprilEmpty = computeMonthlyStatistics(
            sessions = emptyList(),
            selectedMonth = YearMonth.of(2026, 4),
            nowEpochMs = now,
            currentUtcOffsetMinutes = 0,
            locale = Locale.US,
            tracks = tracks,
            zoneId = tokyoZone,
        )
        assertEquals(4, tokyoAprilEmpty.freshAndDiscovery.freshCount)
        assertNull(tokyoAprilEmpty.freshAndDiscovery.mostPlayedNewSong)

        val nyAprilEmpty = computeMonthlyStatistics(
            sessions = emptyList(),
            selectedMonth = YearMonth.of(2026, 4),
            nowEpochMs = now,
            currentUtcOffsetMinutes = 0,
            locale = Locale.US,
            tracks = tracks,
            zoneId = nyZone,
        )
        assertEquals(3, nyAprilEmpty.freshAndDiscovery.freshCount)

        // Most played new song: tie-breaks -> counted plays desc, listened ms desc, title asc, lowest id
        val tieByMsSessions = listOf(
            // Track 2 ("Beta"): 2 counted plays, 300s total
            session(epochMs(2026, 4, 11, 10, 0), trackId = 2L, title = "Beta", listenedMs = 150_000L),
            session(epochMs(2026, 4, 11, 11, 0), trackId = 2L, title = "Beta", listenedMs = 150_000L),
            // Track 3 ("Alpha", id 3): 2 counted plays, 400s total -> beats Track 2 on listenedMs
            session(epochMs(2026, 4, 11, 12, 0), trackId = 3L, title = "Alpha", listenedMs = 200_000L),
            session(epochMs(2026, 4, 11, 13, 0), trackId = 3L, title = "Alpha", listenedMs = 200_000L),
            // Track 4 ("Alpha", id 4): 2 counted plays, 400s total -> loses to id 3 on lowest id
            session(epochMs(2026, 4, 11, 14, 0), trackId = 4L, title = "Alpha", listenedMs = 200_000L),
            session(epochMs(2026, 4, 11, 15, 0), trackId = 4L, title = "Alpha", listenedMs = 200_000L),
        )
        val tieResult = computeMonthlyStatistics(
            sessions = tieByMsSessions,
            selectedMonth = YearMonth.of(2026, 4),
            nowEpochMs = now,
            currentUtcOffsetMinutes = 0,
            locale = Locale.US,
            tracks = tracks,
            zoneId = tokyoZone,
        )
        assertEquals(3L, tieResult.freshAndDiscovery.mostPlayedNewSong?.mediaStoreId)
        assertEquals(2, tieResult.freshAndDiscovery.mostPlayedNewSong?.playCount)

        // Title asc tie-break when plays and listenedMs tie
        val titleTieTracks = listOf(
            trackRow(id = 10L, title = "Zebra", artist = "A", dateAddedSec = aprilMidSec),
            trackRow(id = 20L, title = "Apple", artist = "B", dateAddedSec = aprilMidSec),
        )
        val titleTieSessions = listOf(
            session(epochMs(2026, 4, 12, 10, 0), trackId = 10L, listenedMs = 180_000L),
            session(epochMs(2026, 4, 12, 11, 0), trackId = 20L, listenedMs = 180_000L),
        )
        val titleTieResult = computeMonthlyStatistics(
            sessions = titleTieSessions,
            selectedMonth = YearMonth.of(2026, 4),
            nowEpochMs = now,
            currentUtcOffsetMinutes = 0,
            locale = Locale.US,
            tracks = titleTieTracks,
            zoneId = ZoneOffset.UTC,
        )
        assertEquals(20L, titleTieResult.freshAndDiscovery.mostPlayedNewSong?.mediaStoreId)

        // Uncounted plays do not qualify as most played new song
        val uncountedOnly = computeMonthlyStatistics(
            sessions = listOf(session(epochMs(2026, 4, 12, 10, 0), trackId = 10L, counted = false)),
            selectedMonth = YearMonth.of(2026, 4),
            nowEpochMs = now,
            currentUtcOffsetMinutes = 0,
            locale = Locale.US,
            tracks = titleTieTracks,
            zoneId = ZoneOffset.UTC,
        )
        assertNull(uncountedOnly.freshAndDiscovery.mostPlayedNewSong)
    }

    @Test
    fun discoveryVsComfort_thresholdUnknownDatesAllDiscoveryAllComfortAndTotal100() {
        assertEquals(5, MIN_PLAYS_FOR_RATIO)
        val now = epochMs(2026, 5, 15, 12, 0)
        val mayAddedMs = epochMs(2026, 5, 2, 10, 0)
        val janAddedMs = epochMs(2026, 1, 10, 10, 0)

        // 4 qualifying + 2 unknown (null and 0L) + 1 uncounted -> below MIN_PLAYS_FOR_RATIO (5)
        val fourQualifying = listOf(
            session(epochMs(2026, 5, 3, 10, 0), trackId = 1L, trackAddedAt = mayAddedMs),
            session(epochMs(2026, 5, 3, 11, 0), trackId = 2L, trackAddedAt = mayAddedMs),
            session(epochMs(2026, 5, 3, 12, 0), trackId = 3L, trackAddedAt = janAddedMs),
            session(epochMs(2026, 5, 3, 13, 0), trackId = 4L, trackAddedAt = janAddedMs),
            session(epochMs(2026, 5, 3, 14, 0), trackId = 5L, trackAddedAt = null),
            session(epochMs(2026, 5, 3, 15, 0), trackId = 6L, trackAddedAt = 0L),
            session(epochMs(2026, 5, 3, 16, 0), trackId = 7L, counted = false, trackAddedAt = mayAddedMs),
        )
        val belowMin = computeMonthlyStatistics(
            sessions = fourQualifying,
            selectedMonth = YearMonth.of(2026, 5),
            nowEpochMs = now,
            currentUtcOffsetMinutes = 0,
            locale = Locale.US,
            zoneId = ZoneOffset.UTC,
        )
        assertFalse(belowMin.freshAndDiscovery.discovery.hasEnoughData)

        // Exactly 5 qualifying (2 discovery, 3 comfort) -> 40% / 60%
        val fiveQualifying = fourQualifying + session(epochMs(2026, 5, 3, 17, 0), trackId = 8L, trackAddedAt = janAddedMs)
        val atMin = computeMonthlyStatistics(
            sessions = fiveQualifying,
            selectedMonth = YearMonth.of(2026, 5),
            nowEpochMs = now,
            currentUtcOffsetMinutes = 0,
            locale = Locale.US,
            zoneId = ZoneOffset.UTC,
        )
        assertTrue(atMin.freshAndDiscovery.discovery.hasEnoughData)
        assertEquals(2, atMin.freshAndDiscovery.discovery.discoveryPlays)
        assertEquals(3, atMin.freshAndDiscovery.discovery.comfortPlays)
        assertEquals(40, atMin.freshAndDiscovery.discovery.discoveryPercentage)
        assertEquals(60, atMin.freshAndDiscovery.discovery.comfortPercentage)
        assertEquals(100, atMin.freshAndDiscovery.discovery.discoveryPercentage + atMin.freshAndDiscovery.discovery.comfortPercentage)

        // Uneven counts (2 vs 5 -> 28.57% / 71.43% -> 29 / 71) always sum to 100
        val uneven = fiveQualifying + listOf(
            session(epochMs(2026, 5, 4, 10, 0), trackId = 9L, trackAddedAt = janAddedMs),
            session(epochMs(2026, 5, 4, 11, 0), trackId = 10L, trackAddedAt = janAddedMs),
        )
        val unevenStats = computeMonthlyStatistics(
            sessions = uneven,
            selectedMonth = YearMonth.of(2026, 5),
            nowEpochMs = now,
            currentUtcOffsetMinutes = 0,
            locale = Locale.US,
            zoneId = ZoneOffset.UTC,
        )
        assertEquals(29, unevenStats.freshAndDiscovery.discovery.discoveryPercentage)
        assertEquals(71, unevenStats.freshAndDiscovery.discovery.comfortPercentage)
        assertEquals(100, unevenStats.freshAndDiscovery.discovery.discoveryPercentage + unevenStats.freshAndDiscovery.discovery.comfortPercentage)

        // All discovery
        val allDiscoverySessions = (1..5).map { idx ->
            session(epochMs(2026, 5, idx, 10, 0), trackId = idx.toLong(), trackAddedAt = mayAddedMs)
        }
        val allDiscovery = computeMonthlyStatistics(
            sessions = allDiscoverySessions,
            selectedMonth = YearMonth.of(2026, 5),
            nowEpochMs = now,
            currentUtcOffsetMinutes = 0,
            locale = Locale.US,
            zoneId = ZoneOffset.UTC,
        )
        assertEquals(100, allDiscovery.freshAndDiscovery.discovery.discoveryPercentage)
        assertEquals(0, allDiscovery.freshAndDiscovery.discovery.comfortPercentage)

        // All comfort
        val allComfortSessions = (1..5).map { idx ->
            session(epochMs(2026, 5, idx, 10, 0), trackId = idx.toLong(), trackAddedAt = janAddedMs)
        }
        val allComfort = computeMonthlyStatistics(
            sessions = allComfortSessions,
            selectedMonth = YearMonth.of(2026, 5),
            nowEpochMs = now,
            currentUtcOffsetMinutes = 0,
            locale = Locale.US,
            zoneId = ZoneOffset.UTC,
        )
        assertEquals(0, allComfort.freshAndDiscovery.discovery.discoveryPercentage)
        assertEquals(100, allComfort.freshAndDiscovery.discovery.comfortPercentage)
    }

    @Test
    fun weekendVsWeekday_offsetsDenominatorsZeroElapsedVerdictThresholdsTopArtistAndEmptyMonth() {
        // Day boundary crossing in both directions:
        // 2026-04-03 is Friday, 2026-04-04 is Saturday.
        // Instant 2026-04-03T22:00:00Z:
        //   +05:30 (+330) -> Sat Apr 4 03:30 (weekend)
        //   -05:00 (-300) -> Fri Apr 3 17:00 (weekday)
        // Instant 2026-04-04T02:00:00Z:
        //   -05:00 (-300) -> Fri Apr 3 21:00 (weekday)
        val friNightUtc = Instant.parse("2026-04-03T22:00:00Z").toEpochMilli()
        val satEarlyUtc = Instant.parse("2026-04-04T02:00:00Z").toEpochMilli()
        val offsetSessions = listOf(
            session(friNightUtc, utcOffsetMinutes = 330, listenedMs = 80L * 60_000L, artist = "Weekend Artist"),
            session(satEarlyUtc, utcOffsetMinutes = -300, listenedMs = 220L * 60_000L, artist = "Weekday Artist"),
        )
        val nowLater = epochMs(2026, 6, 10, 12, 0)
        // April 2026 has 30 days: 22 weekdays, 8 weekend days
        val aprStats = computeMonthlyStatistics(offsetSessions, YearMonth.of(2026, 4), nowLater, 0, Locale.US)
        assertTrue(aprStats.weekendAndMovers.hasData)
        assertEquals(22, aprStats.weekendAndMovers.weekendWeekday.weekdays.dayCount)
        assertEquals(8, aprStats.weekendAndMovers.weekendWeekday.weekends.dayCount)
        // 220 / 22 = 10 min/day, 80 / 8 = 10 min/day -> Evenly split
        assertEquals("10 min", aprStats.weekendAndMovers.weekendWeekday.weekdays.formattedAveragePerDay)
        assertEquals("10 min", aprStats.weekendAndMovers.weekendWeekday.weekends.formattedAveragePerDay)
        assertEquals(WeekendWeekdayVerdict.EVENLY_SPLIT, aprStats.weekendAndMovers.weekendWeekday.verdict)

        // 28-day month (Feb 2026: 20 weekdays, 8 weekend days) and 31-day month (Mar 2026: 22 weekdays, 9 weekend days)
        val febStats = computeMonthlyStatistics(
            listOf(session(epochMs(2026, 2, 2, 12, 0), listenedMs = 20L * 60_000L)),
            YearMonth.of(2026, 2),
            nowLater,
            0,
            Locale.US,
        )
        assertEquals(20, febStats.weekendAndMovers.weekendWeekday.weekdays.dayCount)
        assertEquals(8, febStats.weekendAndMovers.weekendWeekday.weekends.dayCount)

        val marStats = computeMonthlyStatistics(
            listOf(session(epochMs(2026, 3, 2, 12, 0), listenedMs = 22L * 60_000L)),
            YearMonth.of(2026, 3),
            nowLater,
            0,
            Locale.US,
        )
        assertEquals(22, marStats.weekendAndMovers.weekendWeekday.weekdays.dayCount)
        assertEquals(9, marStats.weekendAndMovers.weekendWeekday.weekends.dayCount)

        // Current month through today: May 2026 on May 12 (Tue) -> 12 days: May 1(F),2(Sa),3(Su),4..8(M-F),9(Sa),10(Su),11(M),12(Tu) -> 8 weekdays, 4 weekend days
        val nowMay12 = epochMs(2026, 5, 12, 18, 0)
        val mayStats = computeMonthlyStatistics(
            listOf(session(epochMs(2026, 5, 2, 12, 0), listenedMs = 480L * 60_000L)), // 480 / 4 = 120 min/day -> 2 hr
            YearMonth.of(2026, 5),
            nowMay12,
            0,
            Locale.US,
        )
        assertEquals(8, mayStats.weekendAndMovers.weekendWeekday.weekdays.dayCount)
        assertEquals(4, mayStats.weekendAndMovers.weekendWeekday.weekends.dayCount)
        assertEquals("2 hr", mayStats.weekendAndMovers.weekendWeekday.weekends.formattedAveragePerDay)

        // Zero weekend days elapsed: June 2026 starts Monday June 1. On June 3 (Wed): 3 weekdays, 0 weekend days
        val nowJune3 = epochMs(2026, 6, 3, 12, 0)
        val juneZeroWeekend = computeMonthlyStatistics(
            listOf(session(epochMs(2026, 6, 2, 12, 0), listenedMs = 90L * 60_000L)),
            YearMonth.of(2026, 6),
            nowJune3,
            0,
            Locale.US,
        )
        assertEquals(3, juneZeroWeekend.weekendAndMovers.weekendWeekday.weekdays.dayCount)
        assertEquals(0, juneZeroWeekend.weekendAndMovers.weekendWeekday.weekends.dayCount)
        assertNull(juneZeroWeekend.weekendAndMovers.weekendWeekday.weekends.formattedAveragePerDay)
        assertNull(juneZeroWeekend.weekendAndMovers.weekendWeekday.verdict)

        // Verdict threshold: exactly 5% vs just over 5%
        // April 2026: 22 weekdays, 8 weekend days.
        // Weekday avg = 100 min/day -> total = 2200 min.
        // Weekend avg = 95 min/day -> total = 760 min (diff = 5% of 100 -> EVENLY_SPLIT).
        val exact5Pct = computeMonthlyStatistics(
            listOf(
                session(epochMs(2026, 4, 6, 12, 0), listenedMs = 2200L * 60_000L),
                session(epochMs(2026, 4, 4, 12, 0), listenedMs = 760L * 60_000L),
            ),
            YearMonth.of(2026, 4),
            nowLater,
            0,
            Locale.US,
        )
        assertEquals(WeekendWeekdayVerdict.EVENLY_SPLIT, exact5Pct.weekendAndMovers.weekendWeekday.verdict)

        // Just over 5%: weekend avg slightly lower (760 min - 1 ms) -> MORE_ON_WEEKDAYS
        val justOver5Pct = computeMonthlyStatistics(
            listOf(
                session(epochMs(2026, 4, 6, 12, 0), listenedMs = 2200L * 60_000L),
                session(epochMs(2026, 4, 4, 12, 0), listenedMs = 760L * 60_000L - 1L),
            ),
            YearMonth.of(2026, 4),
            nowLater,
            0,
            Locale.US,
        )
        assertEquals(WeekendWeekdayVerdict.MORE_ON_WEEKDAYS, justOver5Pct.weekendAndMovers.weekendWeekday.verdict)

        // Top artist ties & blank exclusion & case-insensitive trimmed grouping
        // April 6 (Mon) weekday, April 4 (Sat) weekend
        val artistTieSessions = listOf(
            session(epochMs(2026, 4, 6, 9, 0), artist = "   ", listenedMs = 600_000L),
            session(epochMs(2026, 4, 6, 10, 0), artist = null, listenedMs = 600_000L),
            // "beta" / " Beta " -> 2 plays, 300s
            session(epochMs(2026, 4, 6, 11, 0), artist = "beta", listenedMs = 150_000L),
            session(epochMs(2026, 4, 6, 12, 0), artist = " Beta ", listenedMs = 150_000L),
            // "Alpha" -> 2 plays, 400s -> wins on listenedMs
            session(epochMs(2026, 4, 6, 13, 0), artist = "Alpha", listenedMs = 200_000L),
            session(epochMs(2026, 4, 6, 14, 0), artist = "Alpha", listenedMs = 200_000L),
            // Weekend: "Zed" vs "Amy" both 1 play, 180s -> "Amy" wins alphabetically
            session(epochMs(2026, 4, 4, 10, 0), artist = "Zed", listenedMs = 180_000L),
            session(epochMs(2026, 4, 4, 11, 0), artist = "Amy", listenedMs = 180_000L),
        )
        val artistStats = computeMonthlyStatistics(artistTieSessions, YearMonth.of(2026, 4), nowLater, 0, Locale.US)
        assertEquals("Alpha", artistStats.weekendAndMovers.weekendWeekday.weekdays.topArtist)
        assertEquals("Amy", artistStats.weekendAndMovers.weekendWeekday.weekends.topArtist)

        // Empty month
        val emptyMonth = computeMonthlyStatistics(artistTieSessions, YearMonth.of(2026, 5), nowLater, 0, Locale.US)
        assertFalse(emptyMonth.weekendAndMovers.hasData)
    }

    @Test
    fun movers_rankingTieBreaksClimbCutoffNewEntryNoPrevNoCandidatesAndNullTrackId() {
        assertEquals(10, MOVERS_TOP_N)
        assertEquals(2, MIN_CLIMB)
        val now = epochMs(2026, 6, 20, 12, 0)

        fun playBatch(
            year: Int,
            month: Int,
            day: Int,
            trackId: Long?,
            title: String,
            artist: String,
            plays: Int,
            msPerPlay: Long = 180_000L,
        ): List<StatsPlayHistoryRow> = (0 until plays).map { idx ->
            session(
                startedAt = epochMs(year, month, day, 1 + (idx / 6), (idx % 6) * 10),
                trackId = trackId,
                title = title,
                artist = artist,
                listenedMs = msPerPlay,
                counted = true,
            )
        }

        // Case 1: No previous month (March has no counted sessions)
        val noPrevSessions = playBatch(2026, 3, 5, 1L, "Uncounted", "A", 1).map { it.copy(counted = false) } +
            playBatch(2026, 4, 5, 1L, "Song", "A", 3)
        val noPrev = computeMonthlyStatistics(noPrevSessions, YearMonth.of(2026, 4), now, 0, Locale.US)
        assertEquals(MonthlyMoverKind.NO_PREVIOUS_MONTH, noPrev.weekendAndMovers.mover.kind)

        // Case 2: Climb of exactly 2 vs 1, top 10 cutoff, and null trackId grouping
        // Previous month (March): ranks 1..12
        //   #1..#9: Tracks 101..109 (plays: 20, 19, ..., 12)
        //   #10: Track 200 ("ClimbTwo", 5 plays)
        //   #11: Track 201 ("ClimbOneFrom3To2" wait: let's set #11 = Track 201, #12 = Track 202 (null id, "Null Song"))
        //   Let's make it super explicit:
        //   March:
        //     #1 Track 101 (20 plays)
        //     #2 Track 102 (19 plays)
        //     #3 Track 103 (18 plays)
        //     #4 Track 104 (17 plays)
        //     #5 Track 105 (16 plays) -> will be #4 in April (climb = 1 -> NOT enough!)
        //     #6 Track 106 (15 plays)
        //     #7 Track 107 (14 plays)
        //     #8 Track 108 (13 plays)
        //     #9 Track 109 (12 plays)
        //     #10 Track 110 (11 plays)
        //     #11 Track 111 (10 plays) -> in April #9 (climb = 11 - 9 = 2 -> exact MIN_CLIMB!)
        //     #12 Track 112 (9 plays)
        //     #13 Track 113 (8 plays) -> in April #11 (climb = 2, BUT rank 11 > MOVERS_TOP_N = 10 -> excluded!)
        val marchForCutoff = buildList {
            for (i in 1..13) {
                addAll(playBatch(2026, 3, i, 100L + i, "T$i", "Artist", 21 - i))
            }
        }
        val aprilForCutoff = buildList {
            // Keep #1..#3 at top, swap #4/#5 (Track 105 climbs 5->4 = 1), keep #6..#8, Track 111 at #9 (climb 11->9 = 2), Track 109 at #10, Track 113 at #11 (climb 13->11 = 2, outside top 10)
            addAll(playBatch(2026, 4, 1, 101L, "T1", "Artist", 20))
            addAll(playBatch(2026, 4, 2, 102L, "T2", "Artist", 19))
            addAll(playBatch(2026, 4, 3, 103L, "T3", "Artist", 18))
            addAll(playBatch(2026, 4, 4, 105L, "T5", "Artist", 17)) // #4 (was #5, climb 1)
            addAll(playBatch(2026, 4, 5, 104L, "T4", "Artist", 16)) // #5
            addAll(playBatch(2026, 4, 6, 106L, "T6", "Artist", 15)) // #6
            addAll(playBatch(2026, 4, 7, 107L, "T7", "Artist", 14)) // #7
            addAll(playBatch(2026, 4, 8, 108L, "T8", "Artist", 13)) // #8
            addAll(playBatch(2026, 4, 9, 111L, "T11", "Artist", 12)) // #9 (was #11, climb 2)
            addAll(playBatch(2026, 4, 10, 109L, "T9", "Artist", 11)) // #10
            addAll(playBatch(2026, 4, 11, 113L, "T13", "Artist", 10)) // #11 (was #13, climb 2, outside top 10!)
        }
        val cutoffResult = computeMonthlyStatistics(
            marchForCutoff + aprilForCutoff,
            YearMonth.of(2026, 4),
            now,
            0,
            Locale.US,
        )
        assertEquals(MonthlyMoverKind.CLIMBED, cutoffResult.weekendAndMovers.mover.kind)
        assertEquals(111L, cutoffResult.weekendAndMovers.mover.trackId)
        assertEquals(9, cutoffResult.weekendAndMovers.mover.currentRank)
        assertEquals(11, cutoffResult.weekendAndMovers.mover.previousRank)

        // Verify rank 11 cutoff when Track 111 is NOT climbing (only Track 113 climbs at #11) -> NONE
        val aprilOutsideTop10 = buildList {
            addAll(playBatch(2026, 4, 1, 101L, "T1", "Artist", 20))
            addAll(playBatch(2026, 4, 2, 102L, "T2", "Artist", 19))
            addAll(playBatch(2026, 4, 3, 103L, "T3", "Artist", 18))
            addAll(playBatch(2026, 4, 4, 104L, "T4", "Artist", 17))
            addAll(playBatch(2026, 4, 5, 105L, "T5", "Artist", 16))
            addAll(playBatch(2026, 4, 6, 106L, "T6", "Artist", 15))
            addAll(playBatch(2026, 4, 7, 107L, "T7", "Artist", 14))
            addAll(playBatch(2026, 4, 8, 108L, "T8", "Artist", 13))
            addAll(playBatch(2026, 4, 9, 109L, "T9", "Artist", 12))
            addAll(playBatch(2026, 4, 10, 110L, "T10", "Artist", 11))
            addAll(playBatch(2026, 4, 11, 113L, "T13", "Artist", 10)) // #11 (was #13, climb 2, outside top 10)
        }
        val outsideCutoffResult = computeMonthlyStatistics(
            marchForCutoff + aprilOutsideTop10,
            YearMonth.of(2026, 4),
            now,
            0,
            Locale.US,
        )
        assertEquals(MonthlyMoverKind.NONE, outsideCutoffResult.weekendAndMovers.mover.kind)

        // Case 3: Climb of 1 only -> falls back to NEW_ENTRY (best-ranked absent from prev)
        val newEntrySessions = buildList {
            // March: Track 1 (5 plays, #1), Track 2 (4 plays, #2)
            addAll(playBatch(2026, 3, 1, 1L, "One", "A", 5))
            addAll(playBatch(2026, 3, 2, 2L, "Two", "A", 4))
            // April: Track 2 (5 plays, #1, climb 1 -> not >=2), Track 1 (4 plays, #2), Track 3 (3 plays, #3 -> NEW), Track 4 (2 plays, #4 -> NEW)
            addAll(playBatch(2026, 4, 1, 2L, "Two", "A", 5))
            addAll(playBatch(2026, 4, 2, 1L, "One", "A", 4))
            addAll(playBatch(2026, 4, 3, 3L, "Three", "A", 3))
            addAll(playBatch(2026, 4, 4, 4L, "Four", "A", 2))
        }
        val newEntryResult = computeMonthlyStatistics(newEntrySessions, YearMonth.of(2026, 4), now, 0, Locale.US)
        assertEquals(MonthlyMoverKind.NEW_ENTRY, newEntryResult.weekendAndMovers.mover.kind)
        assertEquals(3L, newEntryResult.weekendAndMovers.mover.trackId)
        assertEquals(3, newEntryResult.weekendAndMovers.mover.currentRank)

        // Case 4: No candidates (all tracks in April have only 1 play) -> NONE
        val noCandSessions = playBatch(2026, 3, 1, 1L, "One", "A", 2) +
            playBatch(2026, 4, 1, 2L, "Two", "A", 1) +
            playBatch(2026, 4, 2, 3L, "Three", "A", 1)
        val noCandResult = computeMonthlyStatistics(noCandSessions, YearMonth.of(2026, 4), now, 0, Locale.US)
        assertEquals(MonthlyMoverKind.NONE, noCandResult.weekendAndMovers.mover.kind)

        // Case 5: Null trackId grouping across months & ranking tie-breaks (plays -> ms -> title -> id)
        val nullIdSessions = buildList {
            // March: Track 1 (5 plays), Track 2 (4 plays), Null Track ("  ghost ", " band ", 2 plays -> #3)
            addAll(playBatch(2026, 3, 1, 1L, "First", "A", 5))
            addAll(playBatch(2026, 3, 2, 2L, "Second", "A", 4))
            addAll(playBatch(2026, 3, 3, null, "  ghost ", " band ", 2))
            // April: Null Track ("Ghost", "Band", 6 plays -> #1, climbed from #3 -> climb = 2!)
            addAll(playBatch(2026, 4, 1, null, "Ghost", "Band", 6))
            addAll(playBatch(2026, 4, 2, 1L, "First", "A", 5))
        }
        val nullIdResult = computeMonthlyStatistics(nullIdSessions, YearMonth.of(2026, 4), now, 0, Locale.US)
        assertEquals(MonthlyMoverKind.CLIMBED, nullIdResult.weekendAndMovers.mover.kind)
        assertNull(nullIdResult.weekendAndMovers.mover.trackId)
        assertEquals("Ghost", nullIdResult.weekendAndMovers.mover.title)
        assertEquals(1, nullIdResult.weekendAndMovers.mover.currentRank)
        assertEquals(3, nullIdResult.weekendAndMovers.mover.previousRank)

        // Ranking tie-breaks: same plays, different listenedMs -> different ranks -> climb
        val rankTieSessions = buildList {
            // March: Track 10 (2 plays, 500s -> #1), Track 20 (2 plays, 300s -> #2), Track 30 ("Alpha", 2 plays, 200s -> #3), Track 40 ("Beta", 2 plays, 200s -> #4)
            addAll(playBatch(2026, 3, 1, 10L, "Top", "A", 2, msPerPlay = 250_000L))
            addAll(playBatch(2026, 3, 2, 20L, "Mid", "A", 2, msPerPlay = 150_000L))
            addAll(playBatch(2026, 3, 3, 30L, "Alpha", "A", 2, msPerPlay = 100_000L))
            addAll(playBatch(2026, 3, 4, 40L, "Beta", "A", 2, msPerPlay = 100_000L))
            // April: Track 40 jumps to #1 (6 plays) -> climb = 4 - 1 = 3
            addAll(playBatch(2026, 4, 1, 40L, "Beta", "A", 6, msPerPlay = 100_000L))
        }
        val rankTieResult = computeMonthlyStatistics(rankTieSessions, YearMonth.of(2026, 4), now, 0, Locale.US)
        assertEquals(MonthlyMoverKind.CLIMBED, rankTieResult.weekendAndMovers.mover.kind)
        assertEquals(40L, rankTieResult.weekendAndMovers.mover.trackId)
        assertEquals(1, rankTieResult.weekendAndMovers.mover.currentRank)
        assertEquals(4, rankTieResult.weekendAndMovers.mover.previousRank)
    }
}
