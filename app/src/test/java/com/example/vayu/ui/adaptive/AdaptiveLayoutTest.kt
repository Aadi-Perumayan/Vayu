package com.example.vayu.ui.adaptive

import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutTest {

    @Test
    fun adaptiveLayoutInfo_mapsPhonePortraitLandscapeAndTabletModes() {
        val phonePortrait = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Compact,
            heightSizeClass = WindowHeightSizeClass.Medium,
        )
        assertFalse(phonePortrait.useNavigationRail)
        assertFalse(phonePortrait.isLandscapeCompactHeight)
        assertFalse(phonePortrait.useTwoPaneMasterDetail)

        val phoneLandscape = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            heightSizeClass = WindowHeightSizeClass.Compact,
        )
        assertTrue(phoneLandscape.useNavigationRail)
        assertTrue(phoneLandscape.isLandscapeCompactHeight)
        assertFalse(phoneLandscape.useTwoPaneMasterDetail)

        val tabletMedium = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Medium,
            heightSizeClass = WindowHeightSizeClass.Expanded,
        )
        assertTrue(tabletMedium.useNavigationRail)
        assertFalse(tabletMedium.isLandscapeCompactHeight)
        assertFalse(tabletMedium.useTwoPaneMasterDetail)

        val tabletExpanded = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            heightSizeClass = WindowHeightSizeClass.Expanded,
        )
        assertTrue(tabletExpanded.useNavigationRail)
        assertFalse(tabletExpanded.isLandscapeCompactHeight)
        assertTrue(tabletExpanded.useTwoPaneMasterDetail)
    }

    @Test
    fun computeAdaptiveGridColumns_scalesColumnsWithAvailableWidth() {
        assertEquals(2, computeAdaptiveGridColumns(availableWidthDp = 360))
        assertEquals(2, computeAdaptiveGridColumns(availableWidthDp = 412))
        assertEquals(3, computeAdaptiveGridColumns(availableWidthDp = 520))
        assertEquals(4, computeAdaptiveGridColumns(availableWidthDp = 760))
        assertEquals(5, computeAdaptiveGridColumns(availableWidthDp = 900))
    }
}
