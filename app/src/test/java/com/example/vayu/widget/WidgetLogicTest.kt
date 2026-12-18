package com.example.vayu.widget

import com.example.vayu.core.palette.CoverColorSample
import com.example.vayu.core.palette.CoverCorner
import com.example.vayu.core.palette.CoverZonePosition
import com.example.vayu.core.palette.ZoneColorSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetLogicTest {

    @Test
    fun `layout chooses full with artist and previous on standard 4x2 including 100dp height`() {
        val oneUiTwoRow = WidgetLayoutLogic.resolve(widthDp = 260f, heightDp = 100f)
        assertEquals(WidgetLayoutMode.FULL, oneUiTwoRow.mode)
        assertTrue(oneUiTwoRow.showArtist)
        assertTrue(oneUiTwoRow.showPrevious)

        val tallThreeRow = WidgetLayoutLogic.resolve(widthDp = 320f, heightDp = 160f)
        assertEquals(WidgetLayoutMode.FULL, tallThreeRow.mode)
        assertTrue(tallThreeRow.showArtist)
        assertTrue(tallThreeRow.showPrevious)
    }

    @Test
    fun `layout drops artist first when full width under 250dp`() {
        val config = WidgetLayoutLogic.resolve(widthDp = 215f, heightDp = 100f)
        assertEquals(WidgetLayoutMode.FULL, config.mode)
        assertFalse(config.showArtist)
        assertTrue(config.showPrevious)
    }

    @Test
    fun `layout drops previous when full width under 210dp`() {
        val config = WidgetLayoutLogic.resolve(widthDp = 185f, heightDp = 100f)
        assertEquals(WidgetLayoutMode.FULL, config.mode)
        assertFalse(config.showArtist)
        assertFalse(config.showPrevious)
    }

    @Test
    fun `layout chooses strip below 90dp height and drops previous under 250dp`() {
        val wideStrip = WidgetLayoutLogic.resolve(widthDp = 280f, heightDp = 70f)
        assertEquals(WidgetLayoutMode.STRIP, wideStrip.mode)
        assertTrue(wideStrip.showArtist)
        assertTrue(wideStrip.showPrevious)

        val borderlineStrip = WidgetLayoutLogic.resolve(widthDp = 260f, heightDp = 88f)
        assertEquals(WidgetLayoutMode.STRIP, borderlineStrip.mode)
        assertTrue(borderlineStrip.showArtist)
        assertTrue(borderlineStrip.showPrevious)

        val narrowStrip = WidgetLayoutLogic.resolve(widthDp = 210f, heightDp = 70f)
        assertEquals(WidgetLayoutMode.STRIP, narrowStrip.mode)
        assertFalse(narrowStrip.showArtist)
        assertFalse(narrowStrip.showPrevious)
    }

    @Test
    fun `text color picks readable ink with at least 4_5 contrast`() {
        val (lightBgPrimary, lightBgSecondary) = WidgetColorLogic.pickTextColors(0xFFF5F1EA.toInt())
        assertTrue(WidgetColorLogic.contrastRatio(lightBgPrimary, 0xFFF5F1EA.toInt()) >= 4.5f)
        assertTrue(WidgetColorLogic.contrastRatio(lightBgSecondary, 0xFFF5F1EA.toInt()) >= 4.5f)

        val (darkBgPrimary, darkBgSecondary) = WidgetColorLogic.pickTextColors(0xFF171513.toInt())
        assertTrue(WidgetColorLogic.contrastRatio(darkBgPrimary, 0xFF171513.toInt()) >= 4.5f)
        assertTrue(WidgetColorLogic.contrastRatio(darkBgSecondary, 0xFF171513.toInt()) >= 4.5f)
    }

    @Test
    fun `blend uses plain theme color when cover is neutral`() {
        val baseBg = 0xFF24211E.toInt()
        val blended = WidgetColorLogic.blendBackground(
            baseBackgroundArgb = baseBg,
            coverColorArgb = 0xFFD94A38.toInt(),
            isNeutral = true,
            isDark = true,
            amoledBlack = false,
        )
        assertEquals(baseBg, blended)
    }

    @Test
    fun `blend tints background for vivid cover and stays faint on amoled`() {
        val baseBg = 0xFF24211E.toInt()
        val cover = 0xFF2E7D32.toInt()
        val vividSample = CoverColorSample(
            zoneColors = listOf(ZoneColorSample(cover, CoverZonePosition.CENTER)),
            brightestCorner = CoverCorner.TOP_LEFT,
            isNeutral = false,
        )

        val nonAmoled = WidgetColorLogic.resolve(
            baseBackgroundArgb = baseBg,
            baseAccentArgb = 0xFFC69A7D.toInt(),
            coverSample = vividSample,
            isDark = true,
            amoledBlack = false,
        )
        assertTrue(nonAmoled.backgroundArgb != baseBg)
        assertTrue(WidgetColorLogic.contrastRatio(nonAmoled.primaryTextArgb, nonAmoled.backgroundArgb) >= 4.5f)

        val amoled = WidgetColorLogic.resolve(
            baseBackgroundArgb = baseBg,
            baseAccentArgb = 0xFFC69A7D.toInt(),
            coverSample = vividSample,
            isDark = true,
            amoledBlack = true,
        )
        // AMOLED stays near-black: all RGB channels remain low (< 25)
        val r = (amoled.backgroundArgb ushr 16) and 0xFF
        val g = (amoled.backgroundArgb ushr 8) and 0xFF
        val b = amoled.backgroundArgb and 0xFF
        assertTrue(r < 25 && g < 25 && b < 25)
        assertTrue(WidgetColorLogic.contrastRatio(amoled.primaryTextArgb, amoled.backgroundArgb) >= 4.5f)
    }

    @Test
    fun `update signature skips identical state and triggers on change`() {
        val base = WidgetUpdateSignature(
            trackId = 42L,
            isPlaying = true,
            colorTheme = "WALLPAPER",
            coverShape = "ROUNDED",
            themeMode = "SYSTEM",
            amoledBlack = false,
            isDark = true,
            hasCover = true,
        )
        assertFalse(WidgetUpdateLogic.shouldUpdate(base, base.copy()))
        assertTrue(WidgetUpdateLogic.shouldUpdate(null, base))
        assertTrue(WidgetUpdateLogic.shouldUpdate(base, base.copy(isPlaying = false)))
        assertTrue(WidgetUpdateLogic.shouldUpdate(base, base.copy(trackId = 43L)))
        assertTrue(WidgetUpdateLogic.shouldUpdate(base, base.copy(coverShape = "CIRCLE")))
        assertTrue(WidgetUpdateLogic.shouldUpdate(base, base.copy(amoledBlack = true)))
    }

    @Test
    fun `layout chooses full with artist and previous on 5x2`() {
        val fiveByTwo = WidgetLayoutLogic.resolve(widthDp = 320f, heightDp = 110f)
        assertEquals(WidgetLayoutMode.FULL, fiveByTwo.mode)
        assertTrue(fiveByTwo.showArtist)
        assertTrue(fiveByTwo.showPrevious)
    }

    @Test
    fun `progress fraction computes and clamps and hides on unknown duration or no track`() {
        assertEquals(null, WidgetProgressLogic.computeProgressFraction(1000L, 10_000L, hasTrack = false))
        assertEquals(null, WidgetProgressLogic.computeProgressFraction(1000L, 0L, hasTrack = true))
        assertEquals(null, WidgetProgressLogic.computeProgressFraction(1000L, -5L, hasTrack = true))

        assertEquals(0f, WidgetProgressLogic.computeProgressFraction(-500L, 10_000L, hasTrack = true)!!, 0.0001f)
        assertEquals(0.4f, WidgetProgressLogic.computeProgressFraction(4000L, 10_000L, hasTrack = true)!!, 0.0001f)
        assertEquals(1f, WidgetProgressLogic.computeProgressFraction(15_000L, 10_000L, hasTrack = true)!!, 0.0001f)

        assertEquals(null, WidgetProgressLogic.progressBucketPercent(null))
        assertEquals(0, WidgetProgressLogic.progressBucketPercent(-0.2f))
        assertEquals(40, WidgetProgressLogic.progressBucketPercent(0.404f))
        assertEquals(100, WidgetProgressLogic.progressBucketPercent(1.5f))
    }

    @Test
    fun `tick allowed only when playing and screen on and widget instance exists`() {
        assertTrue(WidgetProgressLogic.shouldTickProgress(isPlaying = true, isScreenOn = true, hasWidgetInstances = true))
        assertFalse(WidgetProgressLogic.shouldTickProgress(isPlaying = false, isScreenOn = true, hasWidgetInstances = true))
        assertFalse(WidgetProgressLogic.shouldTickProgress(isPlaying = true, isScreenOn = false, hasWidgetInstances = true))
        assertFalse(WidgetProgressLogic.shouldTickProgress(isPlaying = true, isScreenOn = true, hasWidgetInstances = false))
        assertFalse(WidgetProgressLogic.shouldTickProgress(isPlaying = false, isScreenOn = false, hasWidgetInstances = false))
    }

    @Test
    fun `update signature includes progress percent bucket`() {
        val base = WidgetUpdateSignature(
            trackId = 42L,
            isPlaying = true,
            colorTheme = "WALLPAPER",
            coverShape = "ROUNDED",
            themeMode = "SYSTEM",
            amoledBlack = false,
            isDark = true,
            hasCover = true,
            progressPercent = 40,
        )
        assertFalse(WidgetUpdateLogic.shouldUpdate(base, base.copy(progressPercent = 40)))
        assertTrue(WidgetUpdateLogic.shouldUpdate(base, base.copy(progressPercent = 41)))
        assertTrue(WidgetUpdateLogic.shouldUpdate(base, base.copy(progressPercent = null)))
    }

    @Test
    fun `contrast ink chooses readable foreground for light and dark fills`() {
        val onLight = WidgetColorLogic.pickContrastInk(0xFFF5E6D3.toInt())
        assertTrue(WidgetColorLogic.contrastRatio(onLight, 0xFFF5E6D3.toInt()) >= 4.5f)
        val onDark = WidgetColorLogic.pickContrastInk(0xFF1F3A52.toInt())
        assertTrue(WidgetColorLogic.contrastRatio(onDark, 0xFF1F3A52.toInt()) >= 4.5f)
    }

    @Test
    fun `ring sweep angle maps fraction and clamps out of range`() {
        assertEquals(0f, WidgetProgressLogic.ringSweepAngleDeg(0f), 0.001f)
        assertEquals(151.2f, WidgetProgressLogic.ringSweepAngleDeg(0.42f), 0.001f)
        assertEquals(360f, WidgetProgressLogic.ringSweepAngleDeg(1f), 0.001f)
        assertEquals(0f, WidgetProgressLogic.ringSweepAngleDeg(-0.25f), 0.001f)
        assertEquals(360f, WidgetProgressLogic.ringSweepAngleDeg(1.5f), 0.001f)
    }

    @Test
    fun `time formatting handles m_ss, h_mm_ss, and unknown duration`() {
        assertEquals("0:00", WidgetProgressLogic.formatTime(0L))
        assertEquals("3:07", WidgetProgressLogic.formatTime(187_000L))
        assertEquals("1:02:05", WidgetProgressLogic.formatTime(3_725_000L))
        assertEquals(null, WidgetProgressLogic.formatTimePair(10_000L, 0L))
        assertEquals(null, WidgetProgressLogic.formatTimePair(10_000L, -1L))
        assertEquals("1:15" to "4:00", WidgetProgressLogic.formatTimePair(75_000L, 240_000L))
    }

    @Test
    fun `pill corner radius equals half of height`() {
        assertEquals(28f, WidgetLayoutLogic.pillCornerRadiusDp(56f), 0.001f)
        assertEquals(37f, WidgetLayoutLogic.pillCornerRadiusDp(74f), 0.001f)
        assertEquals(0f, WidgetLayoutLogic.pillCornerRadiusDp(-10f), 0.001f)
    }

    @Test
    fun `resume decision restores saved queue or remembered track or falls back to shuffle or app`() {
        val fromQueue = WidgetResumeLogic.decide(
            savedQueueTrackIds = listOf(10L, 20L, 30L),
            savedQueueIndex = 0,
            rememberedTrackId = 20L,
            libraryTrackIds = listOf(10L, 20L, 30L),
        )
        assertEquals(WidgetResumeStrategy.RESTORE_SAVED_QUEUE, fromQueue.strategy)
        assertEquals(1, fromQueue.startIndex)

        val rememberedOnly = WidgetResumeLogic.decide(
            savedQueueTrackIds = emptyList(),
            savedQueueIndex = 0,
            rememberedTrackId = 30L,
            libraryTrackIds = listOf(10L, 20L, 30L),
        )
        assertEquals(WidgetResumeStrategy.PLAY_REMEMBERED_TRACK, rememberedOnly.strategy)
        assertEquals(2, rememberedOnly.startIndex)

        val noRememberedWithLib = WidgetResumeLogic.decide(
            savedQueueTrackIds = emptyList(),
            savedQueueIndex = 0,
            rememberedTrackId = null,
            libraryTrackIds = listOf(10L, 20L),
        )
        assertEquals(WidgetResumeStrategy.SHUFFLE_LIBRARY, noRememberedWithLib.strategy)

        val emptyLib = WidgetResumeLogic.decide(
            savedQueueTrackIds = emptyList(),
            savedQueueIndex = 0,
            rememberedTrackId = null,
            libraryTrackIds = emptyList(),
        )
        assertEquals(WidgetResumeStrategy.OPEN_APP, emptyLib.strategy)
    }
}
