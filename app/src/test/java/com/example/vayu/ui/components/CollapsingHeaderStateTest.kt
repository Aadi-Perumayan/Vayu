package com.example.vayu.ui.components

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CollapsingHeaderStateTest {

    @Test
    fun scrollDown_hidesUpToClamp() {
        val state = CollapsingHeaderState(initialHeightPx = 120f)

        assertEquals(-40f, state.onDelta(-40f), 0.001f)
        assertEquals(-40f, state.offsetPx, 0.001f)
        assertEquals(80f, state.visibleHeightPx, 0.001f)

        assertEquals(-80f, state.onDelta(-100f), 0.001f)
        assertEquals(-120f, state.offsetPx, 0.001f)
        assertEquals(0f, state.visibleHeightPx, 0.001f)

        assertEquals(0f, state.onDelta(-50f), 0.001f)
        assertEquals(-120f, state.offsetPx, 0.001f)
    }

    @Test
    fun scrollUp_revealsUpToZeroAndNeverExceedsBounds() {
        val state = CollapsingHeaderState(initialHeightPx = 100f)
        state.onDelta(-100f)
        assertEquals(-100f, state.offsetPx, 0.001f)

        assertEquals(30f, state.onDelta(30f), 0.001f)
        assertEquals(-70f, state.offsetPx, 0.001f)
        assertEquals(30f, state.visibleHeightPx, 0.001f)

        assertEquals(70f, state.onDelta(200f), 0.001f)
        assertEquals(0f, state.offsetPx, 0.001f)
        assertEquals(100f, state.visibleHeightPx, 0.001f)

        assertEquals(0f, state.onDelta(20f), 0.001f)
        assertEquals(0f, state.offsetPx, 0.001f)
    }

    @Test
    fun settle_choosesNearestEnd() = runBlocking {
        val state = CollapsingHeaderState(initialHeightPx = 100f)

        assertFalse(state.needsSettle())
        assertEquals(0f, state.settleTarget(), 0.001f)

        state.onDelta(-40f)
        assertTrue(state.needsSettle())
        assertEquals(0f, state.settleTarget(), 0.001f)
        state.settle(reducedMotion = true)
        assertEquals(0f, state.offsetPx, 0.001f)

        state.onDelta(-50f)
        assertEquals(0f, state.settleTarget(), 0.001f)

        state.onDelta(-10f)
        assertTrue(state.needsSettle())
        assertEquals(-100f, state.settleTarget(), 0.001f)
        state.settle(reducedMotion = true)
        assertEquals(-100f, state.offsetPx, 0.001f)
        assertFalse(state.needsSettle())
    }

    @Test
    fun reset_and_updateHeight_clampAndShowHeader() {
        val state = CollapsingHeaderState(initialHeightPx = 150f)
        state.onDelta(-140f)
        state.updateHeight(80f)
        assertEquals(-80f, state.offsetPx, 0.001f)

        state.reset()
        assertEquals(0f, state.offsetPx, 0.001f)
        assertEquals(80f, state.visibleHeightPx, 0.001f)

        state.updateHeight(0f)
        assertEquals(0f, state.onDelta(-20f), 0.001f)
        assertEquals(0f, state.offsetPx, 0.001f)
        assertFalse(state.needsSettle())
    }
}
