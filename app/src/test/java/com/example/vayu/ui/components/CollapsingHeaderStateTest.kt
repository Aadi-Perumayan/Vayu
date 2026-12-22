package com.example.vayu.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import org.junit.Assert.assertEquals
import org.junit.Test

class CollapsingHeaderStateTest {

    @Test
    fun scrollDown_movesOneToOneAndClampsAtNegativeHeight() {
        val state = CollapsingHeaderState(initialHeightPx = 120f)

        state.onDelta(-40f)
        assertEquals(-40f, state.offsetPx, 0.001f)
        assertEquals(80f, state.visibleHeightPx, 0.001f)

        state.onDelta(-30f)
        assertEquals(-70f, state.offsetPx, 0.001f)
        assertEquals(50f, state.visibleHeightPx, 0.001f)

        state.onDelta(-100f)
        assertEquals(-120f, state.offsetPx, 0.001f)
        assertEquals(0f, state.visibleHeightPx, 0.001f)

        state.onDelta(-50f)
        assertEquals(-120f, state.offsetPx, 0.001f)
    }

    @Test
    fun scrollUp_revealsOneToOneAndClampsAtZero() {
        val state = CollapsingHeaderState(initialHeightPx = 100f)
        state.onDelta(-100f)
        assertEquals(-100f, state.offsetPx, 0.001f)

        state.onDelta(30f)
        assertEquals(-70f, state.offsetPx, 0.001f)
        assertEquals(30f, state.visibleHeightPx, 0.001f)

        state.onDelta(200f)
        assertEquals(0f, state.offsetPx, 0.001f)
        assertEquals(100f, state.visibleHeightPx, 0.001f)

        state.onDelta(20f)
        assertEquals(0f, state.offsetPx, 0.001f)
    }

    @Test
    fun connection_neverConsumesScrollAndFollowsConsumedDelta() {
        val state = CollapsingHeaderState(initialHeightPx = 100f)
        val connection = createCollapsingHeaderConnection(headerState = state)

        val preConsumed = connection.onPreScroll(Offset(0f, -45f), NestedScrollSource.UserInput)
        assertEquals(Offset.Zero, preConsumed)
        assertEquals(0f, state.offsetPx, 0.001f)

        val postDownConsumed = connection.onPostScroll(
            consumed = Offset(0f, -45f),
            available = Offset.Zero,
            source = NestedScrollSource.UserInput,
        )
        assertEquals(Offset.Zero, postDownConsumed)
        assertEquals(-45f, state.offsetPx, 0.001f)

        // Unconsumed overscroll must not move the header.
        val overscrollConsumed = connection.onPostScroll(
            consumed = Offset.Zero,
            available = Offset(0f, -80f),
            source = NestedScrollSource.UserInput,
        )
        assertEquals(Offset.Zero, overscrollConsumed)
        assertEquals(-45f, state.offsetPx, 0.001f)

        val postUpConsumed = connection.onPostScroll(
            consumed = Offset(0f, 20f),
            available = Offset.Zero,
            source = NestedScrollSource.UserInput,
        )
        assertEquals(Offset.Zero, postUpConsumed)
        assertEquals(-25f, state.offsetPx, 0.001f)
    }

    @Test
    fun topScrollPosition_forcesHeaderShownAtTop() {
        var topScrollOffset: Int? = null
        val state = CollapsingHeaderState(
            initialHeightPx = 100f,
            topScrollOffsetPx = { topScrollOffset },
        )
        val connection = createCollapsingHeaderConnection(headerState = state)

        state.onDelta(-100f)
        assertEquals(-100f, state.offsetPx, 0.001f)

        // Programmatic jump to top forces offset to 0 immediately.
        topScrollOffset = 0
        assertEquals(0f, state.offsetPx, 0.001f)

        // Next scroll down starts cleanly from 0 instead of stale -100.
        assertEquals(Offset.Zero, connection.onPreScroll(Offset(0f, -25f), NestedScrollSource.UserInput))
        topScrollOffset = 25
        assertEquals(
            Offset.Zero,
            connection.onPostScroll(Offset(0f, -25f), Offset.Zero, NestedScrollSource.UserInput),
        )
        assertEquals(-25f, state.offsetPx, 0.001f)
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
        state.onDelta(-20f)
        assertEquals(0f, state.offsetPx, 0.001f)
    }
}
