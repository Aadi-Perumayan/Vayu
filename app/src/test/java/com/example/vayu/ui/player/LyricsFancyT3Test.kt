package com.example.vayu.ui.player

import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.vayu.core.designsystem.NowPlayingDefaultDarkVayuColors
import com.example.vayu.core.designsystem.VayuGlassContrast
import com.example.vayu.core.designsystem.VayuGlassSpec
import com.example.vayu.core.designsystem.toNowPlayingDarkVayuColors
import com.example.vayu.core.model.LyricsStyle
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import com.example.vayu.data.preferences.AppPreferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsFancyT3Test {

    @Test
    fun lyricsStyle_fromStoredValue_parsesFancyDefaultClassicAndUnknown() {
        assertEquals(LyricsStyle.FANCY, LyricsStyle.fromStoredValue(null))
        assertEquals(LyricsStyle.FANCY, LyricsStyle.fromStoredValue(""))
        assertEquals(LyricsStyle.FANCY, LyricsStyle.fromStoredValue("   "))
        assertEquals(LyricsStyle.FANCY, LyricsStyle.fromStoredValue("FANCY"))
        assertEquals(LyricsStyle.CLASSIC, LyricsStyle.fromStoredValue("CLASSIC"))
        assertEquals(LyricsStyle.CLASSIC, LyricsStyle.fromStoredValue(" CLASSIC "))
        assertEquals(LyricsStyle.FANCY, LyricsStyle.fromStoredValue("UNKNOWN_VALUE"))
    }

    @Test
    fun appPreferencesDataStore_lyricsStyleKeyParsesDefaultClassicAndUnknown() = runBlocking {
        val state = MutableStateFlow(emptyPreferences())
        val fakeDataStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = state
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                val next = transform(state.value)
                state.value = next
                return next
            }
        }
        val prefs = AppPreferencesDataStore(fakeDataStore)

        // Missing key defaults to FANCY
        assertEquals(LyricsStyle.FANCY, prefs.lyricsStyle.first())

        // Round-trips CLASSIC and FANCY
        prefs.setLyricsStyle(LyricsStyle.CLASSIC)
        assertEquals("CLASSIC", state.value[stringPreferencesKey("lyrics_style")])
        assertEquals(LyricsStyle.CLASSIC, prefs.lyricsStyle.first())

        prefs.setLyricsStyle(LyricsStyle.FANCY)
        assertEquals("FANCY", state.value[stringPreferencesKey("lyrics_style")])
        assertEquals(LyricsStyle.FANCY, prefs.lyricsStyle.first())

        // Unknown value falls back to FANCY
        fakeDataStore.updateData { current ->
            current.toMutablePreferences().apply {
                this[stringPreferencesKey("lyrics_style")] = "CORRUPT_VALUE"
            }
        }
        assertEquals(LyricsStyle.FANCY, prefs.lyricsStyle.first())
    }

    @Test
    fun resolveFancyLyricAlphaByDistance_handlesFullScreenPanelBeyondWindowAndBrowseMode() {
        val activeIndex = 5

        // Full screen window: radius 3 -> 1.0, 0.70, 0.45, 0.22, and 0 beyond
        assertEquals(1.0f, resolveFancyLyricAlphaByDistance(5, activeIndex, FANCY_LYRICS_FULLSCREEN_RADIUS), 0.0001f)
        assertEquals(0.70f, resolveFancyLyricAlphaByDistance(4, activeIndex, FANCY_LYRICS_FULLSCREEN_RADIUS), 0.0001f)
        assertEquals(0.70f, resolveFancyLyricAlphaByDistance(6, activeIndex, FANCY_LYRICS_FULLSCREEN_RADIUS), 0.0001f)
        assertEquals(0.45f, resolveFancyLyricAlphaByDistance(3, activeIndex, FANCY_LYRICS_FULLSCREEN_RADIUS), 0.0001f)
        assertEquals(0.45f, resolveFancyLyricAlphaByDistance(7, activeIndex, FANCY_LYRICS_FULLSCREEN_RADIUS), 0.0001f)
        assertEquals(0.22f, resolveFancyLyricAlphaByDistance(2, activeIndex, FANCY_LYRICS_FULLSCREEN_RADIUS), 0.0001f)
        assertEquals(0.22f, resolveFancyLyricAlphaByDistance(8, activeIndex, FANCY_LYRICS_FULLSCREEN_RADIUS), 0.0001f)
        assertEquals(0f, resolveFancyLyricAlphaByDistance(1, activeIndex, FANCY_LYRICS_FULLSCREEN_RADIUS), 0.0001f)
        assertEquals(0f, resolveFancyLyricAlphaByDistance(9, activeIndex, FANCY_LYRICS_FULLSCREEN_RADIUS), 0.0001f)

        // Panel window: radius 2 -> 1.0, 0.70, 0.45, and 0 at distance 3+
        assertEquals(1.0f, resolveFancyLyricAlphaByDistance(5, activeIndex, FANCY_LYRICS_PANEL_RADIUS), 0.0001f)
        assertEquals(0.70f, resolveFancyLyricAlphaByDistance(4, activeIndex, FANCY_LYRICS_PANEL_RADIUS), 0.0001f)
        assertEquals(0.70f, resolveFancyLyricAlphaByDistance(6, activeIndex, FANCY_LYRICS_PANEL_RADIUS), 0.0001f)
        assertEquals(0.45f, resolveFancyLyricAlphaByDistance(3, activeIndex, FANCY_LYRICS_PANEL_RADIUS), 0.0001f)
        assertEquals(0.45f, resolveFancyLyricAlphaByDistance(7, activeIndex, FANCY_LYRICS_PANEL_RADIUS), 0.0001f)
        assertEquals(0f, resolveFancyLyricAlphaByDistance(2, activeIndex, FANCY_LYRICS_PANEL_RADIUS), 0.0001f)
        assertEquals(0f, resolveFancyLyricAlphaByDistance(8, activeIndex, FANCY_LYRICS_PANEL_RADIUS), 0.0001f)

        // Browse mode: current line stays 1.0, all others dim to 0.45 even beyond focus radius
        assertEquals(
            1.0f,
            resolveFancyLyricAlphaByDistance(5, activeIndex, FANCY_LYRICS_FULLSCREEN_RADIUS, isBrowseMode = true),
            0.0001f,
        )
        assertEquals(
            0.45f,
            resolveFancyLyricAlphaByDistance(0, activeIndex, FANCY_LYRICS_FULLSCREEN_RADIUS, isBrowseMode = true),
            0.0001f,
        )
        assertEquals(
            0.45f,
            resolveFancyLyricAlphaByDistance(4, activeIndex, FANCY_LYRICS_FULLSCREEN_RADIUS, isBrowseMode = true),
            0.0001f,
        )
        assertEquals(
            0.45f,
            resolveFancyLyricAlphaByDistance(20, activeIndex, FANCY_LYRICS_FULLSCREEN_RADIUS, isBrowseMode = true),
            0.0001f,
        )
    }

    @Test
    fun fancyBrowseStateMachine_coversDragPillTapLineTapTrackChangeAndTimeoutRestarts() {
        val focus = FancyLyricsBrowseState(trackId = 10L, isFollowing = true)
        assertFalse(focus.shouldRunAutoReturnTimer)

        // Timeout does nothing while in focus
        val timeoutInFocus = reduceFancyBrowseOnTimeout(focus, expectedRevision = focus.interactionRevision)
        assertTrue(timeoutInFocus.isFollowing)
        assertFalse(timeoutInFocus.shouldRunAutoReturnTimer)

        // User drag enters browse mode and marks touch/fling active until settled
        val dragging = reduceFancyBrowseOnUserDragStart(focus)
        assertFalse(dragging.isFollowing)
        assertTrue(dragging.isTouchOrFlingActive)
        assertFalse(dragging.shouldRunAutoReturnTimer)

        // Settling touch/fling enables the 4s timer
        val settled = reduceFancyBrowseOnTouchAndFlingSettled(dragging)
        assertFalse(settled.isFollowing)
        assertFalse(settled.isTouchOrFlingActive)
        assertTrue(settled.shouldRunAutoReturnTimer)

        // A new drag increments revision, so an earlier timer revision cannot trigger return
        val newDrag = reduceFancyBrowseOnUserDragStart(settled)
        val newSettled = reduceFancyBrowseOnTouchAndFlingSettled(newDrag)
        val staleTimeoutResult = reduceFancyBrowseOnTimeout(newSettled, expectedRevision = settled.interactionRevision)
        assertFalse(staleTimeoutResult.isFollowing)

        // Matching revision after 4s returns to focus
        val returnedByTimeout = reduceFancyBrowseOnTimeout(newSettled, expectedRevision = newSettled.interactionRevision)
        assertTrue(returnedByTimeout.isFollowing)
        assertFalse(returnedByTimeout.shouldRunAutoReturnTimer)

        // Jump pill tap returns to focus immediately
        val browseAgain = reduceFancyBrowseOnTouchAndFlingSettled(reduceFancyBrowseOnUserDragStart(focus))
        val returnedByPill = reduceFancyBrowseOnJumpToCurrent(browseAgain)
        assertTrue(returnedByPill.isFollowing)
        assertFalse(returnedByPill.shouldRunAutoReturnTimer)

        // Line tap returns to focus immediately
        val returnedByLineTap = reduceFancyBrowseOnTapToSeek(browseAgain)
        assertTrue(returnedByLineTap.isFollowing)
        assertFalse(returnedByLineTap.shouldRunAutoReturnTimer)

        // Track change resets to focus and cancels browse timer
        val sameTrack = reduceFancyBrowseOnTrackChange(browseAgain, newTrackId = 10L)
        assertFalse(sameTrack.isFollowing)
        val changedTrack = reduceFancyBrowseOnTrackChange(browseAgain, newTrackId = 20L)
        assertTrue(changedTrack.isFollowing)
        assertEquals(20L, changedTrack.trackId)
        assertFalse(changedTrack.shouldRunAutoReturnTimer)
    }

    @Test
    fun optimisticLyricIndex_setsImmediatelyAndClearsOnCatchUpTrackChangeOrTimeout() {
        val tapped = setOptimisticLyricIndex(trackId = 1L, tappedIndex = 7, targetTimeMs = 42_000L)
        assertEquals(7, effectiveLyricActiveIndex(resolvedActiveIndex = 2, optimisticState = tapped, trackId = 1L))

        // Still active while position observation hasn't caught up yet
        val notCaughtUp = reconcileOptimisticLyricIndex(tapped, trackId = 1L, resolvedActiveIndex = 2)
        assertEquals(7, notCaughtUp.optimisticIndex)
        assertEquals(7, effectiveLyricActiveIndex(resolvedActiveIndex = 2, optimisticState = notCaughtUp, trackId = 1L))

        // Clears as soon as resolvedActiveIndex matches tappedIndex
        val caughtUp = reconcileOptimisticLyricIndex(notCaughtUp, trackId = 1L, resolvedActiveIndex = 7)
        assertNull(caughtUp.optimisticIndex)
        assertEquals(8, effectiveLyricActiveIndex(resolvedActiveIndex = 8, optimisticState = caughtUp, trackId = 1L))

        // Clears on track change
        val trackChanged = reconcileOptimisticLyricIndex(tapped, trackId = 2L, resolvedActiveIndex = 0)
        assertNull(trackChanged.optimisticIndex)
        assertEquals(0, effectiveLyricActiveIndex(resolvedActiveIndex = 0, optimisticState = trackChanged, trackId = 2L))

        // Clears on fallback timeout
        val cleared = clearOptimisticLyricIndex(tapped)
        assertNull(cleared.optimisticIndex)
    }

    @Test
    fun decideLyricScrollMode_fancyUses8LineThresholdAndInstantOnReducedMotionOrTrackReset() {
        // 1-line and 8-line jumps animate
        assertEquals(
            LyricScrollMode.ANIMATED,
            decideLyricScrollMode(
                reducedMotion = false,
                targetIndex = 5,
                currentAnchorIndex = 4,
                isInitialOrTrackReset = false,
                largeJumpThreshold = FANCY_LARGE_LYRIC_JUMP_THRESHOLD_ITEMS,
            ),
        )
        assertEquals(
            LyricScrollMode.ANIMATED,
            decideLyricScrollMode(
                reducedMotion = false,
                targetIndex = 12,
                currentAnchorIndex = 4,
                isInitialOrTrackReset = false,
                largeJumpThreshold = FANCY_LARGE_LYRIC_JUMP_THRESHOLD_ITEMS,
            ),
        )

        // > 8 lines -> instant
        assertEquals(
            LyricScrollMode.INSTANT,
            decideLyricScrollMode(
                reducedMotion = false,
                targetIndex = 13,
                currentAnchorIndex = 4,
                isInitialOrTrackReset = false,
                largeJumpThreshold = FANCY_LARGE_LYRIC_JUMP_THRESHOLD_ITEMS,
            ),
        )

        // Reduced motion -> instant
        assertEquals(
            LyricScrollMode.INSTANT,
            decideLyricScrollMode(
                reducedMotion = true,
                targetIndex = 5,
                currentAnchorIndex = 4,
                isInitialOrTrackReset = false,
                largeJumpThreshold = FANCY_LARGE_LYRIC_JUMP_THRESHOLD_ITEMS,
            ),
        )

        // Track change / initial -> instant
        assertEquals(
            LyricScrollMode.INSTANT,
            decideLyricScrollMode(
                reducedMotion = false,
                targetIndex = 5,
                currentAnchorIndex = 4,
                isInitialOrTrackReset = true,
                largeJumpThreshold = FANCY_LARGE_LYRIC_JUMP_THRESHOLD_ITEMS,
            ),
        )
    }

    @Test
    fun computeFancyLyricsCenteringMetrics_centersVisibleAreaForFullScreenAndPanel() {
        // Panel: no top/bottom overlay inside panel text area
        val panelMetrics = computeFancyLyricsCenteringMetrics(listViewportHeightPx = 400)
        assertEquals(400, panelMetrics.visibleHeightPx)
        assertEquals(200, panelMetrics.targetCenterYInListViewportPx)
        assertEquals(200, panelMetrics.topPaddingPx)
        assertEquals(200, panelMetrics.bottomPaddingPx)

        // Full screen: measured bottom pill area (e.g. 240px) below list top (top bar already outside)
        val fullScreenMetrics = computeFancyLyricsCenteringMetrics(
            listViewportHeightPx = 1240,
            topOverlayPx = 0,
            bottomOverlayPx = 240,
        )
        assertEquals(1000, fullScreenMetrics.visibleHeightPx)
        assertEquals(500, fullScreenMetrics.targetCenterYInListViewportPx)
        assertEquals(500, fullScreenMetrics.topPaddingPx)
        assertEquals(740, fullScreenMetrics.bottomPaddingPx)

        // With both top and bottom overlays measured
        val bothOverlays = computeFancyLyricsCenteringMetrics(
            listViewportHeightPx = 1400,
            topOverlayPx = 160,
            bottomOverlayPx = 240,
        )
        assertEquals(1000, bothOverlays.visibleHeightPx)
        assertEquals(660, bothOverlays.targetCenterYInListViewportPx)
        assertEquals(660, bothOverlays.topPaddingPx)
        assertEquals(740, bothOverlays.bottomPaddingPx)

        // Full-screen anchor fraction (38% from top) leaves 62% bottom padding for last line
        val fullScreenAnchored = computeFancyLyricsCenteringMetrics(
            listViewportHeightPx = 1000,
            anchorFraction = CURRENT_LINE_ANCHOR_FRACTION,
        )
        assertEquals(1000, fullScreenAnchored.visibleHeightPx)
        assertEquals(380, fullScreenAnchored.targetCenterYInListViewportPx)
        assertEquals(380, fullScreenAnchored.topPaddingPx)
        assertEquals(620, fullScreenAnchored.bottomPaddingPx)

        // Focus mode anchor fraction (50% centered) is symmetrical
        val focusCentered = computeFancyLyricsCenteringMetrics(
            listViewportHeightPx = 500,
            anchorFraction = FOCUS_LYRICS_ANCHOR_FRACTION,
        )
        assertEquals(250, focusCentered.targetCenterYInListViewportPx)
        assertEquals(250, focusCentered.topPaddingPx)
        assertEquals(250, focusCentered.bottomPaddingPx)
    }

    @Test
    fun isFocusUserScrollActive_ignoresProgrammaticScrollAndRespectsTouchDragAndUserFling() {
        assertFalse(
            isFocusUserScrollActive(
                isPointerDown = false,
                isDragging = false,
                isScrollInProgress = true,
                isProgrammaticScroll = true,
            ),
        )
        assertTrue(
            isFocusUserScrollActive(
                isPointerDown = false,
                isDragging = false,
                isScrollInProgress = true,
                isProgrammaticScroll = false,
            ),
        )
        assertTrue(
            isFocusUserScrollActive(
                isPointerDown = true,
                isDragging = false,
                isScrollInProgress = false,
                isProgrammaticScroll = true,
            ),
        )
        assertTrue(
            isFocusUserScrollActive(
                isPointerDown = false,
                isDragging = true,
                isScrollInProgress = false,
                isProgrammaticScroll = true,
            ),
        )
        assertFalse(
            isFocusUserScrollActive(
                isPointerDown = false,
                isDragging = false,
                isScrollInProgress = false,
                isProgrammaticScroll = false,
            ),
        )
    }

    @Test
    fun shouldReleaseSeekHold_releasesWithinToleranceOrAfterTimeout() {
        assertFalse(
            shouldReleaseSeekHold(
                holdTargetMs = null,
                holdStartedAtMs = 1_000L,
                playerPositionMs = 10_000L,
                nowElapsedMs = 5_000L,
            ),
        )
        // Stale player position before timeout keeps holding
        assertFalse(
            shouldReleaseSeekHold(
                holdTargetMs = 60_000L,
                holdStartedAtMs = 1_000L,
                playerPositionMs = 10_000L,
                nowElapsedMs = 1_400L,
            ),
        )
        // Within 500ms tolerance releases immediately
        assertTrue(
            shouldReleaseSeekHold(
                holdTargetMs = 60_000L,
                holdStartedAtMs = 1_000L,
                playerPositionMs = 59_500L,
                nowElapsedMs = 1_200L,
            ),
        )
        // Timeout at 1000ms releases even if player position hasn't caught up
        assertTrue(
            shouldReleaseSeekHold(
                holdTargetMs = 60_000L,
                holdStartedAtMs = 1_000L,
                playerPositionMs = 10_000L,
                nowElapsedMs = 2_000L,
            ),
        )
    }

    @Test
    fun computeCenteredLyricScrollTarget_accountsForContentPaddingAndWrappedHeights() {
        // Panel: height 400, topPadding 200 -> viewportStartOffset = -200, viewportEndOffset = 200
        // targetCenterYFromTopPx = 200 -> targetCenterOffset = 0
        // Item 0 with size 60 currently at offset 0 (visual top = 200, center = 230)
        val firstLineTarget = computeCenteredLyricScrollTarget(
            viewportStartOffsetPx = -200,
            viewportEndOffsetPx = 200,
            targetCenterYFromTopPx = 200,
            visibleItemOffsetPx = 0,
            visibleItemSizePx = 60,
            defaultHalfHeightPx = 30,
        )
        assertEquals(0, firstLineTarget.targetCenterOffsetPx)
        assertEquals(-30, firstLineTarget.desiredItemOffsetPx)
        assertEquals(30, firstLineTarget.scrollToItemOffsetPx)
        assertEquals(30f, firstLineTarget.animateDeltaPx!!, 0.001f)

        // Full screen: height 2000, topPadding 1000 -> viewportStart = -1000, viewportEnd = 1000
        // Wrapped 4-line item (size 260, half 130) at offset 180 -> desired offset -130, delta +310
        val wrappedLineTarget = computeCenteredLyricScrollTarget(
            viewportStartOffsetPx = -1000,
            viewportEndOffsetPx = 1000,
            targetCenterYFromTopPx = 1000,
            visibleItemOffsetPx = 180,
            visibleItemSizePx = 260,
            defaultHalfHeightPx = 40,
        )
        assertEquals(0, wrappedLineTarget.targetCenterOffsetPx)
        assertEquals(-130, wrappedLineTarget.desiredItemOffsetPx)
        assertEquals(130, wrappedLineTarget.scrollToItemOffsetPx)
        assertEquals(310f, wrappedLineTarget.animateDeltaPx!!, 0.001f)

        // Offscreen item falls back to defaultHalfHeightPx and null animateDeltaPx
        val offscreenTarget = computeCenteredLyricScrollTarget(
            viewportStartOffsetPx = -1000,
            viewportEndOffsetPx = 1000,
            targetCenterYFromTopPx = 1000,
            visibleItemOffsetPx = null,
            visibleItemSizePx = null,
            defaultHalfHeightPx = 45,
        )
        assertEquals(-45, offscreenTarget.desiredItemOffsetPx)
        assertEquals(45, offscreenTarget.scrollToItemOffsetPx)
        assertNull(offscreenTarget.animateDeltaPx)
    }

    @Test
    fun fancyLyricsContrast_currentAndDistances1And2_meetWcagAgainstPureWhiteBackdrop() {
        val dist0Color = Color.White.copy(alpha = FANCY_LYRICS_ALPHA_DISTANCE_0)
        val dist1Color = Color.White.copy(alpha = FANCY_LYRICS_ALPHA_DISTANCE_1)
        val dist2Color = Color.White.copy(alpha = FANCY_LYRICS_ALPHA_DISTANCE_2)

        // Full-screen Cover Fill worst-case backdrop (pure white behind 0.72 black tint)
        val coverFillComposite = compositeLyricsCoverFillBackdrop(
            backdropColor = Color.White,
            tintAlpha = LYRICS_COVER_FILL_TINT_ALPHA,
        )
        assertTrue(VayuGlassContrast.contrastRatio(dist0Color, coverFillComposite) >= 4.5f)
        assertTrue(VayuGlassContrast.contrastRatio(dist1Color, coverFillComposite) >= 3.0f)
        assertTrue(VayuGlassContrast.contrastRatio(dist2Color, coverFillComposite) >= 3.0f)

        // Panel default dark surface over pure white backdrop + peak top-left sheen
        val defaultPanelComposite = compositeDockPanelSurface(
            veilToken = NowPlayingDefaultDarkVayuColors.veil,
            isDynamicPalette = false,
            backdrop = Color.White,
            sheenSample = VayuGlassSpec.SheenTopLeftColor,
        )
        assertTrue(VayuGlassContrast.contrastRatio(dist0Color, defaultPanelComposite) >= 4.5f)
        assertTrue(VayuGlassContrast.contrastRatio(dist1Color, defaultPanelComposite) >= 3.0f)
        assertTrue(VayuGlassContrast.contrastRatio(dist2Color, defaultPanelComposite) >= 3.0f)

        // Panel dynamic palette sweep over pure white backdrop
        for (hueDeg in 0 until 360 step 15) {
            val argb = androidHsvToArgb(hueDeg.toFloat(), 0.90f, 0.90f)
            val palette = CoverPalette.extract(
                CoverPixels(4, 4, IntArray(16) { argb }),
                CoverAppearance.DARK,
            )
            val darkColors = palette.toNowPlayingDarkVayuColors(dynamicArtworkEnabled = true)
            val composite = compositeDockPanelSurface(
                veilToken = darkColors.veil,
                isDynamicPalette = true,
                backdrop = Color.White,
            )
            assertTrue(
                "Hue $hueDeg distance 0 contrast < 4.5",
                VayuGlassContrast.contrastRatio(dist0Color, composite) >= 4.5f,
            )
            assertTrue(
                "Hue $hueDeg distance 1 contrast < 3.0",
                VayuGlassContrast.contrastRatio(dist1Color, composite) >= 3.0f,
            )
            assertTrue(
                "Hue $hueDeg distance 2 contrast < 3.0",
                VayuGlassContrast.contrastRatio(dist2Color, composite) >= 3.0f,
            )
        }
    }

    private fun androidHsvToArgb(hue: Float, sat: Float, value: Float): Int {
        val c = value * sat
        val x = c * (1f - kotlin.math.abs(((hue / 60f) % 2f) - 1f))
        val m = value - c
        val (r1, g1, b1) = when {
            hue < 60f -> Triple(c, x, 0f)
            hue < 120f -> Triple(x, c, 0f)
            hue < 180f -> Triple(0f, c, x)
            hue < 240f -> Triple(0f, x, c)
            hue < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((r1 + m) * 255f).toInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).toInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
