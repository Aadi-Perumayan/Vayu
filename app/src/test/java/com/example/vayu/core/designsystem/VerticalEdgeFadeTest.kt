package com.example.vayu.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Test

class VerticalEdgeFadeTest {

    private val fadePx = 72f // 24dp at 3x density

    @Test
    fun nonScrollingAndEmptyLists_haveZeroFadeAtBothEdges() {
        val empty = computeVerticalEdgeFadeFractions(
            canScrollBackward = false,
            canScrollForward = false,
            firstVisibleItemIndex = 0,
            firstVisibleItemScrollOffsetPx = 0,
            lastVisibleItemIndex = 0,
            totalItemsCount = 0,
            lastVisibleItemBottomPx = 0,
            bottomLineLayoutOffsetPx = 1000f,
            fadeHeightPx = fadePx,
        )
        assertEquals(0f, empty.top, 1e-6f)
        assertEquals(0f, empty.bottom, 1e-6f)

        val shortList = computeVerticalEdgeFadeFractions(
            canScrollBackward = false,
            canScrollForward = false,
            firstVisibleItemIndex = 0,
            firstVisibleItemScrollOffsetPx = 0,
            lastVisibleItemIndex = 2,
            totalItemsCount = 3,
            lastVisibleItemBottomPx = 500,
            bottomLineLayoutOffsetPx = 1000f,
            fadeHeightPx = fadePx,
        )
        assertEquals(0f, shortList.top, 1e-6f)
        assertEquals(0f, shortList.bottom, 1e-6f)
    }

    @Test
    fun atRestAtTop_topFractionIsZeroAndBottomFractionIsOneWhenContentRemains() {
        val atTop = computeVerticalEdgeFadeFractions(
            canScrollBackward = false,
            canScrollForward = true,
            firstVisibleItemIndex = 0,
            firstVisibleItemScrollOffsetPx = 0,
            lastVisibleItemIndex = 8,
            totalItemsCount = 20,
            lastVisibleItemBottomPx = 1100,
            bottomLineLayoutOffsetPx = 900f,
            fadeHeightPx = fadePx,
        )
        assertEquals(0f, atTop.top, 1e-6f)
        assertEquals(1f, atTop.bottom, 1e-6f)
    }

    @Test
    fun topFraction_rampsWithFirstItemOffsetAndSaturatesAtFadeHeightOrNextItem() {
        val half = computeVerticalEdgeFadeFractions(
            canScrollBackward = true,
            canScrollForward = true,
            firstVisibleItemIndex = 0,
            firstVisibleItemScrollOffsetPx = 36,
            lastVisibleItemIndex = 10,
            totalItemsCount = 20,
            lastVisibleItemBottomPx = 1100,
            bottomLineLayoutOffsetPx = 900f,
            fadeHeightPx = fadePx,
        )
        assertEquals(0.5f, half.top, 1e-6f)
        assertEquals(1f, half.bottom, 1e-6f)

        val pastFade = computeVerticalEdgeFadeFractions(
            canScrollBackward = true,
            canScrollForward = true,
            firstVisibleItemIndex = 0,
            firstVisibleItemScrollOffsetPx = 120,
            lastVisibleItemIndex = 10,
            totalItemsCount = 20,
            lastVisibleItemBottomPx = 1100,
            bottomLineLayoutOffsetPx = 900f,
            fadeHeightPx = fadePx,
        )
        assertEquals(1f, pastFade.top, 1e-6f)

        val secondItemFirstVisible = computeVerticalEdgeFadeFractions(
            canScrollBackward = true,
            canScrollForward = true,
            firstVisibleItemIndex = 1,
            firstVisibleItemScrollOffsetPx = 4,
            lastVisibleItemIndex = 12,
            totalItemsCount = 20,
            lastVisibleItemBottomPx = 1100,
            bottomLineLayoutOffsetPx = 900f,
            fadeHeightPx = fadePx,
        )
        assertEquals(1f, secondItemFirstVisible.top, 1e-6f)
    }

    @Test
    fun bottomFraction_rampsWithRemainingDistanceAndIsZeroAtEnd() {
        val quarterRemaining = computeVerticalEdgeFadeFractions(
            canScrollBackward = true,
            canScrollForward = true,
            firstVisibleItemIndex = 4,
            firstVisibleItemScrollOffsetPx = 10,
            lastVisibleItemIndex = 19,
            totalItemsCount = 20,
            lastVisibleItemBottomPx = 918,
            bottomLineLayoutOffsetPx = 900f,
            fadeHeightPx = fadePx,
        )
        assertEquals(1f, quarterRemaining.top, 1e-6f)
        assertEquals(0.25f, quarterRemaining.bottom, 1e-6f)

        val moreThanFadeRemainingOnLastItem = computeVerticalEdgeFadeFractions(
            canScrollBackward = true,
            canScrollForward = true,
            firstVisibleItemIndex = 4,
            firstVisibleItemScrollOffsetPx = 10,
            lastVisibleItemIndex = 19,
            totalItemsCount = 20,
            lastVisibleItemBottomPx = 1020,
            bottomLineLayoutOffsetPx = 900f,
            fadeHeightPx = fadePx,
        )
        assertEquals(1f, moreThanFadeRemainingOnLastItem.bottom, 1e-6f)

        val atEnd = computeVerticalEdgeFadeFractions(
            canScrollBackward = true,
            canScrollForward = false,
            firstVisibleItemIndex = 5,
            firstVisibleItemScrollOffsetPx = 24,
            lastVisibleItemIndex = 19,
            totalItemsCount = 20,
            lastVisibleItemBottomPx = 860,
            bottomLineLayoutOffsetPx = 900f,
            fadeHeightPx = fadePx,
        )
        assertEquals(1f, atEnd.top, 1e-6f)
        assertEquals(0f, atEnd.bottom, 1e-6f)
    }
}
