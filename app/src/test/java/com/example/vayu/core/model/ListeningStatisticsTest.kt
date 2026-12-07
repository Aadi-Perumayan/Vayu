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

    private fun detailedSession(
        startedAt: Long,
        trackId: Long? = 1L,
        title: String? = "Song",
        artist: String? = "Artist",
        genre: String? = "Rock",
        utcOffsetMinutes: Int = 0,
        listenedMs: Long = 180_000L,
        endReason: SessionEndReason = SessionEndReason.FINISHED,
        counted: Boolean = true,
    ): StatsPlayHistoryRow = StatsPlayHistoryRow(
        trackId = trackId,
        title = title,
        artist = artist,
        genre = genre,
        startedAt = startedAt,
        utcOffsetMinutes = utcOffsetMinutes,
        listenedMs = listenedMs,
        endReason = endReason,
        counted = counted,
    )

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
        albumId = id,
        album = "Album $id",
        albumArtist = null,
        year = 2020,
        durationMs = 180_000L,
        sizeBytes = 1_000_000L,
        bitrateBps = 320_000,
        mimeType = "audio/flac",
        format = "FLAC",
        displayName = "track_$id.flac",
        dateAddedSec = dateAddedSec,
        isVisible = isVisible,
    )

    @Test
    fun skipRate_zeroSessionsShowsPlaceholder_andOverallPercentageCountsAllSessions() {
        val empty = computeSkipRateStats(emptyList())
        assertFalse(empty.hasEnoughData)
        assertEquals(0, empty.overallSkipPercentage)
        assertEquals(0, empty.totalSessionCount)
        assertTrue(empty.mostSkipped.isEmpty())
        assertTrue(empty.mostFinished.isEmpty())

        val base = epochMs(2026, 12, 7, 10, 0)
        val nonEmpty = computeSkipRateStats(
            listOf(
                detailedSession(base, trackId = 1L, endReason = SessionEndReason.SKIPPED, counted = false),
                detailedSession(base + 10_000L, trackId = 2L, endReason = SessionEndReason.STOPPED, counted = true),
                detailedSession(base + 20_000L, trackId = 3L, endReason = SessionEndReason.FINISHED, counted = true),
            ),
        )
        assertTrue(nonEmpty.hasEnoughData)
        assertEquals(33, nonEmpty.overallSkipPercentage)
        assertEquals(1, nonEmpty.skippedSessionCount)
        assertEquals(3, nonEmpty.totalSessionCount)
        assertTrue(nonEmpty.mostSkipped.isEmpty())
        assertTrue(nonEmpty.mostFinished.isEmpty())
    }

    @Test
    fun skipRate_thresholdExactly3Vs2_andZeroShareExclusion() {
        val t0 = epochMs(2026, 12, 7, 10, 0)
        val sessions = listOf(
            // Track 1: 2 sessions (below MIN_SESSIONS_FOR_RANKING = 3)
            detailedSession(t0, trackId = 1L, title = "Two Only", endReason = SessionEndReason.SKIPPED, counted = false),
            detailedSession(t0 + 1_000L, trackId = 1L, title = "Two Only", endReason = SessionEndReason.FINISHED, counted = true),
            // Track 2: 3 sessions, all FINISHED (0 skipped -> excluded from mostSkipped)
            detailedSession(t0 + 2_000L, trackId = 2L, title = "Always Finished", endReason = SessionEndReason.FINISHED, counted = true),
            detailedSession(t0 + 3_000L, trackId = 2L, title = "Always Finished", endReason = SessionEndReason.FINISHED, counted = true),
            detailedSession(t0 + 4_000L, trackId = 2L, title = "Always Finished", endReason = SessionEndReason.FINISHED, counted = true),
            // Track 3: 3 sessions, all SKIPPED (0 finished -> excluded from mostFinished)
            detailedSession(t0 + 5_000L, trackId = 3L, title = "Always Skipped", endReason = SessionEndReason.SKIPPED, counted = false),
            detailedSession(t0 + 6_000L, trackId = 3L, title = "Always Skipped", endReason = SessionEndReason.SKIPPED, counted = false),
            detailedSession(t0 + 7_000L, trackId = 3L, title = "Always Skipped", endReason = SessionEndReason.SKIPPED, counted = false),
        )

        val stats = computeSkipRateStats(sessions)
        assertEquals(3, MIN_SESSIONS_FOR_RANKING)
        assertEquals(listOf(3L), stats.mostSkipped.map { it.trackId })
        assertEquals(listOf(100), stats.mostSkipped.map { it.percentage })
        assertEquals(listOf(2L), stats.mostFinished.map { it.trackId })
        assertEquals(listOf(100), stats.mostFinished.map { it.percentage })
    }

    @Test
    fun skipRate_ratioOrderingTieBreaksAndGroupingWithAndWithoutTrackId() {
        val t0 = epochMs(2026, 12, 7, 10, 0)
        val sessions = mutableListOf<StatsPlayHistoryRow>()

        // ID 10: 4 sessions, 2 skipped (50%), more sessions than 50% with 3 sessions
        // Also rename in latest session to test display title/artist from most recent session
        sessions += detailedSession(t0 + 1_000L, trackId = 10L, title = "Old Name", artist = "Old Artist", endReason = SessionEndReason.SKIPPED)
        sessions += detailedSession(t0 + 2_000L, trackId = 10L, title = "Old Name", artist = "Old Artist", endReason = SessionEndReason.SKIPPED)
        sessions += detailedSession(t0 + 3_000L, trackId = 10L, title = "Old Name", artist = "Old Artist", endReason = SessionEndReason.STOPPED)
        sessions += detailedSession(t0 + 9_000L, trackId = 10L, title = "Alpha", artist = "Latest Artist", endReason = SessionEndReason.FINISHED)

        // ID 20: 3 sessions, 1 skipped (33%), 2 finished (67%) -> title "Beta"
        sessions += detailedSession(t0 + 1_000L, trackId = 20L, title = "Beta", artist = "B", endReason = SessionEndReason.SKIPPED)
        sessions += detailedSession(t0 + 2_000L, trackId = 20L, title = "Beta", artist = "B", endReason = SessionEndReason.FINISHED)
        sessions += detailedSession(t0 + 3_000L, trackId = 20L, title = "Beta", artist = "B", endReason = SessionEndReason.FINISHED)

        // ID 5: 3 sessions, 1 skipped (33%), 2 finished (67%) -> title "Beta", lower trackId than 20
        sessions += detailedSession(t0 + 1_000L, trackId = 5L, title = "Beta", artist = "B2", endReason = SessionEndReason.SKIPPED)
        sessions += detailedSession(t0 + 2_000L, trackId = 5L, title = "Beta", artist = "B2", endReason = SessionEndReason.FINISHED)
        sessions += detailedSession(t0 + 3_000L, trackId = 5L, title = "Beta", artist = "B2", endReason = SessionEndReason.FINISHED)

        // ID 30: 3 sessions, 1 skipped (33%), 1 finished -> title "aardvark" (before "Beta" alphabetically)
        sessions += detailedSession(t0 + 1_000L, trackId = 30L, title = "aardvark", artist = "A", endReason = SessionEndReason.SKIPPED)
        sessions += detailedSession(t0 + 2_000L, trackId = 30L, title = "aardvark", artist = "A", endReason = SessionEndReason.FINISHED)
        sessions += detailedSession(t0 + 3_000L, trackId = 30L, title = "aardvark", artist = "A", endReason = SessionEndReason.STOPPED)

        // Null trackId grouped by lowercase trimmed title + artist (3 sessions, 3 skipped = 100%)
        sessions += detailedSession(t0 + 1_000L, trackId = null, title = "  null song ", artist = " some artist ", endReason = SessionEndReason.SKIPPED)
        sessions += detailedSession(t0 + 2_000L, trackId = null, title = "NULL SONG", artist = "SOME ARTIST", endReason = SessionEndReason.SKIPPED)
        sessions += detailedSession(t0 + 5_000L, trackId = null, title = "Null Song", artist = "Some Artist", endReason = SessionEndReason.SKIPPED)

        val stats = computeSkipRateStats(sessions)

        // Most skipped top 3: Null Song (100%), Alpha (50%, 4 sessions), aardvark (33%, title before Beta)
        assertEquals(3, stats.mostSkipped.size)
        assertEquals("Null Song", stats.mostSkipped[0].title)
        assertEquals("Some Artist", stats.mostSkipped[0].artist)
        assertEquals(100, stats.mostSkipped[0].percentage)
        assertEquals("Alpha", stats.mostSkipped[1].title)
        assertEquals("Latest Artist", stats.mostSkipped[1].artist)
        assertEquals(50, stats.mostSkipped[1].percentage)
        assertEquals(4, stats.mostSkipped[1].sessionCount)
        assertEquals("aardvark", stats.mostSkipped[2].title)
        assertEquals(33, stats.mostSkipped[2].percentage)

        // Most finished top 3: ID 5 (67%, 3, Beta, id=5), ID 20 (67%, 3, Beta, id=20), ID 30 (33%, 3, aardvark)
        assertEquals(3, stats.mostFinished.size)
        assertEquals(5L, stats.mostFinished[0].trackId)
        assertEquals(20L, stats.mostFinished[1].trackId)
        assertEquals(30L, stats.mostFinished[2].trackId)
    }

    @Test
    fun forgottenGems_emptyHistoryShowsPlaceholder() {
        val now = epochMs(2026, 12, 7, 12, 0)
        val tracks = listOf(trackRow(1L, dateAddedSec = (now / 1_000L) - 40L * 86_400L))
        val stats = computeForgottenGemsStats(tracks = tracks, sessions = emptyList(), nowEpochMs = now, locale = Locale.US)
        assertFalse(stats.hasEnoughData)
        assertEquals(0, stats.totalQualifyingCount)
        assertTrue(stats.items.isEmpty())
    }

    @Test
    fun forgottenGems_boundary30Days_playedVsSkipped_nullTrackId_andCap5() {
        assertEquals(null, normalizeDateAddedSecToMs(0L))
        assertEquals(null, normalizeDateAddedSecToMs(-5L))
        assertEquals(1_700_000_000_000L, normalizeDateAddedSecToMs(1_700_000_000L))

        val now = epochMs(2026, 12, 7, 12, 0)
        val nowSec = now / 1_000L
        val thirtyDaysSec = FORGOTTEN_MIN_AGE_DAYS.toLong() * 86_400L

        val tracks = listOf(
            // Exactly 30 days ago -> NOT > 30 days -> excluded
            trackRow(1L, title = "Exact 30d", dateAddedSec = nowSec - thirtyDaysSec),
            // Just over 30 days (30 days + 1 second) -> included
            trackRow(2L, title = "Over 30d", dateAddedSec = nowSec - thirtyDaysSec - 1L),
            // Missing dateAddedSec (0) -> excluded
            trackRow(3L, title = "Zero Date", dateAddedSec = 0L),
            // Hidden track -> excluded
            trackRow(4L, title = "Hidden", dateAddedSec = nowSec - 100L * 86_400L, isVisible = false),
            // Counted play -> excluded
            trackRow(5L, title = "Played", dateAddedSec = nowSec - 100L * 86_400L),
            // Only skipped / uncounted session -> INCLUDED
            trackRow(6L, title = "Skipped Only", dateAddedSec = nowSec - 90L * 86_400L),
            // More old tracks to verify 5-row cap and oldest-first ordering
            trackRow(7L, title = "Oldest 1", dateAddedSec = nowSec - 800L * 86_400L),
            trackRow(8L, title = "Oldest 2", dateAddedSec = nowSec - 400L * 86_400L),
            trackRow(9L, title = "Oldest 3", dateAddedSec = nowSec - 200L * 86_400L),
            trackRow(10L, title = "Oldest 4", dateAddedSec = nowSec - 120L * 86_400L),
        )

        val earliestAt = epochMs(2026, 1, 15, 10, 0)
        val sessions = listOf(
            // Counted play for track 5
            detailedSession(earliestAt, trackId = 5L, counted = true, endReason = SessionEndReason.FINISHED),
            // Skipped uncounted play for track 6 (does NOT exclude track 6)
            detailedSession(earliestAt + 60_000L, trackId = 6L, counted = false, endReason = SessionEndReason.SKIPPED),
            // Null trackId counted session (ignored for matching)
            detailedSession(earliestAt + 120_000L, trackId = null, title = "Over 30d", counted = true),
        )

        val stats = computeForgottenGemsStats(
            tracks = tracks,
            sessions = sessions,
            nowEpochMs = now,
            locale = Locale.US,
        )

        assertTrue(stats.hasEnoughData)
        // Qualifying IDs: 7, 8, 9, 10, 6, 2 -> 6 total
        assertEquals(6, stats.totalQualifyingCount)
        assertEquals(5, stats.items.size)
        assertEquals(listOf(7L, 8L, 9L, 10L, 6L), stats.items.map { it.mediaStoreId })
        assertEquals("Jan 15, 2026", stats.listeningSinceDateFormatted)

        // When all tracks are played -> "No forgotten songs. Nice." state (0 qualifying)
        val noneLeft = computeForgottenGemsStats(
            tracks = listOf(trackRow(5L, dateAddedSec = nowSec - 100L * 86_400L)),
            sessions = sessions,
            nowEpochMs = now,
            locale = Locale.US,
        )
        assertTrue(noneLeft.hasEnoughData)
        assertEquals(0, noneLeft.totalQualifyingCount)
        assertTrue(noneLeft.items.isEmpty())
    }

    @Test
    fun forgottenGems_ageFormatterThresholdsAndPlurals() {
        val day = 86_400_000L
        assertEquals("Added 1 day ago", formatForgottenAge(1L * day, Locale.US))
        assertEquals("Added 31 days ago", formatForgottenAge(31L * day, Locale.US))
        assertEquals("Added 59 days ago", formatForgottenAge(59L * day, Locale.US))
        assertEquals("Added 2 months ago", formatForgottenAge(60L * day, Locale.US))
        assertEquals("Added 23 months ago", formatForgottenAge(719L * day, Locale.US))
        assertEquals("Added 2 years ago", formatForgottenAge(720L * day, Locale.US))
        assertEquals("Added 3 years ago", formatForgottenAge(1095L * day, Locale.US))
    }

    @Test
    fun topRotation_emptyAndRangeBoundariesAndFormatting() {
        val now = epochMs(2026, 12, 7, 12, 0)
        val empty = computeTopRotationStats(
            sessions = emptyList(),
            metric = TopRotationMetric.PLAYS,
            range = TopRotationRange.ALL_TIME,
            nowEpochMs = now,
            locale = Locale.US,
        )
        assertFalse(empty.hasEnoughData)
        assertTrue(empty.tracks.isEmpty())
        assertTrue(empty.artists.isEmpty())
        assertTrue(empty.genres.isEmpty())

        assertEquals("45 min", formatRotationMinutes(45L * 60_000L, Locale.US))
        assertEquals("119 min", formatRotationMinutes(119L * 60_000L, Locale.US))
        assertEquals("2 hr", formatRotationMinutes(120L * 60_000L, Locale.US))
        assertEquals("2 hr 8 min", formatRotationMinutes(128L * 60_000L, Locale.US))

        val thirtyDaysMs = 30L * 86_400_000L
        val exactBoundary = now - thirtyDaysMs
        val justOutside = exactBoundary - 1L

        val sessions = listOf(
            detailedSession(justOutside, trackId = 1L, title = "Outside", artist = "Old Artist", genre = "Jazz", listenedMs = 120_000L, counted = true),
            detailedSession(exactBoundary, trackId = 2L, title = "Boundary", artist = "Bound Artist", genre = "Rock", listenedMs = 60_000L, counted = true),
        )

        val last30 = computeTopRotationStats(
            sessions = sessions,
            metric = TopRotationMetric.PLAYS,
            range = TopRotationRange.LAST_30_DAYS,
            nowEpochMs = now,
            locale = Locale.US,
        )
        assertTrue(last30.hasEnoughData)
        assertEquals(listOf("Boundary"), last30.tracks.map { it.name })
        assertEquals(listOf("Bound Artist"), last30.artists.map { it.name })
        assertEquals(listOf("Rock"), last30.genres.map { it.name })

        val allTime = computeTopRotationStats(
            sessions = sessions,
            metric = TopRotationMetric.PLAYS,
            range = TopRotationRange.ALL_TIME,
            nowEpochMs = now,
            locale = Locale.US,
        )
        assertEquals(2, allTime.tracks.size)
        // Tied on 1 play each -> more minutes first ("Outside" 2 min > "Boundary" 1 min)
        assertEquals(listOf("Outside", "Boundary"), allTime.tracks.map { it.name })
    }

    @Test
    fun topRotation_metricsTiesCaseInsensitiveGroupingBlankUnknownExclusionAndCap5() {
        val now = epochMs(2026, 12, 7, 12, 0)
        val sessions = listOf(
            // Case-insensitive trimmed artist & genre grouping, taking most recent display name
            detailedSession(now - 5_000L, trackId = 10L, title = "T1", artist = "  daft punk ", genre = " electronic ", listenedMs = 120_000L, counted = true),
            detailedSession(now - 1_000L, trackId = 10L, title = "T1", artist = "Daft Punk", genre = "Electronic", listenedMs = 120_000L, counted = true),
            // Blank and "<unknown>"-style artists/genres excluded, while track still counted
            detailedSession(now - 2_000L, trackId = 20L, title = "T2", artist = "<unknown>", genre = "   ", listenedMs = 180_000L, counted = true),
            detailedSession(now - 2_000L, trackId = 30L, title = "T3", artist = "Unknown Artist", genre = "unknown", listenedMs = 180_000L, counted = true),
            // Uncounted session with 60s listenedMs -> 0 plays (hidden in PLAYS), 1 min (shown in MINUTES)
            detailedSession(now - 3_000L, trackId = 40L, title = "Uncounted Min", artist = "Solo", genre = "Ambient", listenedMs = 60_000L, counted = false),
            // Ties on Minutes (2 min each), different plays, same name/different id
            detailedSession(now - 4_000L, trackId = 50L, title = "Same", artist = "A1", genre = "Pop", listenedMs = 120_000L, counted = true),
            detailedSession(now - 4_000L, trackId = 51L, title = "Same", artist = "A2", genre = "Folk", listenedMs = 120_000L, counted = true),
            detailedSession(now - 4_000L, trackId = 60L, title = "Extra", artist = "A3", genre = "Blues", listenedMs = 120_000L, counted = true),
        )

        val byPlays = computeTopRotationStats(
            sessions = sessions,
            metric = TopRotationMetric.PLAYS,
            range = TopRotationRange.ALL_TIME,
            nowEpochMs = now,
            locale = Locale.US,
        )
        // 5-row cap on tracks (6 counted tracks exist, Uncounted Min is hidden because plays == 0)
        assertEquals(5, byPlays.tracks.size)
        assertEquals("T1", byPlays.tracks[0].name)
        assertEquals(1, byPlays.tracks[0].rank)
        assertEquals("2 plays", byPlays.tracks[0].formattedValue)
        assertEquals(1f, byPlays.tracks[0].fractionOfTop, 0.001f)
        // T2 and T3 tied at 1 play & 3 min -> T2 before T3 alphabetically
        assertEquals("T2", byPlays.tracks[1].name)
        assertEquals("T3", byPlays.tracks[2].name)
        assertTrue(byPlays.tracks.none { it.name == "Uncounted Min" })

        // Artists: Daft Punk (2 plays), A1/A2/A3/Solo -> Solo has 0 plays so excluded; <unknown>/Unknown Artist excluded -> 4 artists
        assertEquals(listOf("Daft Punk", "A1", "A2", "A3"), byPlays.artists.map { it.name })
        // Genres: Electronic (2 plays), Blues/Folk/Pop (1 play each alphabetically), Ambient has 0 plays so excluded
        assertEquals(listOf("Electronic", "Blues", "Folk", "Pop"), byPlays.genres.map { it.name })

        val byMinutes = computeTopRotationStats(
            sessions = sessions,
            metric = TopRotationMetric.MINUTES,
            range = TopRotationRange.ALL_TIME,
            nowEpochMs = now,
            locale = Locale.US,
        )
        assertEquals(5, byMinutes.tracks.size)
        // T1 has 4 min (240_000ms), T2 3 min, T3 3 min, Extra 2 min, Same(50) 2 min (tie-break by name "Extra" < "Same", and 50 < 51)
        assertEquals(listOf("T1", "T2", "T3", "Extra", "Same"), byMinutes.tracks.map { it.name })
        assertEquals("4 min", byMinutes.tracks[0].formattedValue)
        // Genres in MINUTES: Electronic (4 min), Blues (2 min), Folk (2 min), Pop (2 min), Ambient (1 min) -> 5 genres
        assertEquals(listOf("Electronic", "Blues", "Folk", "Pop", "Ambient"), byMinutes.genres.map { it.name })
    }
}
