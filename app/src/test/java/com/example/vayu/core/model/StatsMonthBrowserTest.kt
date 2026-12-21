package com.example.vayu.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

class StatsMonthBrowserTest {

    @Test
    fun monthBounds_decemberToJanuaryRollover_utc() {
        val zone = ZoneId.of("UTC")
        val dec = YearMonth.of(2024, 12)
        val (startMs, endMs) = monthBoundsEpochMs(dec, zone)

        assertEquals(Instant.parse("2024-12-01T00:00:00Z").toEpochMilli(), startMs)
        assertEquals(Instant.parse("2025-01-01T00:00:00Z").toEpochMilli(), endMs)
    }

    @Test
    fun monthBounds_leapYearFebruary2024_has29Days() {
        val zone = ZoneId.of("UTC")
        val feb2024 = YearMonth.of(2024, 2)
        val (startMs, endMs) = monthBoundsEpochMs(feb2024, zone)

        assertEquals(Instant.parse("2024-02-01T00:00:00Z").toEpochMilli(), startMs)
        assertEquals(Instant.parse("2024-03-01T00:00:00Z").toEpochMilli(), endMs)
        assertEquals(29L * 86_400_000L, endMs - startMs)
    }

    @Test
    fun monthBounds_nonUtcZone_usesLocalMidnight() {
        val ist = ZoneId.of("Asia/Kolkata") // UTC+05:30
        val march = YearMonth.of(2025, 3)
        val (startMs, endMs) = monthBoundsEpochMs(march, ist)

        // 2025-03-01 00:00 IST == 2025-02-28 18:30 UTC
        assertEquals(Instant.parse("2025-02-28T18:30:00Z").toEpochMilli(), startMs)
        // 2025-04-01 00:00 IST == 2025-03-31 18:30 UTC
        assertEquals(Instant.parse("2025-03-31T18:30:00Z").toEpochMilli(), endMs)
    }

    @Test
    fun arrowRules_allTimeDisablesBothArrows() {
        val earliest = YearMonth.of(2024, 1)
        val current = YearMonth.of(2025, 3)

        assertFalse(canGoPrevMonth(selected = null, earliest = earliest))
        assertFalse(canGoNextMonth(selected = null, current = current))
    }

    @Test
    fun arrowRules_earliestAndCurrentBounds() {
        val earliest = YearMonth.of(2025, 1)
        val middle = YearMonth.of(2025, 2)
        val current = YearMonth.of(2025, 3)

        assertFalse(canGoPrevMonth(selected = earliest, earliest = earliest))
        assertTrue(canGoPrevMonth(selected = middle, earliest = earliest))
        assertTrue(canGoPrevMonth(selected = current, earliest = earliest))

        assertTrue(canGoNextMonth(selected = earliest, current = current))
        assertTrue(canGoNextMonth(selected = middle, current = current))
        assertFalse(canGoNextMonth(selected = current, current = current))

        assertFalse(canGoPrevMonth(selected = current, earliest = null))
    }

    @Test
    fun formatStatsMonthLabel_formatsAllTimeAndMonth() {
        assertEquals("All time", formatStatsMonthLabel(null, Locale.US))
        assertEquals("March 2025", formatStatsMonthLabel(YearMonth.of(2025, 3), Locale.US))
    }
}
