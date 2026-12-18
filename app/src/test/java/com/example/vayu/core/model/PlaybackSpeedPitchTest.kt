package com.example.vayu.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class PlaybackSpeedPitchTest {

    @Test
    fun `clampSpeed bounds and handles non-finite values`() {
        assertEquals(PlaybackSpeedPitch.MIN_SPEED, PlaybackSpeedPitch.clampSpeed(0.1f), 1e-4f)
        assertEquals(PlaybackSpeedPitch.MAX_SPEED, PlaybackSpeedPitch.clampSpeed(3.0f), 1e-4f)
        assertEquals(PlaybackSpeedPitch.DEFAULT_SPEED, PlaybackSpeedPitch.clampSpeed(Float.NaN), 1e-4f)
        assertEquals(PlaybackSpeedPitch.DEFAULT_SPEED, PlaybackSpeedPitch.clampSpeed(Float.POSITIVE_INFINITY), 1e-4f)
        assertEquals(1.25f, PlaybackSpeedPitch.clampSpeed(1.25f), 1e-4f)
    }

    @Test
    fun `snapSpeed rounds to nearest 0_05 step`() {
        assertEquals(1.25f, PlaybackSpeedPitch.snapSpeed(1.24f), 1e-4f)
        assertEquals(1.30f, PlaybackSpeedPitch.snapSpeed(1.28f), 1e-4f)
        assertEquals(0.50f, PlaybackSpeedPitch.snapSpeed(0.2f), 1e-4f)
        assertEquals(2.00f, PlaybackSpeedPitch.snapSpeed(2.5f), 1e-4f)
    }

    @Test
    fun `clampPitchSemitones bounds and handles non-finite values`() {
        assertEquals(PlaybackSpeedPitch.MIN_PITCH_SEMITONES, PlaybackSpeedPitch.clampPitchSemitones(-12f), 1e-4f)
        assertEquals(PlaybackSpeedPitch.MAX_PITCH_SEMITONES, PlaybackSpeedPitch.clampPitchSemitones(12f), 1e-4f)
        assertEquals(PlaybackSpeedPitch.DEFAULT_PITCH_SEMITONES, PlaybackSpeedPitch.clampPitchSemitones(Float.NaN), 1e-4f)
        assertEquals(-2.5f, PlaybackSpeedPitch.clampPitchSemitones(-2.5f), 1e-4f)
    }

    @Test
    fun `snapPitchSemitones rounds to nearest 0_5 step`() {
        assertEquals(2.0f, PlaybackSpeedPitch.snapPitchSemitones(1.9f), 1e-4f)
        assertEquals(-1.5f, PlaybackSpeedPitch.snapPitchSemitones(-1.4f), 1e-4f)
        assertEquals(0.0f, PlaybackSpeedPitch.snapPitchSemitones(0.1f), 1e-4f)
    }

    @Test
    fun `semitonesToPitchRatio uses 2_pow_st_over_12 and clamps`() {
        assertEquals(1.0f, PlaybackSpeedPitch.semitonesToPitchRatio(0f), 1e-5f)
        assertEquals(2.0.pow(2.0 / 12.0).toFloat(), PlaybackSpeedPitch.semitonesToPitchRatio(2f), 1e-5f)
        assertEquals(2.0.pow(6.0 / 12.0).toFloat(), PlaybackSpeedPitch.semitonesToPitchRatio(12f), 1e-5f)
        assertEquals(2.0.pow(-6.0 / 12.0).toFloat(), PlaybackSpeedPitch.semitonesToPitchRatio(-12f), 1e-5f)
    }

    @Test
    fun `isModified and formatting helpers`() {
        assertFalse(PlaybackSpeedPitch.isModified(1.0f, 0.0f))
        assertNull(PlaybackSpeedPitch.formatOptionsButtonStateDescription(1.0f, 0.0f))

        assertTrue(PlaybackSpeedPitch.isModified(1.25f, 0.0f))
        assertTrue(PlaybackSpeedPitch.isModified(1.0f, 2.0f))

        assertEquals("1.0x", PlaybackSpeedPitch.formatSpeed(1.0f))
        assertEquals("1.25x", PlaybackSpeedPitch.formatSpeed(1.25f))
        assertEquals("0 st", PlaybackSpeedPitch.formatPitchSemitones(0.0f))
        assertEquals("+2 st", PlaybackSpeedPitch.formatPitchSemitones(2.0f))
        assertEquals("-1.5 st", PlaybackSpeedPitch.formatPitchSemitones(-1.5f))

        assertEquals(
            "Speed 1.25x, pitch plus 2",
            PlaybackSpeedPitch.formatOptionsButtonStateDescription(1.25f, 2.0f),
        )
        assertEquals(
            "Speed 1.0x, pitch minus 1.5",
            PlaybackSpeedPitch.formatOptionsButtonStateDescription(1.0f, -1.5f),
        )
    }
}
