package com.example.vayu.ui.player

import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.example.vayu.core.model.BedsideClockFormat
import com.example.vayu.core.model.BedsideDefaults
import com.example.vayu.core.model.BedsideMath
import com.example.vayu.core.palette.PaletteColorMath
import com.example.vayu.ui.adaptive.VayuAdaptiveLayoutInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class FocusAndBedsideHelpersTest {

    @Test
    fun shouldKeepScreenOn_requiresSettingScreenActiveForegroundAndPlaying() {
        assertTrue(
            shouldKeepScreenOn(
                settingEnabled = true,
                isScreenActive = true,
                isForeground = true,
                isPlaying = true,
            ),
        )
        assertFalse(
            shouldKeepScreenOn(
                settingEnabled = false,
                isScreenActive = true,
                isForeground = true,
                isPlaying = true,
            ),
        )
        assertFalse(
            shouldKeepScreenOn(
                settingEnabled = true,
                isScreenActive = false,
                isForeground = true,
                isPlaying = true,
            ),
        )
        assertFalse(
            shouldKeepScreenOn(
                settingEnabled = true,
                isScreenActive = true,
                isForeground = false,
                isPlaying = true,
            ),
        )
        assertFalse(
            shouldKeepScreenOn(
                settingEnabled = true,
                isScreenActive = true,
                isForeground = true,
                isPlaying = false,
            ),
        )
    }

    @Test
    fun focusStopwatchMath_startPauseResumeResetAndFormatWithInjectableClock() {
        var now = 1_000L
        var state = FocusStopwatchState()
        assertEquals(0L, FocusStopwatchMath.elapsedMs(state, now))
        assertEquals("00:00", FocusStopwatchMath.formatElapsed(0L))

        // Start at 1_000ms and advance to 13_500ms -> 12_500ms
        state = FocusStopwatchMath.start(state, now)
        now = 13_500L
        assertEquals(12_500L, FocusStopwatchMath.elapsedMs(state, now))
        assertEquals("00:12", FocusStopwatchMath.formatElapsed(FocusStopwatchMath.elapsedMs(state, now)))

        // Pause at 13_500ms; advancing clock while paused must not increase elapsed time
        state = FocusStopwatchMath.pause(state, now)
        now = 50_000L
        assertEquals(12_500L, FocusStopwatchMath.elapsedMs(state, now))

        // Resume at 50_000ms and advance 1 hour (3_600_000ms) -> 3_612_500ms (1:00:12)
        state = FocusStopwatchMath.toggle(state, now)
        now += 3_600_000L
        val totalMs = FocusStopwatchMath.elapsedMs(state, now)
        assertEquals(3_612_500L, totalMs)
        assertEquals("1:00:12", FocusStopwatchMath.formatElapsed(totalMs))
        assertEquals("1 hour, 0 minutes, 12 seconds", FocusStopwatchMath.formatElapsedInWords(totalMs))

        // Reset clears running state and accumulated time
        state = FocusStopwatchMath.reset()
        assertFalse(state.isRunning)
        assertEquals(0L, FocusStopwatchMath.elapsedMs(state, now + 10_000L))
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
    fun burnInOffsetDp_cyclesBoundedWithin6DpAndHandlesNegativeIndices() {
        val seen = (0 until BedsideMath.BURN_IN_PATTERN_SIZE).map { step ->
            BedsideMath.burnInOffsetDp(step)
        }
        assertTrue(BedsideMath.BURN_IN_PATTERN_SIZE in 8..12)
        assertTrue(seen.distinct().size > 1)
        assertEquals(seen.first(), BedsideMath.burnInOffsetDp(BedsideMath.BURN_IN_PATTERN_SIZE))
        seen.forEach { (x, y) ->
            assertTrue(
                "Expected x=$x within ±${BedsideMath.MAX_BURN_IN_OFFSET_DP}dp",
                x in -BedsideMath.MAX_BURN_IN_OFFSET_DP..BedsideMath.MAX_BURN_IN_OFFSET_DP,
            )
            assertTrue(
                "Expected y=$y within ±${BedsideMath.MAX_BURN_IN_OFFSET_DP}dp",
                y in -BedsideMath.MAX_BURN_IN_OFFSET_DP..BedsideMath.MAX_BURN_IN_OFFSET_DP,
            )
        }

        // Deterministic across repeated queries and wraps cleanly for negative/extreme values.
        val edgeSteps = listOf(
            Int.MIN_VALUE,
            -1000,
            -BedsideMath.BURN_IN_PATTERN_SIZE,
            -1,
            0,
            59,
            1439,
            Int.MAX_VALUE,
        )
        edgeSteps.forEach { step ->
            val first = BedsideMath.burnInOffsetDp(step)
            val second = BedsideMath.burnInOffsetDp(step)
            assertEquals(first, second)
            assertTrue(first.first in -6..6 && first.second in -6..6)
        }

        for (minute in 0 until 1440) {
            val offset = BedsideMath.burnInOffsetForTime(hour24 = minute / 60, minute = minute % 60)
            assertTrue(offset.first in -6..6 && offset.second in -6..6)
        }
    }

    @Test
    fun selectBedsideLayoutMode_handlesPortraitLandscapeTabletAndVeryWide() {
        val phonePortrait = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Compact,
            heightSizeClass = WindowHeightSizeClass.Medium,
        )
        assertEquals(BedsideLayoutMode.PORTRAIT, selectBedsideLayoutMode(phonePortrait))

        val tallPhonePortrait = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Compact,
            heightSizeClass = WindowHeightSizeClass.Expanded,
        )
        assertEquals(BedsideLayoutMode.PORTRAIT, selectBedsideLayoutMode(tallPhonePortrait))

        val tabletPortrait = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Medium,
            heightSizeClass = WindowHeightSizeClass.Expanded,
        )
        assertEquals(BedsideLayoutMode.PORTRAIT, selectBedsideLayoutMode(tabletPortrait))

        val landscapePhone = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            heightSizeClass = WindowHeightSizeClass.Compact,
        )
        assertEquals(BedsideLayoutMode.TWO_PANE_LANDSCAPE, selectBedsideLayoutMode(landscapePhone))

        val compactLandscapePhone = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Medium,
            heightSizeClass = WindowHeightSizeClass.Compact,
        )
        assertEquals(BedsideLayoutMode.TWO_PANE_LANDSCAPE, selectBedsideLayoutMode(compactLandscapePhone))

        val tabletLandscape = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            heightSizeClass = WindowHeightSizeClass.Medium,
        )
        assertEquals(BedsideLayoutMode.TWO_PANE_EXPANDED, selectBedsideLayoutMode(tabletLandscape))

        val veryWide = VayuAdaptiveLayoutInfo(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            heightSizeClass = WindowHeightSizeClass.Expanded,
        )
        assertEquals(BedsideLayoutMode.TWO_PANE_EXPANDED, selectBedsideLayoutMode(veryWide))
    }

    @Test
    fun bedsidePalette_meetsWcagContrastOverPureBlack() {
        val blackArgb = BedsidePalette.Background.toArgb()

        fun blendedContrast(foreground: Color, bgArgb: Int = blackArgb): Float {
            val fgOpaque = foreground.copy(alpha = 1f).toArgb()
            val composited = PaletteColorMath.blendRgb(
                baseArgb = bgArgb,
                overlayArgb = fgOpaque,
                overlayAlpha = foreground.alpha,
            )
            return PaletteColorMath.contrastRatio(composited, bgArgb)
        }

        assertTrue(
            "Primary text contrast must be >= 4.5:1",
            blendedContrast(BedsidePalette.PrimaryText) >= 4.5f,
        )
        assertTrue(
            "Secondary text contrast must be >= 4.5:1",
            blendedContrast(BedsidePalette.SecondaryText) >= 4.5f,
        )
        assertTrue(
            "Glyph and outline contrast against black must be >= 3.0:1",
            blendedContrast(BedsidePalette.GlyphAndOutline) >= 3.0f,
        )

        val cornerBgArgb = PaletteColorMath.blendRgb(
            baseArgb = blackArgb,
            overlayArgb = BedsidePalette.CornerButtonFill.copy(alpha = 1f).toArgb(),
            overlayAlpha = BedsidePalette.CornerButtonFill.alpha,
        )
        assertTrue(
            "Corner glyph contrast against 8% cream circle must be >= 3.0:1",
            blendedContrast(BedsidePalette.GlyphAndOutline, cornerBgArgb) >= 3.0f,
        )
        assertTrue(
            "Muted accent progress fill contrast against black must be >= 3.0:1",
            blendedContrast(BedsidePalette.ProgressFill) >= 3.0f,
        )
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

    @Test
    fun decideBedsideControlTap_coversDimWakeWindowDifferentControlAfter400MsAndAccessibility() {
        // Dim + first tap: wakes only
        assertEquals(
            BedsideTapDecision.WAKE_ONLY,
            decideBedsideControlTap(
                isDim = true,
                lastWakeTapControl = null,
                lastWakeTapTime = 0L,
                tappedControl = BedsideTransportControl.PLAY_PAUSE,
                now = 1_000L,
            ),
        )

        // Dim + second tap on SAME control within 400ms (boundary inclusive): performs action
        assertEquals(
            BedsideTapDecision.PERFORM_ACTION,
            decideBedsideControlTap(
                isDim = true,
                lastWakeTapControl = BedsideTransportControl.PLAY_PAUSE,
                lastWakeTapTime = 1_000L,
                tappedControl = BedsideTransportControl.PLAY_PAUSE,
                now = 1_400L,
            ),
        )

        // Awake + single tap: performs action immediately
        assertEquals(
            BedsideTapDecision.PERFORM_ACTION,
            decideBedsideControlTap(
                isDim = false,
                lastWakeTapControl = null,
                lastWakeTapTime = 0L,
                tappedControl = BedsideTransportControl.PREVIOUS,
                now = 1_000L,
            ),
        )

        // Awake + second tap on different control or after 400ms: counts as normal awake tap
        assertEquals(
            BedsideTapDecision.PERFORM_ACTION,
            decideBedsideControlTap(
                isDim = false,
                lastWakeTapControl = BedsideTransportControl.PREVIOUS,
                lastWakeTapTime = 1_000L,
                tappedControl = BedsideTransportControl.NEXT,
                now = 1_200L,
            ),
        )
        assertEquals(
            BedsideTapDecision.PERFORM_ACTION,
            decideBedsideControlTap(
                isDim = false,
                lastWakeTapControl = BedsideTransportControl.PREVIOUS,
                lastWakeTapTime = 1_000L,
                tappedControl = BedsideTransportControl.PREVIOUS,
                now = 1_401L,
            ),
        )

        // Dim + different control or after 400ms: does not trigger double-tap action, wakes only
        assertEquals(
            BedsideTapDecision.WAKE_ONLY,
            decideBedsideControlTap(
                isDim = true,
                lastWakeTapControl = BedsideTransportControl.PREVIOUS,
                lastWakeTapTime = 1_000L,
                tappedControl = BedsideTransportControl.NEXT,
                now = 1_200L,
            ),
        )
        assertEquals(
            BedsideTapDecision.WAKE_ONLY,
            decideBedsideControlTap(
                isDim = true,
                lastWakeTapControl = BedsideTransportControl.PREVIOUS,
                lastWakeTapTime = 1_000L,
                tappedControl = BedsideTransportControl.PREVIOUS,
                now = 1_401L,
            ),
        )

        // TalkBack on: always single-activation regardless of dim state
        assertEquals(
            BedsideTapDecision.PERFORM_ACTION,
            decideBedsideControlTap(
                isDim = true,
                lastWakeTapControl = null,
                lastWakeTapTime = 0L,
                tappedControl = BedsideTransportControl.PLAY_PAUSE,
                now = 1_000L,
                accessibilityEnabled = true,
            ),
        )
        assertEquals(
            BedsideTapDecision.PERFORM_ACTION,
            decideBedsideControlTap(
                isDim = false,
                lastWakeTapControl = null,
                lastWakeTapTime = 0L,
                tappedControl = BedsideTransportControl.NEXT,
                now = 1_000L,
                accessibilityEnabled = true,
            ),
        )
    }

    @Test
    fun toggleFocusOverlay_enforcesOneAtATimeAndTogglesOff() {
        assertEquals(FocusOverlay.LYRICS, toggleFocusOverlay(FocusOverlay.NONE, FocusOverlay.LYRICS))
        assertEquals(FocusOverlay.NONE, toggleFocusOverlay(FocusOverlay.LYRICS, FocusOverlay.LYRICS))
    }
}
