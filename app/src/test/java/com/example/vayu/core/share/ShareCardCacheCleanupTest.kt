package com.example.vayu.core.share

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareCardCacheCleanupTest {

    private val oneDayMs = 24L * 60L * 60L * 1000L

    @Test
    fun cleanup_deletesEntriesOlderThanOneDay() {
        val now = 10L * oneDayMs
        val entries = listOf(
            CachedCardEntry("fresh.png", now - 1000L),
            CachedCardEntry("borderline.png", now - oneDayMs),
            CachedCardEntry("old.png", now - oneDayMs - 1L),
        )

        val toDelete = selectExpiredShareCards(entries, nowMs = now, maxAgeMs = oneDayMs, maxKeep = 5)
        assertEquals(setOf("old.png"), toDelete)
    }

    @Test
    fun cleanup_deletesBeyondNewestFive() {
        val now = 10L * oneDayMs
        val entries = (1..7).map { i ->
            CachedCardEntry("card_$i.png", now - i * 1000L)
        }

        val toDelete = selectExpiredShareCards(entries, nowMs = now, maxAgeMs = oneDayMs, maxKeep = 5)
        assertEquals(setOf("card_6.png", "card_7.png"), toDelete)
    }

    @Test
    fun cleanup_combinesAgeAndCountLimits() {
        val now = 10L * oneDayMs
        val entries = listOf(
            CachedCardEntry("a.png", now - 1_000L),
            CachedCardEntry("b.png", now - 2_000L),
            CachedCardEntry("c.png", now - 3_000L),
            CachedCardEntry("d.png", now - 4_000L),
            CachedCardEntry("e.png", now - 5_000L),
            CachedCardEntry("f.png", now - 6_000L),
            CachedCardEntry("expired.png", now - 2L * oneDayMs),
        )

        val toDelete = selectExpiredShareCards(entries, nowMs = now, maxAgeMs = oneDayMs, maxKeep = 5)
        assertEquals(setOf("f.png", "expired.png"), toDelete)
    }

    @Test
    fun cleanup_emptyListReturnsEmptySet() {
        assertTrue(selectExpiredShareCards(emptyList(), nowMs = 1000L).isEmpty())
    }
}
