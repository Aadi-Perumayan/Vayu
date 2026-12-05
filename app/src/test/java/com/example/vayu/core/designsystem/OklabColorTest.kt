package com.example.vayu.core.designsystem

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.atan2

class OklabColorTest {

    @Test
    fun roundTripRgbToOklabToRgb_preservesChannelsWithinTolerance() {
        val samples = listOf(
            Color(0xFF000000),
            Color(0xFFFFFFFF),
            Color(0xFFFF0000),
            Color(0xFF00FF00),
            Color(0xFF0000FF),
            Color(0xFFF5F1EA),
            Color(0xFF171513),
            Color(0xFFA77C61),
            Color(0xFFC69A7D),
            Color(0xFF87500B),
            Color(0xFF4D94CB),
            Color(0xFFE16B37),
            Color(0xFF7547D1),
            Color(0x80BF1A33),
        )

        for (original in samples) {
            val roundTripped = original.toOklab().toComposeColor()
            assertColorClose(original, roundTripped, tolerance = 0.002f)
        }
    }

    @Test
    fun lerpOklab_returnsExactEndpointsAtZeroAndOne() {
        val from = Color(0xFFE16B37).copy(alpha = 0.85f)
        val to = Color(0xFF4D94CB).copy(alpha = 0.42f)

        assertEquals(from, lerpOklab(from, to, 0f))
        assertEquals(from, lerpOklab(from, to, -0.5f))
        assertEquals(to, lerpOklab(from, to, 1f))
        assertEquals(to, lerpOklab(from, to, 1.5f))
    }

    @Test
    fun lerpOklab_usesShortestHuePathAcrossZero360Boundary() {
        // Construct two chromatic colors straddling +a axis (hue 0 / 360 in OKLab):
        // ~345 deg (magenta-red) and ~15 deg (orange-red).
        val hue345 = OklabColor(l = 0.65f, a = 0.14f, b = -0.04f).toComposeColor()
        val hue15 = OklabColor(l = 0.65f, a = 0.14f, b = 0.04f).toComposeColor()

        val midForward = lerpOklab(hue345, hue15, 0.5f).toOklab()
        val midBackward = lerpOklab(hue15, hue345, 0.5f).toOklab()

        // Shortest path passes near hue 0 deg (positive a, b near 0), NOT 180 deg (negative a).
        assertTrue("Expected positive a (passing through 0 deg), got ${midForward.a}", midForward.a > 0.10f)
        assertTrue("Expected b near 0 at midpoint, got ${midForward.b}", abs(midForward.b) < 0.01f)

        val midAngleDeg = Math.toDegrees(atan2(midForward.b.toDouble(), midForward.a.toDouble()))
        assertTrue("Expected midpoint hue near 0 deg, got $midAngleDeg", abs(midAngleDeg) < 2.0)

        assertTrue("Reverse direction should also pass through 0 deg, got ${midBackward.a}", midBackward.a > 0.10f)
        assertTrue("Reverse midpoint b should be near 0, got ${midBackward.b}", abs(midBackward.b) < 0.01f)
    }

    @Test
    fun lerpOklab_achromaticToChromatic_interpolatesWithoutHueSpike() {
        val white = Color.White
        val crimson = Color(0xFFBF1A33)

        val mid = lerpOklab(white, crimson, 0.5f)
        val midLab = mid.toOklab()
        val crimsonLab = crimson.toOklab()

        // Midpoint lightness lies strictly between white (1.0) and crimson (~0.51).
        assertTrue(midLab.l in crimsonLab.l..1.0f)
        // Hue direction matches crimson (positive a, small positive b) rather than spinning through green/blue.
        assertTrue(midLab.a > 0f)
    }

    private fun assertColorClose(expected: Color, actual: Color, tolerance: Float) {
        assertTrue("Red mismatch: expected=$expected actual=$actual", abs(expected.red - actual.red) <= tolerance)
        assertTrue("Green mismatch: expected=$expected actual=$actual", abs(expected.green - actual.green) <= tolerance)
        assertTrue("Blue mismatch: expected=$expected actual=$actual", abs(expected.blue - actual.blue) <= tolerance)
        assertTrue("Alpha mismatch: expected=$expected actual=$actual", abs(expected.alpha - actual.alpha) <= tolerance)
    }
}
