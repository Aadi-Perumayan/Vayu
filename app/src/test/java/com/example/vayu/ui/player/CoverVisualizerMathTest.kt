package com.example.vayu.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CoverVisualizerMathTest {

    @Test
    fun shapeBassLevel_combinesLowBandsWithGainAndSqrtCurve() {
        assertEquals(0f, CoverVisualizerMath.shapeBassLevel(floatArrayOf(0f, 0f, 1f)), 0.0001f)
        assertEquals(1f, CoverVisualizerMath.shapeBassLevel(floatArrayOf(1f, 1f, 0f)), 0.0001f)

        val moderate = CoverVisualizerMath.shapeBassLevel(floatArrayOf(0.25f, 0f, 0f))
        // sqrt(0.85 * 0.25 * 1.45) = sqrt(0.308125) ~= 0.555 > 0.25
        assertTrue(moderate > 0.50f && moderate < 0.62f)

        val smoothedAttack = CoverVisualizerMath.smoothBassLevel(current = 0f, target = 1f)
        val smoothedRelease = CoverVisualizerMath.smoothBassLevel(current = 1f, target = 0f)
        assertTrue(smoothedAttack > (1f - smoothedRelease))
    }

    @Test
    fun computeRingRadii_appliesOutwardRippleDelayAndMaintainsOrder() {
        val history = CoverVisualizerMath.BassHistoryBuffer()
        val radii = FloatArray(CoverVisualizerMath.RING_COUNT)

        // Push a bass impulse, then zeros so it ripples outward
        history.push(1.0f)
        repeat(CoverVisualizerMath.RING_DELAY_FRAMES) { history.push(0f) }

        CoverVisualizerMath.computeRingRadii(
            minDim = 1000f,
            bassHistory = history,
            isRest = false,
            outRadii = radii,
        )

        // Ring 0 has delay 0 (bass=0), Ring 1 has delay 2 frames (bass=1.0)
        val expectedRing0Rest = 1000f * CoverVisualizerMath.RING_BASE_FRACTIONS[0]
        val expectedRing1Peak = 1000f * (CoverVisualizerMath.RING_BASE_FRACTIONS[1] + CoverVisualizerMath.RING_AMP_FRACTIONS[1])
        assertEquals(expectedRing0Rest, radii[0], 0.01f)
        assertEquals(expectedRing1Peak, radii[1], 0.01f)

        // Ordering guarantee even under extreme values
        history.clear()
        repeat(CoverVisualizerMath.BASS_HISTORY_CAPACITY) { history.push(1.0f) }
        CoverVisualizerMath.computeRingRadii(
            minDim = 1000f,
            bassHistory = history,
            isRest = false,
            outRadii = radii,
        )
        for (i in 0 until CoverVisualizerMath.RING_COUNT - 1) {
            assertTrue("ring $i should be strictly smaller than ring ${i + 1}", radii[i] < radii[i + 1])
        }

        // Rest state returns exact rest radii
        CoverVisualizerMath.computeRingRadii(
            minDim = 1000f,
            bassHistory = history,
            isRest = true,
            outRadii = radii,
        )
        for (i in 0 until CoverVisualizerMath.RING_COUNT) {
            assertEquals(1000f * CoverVisualizerMath.RING_BASE_FRACTIONS[i], radii[i], 0.01f)
        }
    }

    @Test
    fun waveEdgeEnvelope_isZeroAtEdgesAndOneAtCentre() {
        assertEquals(0f, CoverVisualizerMath.waveEdgeEnvelope(0f), 0.0001f)
        assertEquals(0f, CoverVisualizerMath.waveEdgeEnvelope(1f), 0.0001f)
        assertEquals(1f, CoverVisualizerMath.waveEdgeEnvelope(0.5f), 0.0001f)
        assertTrue(CoverVisualizerMath.waveEdgeEnvelope(0.25f) in 0.4f..0.8f)
    }

    @Test
    fun decimateAndLowPassWaveform_smoothsAlternatingNoiseAndPreservesDc() {
        val raw = FloatArray(64) { i -> if (i % 2 == 0) 1f else -1f }
        val out = FloatArray(CoverVisualizerMath.WAVE_POINT_COUNT)
        val scratch = FloatArray(CoverVisualizerMath.WAVE_POINT_COUNT)

        CoverVisualizerMath.decimateAndLowPassWaveform(raw, out, scratch)
        val maxAbs = out.maxOf { abs(it) }
        assertTrue("High-frequency alternating noise should be attenuated, got $maxAbs", maxAbs < 0.5f)

        val dcRaw = FloatArray(64) { 0.6f }
        CoverVisualizerMath.decimateAndLowPassWaveform(dcRaw, out, scratch)
        for (v in out) {
            assertEquals(0.6f, v, 0.01f)
        }
    }

    @Test
    fun stepActivity_easesInAndRelaxesMonotonicallyWithoutOvershoot() {
        val dtMs = 1000f / CoverVisualizerMath.TARGET_FPS.toFloat()

        // Ease-in: 0 -> 1 over ~350..450 ms, monotonic, no overshoot
        var activity = 0f
        var prev = activity
        var reachedFrame = -1
        for (frame in 1..60) {
            activity = CoverVisualizerMath.stepActivity(activity, target = 1f, dtMs = dtMs)
            assertTrue("Ease-in must be monotonic", activity >= prev)
            assertTrue("Ease-in must not overshoot 1f", activity <= 1f)
            if (reachedFrame == -1 && activity >= 0.985f) {
                reachedFrame = frame
            }
            prev = activity
        }
        val easeInMs = reachedFrame * dtMs
        assertTrue("Ease-in should reach ~1 in 350..450 ms, took $easeInMs ms", easeInMs in 350f..450f)
        assertEquals(1f, activity, 0.0001f)

        // Relax: 1 -> 0 over ~700..900 ms, monotonic, no undershoot
        activity = 1f
        prev = activity
        var restFrame = -1
        for (frame in 1..100) {
            activity = CoverVisualizerMath.stepActivity(activity, target = 0f, dtMs = dtMs)
            assertTrue("Relax must be monotonic", activity <= prev)
            assertTrue("Relax must not undershoot 0f", activity >= 0f)
            if (restFrame == -1 && activity <= 0.015f) {
                restFrame = frame
            }
            prev = activity
        }
        val relaxMs = restFrame * dtMs
        assertTrue("Relax should reach ~rest in 700..900 ms, took $relaxMs ms", relaxMs in 700f..900f)
        assertEquals(0f, activity, 0.0001f)
    }

    @Test
    fun smoothBassLevel_twoCloselySpacedPulsesProduceTwoRisesAndFallWithoutOvershoot() {
        // 60 fps (~16.67 ms/frame): pulse 1 at frame 0, 5 frames (~83 ms) of 0, pulse 2 at frame 6
        val targets = floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f)
        var bass = 0f
        val trace = FloatArray(targets.size)
        for (i in targets.indices) {
            bass = CoverVisualizerMath.smoothBassLevel(bass, targets[i])
            assertTrue("Bass must not overshoot 1f", bass <= 1f)
            assertTrue("Bass must not undershoot 0f", bass >= 0f)
            trace[i] = bass
        }
        val peak1 = trace[0]
        val trough = trace[5]
        val peak2 = trace[6]
        assertTrue("First pulse should rise > 0.7, got $peak1", peak1 > 0.7f)
        assertTrue("Trough at 83 ms should drop below 0.25, got $trough", trough < 0.25f)
        assertTrue("Second pulse should rise > 0.7, got $peak2", peak2 > 0.7f)
        assertTrue("Two distinct swells around trough", peak1 > trough && peak2 > trough)

        // Silence stays at zero without false pulses
        var silentBass = 0f
        repeat(10) {
            silentBass = CoverVisualizerMath.smoothBassLevel(silentBass, 0f)
            assertEquals(0f, silentBass, 0.0001f)
        }
    }

    @Test
    fun shouldStopVisualizerLoop_stopsOnlyWhenInactiveAndAllLevelsAtRest() {
        val eps = CoverVisualizerMath.ACTIVITY_REST_EPSILON
        assertFalse(CoverVisualizerMath.shouldStopVisualizerLoop(targetActive = true, activity = 0f, smoothedBass = 0f, overallLevel = 0f))
        assertFalse(CoverVisualizerMath.shouldStopVisualizerLoop(targetActive = false, activity = eps * 2f, smoothedBass = 0f, overallLevel = 0f))
        assertFalse(CoverVisualizerMath.shouldStopVisualizerLoop(targetActive = false, activity = 0f, smoothedBass = eps * 2f, overallLevel = 0f))
        assertFalse(CoverVisualizerMath.shouldStopVisualizerLoop(targetActive = false, activity = 0f, smoothedBass = 0f, overallLevel = eps * 2f))
        assertTrue(CoverVisualizerMath.shouldStopVisualizerLoop(targetActive = false, activity = eps, smoothedBass = eps, overallLevel = eps))
        assertTrue(CoverVisualizerMath.shouldStopVisualizerLoop(targetActive = false, activity = 0f, smoothedBass = 0f, overallLevel = 0f))
        assertFalse(CoverVisualizerMath.shouldStopVisualizerLoop(targetActive = false, activity = 0f, smoothedBass = 0f, overallLevel = 0f, hasLivePulses = true))
        assertFalse(CoverVisualizerMath.shouldStopVisualizerLoop(targetActive = false, activity = 0f, smoothedBass = 0f, overallLevel = 0f, maxGhostDisp = 1f))
    }

    @Test
    fun ringPulsePool_capsAtCapacityAndExpiresSmoothly() {
        val pool = CoverVisualizerMath.RingPulsePool(capacity = 6)
        assertFalse(pool.hasLivePulses())
        repeat(8) { pool.emit(1f) }
        assertTrue(pool.hasLivePulses())
        var activeCount = 0
        for (i in 0 until pool.capacity) {
            if (pool.isActive(i)) activeCount++
        }
        assertEquals(6, activeCount)

        pool.step(dtMs = CoverVisualizerMath.RING_PULSE_DURATION_MS * 0.5f)
        assertTrue(pool.hasLivePulses())
        pool.step(dtMs = CoverVisualizerMath.RING_PULSE_DURATION_MS * 0.6f)
        assertFalse(pool.hasLivePulses())
    }

    @Test
    fun updateGhostWave_followsAwayInstantlyAndEasesBackSlowly() {
        val ghost = FloatArray(2)
        val live = floatArrayOf(100f, -80f)
        CoverVisualizerMath.updateGhostWave(ghost, live, dtMs = 16.67f)
        assertEquals(100f, ghost[0], 0.001f)
        assertEquals(-80f, ghost[1], 0.001f)

        // Return live to rest: ghost eases back slowly (well above 0 at 100 ms, near 0 after ~600 ms)
        live[0] = 0f
        live[1] = 0f
        CoverVisualizerMath.updateGhostWave(ghost, live, dtMs = 100f)
        assertTrue("Ghost should ease back slowly, got ${ghost[0]}", ghost[0] in 30f..80f)
        assertTrue("Negative ghost should ease back slowly, got ${ghost[1]}", ghost[1] in -65f..-25f)

        repeat(6) {
            CoverVisualizerMath.updateGhostWave(ghost, live, dtMs = 100f)
        }
        assertTrue("Ghost should be nearly at rest after ~700 ms, got ${ghost[0]}", abs(ghost[0]) < 5f)
        assertTrue("Negative ghost should be nearly at rest after ~700 ms, got ${ghost[1]}", abs(ghost[1]) < 5f)
    }

    @Test
    fun updateGhostWave_returnsTowardRestMonotonicallyWithoutOvershoot() {
        val trail = floatArrayOf(0f, 0f)
        val live = floatArrayOf(100f, -80f)
        CoverVisualizerMath.updateGhostWave(trail, live, dtMs = 16.67f)
        assertEquals(100f, trail[0], 0.001f)
        assertEquals(-80f, trail[1], 0.001f)

        // Return live to rest: trail must ease back monotonically without overshooting past 0
        live[0] = 0f
        live[1] = 0f
        var prevPos = trail[0]
        var prevNeg = trail[1]
        repeat(70) {
            CoverVisualizerMath.updateGhostWave(trail, live, dtMs = 25f)
            assertTrue("Positive trail must decrease monotonically toward rest", trail[0] <= prevPos)
            assertTrue("Positive trail must not overshoot past 0", trail[0] >= 0f)
            assertTrue("Negative trail must increase monotonically toward rest", trail[1] >= prevNeg)
            assertTrue("Negative trail must not overshoot past 0", trail[1] <= 0f)
            prevPos = trail[0]
            prevNeg = trail[1]
        }
        assertEquals(0f, trail[0], 0.001f)
        assertEquals(0f, trail[1], 0.001f)
    }

    @Test
    fun computeRingRadii_respectsBoundsAndReducedMotionAmplitude() {
        val history = CoverVisualizerMath.BassHistoryBuffer()
        repeat(CoverVisualizerMath.BASS_HISTORY_CAPACITY) { history.push(1f) }
        val fullRadii = FloatArray(CoverVisualizerMath.RING_COUNT)
        val reducedRadii = FloatArray(CoverVisualizerMath.RING_COUNT)
        val restRadii = FloatArray(CoverVisualizerMath.RING_COUNT)

        CoverVisualizerMath.computeRingRadii(
            minDim = 1000f,
            bassHistory = history,
            isRest = true,
            outRadii = restRadii,
        )
        CoverVisualizerMath.computeRingRadii(
            minDim = 1000f,
            bassHistory = history,
            isRest = false,
            outRadii = fullRadii,
            loudnessScale = 1.15f,
            amplitudeScale = 1f,
            outerOnsetFlick = 1f,
        )
        CoverVisualizerMath.computeRingRadii(
            minDim = 1000f,
            bassHistory = history,
            isRest = false,
            outRadii = reducedRadii,
            loudnessScale = 1.15f,
            amplitudeScale = CoverVisualizerMath.REDUCED_MOTION_AMPLITUDE,
            outerOnsetFlick = 0f,
        )

        val maxAllowed = 1000f * CoverVisualizerMath.MAX_RING_RADIUS_FRACTION
        assertTrue("Outer ring must stay within bounds", fullRadii.last() <= maxAllowed + 0.01f)
        val fullDelta = fullRadii[0] - restRadii[0]
        val reducedDelta = reducedRadii[0] - restRadii[0]
        assertTrue("Reduced motion delta ($reducedDelta) should be smaller than full ($fullDelta)", reducedDelta < fullDelta)
    }
}
