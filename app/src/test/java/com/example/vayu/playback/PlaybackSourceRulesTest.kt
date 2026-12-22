package com.example.vayu.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackSourceRulesTest {
    @Test
    fun onPlaylistPlay_validId_returnsPlaylistId() {
        assertEquals(42L, PlaybackSourceRules.onPlaylistPlay(42L))
    }

    @Test
    fun onPlaylistPlay_nonPositiveId_returnsNull() {
        assertNull(PlaybackSourceRules.onPlaylistPlay(0L))
        assertNull(PlaybackSourceRules.onPlaylistPlay(-5L))
    }

    @Test
    fun onOtherQueueReplacement_returnsNull() {
        assertNull(PlaybackSourceRules.onOtherQueueReplacement())
    }

    @Test
    fun onQueueMutation_preservesCurrentSource() {
        assertEquals(7L, PlaybackSourceRules.onQueueMutation(7L))
        assertNull(PlaybackSourceRules.onQueueMutation(null))
    }

    @Test
    fun onClearQueue_returnsNull() {
        assertNull(PlaybackSourceRules.onClearQueue())
    }

    @Test
    fun validateRestored_keepsExistingPositiveId() {
        assertEquals(12L, PlaybackSourceRules.validateRestored(12L, playlistExists = true))
    }

    @Test
    fun validateRestored_clearsMissingOrInvalidId() {
        assertNull(PlaybackSourceRules.validateRestored(12L, playlistExists = false))
        assertNull(PlaybackSourceRules.validateRestored(null, playlistExists = true))
        assertNull(PlaybackSourceRules.validateRestored(0L, playlistExists = true))
        assertNull(PlaybackSourceRules.validateRestored(-1L, playlistExists = true))
    }
}
