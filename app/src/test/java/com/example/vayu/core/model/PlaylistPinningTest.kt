package com.example.vayu.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistPinningTest {

    @Test
    fun sortPlaylistsWithPinnedFirst_ordersPinnedByPinnedAtDescThenDefaultOrder() {
        val p1 = playlist(id = 1L, updatedAtMs = 500L, pinnedAt = null)
        val p2 = playlist(id = 2L, updatedAtMs = 200L, pinnedAt = 1_000L)
        val p3 = playlist(id = 3L, updatedAtMs = 400L, pinnedAt = 2_000L)
        val p4 = playlist(id = 4L, updatedAtMs = 300L, pinnedAt = null)
        val p5 = playlist(id = 5L, updatedAtMs = 600L, pinnedAt = 1_000L) // tie with p2 on pinnedAt

        val sorted = sortPlaylistsWithPinnedFirst(listOf(p1, p2, p3, p4, p5))
        assertEquals(listOf(3L, 5L, 2L, 1L, 4L), sorted.map { it.id })
    }

    private fun playlist(id: Long, updatedAtMs: Long, pinnedAt: Long?) = Playlist(
        id = id,
        name = "Playlist $id",
        description = null,
        trackCount = 0,
        totalDurationMs = 0L,
        coverTrack = null,
        createdAtMs = 100L,
        updatedAtMs = updatedAtMs,
        pinnedAt = pinnedAt,
    )
}
