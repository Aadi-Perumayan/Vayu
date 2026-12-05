package com.example.vayu.core.designsystem

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VayuMotionTest {

    @Test
    fun constants_matchUiSpec() {
        assertEquals(280f, VayuMotion.SPRING_STIFFNESS, 0.001f)
        assertEquals(0.84f, VayuMotion.SPRING_DAMPING_RATIO, 0.001f)
        assertEquals(0.96f, VayuMotion.PRESS_SCALE, 0.001f)
        assertEquals(105, VayuMotion.PRESS_IN_DURATION_MS)
        assertEquals(420, VayuMotion.PALETTE_TRANSITION_DURATION_MS)
        assertEquals(200, VayuMotion.NAV_INDICATOR_TRANSITION_MS)
    }

    @Test
    fun typedSpringSpecs_carrySharedParametersAndThresholds() {
        assertEquals(280f, VayuMotion.SpringFloat.stiffness, 0.001f)
        assertEquals(0.84f, VayuMotion.SpringFloat.dampingRatio, 0.001f)

        assertEquals(280f, VayuMotion.SpringDp.stiffness, 0.001f)
        assertEquals(0.84f, VayuMotion.SpringDp.dampingRatio, 0.001f)
        assertEquals(Dp.VisibilityThreshold, VayuMotion.SpringDp.visibilityThreshold)

        assertEquals(280f, VayuMotion.SpringOffset.stiffness, 0.001f)
        assertEquals(0.84f, VayuMotion.SpringOffset.dampingRatio, 0.001f)
        assertEquals(Offset.VisibilityThreshold, VayuMotion.SpringOffset.visibilityThreshold)

        assertEquals(280f, VayuMotion.SpringIntOffset.stiffness, 0.001f)
        assertEquals(0.84f, VayuMotion.SpringIntOffset.dampingRatio, 0.001f)
        assertEquals(IntOffset.VisibilityThreshold, VayuMotion.SpringIntOffset.visibilityThreshold)
    }

    @Test
    fun reducedMotion_collapsesMotionSpecsToSnap() {
        val normal = VayuMotion(reducedMotion = false)
        val reduced = VayuMotion(reducedMotion = true)

        assertTrue(normal.floatSpring() is SpringSpec<Float>)
        assertTrue(normal.dpSpring() is SpringSpec<Dp>)
        assertTrue(normal.offsetSpring() is SpringSpec<Offset>)
        assertTrue(normal.intOffsetSpring() is SpringSpec<IntOffset>)
        assertTrue(normal.pressInTween() is TweenSpec<Float>)

        assertTrue(reduced.floatSpring() is SnapSpec<Float>)
        assertTrue(reduced.dpSpring() is SnapSpec<Dp>)
        assertTrue(reduced.offsetSpring() is SnapSpec<Offset>)
        assertTrue(reduced.intOffsetSpring() is SnapSpec<IntOffset>)
        assertTrue(reduced.pressInTween() is SnapSpec<Float>)
        assertTrue(reduced.defaultSpring<Float>() is SnapSpec<Float>)
    }

    @Test
    fun resolvePressScaleTarget_returnsPressedScaleOnlyWhenActiveAndPressed() {
        assertEquals(
            0.96f,
            resolvePressScaleTarget(isPressed = true, enabled = true, reducedMotion = false),
            0.001f,
        )
        assertEquals(
            1f,
            resolvePressScaleTarget(isPressed = false, enabled = true, reducedMotion = false),
            0.001f,
        )
        assertEquals(
            1f,
            resolvePressScaleTarget(isPressed = true, enabled = false, reducedMotion = false),
            0.001f,
        )
        assertEquals(
            1f,
            resolvePressScaleTarget(isPressed = true, enabled = true, reducedMotion = true),
            0.001f,
        )
        assertEquals(
            1f,
            resolvePressScaleTarget(isPressed = true, enabled = false, reducedMotion = true),
            0.001f,
        )
    }

    @Test
    fun isPressScaleActive_andResolveSpec_behaveAsSpecified() {
        assertTrue(isPressScaleActive(enabled = true, reducedMotion = false))
        assertFalse(isPressScaleActive(enabled = false, reducedMotion = false))
        assertFalse(isPressScaleActive(enabled = true, reducedMotion = true))
        assertFalse(isPressScaleActive(enabled = false, reducedMotion = true))

        assertEquals(VayuMotion.PressInTween, resolvePressScaleSpec(isPressed = true))
        assertEquals(VayuMotion.SpringFloat, resolvePressScaleSpec(isPressed = false))
    }
}
