package com.example.vayu.ui.components

import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class HomeHeroSelectionTest {

    private fun sampleTrack(id: Long): Track = Track(
        mediaStoreId = id,
        contentUri = "content://media/external/audio/media/$id",
        title = "Track $id",
        artist = "Artist $id",
        artistId = id,
        album = "Album $id",
        albumId = id,
        albumArtist = null,
        genre = "Jazz",
        trackNumber = 1,
        year = 2024,
        durationMs = 210_000L,
        sizeBytes = 12_000_000L,
        mimeType = "audio/flac",
        format = AudioFormat.FLAC,
        displayName = "track_$id.flac",
        relativePath = "Music/",
        dateAddedSec = id * 100L,
        dateModifiedSec = id * 100L,
        isTagFallbackChecked = true,
    )

    @Test
    fun pick_neverIncludesExcludedTrack_andHasNoDuplicates() {
        val library = (1L..20L).map(::sampleTrack)
        val excludedId = 7L

        for (seed in 1L..25L) {
            val selection = selectHomeHeroVStage(
                allTracks = library,
                excludedTrackId = excludedId,
                seed = seed,
            )
            assertEquals(5, selection.slots.size)
            val ids = selection.slots.values.map { it.mediaStoreId }
            assertFalse(excludedId in ids)
            assertEquals(5, ids.toSet().size)
            assertEquals(HeroSlot.APEX, selection.highlightedSlot)
        }
    }

    @Test
    fun pick_fewerThanFiveAvailable_givesFewerSlotsInOrder() {
        val library = (1L..4L).map(::sampleTrack)

        val selection = selectHomeHeroVStage(
            allTracks = library,
            excludedTrackId = 2L,
            seed = 7L,
        )

        assertEquals(3, selection.slots.size)
        assertNotNull(selection[HeroSlot.APEX])
        assertNotNull(selection[HeroSlot.MID_LEFT])
        assertNotNull(selection[HeroSlot.MID_RIGHT])
        assertNull(selection[HeroSlot.TOP_LEFT])
        assertNull(selection[HeroSlot.TOP_RIGHT])
        val ids = selection.slots.values.map { it.mediaStoreId }
        assertFalse(2L in ids)
        assertEquals(3, ids.toSet().size)
    }

    @Test
    fun pick_emptyOrOnlyExcluded_givesNoSlots() {
        val emptySelection = selectHomeHeroVStage(
            allTracks = emptyList(),
            excludedTrackId = 1L,
            seed = 123L,
        )
        assertTrue(emptySelection.isEmpty)
        assertNull(emptySelection.highlightedSlot)
        assertNull(emptySelection.highlightedTrack)

        val onlyExcluded = selectHomeHeroVStage(
            allTracks = listOf(sampleTrack(1L)),
            excludedTrackId = 1L,
            seed = 123L,
        )
        assertTrue(onlyExcluded.isEmpty)
        assertNull(onlyExcluded.highlightedSlot)
        assertNull(onlyExcluded.highlightedTrack)
    }

    @Test
    fun pick_sameSeedGivesSameResult_andDifferentSeedsUsuallyDiffer() {
        val library = (1L..50L).map(::sampleTrack)

        val first = selectHomeHeroVStage(library, excludedTrackId = 10L, seed = 2026L)
        val second = selectHomeHeroVStage(library.reversed(), excludedTrackId = 10L, seed = 2026L)
        assertEquals(
            first.slots.mapValues { it.value.mediaStoreId },
            second.slots.mapValues { it.value.mediaStoreId },
        )

        val baseline = first.slots.mapValues { it.value.mediaStoreId }
        val otherSeeds = (1L..10L).map { seed ->
            selectHomeHeroVStage(library, excludedTrackId = 10L, seed = seed)
                .slots.mapValues { it.value.mediaStoreId }
        }
        assertTrue(otherSeeds.any { it != baseline })
    }

    @Test
    fun replaceHeroSlot_replacesOnlyTargetSlotWithFreshEligibleTrack() {
        val library = (1L..12L).map(::sampleTrack)
        val excludedId = 1L
        val initial = selectHomeHeroVStage(library, excludedTrackId = excludedId, seed = 42L)
        val initialIds = initial.slots.values.map { it.mediaStoreId }.toSet()
        val replacedSlot = HeroSlot.MID_LEFT
        val oldIdInSlot = initial[replacedSlot]!!.mediaStoreId

        val updated = replaceHeroSlot(
            current = initial,
            slotToReplace = replacedSlot,
            allTracks = library,
            excludedTrackId = excludedId,
            random = Random(99L),
        )

        assertEquals(5, updated.slots.size)
        val newIdInSlot = updated[replacedSlot]!!.mediaStoreId
        assertNotEquals(oldIdInSlot, newIdInSlot)
        assertNotEquals(excludedId, newIdInSlot)
        assertFalse(newIdInSlot in initialIds)
        for (slot in HERO_SLOT_ORDER) {
            if (slot != replacedSlot) {
                assertEquals(initial[slot]?.mediaStoreId, updated[slot]?.mediaStoreId)
            }
        }
    }

    @Test
    fun replaceHeroSlot_noFreshCandidate_removesOnlyTargetSlot() {
        val library = (1L..6L).map(::sampleTrack)
        val excludedId = 1L
        val initial = selectHomeHeroVStage(library, excludedTrackId = excludedId, seed = 5L)

        val updated = replaceHeroSlot(
            current = initial,
            slotToReplace = HeroSlot.TOP_RIGHT,
            allTracks = library,
            excludedTrackId = excludedId,
            random = Random(5L),
        )

        assertEquals(4, updated.slots.size)
        assertNull(updated[HeroSlot.TOP_RIGHT])
        for (slot in HERO_SLOT_ORDER) {
            if (slot != HeroSlot.TOP_RIGHT) {
                assertEquals(initial[slot]?.mediaStoreId, updated[slot]?.mediaStoreId)
            }
        }
    }

    @Test
    fun replaceHeroSlot_highlightOverrideMovesToApex() {
        val library = (1L..10L).map(::sampleTrack)
        val initial = selectHomeHeroVStage(library, excludedTrackId = 10L, seed = 11L)
            .copy(highlightedSlot = HeroSlot.TOP_RIGHT)

        val updated = replaceHeroSlot(
            current = initial,
            slotToReplace = HeroSlot.TOP_RIGHT,
            allTracks = library,
            excludedTrackId = 10L,
            random = Random(22L),
            highlightSlotOverride = HeroSlot.APEX,
        )

        assertEquals(HeroSlot.APEX, updated.highlightedSlot)
    }

    @Test
    fun nextHighlightedHeroSlot_cyclesInExactOrderAndWraps() {
        val library = (1L..6L).map(::sampleTrack)
        val slots = selectHomeHeroVStage(library, excludedTrackId = null, seed = 1L).slots

        assertEquals(HeroSlot.MID_LEFT, nextHighlightedHeroSlot(slots, HeroSlot.APEX))
        assertEquals(HeroSlot.MID_RIGHT, nextHighlightedHeroSlot(slots, HeroSlot.MID_LEFT))
        assertEquals(HeroSlot.TOP_LEFT, nextHighlightedHeroSlot(slots, HeroSlot.MID_RIGHT))
        assertEquals(HeroSlot.TOP_RIGHT, nextHighlightedHeroSlot(slots, HeroSlot.TOP_LEFT))
        assertEquals(HeroSlot.APEX, nextHighlightedHeroSlot(slots, HeroSlot.TOP_RIGHT))
    }

    @Test
    fun nextHighlightedHeroSlot_skipsEmptySlotsAndStaysOnSingleSlot() {
        val t1 = sampleTrack(1L)
        val t2 = sampleTrack(2L)
        val t3 = sampleTrack(3L)

        val partial = mapOf(
            HeroSlot.APEX to t1,
            HeroSlot.MID_RIGHT to t2,
            HeroSlot.TOP_RIGHT to t3,
        )
        assertEquals(HeroSlot.MID_RIGHT, nextHighlightedHeroSlot(partial, HeroSlot.APEX))
        assertEquals(HeroSlot.TOP_RIGHT, nextHighlightedHeroSlot(partial, HeroSlot.MID_RIGHT))
        assertEquals(HeroSlot.APEX, nextHighlightedHeroSlot(partial, HeroSlot.TOP_RIGHT))

        val single = mapOf(HeroSlot.APEX to t1)
        assertEquals(HeroSlot.APEX, nextHighlightedHeroSlot(single, HeroSlot.APEX))

        assertNull(nextHighlightedHeroSlot(emptyMap(), HeroSlot.APEX))
    }

    @Test
    fun shouldPickNewHeroBatch_checksElapsedRealtimeThreshold() {
        assertTrue(shouldPickNewHeroBatch(lastBatchElapsedMs = null, nowElapsedMs = 0L))
        assertFalse(shouldPickNewHeroBatch(lastBatchElapsedMs = 10_000L, nowElapsedMs = 99_999L))
        assertTrue(shouldPickNewHeroBatch(lastBatchElapsedMs = 10_000L, nowElapsedMs = 100_000L))
        assertTrue(shouldPickNewHeroBatch(lastBatchElapsedMs = 10_000L, nowElapsedMs = 250_000L))
    }

    @Test
    fun pickRandomHeroTrack_returnsNullForEmpty_andDrawnTrackDeterministicallyForSeed() {
        assertNull(pickRandomHeroTrack(emptyMap(), Random(42L)))

        val library = (1L..10L).map(::sampleTrack)
        val selection = selectHomeHeroVStage(library, excludedTrackId = null, seed = 7L)
        val drawnIds = selection.slots.values.map { it.mediaStoreId }.toSet()

        val firstPick = pickRandomHeroTrack(selection.slots, Random(1234L))
        val secondPick = pickRandomHeroTrack(selection.slots, Random(1234L))

        assertNotNull(firstPick)
        assertEquals(firstPick!!.mediaStoreId, secondPick!!.mediaStoreId)
        assertTrue(firstPick.mediaStoreId in drawnIds)
    }

    @Test
    fun isHeroPlayTriangleVisible_falseWhilePlayingOrEmpty_trueWhilePausedOrStopped() {
        assertFalse(isHeroPlayTriangleVisible(hasDrawnTracks = false, isPlaying = false))
        assertFalse(isHeroPlayTriangleVisible(hasDrawnTracks = false, isPlaying = true))
        assertFalse(isHeroPlayTriangleVisible(hasDrawnTracks = true, isPlaying = true))
        assertTrue(isHeroPlayTriangleVisible(hasDrawnTracks = true, isPlaying = false))
    }

    @Test
    fun highlightIntervalConstant_isTwentySeconds() {
        assertEquals(20_000L, HERO_HIGHLIGHT_INTERVAL_MS)
    }

    @Test
    fun heroScrollMotion_atZero_returnsRestPositionScaleOneAlphaOne() {
        for (offset in listOf(-176f, -100f, 0f)) {
            val t = HeroScrollMotion.transform(p = 0f, restOffsetFromApexCenter = offset)
            assertEquals(0f, t.translationY, 0.0001f)
            assertEquals(1f, t.scale, 0.0001f)
            assertEquals(1f, t.alpha, 0.0001f)
        }
    }

    @Test
    fun heroScrollMotion_atPointSix_flattensAllCoversOntoApexCenterLine() {
        val apexCenterY = 208f
        val coverCenters = listOf(32f, 108f, 108f, 32f, 208f)
        for (restCenter in coverCenters) {
            val restOffset = restCenter - apexCenterY
            val t = HeroScrollMotion.transform(p = 0.6f, restOffsetFromApexCenter = restOffset)
            assertEquals(apexCenterY, restCenter + t.translationY, 0.0001f)
        }
    }

    @Test
    fun heroScrollMotion_atOne_givesMinScaleAndZeroAlpha() {
        val t = HeroScrollMotion.transform(p = 1f, restOffsetFromApexCenter = -176f)
        assertEquals(176f, t.translationY, 0.0001f)
        assertEquals(HERO_SCROLL_MIN_SCALE, t.scale, 0.0001f)
        assertEquals(0f, t.alpha, 0.0001f)
    }

    @Test
    fun heroScrollMotion_isMonotonic() {
        var prev = HeroScrollMotion.transform(p = 0f, restOffsetFromApexCenter = -176f)
        for (step in 1..100) {
            val p = step / 100f
            val cur = HeroScrollMotion.transform(p = p, restOffsetFromApexCenter = -176f)
            assertTrue("translationY non-decreasing at p=$p", cur.translationY >= prev.translationY - 0.0001f)
            assertTrue("scale non-increasing at p=$p", cur.scale <= prev.scale + 0.0001f)
            assertTrue("alpha non-increasing at p=$p", cur.alpha <= prev.alpha + 0.0001f)
            prev = cur
        }
    }

    @Test
    fun heroScrollMotion_clampsOutsideZeroToOne_andIsDeterministic() {
        val atZero = HeroScrollMotion.transform(p = 0f, restOffsetFromApexCenter = -100f)
        val belowZero = HeroScrollMotion.transform(p = -0.5f, restOffsetFromApexCenter = -100f)
        assertEquals(atZero, belowZero)

        val atOne = HeroScrollMotion.transform(p = 1f, restOffsetFromApexCenter = -100f)
        val aboveOne = HeroScrollMotion.transform(p = 1.7f, restOffsetFromApexCenter = -100f)
        assertEquals(atOne, aboveOne)

        val a = HeroScrollMotion.transform(p = 0.53f, restOffsetFromApexCenter = -176f)
        val b = HeroScrollMotion.transform(p = 0.53f, restOffsetFromApexCenter = -176f)
        assertEquals(a, b)
    }

    @Test
    fun heroScrollMotion_computeProgressAndInteractiveThresholds() {
        assertEquals(0f, HeroScrollMotion.computeProgress(0, 0, 220f), 0.0001f)
        assertEquals(0.5f, HeroScrollMotion.computeProgress(0, 110, 220f), 0.0001f)
        assertEquals(1f, HeroScrollMotion.computeProgress(0, 500, 220f), 0.0001f)
        assertEquals(1f, HeroScrollMotion.computeProgress(1, 0, 220f), 0.0001f)

        assertEquals(1f, HeroScrollMotion.playTriangleAlphaFactor(0f), 0.0001f)
        assertEquals(0f, HeroScrollMotion.playTriangleAlphaFactor(0.5f), 0.0001f)
        assertEquals(0f, HeroScrollMotion.playTriangleAlphaFactor(0.9f), 0.0001f)
        assertTrue(HeroScrollMotion.isPlayTriangleInteractive(0.5f))
        assertFalse(HeroScrollMotion.isPlayTriangleInteractive(0.51f))

        assertTrue(HeroScrollMotion.isCoverInteractive(0f))
        assertFalse(HeroScrollMotion.isCoverInteractive(0.85f))
    }
}
