package com.example.vayu.ui.player

import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.unit.dp
import com.example.vayu.core.model.BedsideClockFormat
import com.example.vayu.core.model.BedsideDefaults
import com.example.vayu.core.model.BedsideMath
import com.example.vayu.ui.adaptive.VayuAdaptiveLayoutInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class FocusAndBedsideHelpersTest {

    @Test
    fun shouldKeepScreenOnInFocus_requiresSettingForegroundAndGraceWindow() {
        assertTrue(
            shouldKeepScreenOnInFocus(
                settingEnabled = true,
                isForeground = true,
                withinPlayOrGraceWindow = true,
            ),
        )
        assertFalse(
            shouldKeepScreenOnInFocus(
                settingEnabled = false,
                isForeground = true,
                withinPlayOrGraceWindow = true,
            ),
        )
        assertFalse(
            shouldKeepScreenOnInFocus(
                settingEnabled = true,
                isForeground = false,
                withinPlayOrGraceWindow = true,
            ),
        )
        assertFalse(
            shouldKeepScreenOnInFocus(
                settingEnabled = true,
                isForeground = true,
                withinPlayOrGraceWindow = false,
            ),
        )
    }

    @Test
    fun msUntilNextMinute_computesExactDelayToZeroSeconds() {
        assertEquals(60_000L, BedsideMath.msUntilNextMinute(second = 0, millisecond = 0))
        assertEquals(15_500L, BedsideMath.msUntilNextMinute(second = 44, millisecond = 500))
        assertEquals(100L, BedsideMath.msUntilNextMinute(second = 59, millisecond = 950))
    }

    @Test
    fun formatClock_respectsSystem12hAnd24hFormats() {
        val sys24 = BedsideMath.formatClock(
            hour24 = 21,
            minute = 5,
            format = BedsideClockFormat.SYSTEM,
            systemIs24Hour = true,
            locale = Locale.US,
        )
        assertEquals("21:05", sys24.timeText)
        assertNull(sys24.amPmLabel)

        val sys12 = BedsideMath.formatClock(
            hour24 = 0,
            minute = 7,
            format = BedsideClockFormat.SYSTEM,
            systemIs24Hour = false,
            locale = Locale.US,
        )
        assertEquals("12:07", sys12.timeText)
        assertEquals("AM", sys12.amPmLabel)

        val forced12 = BedsideMath.formatClock(
            hour24 = 15,
            minute = 42,
            format = BedsideClockFormat.H12,
            systemIs24Hour = true,
            locale = Locale.US,
        )
        assertEquals("3:42", forced12.timeText)
        assertEquals("PM", forced12.amPmLabel)

        val forced24 = BedsideMath.formatClock(
            hour24 = 7,
            minute = 9,
            format = BedsideClockFormat.H24,
            systemIs24Hour = false,
            locale = Locale.US,
        )
        assertEquals("07:09", forced24.timeText)
        assertNull(forced24.amPmLabel)
    }

    @Test
    fun burnInOffsetDp_cyclesBoundedOffsets() {
        val seen = (0 until BedsideMath.BURN_IN_PATTERN_SIZE).map { step ->
            BedsideMath.burnInOffsetDp(step)
        }
        assertTrue(seen.distinct().size > 1)
        assertEquals(seen.first(), BedsideMath.burnInOffsetDp(BedsideMath.BURN_IN_PATTERN_SIZE))
        seen.forEach { (x, y) ->
            assertTrue(x in -8..8 && y in -8..8)
        }
    }

    @Test
    fun bedsideDefaults_clampsTimerValues() {
        assertEquals(BedsideDefaults.TIMER_OFF, BedsideDefaults.clampTimerMinutes(0))
        assertEquals(BedsideDefaults.TIMER_END_OF_TRACK, BedsideDefaults.clampTimerMinutes(-1))
        assertEquals(30, BedsideDefaults.clampTimerMinutes(30))
        assertEquals(720, BedsideDefaults.clampTimerMinutes(999))
    }

    @Test
    fun selectFocusLayoutMode_handlesPortraitLandscapeTabletAndVeryWide() {
        val phonePortrait = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Compact,
            heightSizeClass = WindowHeightSizeClass.Medium,
        )
        assertEquals(FocusLayoutMode.PORTRAIT, selectFocusLayoutMode(phonePortrait))
        assertEquals(344.dp, resolveFocusCoverMaxDp(FocusLayoutMode.PORTRAIT))

        val tallPhonePortrait = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Compact,
            heightSizeClass = WindowHeightSizeClass.Expanded,
        )
        assertEquals(FocusLayoutMode.PORTRAIT, selectFocusLayoutMode(tallPhonePortrait))

        val tabletPortrait = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Medium,
            heightSizeClass = WindowHeightSizeClass.Expanded,
        )
        assertEquals(FocusLayoutMode.PORTRAIT, selectFocusLayoutMode(tabletPortrait))
        assertEquals(344.dp, resolveFocusCoverMaxDp(FocusLayoutMode.PORTRAIT))

        val landscapePhone = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            heightSizeClass = WindowHeightSizeClass.Compact,
        )
        assertEquals(FocusLayoutMode.TWO_PANE_LANDSCAPE, selectFocusLayoutMode(landscapePhone))
        assertEquals(344.dp, resolveFocusCoverMaxDp(FocusLayoutMode.TWO_PANE_LANDSCAPE))

        val compactLandscapePhone = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Medium,
            heightSizeClass = WindowHeightSizeClass.Compact,
        )
        assertEquals(FocusLayoutMode.TWO_PANE_LANDSCAPE, selectFocusLayoutMode(compactLandscapePhone))

        val tabletLandscape = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            heightSizeClass = WindowHeightSizeClass.Medium,
        )
        assertEquals(FocusLayoutMode.TWO_PANE_EXPANDED, selectFocusLayoutMode(tabletLandscape))
        assertEquals(420.dp, resolveFocusCoverMaxDp(FocusLayoutMode.TWO_PANE_EXPANDED))

        val veryWide = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            heightSizeClass = WindowHeightSizeClass.Expanded,
        )
        assertEquals(FocusLayoutMode.TWO_PANE_EXPANDED, selectFocusLayoutMode(veryWide))
        assertEquals(420.dp, resolveFocusCoverMaxDp(FocusLayoutMode.TWO_PANE_EXPANDED))
    }

    @Test
    fun computeFocusPortraitCoverSizeDp_adaptsForSmallScreensAndCapsAtMax() {
        val smallScreenCover = computeFocusPortraitCoverSizeDp(
            availableWidthDp = 360.dp,
            availableHeightDp = 504.dp,
        )
        assertEquals(176.dp, smallScreenCover)

        val standardPhoneCover = computeFocusPortraitCoverSizeDp(
            availableWidthDp = 412.dp,
            availableHeightDp = 740.dp,
        )
        assertEquals(344.dp, standardPhoneCover)

        val tabletPortraitCover = computeFocusPortraitCoverSizeDp(
            availableWidthDp = 480.dp,
            availableHeightDp = 900.dp,
        )
        assertEquals(344.dp, tabletPortraitCover)

        val veryTightHeightCover = computeFocusPortraitCoverSizeDp(
            availableWidthDp = 360.dp,
            availableHeightDp = 400.dp,
        )
        assertEquals(160.dp, veryTightHeightCover)
    }
}
