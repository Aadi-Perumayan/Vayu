package com.example.vayu.ui.player

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.NowPlayingDefaultDarkVayuColors
import com.example.vayu.core.designsystem.VayuGlassContrast
import com.example.vayu.core.designsystem.VayuGlassSpec
import com.example.vayu.core.designsystem.toNowPlayingDarkVayuColors
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import com.example.vayu.lyrics.model.LyricsDisplayStatus
import com.example.vayu.lyrics.model.LyricsLine
import com.example.vayu.lyrics.model.LyricsUiState
import com.example.vayu.ui.navigation.VayuBackTarget
import com.example.vayu.ui.navigation.resolveBackTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DockPanelAndLyricsT2Test {

    @Test
    fun dockPanelState_openToggleSwitchBackAndNavigateAway() {
        // Open from None
        val openedLyrics = toggleDockPanel(DockPanel.None, DockPanel.Lyrics)
        assertEquals(DockPanel.Lyrics, openedLyrics)

        // Tap active dock button -> closes
        assertEquals(DockPanel.None, toggleDockPanel(openedLyrics, DockPanel.Lyrics))

        // Switch directly to another panel
        val switchedQueue = toggleDockPanel(openedLyrics, DockPanel.Queue)
        assertEquals(DockPanel.Queue, switchedQueue)
        val switchedModes = toggleDockPanel(switchedQueue, DockPanel.Modes)
        assertEquals(DockPanel.Modes, switchedModes)

        // Dismiss via Back -> None
        assertEquals(DockPanel.None, resolveDockPanelOnBack(switchedModes))

        // Dismiss via navigating away -> None
        assertEquals(DockPanel.None, resolveDockPanelOnNavigateAway())
        assertEquals(DockPanel.None, dismissDockPanel())
    }

    @Test
    fun computeDockPanelDimensions_handlesEachPanelCapsAndLargeFont() {
        // None
        val noneDims = computeDockPanelDimensions(
            panel = DockPanel.None,
            windowHeightDp = 892.dp,
            dockWidthDp = 372.dp,
            fontScale = 1f,
        )
        assertEquals(0.dp, noneDims.maxHeightDp)
        assertEquals(0.dp, noneDims.fixedHeightDp)

        // Modes wraps content up to available space above dock
        val modesDims = computeDockPanelDimensions(
            panel = DockPanel.Modes,
            windowHeightDp = 892.dp,
            dockWidthDp = 372.dp,
            fontScale = 1f,
            availableAboveDockDp = 700.dp,
        )
        assertEquals(372.dp, modesDims.widthDp)
        assertEquals(700.dp, modesDims.maxHeightDp)
        assertNull(modesDims.fixedHeightDp)

        // Lyrics: ~5 lines + padding at 1.0x font scale (<= 50% of 892dp = 446dp)
        val lyricsPortrait = computeDockPanelDimensions(
            panel = DockPanel.Lyrics,
            windowHeightDp = 892.dp,
            dockWidthDp = 372.dp,
            fontScale = 1f,
        )
        // 5 * 24 + 4 * 12 + 2 * 18 = 120 + 48 + 36 = 204dp
        assertEquals(204.dp, lyricsPortrait.fixedHeightDp)
        assertTrue(lyricsPortrait.fixedHeightDp!! <= 892.dp * 0.50f)

        // Lyrics capped at 50% in short landscape window (e.g. 360dp -> 180dp)
        val lyricsLandscape = computeDockPanelDimensions(
            panel = DockPanel.Lyrics,
            windowHeightDp = 360.dp,
            dockWidthDp = 420.dp,
            fontScale = 1f,
        )
        assertEquals(180.dp, lyricsLandscape.fixedHeightDp)

        // Lyrics with large font (2.0x) on tall screen grows but still respects 50% cap
        val lyricsLargeFontTall = computeDockPanelDimensions(
            panel = DockPanel.Lyrics,
            windowHeightDp = 892.dp,
            dockWidthDp = 372.dp,
            fontScale = 2.0f,
        )
        // 5 * 48 + 4 * 12 + 36 = 324dp <= 446dp
        assertEquals(324.dp, lyricsLargeFontTall.fixedHeightDp)

        val lyricsLargeFontMedium = computeDockPanelDimensions(
            panel = DockPanel.Lyrics,
            windowHeightDp = 580.dp,
            dockWidthDp = 372.dp,
            fontScale = 2.0f,
        )
        // 324dp capped at 50% of 580dp = 290dp
        assertEquals(290.dp, lyricsLargeFontMedium.fixedHeightDp)

        // Queue: capped at 60% of window height and wraps smaller content
        val queuePortrait = computeDockPanelDimensions(
            panel = DockPanel.Queue,
            windowHeightDp = 892.dp,
            dockWidthDp = 372.dp,
            fontScale = 1f,
        )
        assertEquals(892.dp * 0.60f, queuePortrait.maxHeightDp)
        assertNull(queuePortrait.fixedHeightDp)

        // Wide dock capped at 640dp
        val widePanel = computeDockPanelDimensions(
            panel = DockPanel.Queue,
            windowHeightDp = 900.dp,
            dockWidthDp = 820.dp,
            fontScale = 1f,
        )
        assertEquals(640.dp, widePanel.widthDp)
    }

    @Test
    fun resolveEffectiveAvailablePanelSpaceDp_usesGapWhenAtLeast140AndFallsBackBelow() {
        val (gapSpace, fellBack) = resolveEffectiveAvailablePanelSpaceDp(
            availableAboveDockDp = 700.dp,
            availableGapDp = 180.dp,
        )
        assertEquals(180.dp, gapSpace)
        assertFalse(fellBack)

        // Exact 140dp boundary uses gap
        val (boundarySpace, boundaryFallback) = resolveEffectiveAvailablePanelSpaceDp(
            availableAboveDockDp = 700.dp,
            availableGapDp = 140.dp,
        )
        assertEquals(140.dp, boundarySpace)
        assertFalse(boundaryFallback)

        // Below 140dp falls back to full availableAboveDockDp
        val (crampedSpace, crampedFallback) = resolveEffectiveAvailablePanelSpaceDp(
            availableAboveDockDp = 700.dp,
            availableGapDp = 139.dp,
        )
        assertEquals(700.dp, crampedSpace)
        assertTrue(crampedFallback)

        // Null gap falls back
        val (nullSpace, nullFallback) = resolveEffectiveAvailablePanelSpaceDp(
            availableAboveDockDp = 700.dp,
            availableGapDp = null,
        )
        assertEquals(700.dp, nullSpace)
        assertTrue(nullFallback)
    }

    @Test
    fun selectLyricsWindowIndices_handlesCenteredStartEndShortEmptyAndPlain() {
        // Empty
        assertEquals(IntRange.EMPTY, selectLyricsWindowIndices(totalLines = 0, activeIndex = 0))

        // Start (index 0 of 12 -> 0..2 = 3 lines)
        assertEquals(0..2, selectLyricsWindowIndices(totalLines = 12, activeIndex = 0))
        // Near start (index 1 -> 0..3 = 4 lines)
        assertEquals(0..3, selectLyricsWindowIndices(totalLines = 12, activeIndex = 1))
        // Pre-first-line (-1 -> 0..2 = 3 lines)
        assertEquals(0..2, selectLyricsWindowIndices(totalLines = 12, activeIndex = -1))

        // Centered (index 5 -> 3..7 = 5 lines)
        assertEquals(3..7, selectLyricsWindowIndices(totalLines = 12, activeIndex = 5))

        // Near end (index 10 -> 8..11 = 4 lines)
        assertEquals(8..11, selectLyricsWindowIndices(totalLines = 12, activeIndex = 10))
        // End (index 11 -> 9..11 = 3 lines)
        assertEquals(9..11, selectLyricsWindowIndices(totalLines = 12, activeIndex = 11))

        // Fewer than 5 lines total (3 lines -> 0..2)
        assertEquals(0..2, selectLyricsWindowIndices(totalLines = 3, activeIndex = 1))
        assertEquals(0..1, selectLyricsWindowIndices(totalLines = 2, activeIndex = 0))

        // Plain lyrics -> first lines up to 5 (or totalLines if shorter)
        assertEquals(0..4, selectLyricsWindowIndices(totalLines = 12, activeIndex = -1, isSynced = false))
        assertEquals(0..2, selectLyricsWindowIndices(totalLines = 3, activeIndex = -1, isSynced = false))
    }

    @Test
    fun resolveLyricsDotsState_mapsLoadingNotFoundAndLoadedStates() {
        // Loading -> visible & animated
        val loading = resolveLyricsDotsState(
            LyricsUiState(trackId = 1L, status = LyricsDisplayStatus.LOADING),
        )
        assertEquals(LyricsDotsState.LOADING_ANIMATED, loading)
        assertTrue(loading.isVisible)
        assertTrue(loading.isAnimated)

        // Not found / Idle / Instrumental / Offline -> visible & static
        for (status in listOf(
            LyricsDisplayStatus.NOT_FOUND,
            LyricsDisplayStatus.IDLE,
            LyricsDisplayStatus.INSTRUMENTAL,
            LyricsDisplayStatus.OFFLINE,
        )) {
            val staticDots = resolveLyricsDotsState(LyricsUiState(trackId = 1L, status = status))
            assertEquals(LyricsDotsState.NOT_FOUND_STATIC, staticDots)
            assertTrue(staticDots.isVisible)
            assertFalse(staticDots.isAnimated)
        }

        // Loaded synced -> dots hidden
        val syncedLoaded = resolveLyricsDotsState(
            LyricsUiState(
                trackId = 1L,
                status = LyricsDisplayStatus.LOADED,
                isSynced = true,
                syncedLines = listOf(LyricsLine(1_000L, "Hello")),
            ),
        )
        assertEquals(LyricsDotsState.HIDDEN, syncedLoaded)
        assertFalse(syncedLoaded.isVisible)
        assertFalse(syncedLoaded.isAnimated)

        // Loaded plain -> dots hidden
        val plainLoaded = resolveLyricsDotsState(
            LyricsUiState(
                trackId = 1L,
                status = LyricsDisplayStatus.LOADED,
                isSynced = false,
                plainLines = listOf("Hello"),
            ),
        )
        assertEquals(LyricsDotsState.HIDDEN, plainLoaded)
        assertFalse(plainLoaded.isVisible)
        assertFalse(plainLoaded.isAnimated)
    }

    @Test
    fun dockPanelContrast_meetsWcagAgainstPureWhiteBackdrop() {
        val currentWhite = NowPlayingPrimaryWhite.copy(alpha = LYRICS_PANEL_ACTIVE_LINE_ALPHA)
        val dimWhite = NowPlayingPrimaryWhite.copy(alpha = LYRICS_PANEL_DIM_LINE_ALPHA)

        val defaultPanelComposite = compositeDockPanelSurface(
            veilToken = NowPlayingDefaultDarkVayuColors.veil,
            isDynamicPalette = false,
            backdrop = Color.White,
        )
        assertTrue(
            "Default panel current line contrast too low",
            VayuGlassContrast.contrastRatio(currentWhite, defaultPanelComposite) >= 4.5f,
        )
        assertTrue(
            "Default panel dim line contrast too low",
            VayuGlassContrast.contrastRatio(dimWhite, defaultPanelComposite) >= 3.0f,
        )

        // Sweep full hue wheel for worst-case dynamic dark palettes over pure white backdrop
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
            val currentRatio = VayuGlassContrast.contrastRatio(currentWhite, composite)
            val dimRatio = VayuGlassContrast.contrastRatio(dimWhite, composite)
            assertTrue(
                "Hue $hueDeg current line contrast $currentRatio < 4.5",
                currentRatio >= 4.5f,
            )
            assertTrue(
                "Hue $hueDeg dim line contrast $dimRatio < 3.0",
                dimRatio >= 3.0f,
            )
        }

        // Default dark also passes even at peak top-left sheen
        val defaultWithSheen = compositeDockPanelSurface(
            veilToken = NowPlayingDefaultDarkVayuColors.veil,
            isDynamicPalette = false,
            backdrop = Color.White,
            sheenSample = VayuGlassSpec.SheenTopLeftColor,
        )
        assertTrue(VayuGlassContrast.contrastRatio(currentWhite, defaultWithSheen) >= 4.5f)
        assertTrue(VayuGlassContrast.contrastRatio(dimWhite, defaultWithSheen) >= 3.0f)
    }

    @Test
    fun lyricsScreenCoverFillContrast_meetsWcagAgainstPureWhiteBackdrop() {
        val composite = compositeLyricsCoverFillBackdrop(
            backdropColor = Color.White,
            tintAlpha = LYRICS_COVER_FILL_TINT_ALPHA,
        )
        val currentWhite = NowPlayingPrimaryWhite.copy(alpha = LYRICS_ACTIVE_LINE_ALPHA)
        val dimWhite = NowPlayingPrimaryWhite.copy(alpha = LYRICS_INACTIVE_LINE_ALPHA)

        val currentRatio = VayuGlassContrast.contrastRatio(currentWhite, composite)
        val dimRatio = VayuGlassContrast.contrastRatio(dimWhite, composite)
        assertTrue("Lyrics active line contrast $currentRatio < 4.5", currentRatio >= 4.5f)
        assertTrue("Lyrics dim line contrast $dimRatio < 3.0", dimRatio >= 3.0f)
    }

    @Test
    fun selectLyricsBackgroundMode_followsSetting() {
        assertEquals(
            LyricsBackgroundMode.COVER_FILL,
            selectLyricsBackgroundMode(NowPlayingBackground.COVER_FILL),
        )
        assertEquals(
            LyricsBackgroundMode.GRADIENT_MESH,
            selectLyricsBackgroundMode(NowPlayingBackground.GRADIENT_MESH),
        )
        assertEquals(
            LyricsBackgroundMode.PLAIN_BLACK,
            selectLyricsBackgroundMode(NowPlayingBackground.PLAIN_BLACK),
        )
    }

    @Test
    fun backPriority_panelDismissesBeforeSheetDialogAndScreen() {
        assertEquals(
            VayuBackTarget.DOCK_PANEL,
            resolveBackTarget(
                isDockPanelOpen = true,
                hasOpenSheetOrDialog = true,
                isLyricsOpen = true,
                isNowPlayingOpen = true,
                canPopNavBackStack = true,
            ),
        )
        assertEquals(
            VayuBackTarget.OVERLAY_SHEET_OR_DIALOG,
            resolveBackTarget(
                isDockPanelOpen = false,
                hasOpenSheetOrDialog = true,
                isLyricsOpen = true,
                isNowPlayingOpen = true,
            ),
        )
        assertEquals(
            VayuBackTarget.LYRICS_OVERLAY,
            resolveBackTarget(
                isDockPanelOpen = false,
                hasOpenSheetOrDialog = false,
                isLyricsOpen = true,
                isNowPlayingOpen = true,
            ),
        )
    }

    private fun androidHsvToArgb(h: Float, s: Float, v: Float): Int {
        val c = v * s
        val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
        val m = v - c
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((r1 + m) * 255f).toInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).toInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
