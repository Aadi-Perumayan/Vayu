package com.example.vayu.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TrackFingerprintAccumulatorTest {

    private val dtMs = 20f

    @Test
    fun `pure bass input gives bassShare near 1`() {
        val acc = TrackFingerprintAccumulator()
        acc.arm()

        repeat(600) { // 12 s
            acc.onFrame(
                bassEnergy = 0.8f,
                midEnergy = 0f,
                trebleEnergy = 0f,
                rawLoudness = 0.5f,
                dtMs = dtMs,
                onsetTriggered = false,
            )
        }

        val fp = acc.buildFingerprint()
        assertNotNull(fp)
        assertTrue("Expected bassShare near 1, got ${fp!!.bassShare}", fp.bassShare > 0.99f)
        assertEquals(0f, fp.midShare, 0.001f)
        assertEquals(0f, fp.trebleShare, 0.001f)
        assertEquals(1f, fp.bassShare + fp.midShare + fp.trebleShare, 0.001f)
    }

    @Test
    fun `pure treble input gives trebleShare near 1`() {
        val acc = TrackFingerprintAccumulator()
        acc.arm()

        repeat(600) { // 12 s
            acc.onFrame(
                bassEnergy = 0f,
                midEnergy = 0f,
                trebleEnergy = 0.7f,
                rawLoudness = 0.4f,
                dtMs = dtMs,
                onsetTriggered = false,
            )
        }

        val fp = acc.buildFingerprint()
        assertNotNull(fp)
        assertTrue("Expected trebleShare near 1, got ${fp!!.trebleShare}", fp.trebleShare > 0.99f)
        assertEquals(0f, fp.bassShare, 0.001f)
        assertEquals(0f, fp.midShare, 0.001f)
        assertEquals(1f, fp.bassShare + fp.midShare + fp.trebleShare, 0.001f)
    }

    @Test
    fun `regular onset input gives high onsetRegularity and random gives lower`() {
        val regular = TrackFingerprintAccumulator()
        regular.arm()
        val regularIntervalFrames = 25 // every 500 ms -> 2 onsets/sec
        repeat(600) { frame ->
            regular.onFrame(
                bassEnergy = 0.4f,
                midEnergy = 0.3f,
                trebleEnergy = 0.3f,
                rawLoudness = 0.5f,
                dtMs = dtMs,
                onsetTriggered = frame % regularIntervalFrames == 0,
            )
        }
        val regularFp = regular.buildFingerprint()!!
        assertTrue("Expected high onsetRegularity, got ${regularFp.onsetRegularity}", regularFp.onsetRegularity > 0.95f)
        assertEquals(2.0f, regularFp.onsetRate, 0.1f)

        val irregular = TrackFingerprintAccumulator()
        irregular.arm()
        val rng = Random(42)
        var nextOnsetFrame = 5
        repeat(600) { frame ->
            val hit = frame == nextOnsetFrame
            if (hit) {
                nextOnsetFrame += rng.nextInt(5, 80)
            }
            irregular.onFrame(
                bassEnergy = 0.4f,
                midEnergy = 0.3f,
                trebleEnergy = 0.3f,
                rawLoudness = 0.5f,
                dtMs = dtMs,
                onsetTriggered = hit,
            )
        }
        val irregularFp = irregular.buildFingerprint()!!
        assertTrue(
            "Expected irregular onsetRegularity (${irregularFp.onsetRegularity}) < regular (${regularFp.onsetRegularity})",
            irregularFp.onsetRegularity < regularFp.onsetRegularity - 0.25f,
        )
    }

    @Test
    fun `less than minimum non-silent time gives no result and silence frames are ignored`() {
        val acc = TrackFingerprintAccumulator()
        acc.arm()

        // 6 seconds of audio (< 8s minimum)
        repeat(300) {
            acc.onFrame(
                bassEnergy = 0.5f,
                midEnergy = 0.5f,
                trebleEnergy = 0.5f,
                rawLoudness = 0.5f,
                dtMs = dtMs,
                onsetTriggered = false,
            )
        }
        // 10 seconds of silence (flagged or zero loudness) must be ignored
        repeat(250) {
            acc.onFrame(
                bassEnergy = 0.5f,
                midEnergy = 0.5f,
                trebleEnergy = 0.5f,
                rawLoudness = 0.5f,
                dtMs = dtMs,
                onsetTriggered = true,
                isSilent = true,
            )
        }
        repeat(250) {
            acc.onFrame(
                bassEnergy = 0.5f,
                midEnergy = 0.5f,
                trebleEnergy = 0.5f,
                rawLoudness = 0f,
                dtMs = dtMs,
                onsetTriggered = true,
                isSilent = false,
            )
        }

        assertEquals(6_000f, acc.measuredDurationMs, 1f)
        assertNull(acc.buildFingerprint())
        assertFalse(acc.isComplete)
    }

    @Test
    fun `reset and discard clear state completely`() {
        val acc = TrackFingerprintAccumulator()
        acc.arm()
        repeat(250) { frame ->
            acc.onFrame(
                bassEnergy = 0.6f,
                midEnergy = 0.2f,
                trebleEnergy = 0.2f,
                rawLoudness = 0.6f,
                dtMs = dtMs,
                onsetTriggered = frame % 20 == 0,
            )
        }
        assertTrue(acc.measuredDurationMs > 0f)

        acc.reset()
        assertEquals(0f, acc.measuredDurationMs, 0.001f)
        assertFalse(acc.isComplete)
        assertNull(acc.buildFingerprint())
        assertTrue(acc.isArmed)

        // Feed a couple frames, then discard
        repeat(10) {
            acc.onFrame(0.6f, 0.2f, 0.2f, 0.6f, dtMs, onsetTriggered = true)
        }
        acc.discard()
        assertEquals(0f, acc.measuredDurationMs, 0.001f)
        assertFalse(acc.isComplete)
        assertFalse(acc.isArmed)
        assertNull(acc.buildFingerprint())
    }

    @Test
    fun `constant loudness gives dynamicRange near 0 and alternating gives higher`() {
        val constant = TrackFingerprintAccumulator()
        constant.arm()
        repeat(600) {
            constant.onFrame(
                bassEnergy = 0.3f,
                midEnergy = 0.3f,
                trebleEnergy = 0.3f,
                rawLoudness = 0.5f,
                dtMs = dtMs,
                onsetTriggered = false,
            )
        }
        val constantFp = constant.buildFingerprint()!!
        assertEquals(0f, constantFp.dynamicRange, 0.02f)

        val alternating = TrackFingerprintAccumulator()
        alternating.arm()
        repeat(600) { frame ->
            val level = if (frame % 2 == 0) 0.1f else 0.9f
            alternating.onFrame(
                bassEnergy = 0.3f,
                midEnergy = 0.3f,
                trebleEnergy = 0.3f,
                rawLoudness = level,
                dtMs = dtMs,
                onsetTriggered = false,
            )
        }
        val alternatingFp = alternating.buildFingerprint()!!
        assertTrue(
            "Expected alternating dynamicRange > 0.6, got ${alternatingFp.dynamicRange}",
            alternatingFp.dynamicRange > 0.6f,
        )
    }

    @Test
    fun `reaches complete at target duration and ignores further frames`() {
        val acc = TrackFingerprintAccumulator()
        acc.arm()
        var completedCount = 0
        repeat(700) { // 14 s
            if (acc.onFrame(0.5f, 0.3f, 0.2f, 0.5f, dtMs, onsetTriggered = false)) {
                completedCount++
            }
        }
        assertEquals(1, completedCount)
        assertTrue(acc.isComplete)
        assertFalse(acc.isArmed)
        assertEquals(TrackFingerprintAccumulator.DEFAULT_TARGET_DURATION_MS, acc.measuredDurationMs, 1f)
    }
}
