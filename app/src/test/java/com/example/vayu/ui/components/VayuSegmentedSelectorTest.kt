package com.example.vayu.ui.components

import com.example.vayu.core.designsystem.DarkVayuColors
import com.example.vayu.core.designsystem.LightVayuColors
import com.example.vayu.core.designsystem.VayuGlassContrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VayuSegmentedSelectorTest {

    @Test
    fun computeSegmentedIndicatorPlacement_mapsThreeOptionsWithInset() {
        val first = computeSegmentedIndicatorPlacement(
            animatedIndex = 0f,
            optionCount = 3,
            containerLengthPx = 306f,
            insetPx = 3f,
        )
        assertEquals(3f, first.offsetPx, 0.001f)
        assertEquals(100f, first.lengthPx, 0.001f)

        val middle = computeSegmentedIndicatorPlacement(
            animatedIndex = 1f,
            optionCount = 3,
            containerLengthPx = 306f,
            insetPx = 3f,
        )
        assertEquals(103f, middle.offsetPx, 0.001f)
        assertEquals(100f, middle.lengthPx, 0.001f)

        val last = computeSegmentedIndicatorPlacement(
            animatedIndex = 2f,
            optionCount = 3,
            containerLengthPx = 306f,
            insetPx = 3f,
        )
        assertEquals(203f, last.offsetPx, 0.001f)
        assertEquals(100f, last.lengthPx, 0.001f)
    }

    @Test
    fun computeSegmentedIndicatorPlacement_interpolatesSpringProgressAndClampsOutOfRange() {
        val midSpring = computeSegmentedIndicatorPlacement(
            animatedIndex = 0.5f,
            optionCount = 2,
            containerLengthPx = 208f,
            insetPx = 4f,
        )
        assertEquals(54f, midSpring.offsetPx, 0.001f)
        assertEquals(100f, midSpring.lengthPx, 0.001f)

        val clampedHigh = computeSegmentedIndicatorPlacement(
            animatedIndex = 5f,
            optionCount = 3,
            containerLengthPx = 306f,
            insetPx = 3f,
        )
        assertEquals(203f, clampedHigh.offsetPx, 0.001f)

        val clampedLow = computeSegmentedIndicatorPlacement(
            animatedIndex = -1f,
            optionCount = 3,
            containerLengthPx = 306f,
            insetPx = 3f,
        )
        assertEquals(3f, clampedLow.offsetPx, 0.001f)
    }

    @Test
    fun shouldStackSegmentedSelector_staysHorizontalOnStandardPhoneWidth() {
        val stacked = shouldStackSegmentedSelector(
            optionCount = 3,
            containerWidthPx = 960f,
            insetPx = 9f,
            optionHorizontalPaddingPx = 30f,
            maxSingleLineLabelWidthPx = 150f,
            maxSingleWordWidthPx = 150f,
            fontScale = 1.0f,
        )
        assertFalse(stacked)
    }

    @Test
    fun shouldStackSegmentedSelector_stacksWhenLongestWordExceedsSlotWidth() {
        val stacked = shouldStackSegmentedSelector(
            optionCount = 3,
            containerWidthPx = 600f,
            insetPx = 9f,
            optionHorizontalPaddingPx = 30f,
            maxSingleLineLabelWidthPx = 220f,
            maxSingleWordWidthPx = 180f,
            fontScale = 1.0f,
        )
        assertTrue(stacked)
    }

    @Test
    fun shouldStackSegmentedSelector_stacksAtLargeFontScaleWhenLabelsExceedThreshold() {
        val stacked = shouldStackSegmentedSelector(
            optionCount = 3,
            containerWidthPx = 900f,
            insetPx = 9f,
            optionHorizontalPaddingPx = 30f,
            maxSingleLineLabelWidthPx = 310f,
            maxSingleWordWidthPx = 160f,
            fontScale = 1.75f,
        )
        assertTrue(stacked)
    }

    @Test
    fun shouldStackSegmentedSelector_neverStacksSingleOption() {
        val stacked = shouldStackSegmentedSelector(
            optionCount = 1,
            containerWidthPx = 120f,
            insetPx = 3f,
            optionHorizontalPaddingPx = 10f,
            maxSingleLineLabelWidthPx = 200f,
            maxSingleWordWidthPx = 200f,
            fontScale = 2.0f,
        )
        assertFalse(stacked)
    }

    @Test
    fun resolveSegmentedSelectedTextColor_meetsAaContrastInLightAndDark() {
        val lightText = resolveSegmentedSelectedTextColor(
            accentColor = LightVayuColors.accent,
            preferredOnAccent = LightVayuColors.onAccent,
        )
        assertTrue(VayuGlassContrast.contrastRatio(lightText, LightVayuColors.accent) >= 4.5f)

        val darkText = resolveSegmentedSelectedTextColor(
            accentColor = DarkVayuColors.accent,
            preferredOnAccent = DarkVayuColors.onAccent,
        )
        assertTrue(VayuGlassContrast.contrastRatio(darkText, DarkVayuColors.accent) >= 4.5f)
    }
}
