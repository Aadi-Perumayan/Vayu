package com.example.vayu.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class RecapNotificationScheduleTest {

    @Test
    fun midMonth_schedulesNextMonthFirstAtTenLocal() {
        val zone = ZoneId.of("Asia/Kolkata")
        val now = ZonedDateTime.of(2026, 3, 15, 14, 30, 0, 0, zone).toInstant().toEpochMilli()
        val nextMs = computeNextRecapNotificationTimeMs(now, zone)
        val expected = ZonedDateTime.of(2026, 4, 1, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, nextMs)
    }

    @Test
    fun firstOfMonth_beforeTen_schedulesSameDayAtTen() {
        val zone = ZoneId.of("UTC")
        val now = ZonedDateTime.of(2026, 5, 1, 9, 59, 59, 0, zone).toInstant().toEpochMilli()
        val nextMs = computeNextRecapNotificationTimeMs(now, zone)
        val expected = ZonedDateTime.of(2026, 5, 1, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, nextMs)
    }

    @Test
    fun firstOfMonth_atOrAfterTen_schedulesNextMonth() {
        val zone = ZoneId.of("UTC")
        val now = ZonedDateTime.of(2026, 5, 1, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val nextMs = computeNextRecapNotificationTimeMs(now, zone)
        val expected = ZonedDateTime.of(2026, 6, 1, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, nextMs)
    }

    @Test
    fun december_rollsOverToJanuaryNextYear() {
        val zone = ZoneId.of("Europe/London")
        val now = ZonedDateTime.of(2026, 12, 15, 6, 38, 0, 0, zone).toInstant().toEpochMilli()
        val nextMs = computeNextRecapNotificationTimeMs(now, zone)
        val expected = ZonedDateTime.of(2027, 1, 1, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, nextMs)
    }

    @Test
    fun daylightSavingTransitions_preserveTenAmLocalTime() {
        val zone = ZoneId.of("America/New_York")

        // Spring forward (2026-03-08): Feb 20 (EST, -05:00) -> Mar 1 (EST, -05:00)
        // Mar 15 (EDT, -04:00) -> Apr 1 (EDT, -04:00)
        val springNow = ZonedDateTime.of(2026, 3, 1, 11, 0, 0, 0, zone).toInstant().toEpochMilli()
        val springTarget = Instant.ofEpochMilli(computeNextRecapNotificationTimeMs(springNow, zone)).atZone(zone)
        assertEquals(2026, springTarget.year)
        assertEquals(4, springTarget.monthValue)
        assertEquals(1, springTarget.dayOfMonth)
        assertEquals(10, springTarget.hour)
        assertEquals(0, springTarget.minute)

        // Fall back (2026-11-01): Oct 15 (EDT, -04:00) -> Nov 1 10:00 (EST, -05:00)
        val fallNow = ZonedDateTime.of(2026, 10, 15, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val fallTarget = Instant.ofEpochMilli(computeNextRecapNotificationTimeMs(fallNow, zone)).atZone(zone)
        assertEquals(2026, fallTarget.year)
        assertEquals(11, fallTarget.monthValue)
        assertEquals(1, fallTarget.dayOfMonth)
        assertEquals(10, fallTarget.hour)
        assertEquals(0, fallTarget.minute)
    }
}
