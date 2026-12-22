package com.example.vayu.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class PlaylistStatsTest {

    private fun row(
        id: Long,
        name: String,
        plays: Int,
        tracks: Int = 10,
        durationMs: Long = 60_000L,
        topTrack: String? = null,
    ) = PlaylistStatsRow(
        playlistId = id,
        name = name,
        trackCount = tracks,
        totalDurationMs = durationMs,
        playCount = plays,
        topTrackTitle = topTrack,
    )

    @Test
    fun sortPlaylistStatsRows_ordersByPlaysDescThenNameAsc() {
        val input = listOf(
            row(1L, "Zeta", plays = 5),
            row(2L, "alpha", plays = 5),
            row(3L, "Beta", plays = 12),
            row(4L, "Gamma", plays = 0),
            row(5L, "Delta", plays = 5),
        )

        val sorted = sortPlaylistStatsRows(input)

        assertEquals(
            listOf("Beta", "alpha", "Delta", "Zeta", "Gamma"),
            sorted.map { it.name },
        )
    }

    @Test
    fun sortPlaylistStatsRows_samePlaysAndName_tieBreaksById() {
        val input = listOf(
            row(10L, "Mix", plays = 3),
            row(2L, "Mix", plays = 3),
        )

        val sorted = sortPlaylistStatsRows(input)

        assertEquals(listOf(2L, 10L), sorted.map { it.playlistId })
    }

    @Test
    fun splitTopPlaylists_collapsedAndExpanded() {
        val input = (1..7).map { i -> row(i.toLong(), "P$i", plays = 10 - i) }

        val collapsed = splitTopPlaylists(input, expanded = false, collapsedLimit = 5)
        assertEquals(5, collapsed.visible.size)
        assertEquals(2, collapsed.hiddenCount)
        assertEquals(7, collapsed.totalCount)
        assertTrue(collapsed.hasOverflow)

        val expanded = splitTopPlaylists(input, expanded = true, collapsedLimit = 5)
        assertEquals(7, expanded.visible.size)
        assertEquals(0, expanded.hiddenCount)
        assertFalse(expanded.hasOverflow)
    }

    @Test
    fun splitTopPlaylists_fiveOrFewer_noOverflow() {
        val input = (1..5).map { i -> row(i.toLong(), "P$i", plays = i) }

        val collapsed = splitTopPlaylists(input, expanded = false, collapsedLimit = 5)
        assertEquals(5, collapsed.visible.size)
        assertEquals(0, collapsed.hiddenCount)
        assertFalse(collapsed.hasOverflow)
    }

    @Test
    fun formatPlaylistStatsDuration_formatsMinutesAndHours() {
        assertEquals("0 min", formatPlaylistStatsDuration(0L, Locale.US))
        assertEquals("42 min", formatPlaylistStatsDuration(42L * 60_000L, Locale.US))
        assertEquals("92 min", formatPlaylistStatsDuration(92L * 60_000L, Locale.US))
        assertEquals("2 hr 15 min", formatPlaylistStatsDuration(135L * 60_000L, Locale.US))
        assertEquals("2 hr", formatPlaylistStatsDuration(120L * 60_000L, Locale.US))
        assertEquals("0 min", formatPlaylistStatsDuration(-5_000L, Locale.US))
    }
}
