package com.example.vayu.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricCardTest {

    @Test
    fun selection_toggleOnAndOff() {
        var state = LyricSelectionState()
        val add = state.toggle(2, "First line")
        assertEquals(LyricToggleResult.ADDED, add.result)
        state = add.state
        assertTrue(state.isSelected(2))
        assertEquals(1, state.count)

        val remove = state.toggle(2, "First line")
        assertEquals(LyricToggleResult.REMOVED, remove.result)
        state = remove.state
        assertFalse(state.isSelected(2))
        assertTrue(state.isEmpty)
    }

    @Test
    fun selection_fifthSelectionRejected() {
        var state = LyricSelectionState()
        state = state.toggle(0, "Line 0").state
        state = state.toggle(1, "Line 1").state
        state = state.toggle(2, "Line 2").state
        state = state.toggle(3, "Line 3").state
        assertEquals(4, state.count)

        val fifth = state.toggle(4, "Line 4")
        assertEquals(LyricToggleResult.MAX_REACHED, fifth.result)
        assertEquals(4, fifth.state.count)
        assertFalse(fifth.state.isSelected(4))
    }

    @Test
    fun selection_ordersByLineIndexAndOutputsInOrder() {
        val allLines = listOf("Zero", "One", "Two", "Three", "Four", "Five")
        var state = LyricSelectionState()
        state = state.toggle(4, allLines[4]).state
        state = state.toggle(1, allLines[1]).state
        state = state.toggle(3, allLines[3]).state

        assertEquals(listOf(1, 3, 4), state.selectedIndices)
        assertEquals(listOf("One", "Three", "Four"), state.selectedLines(allLines))
    }

    @Test
    fun selection_clearEmptiesState() {
        var state = LyricSelectionState()
        state = state.toggle(0, "Line 0").state
        state = state.toggle(2, "Line 2").state
        assertEquals(2, state.count)

        val cleared = state.clear()
        assertTrue(cleared.isEmpty)
        assertEquals(0, cleared.count)
    }

    @Test
    fun selection_blankAndInstrumentalLinesRejected() {
        val state = LyricSelectionState()
        assertEquals(LyricToggleResult.NOT_SELECTABLE, state.toggle(0, "").result)
        assertEquals(LyricToggleResult.NOT_SELECTABLE, state.toggle(1, "   ").result)
        assertEquals(LyricToggleResult.NOT_SELECTABLE, state.toggle(2, "♪").result)
        assertEquals(LyricToggleResult.NOT_SELECTABLE, state.toggle(3, "[Instrumental]").result)
        assertEquals(LyricToggleResult.NOT_SELECTABLE, state.toggle(4, "Instrumental").result)
        assertTrue(state.isEmpty)
    }

    @Test
    fun textFit_shortTextReturnsMaxSize() {
        val chosen = computeFittingTextSizePx(
            availableHeightPx = 600,
            maxSizePx = 64f,
            minSizePx = 36f,
            stepPx = 2f,
        ) { sizePx -> (sizePx * 3).toInt() }

        assertEquals(64f, chosen, 0.001f)
    }

    @Test
    fun textFit_longTextShrinksToFit() {
        val chosen = computeFittingTextSizePx(
            availableHeightPx = 500,
            maxSizePx = 64f,
            minSizePx = 36f,
            stepPx = 2f,
        ) { sizePx -> (sizePx * 10).toInt() }

        assertEquals(50f, chosen, 0.001f)
    }

    @Test
    fun textFit_veryLongTextClampsAtMinimum() {
        val chosen = computeFittingTextSizePx(
            availableHeightPx = 200,
            maxSizePx = 64f,
            minSizePx = 36f,
            stepPx = 2f,
        ) { sizePx -> (sizePx * 20).toInt() }

        assertEquals(36f, chosen, 0.001f)
    }
}
