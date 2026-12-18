package com.example.vayu.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CoverVisualizerMathTest {

    @Test
    fun shapeBassLevel_combinesLowBandsWithSqrtCurve() {
        assertEquals(0f, CoverVisualizerMath.shapeBassLevel(floatArrayOf(0f, 0f, 1f)), 0.0001f)
        assertEquals(1f, CoverVisualizerMath.shapeBassLevel(floatArrayOf(1f, 1f, 0f)), 0.0001f)

        val moderate = CoverVisualizerMath.shapeBassLevel(floatArrayOf(0.25f, 0f, 0f))
        // sqrt(0.85 * 0.25) = sqrt(0.2125) ~= 0.461 > 0.25
        assertTrue(moderate > 0.40f && moderate < 0.50f)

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
}
