package com.example.vayu.playback

import com.example.vayu.core.designsystem.isReducedMotionFromValues
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackArtworkKeyerAndMotionTest {

    @Test
    fun artworkKeyIncludesTrackIdDateModifiedAndDimension() {
        val k1 = TrackArtworkKeyer.buildKey(
            mediaStoreId = 42L,
            dateModifiedSec = 1000L,
            albumArtUri = "content://media/external/audio/albumart/9",
            maxDimensionPx = 128,
        )
        val k2 = TrackArtworkKeyer.buildKey(
            mediaStoreId = 42L,
            dateModifiedSec = 1000L,
            albumArtUri = "content://media/external/audio/albumart/9",
            maxDimensionPx = 128,
        )
        val kUpdatedFile = TrackArtworkKeyer.buildKey(
            mediaStoreId = 42L,
            dateModifiedSec = 1005L,
            albumArtUri = "content://media/external/audio/albumart/9",
            maxDimensionPx = 128,
        )
        val kFullArt = TrackArtworkKeyer.buildKey(
            mediaStoreId = 42L,
            dateModifiedSec = 1000L,
            albumArtUri = "content://media/external/audio/albumart/9",
            maxDimensionPx = 1024,
        )

        assertEquals(k1, k2)
        assertNotEquals(k1, kUpdatedFile)
        assertNotEquals(k1, kFullArt)
    }

    @Test
    fun reducedMotionOnlyEnabledWhenAnimatorsDisabledOrScaleIsZero() {
        assertFalse(isReducedMotionFromValues(animatorsEnabled = true, animatorScale = 1.0f))
        assertFalse(isReducedMotionFromValues(animatorsEnabled = true, animatorScale = 0.5f))
        assertTrue(isReducedMotionFromValues(animatorsEnabled = true, animatorScale = 0.0f))
        assertTrue(isReducedMotionFromValues(animatorsEnabled = false, animatorScale = 1.0f))
    }
}
