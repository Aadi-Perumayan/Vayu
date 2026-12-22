package com.example.vayu.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistHighlightTest {

    @Test
    fun isPlaylistCardActive_matchesOnlyNonNullEqualId() {
        assertTrue(isPlaylistCardActive(cardPlaylistId = 42L, activePlaylistId = 42L))
        assertFalse(isPlaylistCardActive(cardPlaylistId = 42L, activePlaylistId = 99L))
        assertFalse(isPlaylistCardActive(cardPlaylistId = 42L, activePlaylistId = null))
    }

    @Test
    fun resolvePlaylistEqualizerMode_respectsActivePlayingAndReducedMotion() {
        assertEquals(
            PlaylistEqualizerMode.HIDDEN,
            resolvePlaylistEqualizerMode(isActive = false, isPlaying = true, reducedMotion = false),
        )
        assertEquals(
            PlaylistEqualizerMode.HIDDEN,
            resolvePlaylistEqualizerMode(isActive = false, isPlaying = false, reducedMotion = false),
        )
        assertEquals(
            PlaylistEqualizerMode.HIDDEN,
            resolvePlaylistEqualizerMode(isActive = true, isPlaying = true, reducedMotion = true),
        )
        assertEquals(
            PlaylistEqualizerMode.HIDDEN,
            resolvePlaylistEqualizerMode(isActive = true, isPlaying = false, reducedMotion = true),
        )
        assertEquals(
            PlaylistEqualizerMode.STATIC,
            resolvePlaylistEqualizerMode(isActive = true, isPlaying = false, reducedMotion = false),
        )
        assertEquals(
            PlaylistEqualizerMode.ANIMATED,
            resolvePlaylistEqualizerMode(isActive = true, isPlaying = true, reducedMotion = false),
        )
    }
}
