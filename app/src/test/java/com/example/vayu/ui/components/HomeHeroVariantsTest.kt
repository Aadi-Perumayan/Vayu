package com.example.vayu.ui.components

import androidx.compose.ui.graphics.Color
import com.example.vayu.core.designsystem.DarkVayuColors
import com.example.vayu.core.designsystem.LightVayuColors
import com.example.vayu.core.designsystem.VayuGlassContrast
import com.example.vayu.core.designsystem.toNowPlayingDarkVayuColors
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import com.example.vayu.ui.player.NowPlayingPrimaryWhite
import com.example.vayu.ui.player.NowPlayingSecondaryWhite
import com.example.vayu.ui.player.READABILITY_ALPHA_AT_BOTTOM
import com.example.vayu.ui.player.READABILITY_ALPHA_AT_TITLE
import com.example.vayu.ui.player.compositeReadabilityBackground
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class HomeHeroVariantsTest {

    private fun sampleTrack(
        id: Long,
        albumId: Long = id,
        title: String = "Track $id",
        dateAddedSec: Long = id * 100L,
    ): Track = Track(
        mediaStoreId = id,
        contentUri = "content://media/external/audio/media/$id",
        title = title,
        artist = "Artist $id",
        artistId = id,
        album = "Album $albumId",
        albumId = albumId,
        albumArtist = null,
        genre = "Jazz",
        trackNumber = 1,
        year = 2024,
        durationMs = 200_000L,
        sizeBytes = 10_000_000L,
        mimeType = "audio/flac",
        format = AudioFormat.FLAC,
        displayName = "track_$id.flac",
        relativePath = "Music/",
        dateAddedSec = dateAddedSec,
        dateModifiedSec = dateAddedSec,
        isTagFallbackChecked = true,
    )

    @Test
    fun pickNextVariant_neverRepeatsPreviousOverManySeededIterations() {
        val allEligible = eligibleHeroVariants(hasArtwork = true)
        assertEquals(HeroVariant.entries.toList(), allEligible)

        for (seed in listOf(0, 1, 42, 1337, 99999)) {
            val random = Random(seed)
            var previous: HeroVariant? = null
            repeat(500) {
                val picked = pickNextVariant(
                    previous = previous,
                    eligible = allEligible,
                    random = random,
                )
                if (previous != null) {
                    assertNotEquals(
                        "Variant repeated at seed=$seed iteration=$it",
                        previous,
                        picked,
                    )
                }
                assertTrue(picked in allEligible)
                previous = picked
            }
        }
    }

    @Test
    fun pickNextVariant_singleOption_returnsThatOptionEvenWhenMatchingPrevious() {
        for (variant in HeroVariant.entries) {
            assertEquals(
                variant,
                pickNextVariant(
                    previous = variant,
                    eligible = listOf(variant),
                    random = Random(7),
                ),
            )
            assertEquals(
                variant,
                pickNextVariant(
                    previous = null,
                    eligible = listOf(variant),
                    random = Random(7),
                ),
            )
        }
    }

    @Test
    fun pickNextVariant_emptyEligible_returnsCollage() {
        assertEquals(
            HeroVariant.COLLAGE,
            pickNextVariant(
                previous = HeroVariant.BIG_TYPE,
                eligible = emptyList(),
                random = Random(1),
            ),
        )
        assertEquals(
            HeroVariant.COLLAGE,
            pickNextVariant(
                previous = null,
                eligible = emptyList(),
                random = Random(1),
            ),
        )
    }

    @Test
    fun pickNextVariant_noArtworkTrack_neverChoosesIneligibleVariants() {
        val noArtEligible = eligibleHeroVariants(hasArtwork = false)
        assertEquals(listOf(HeroVariant.COLLAGE, HeroVariant.BIG_TYPE), noArtEligible)
        val forbidden = setOf(HeroVariant.BIG_COVER, HeroVariant.FULL_BLEED, HeroVariant.FAN_STACK)

        val random = Random(2026)
        var previous: HeroVariant? = null
        repeat(200) {
            val picked = pickNextVariant(
                previous = previous,
                eligible = noArtEligible,
                random = random,
            )
            assertTrue("Picked forbidden variant $picked", picked !in forbidden)
            if (previous != null) {
                assertNotEquals(previous, picked)
            }
            previous = picked
        }
    }

    @Test
    fun stateHolder_sameMediaIdDoesNotRepick_andTracksArtworkEligibility() = runBlocking {
        val artworkByTrackId = mapOf(
            1L to true,
            2L to false,
            3L to true,
        )
        var checkerCalls = 0
        val holder = HomeHeroVariantStateHolder(
            artworkChecker = HeroTrackArtworkChecker { track ->
                checkerCalls++
                artworkByTrackId[track.mediaStoreId] ?: false
            },
            random = Random(123),
        )

        val track1 = sampleTrack(id = 1L)
        val track1Copy = track1.copy(title = "Track 1 (reordered queue)")
        val track2NoArt = sampleTrack(id = 2L)
        val track3 = sampleTrack(id = 3L)

        val first = holder.onTrackChanged(track1)
        assertEquals(1L, first.trackId)
        assertEquals(1, checkerCalls)

        // Repeat-one / pause / seek / queue reorder keeping the same media id must not re-pick.
        repeat(10) {
            val same = holder.onTrackChanged(track1Copy)
            assertEquals(first, same)
        }
        assertEquals(1, checkerCalls)

        // Switching to an artwork-less track only picks COLLAGE or BIG_TYPE and never repeats previous.
        val second = holder.onTrackChanged(track2NoArt)
        assertEquals(2L, second.trackId)
        assertTrue(second.variant == HeroVariant.COLLAGE || second.variant == HeroVariant.BIG_TYPE)
        assertNotEquals(first.variant, second.variant)
        assertEquals(2, checkerCalls)

        // Same media id again does not re-pick.
        assertEquals(second, holder.onTrackChanged(track2NoArt))
        assertEquals(2, checkerCalls)

        // Switching to track 3 picks a variant different from track 2's variant.
        val third = holder.onTrackChanged(track3)
        assertEquals(3L, third.trackId)
        assertNotEquals(second.variant, third.variant)
        assertEquals(3, checkerCalls)

        // Idle with no track and no history resets to COLLAGE.
        val cleared = holder.onTrackChanged(null)
        assertEquals(HeroVariantSelection(trackId = null, variant = HeroVariant.COLLAGE), cleared)
    }

    @Test
    fun resolveBigTypeTitleSizeSp_stepsByLength_scalesAndCapsWithinBounds() {
        val maxHeight = 182f

        // Base steps at fontScale = 1f
        assertEquals(44f, resolveBigTypeTitleSizeSp("Short", fontScale = 1f, maxHeightDp = maxHeight), 0.01f)
        assertEquals(36f, resolveBigTypeTitleSizeSp("Medium Length Title", fontScale = 1f, maxHeightDp = maxHeight), 0.01f)
        assertEquals(
            30f,
            resolveBigTypeTitleSizeSp("A Much Longer Track Title That Exceeds Thirty Characters", fontScale = 1f, maxHeightDp = maxHeight),
            0.01f,
        )

        // Multiplies by fontScale when height allows
        assertEquals(
            44f * 1.2f,
            resolveBigTypeTitleSizeSp("Short", fontScale = 1.2f, maxHeightDp = 300f),
            0.01f,
        )

        // Caps at high fontScale so 3 lines + artist reserve never overflow maxHeightDp
        for (fontScale in listOf(1.3f, 1.5f, 2.0f)) {
            val artistReserve = 26f * fontScale
            val sizeSp = resolveBigTypeTitleSizeSp(
                title = "Short",
                fontScale = fontScale,
                maxHeightDp = maxHeight,
                maxLines = 3,
                artistReserveDp = artistReserve,
            )
            val totalHeightDp = sizeSp * BIG_TYPE_LINE_HEIGHT_RATIO * 3f + artistReserve
            assertTrue(
                "BIG_TYPE height $totalHeightDp exceeded maxHeight $maxHeight at fontScale=$fontScale",
                totalHeightDp <= maxHeight + 0.05f,
            )
        }
    }

    @Test
    fun selectFanStackTracks_prefersUpcomingQueueThenNewestLibrary_neverRepeatsCover() {
        val current = sampleTrack(id = 1L, albumId = 10L)
        val sameAlbumInQueue = sampleTrack(id = 2L, albumId = 10L)
        val nextDistinct1 = sampleTrack(id = 3L, albumId = 20L)
        val duplicateNext1 = sampleTrack(id = 4L, albumId = 20L)
        val olderLib = sampleTrack(id = 5L, albumId = 30L, dateAddedSec = 100L)
        val newestLib = sampleTrack(id = 6L, albumId = 40L, dateAddedSec = 900L)
        val sameAsCurrentLib = sampleTrack(id = 7L, albumId = 10L, dateAddedSec = 1000L)

        // Upcoming queue has 1 distinct cover -> fills 3rd slot from library newest first
        val queue = listOf(sampleTrack(id = 99L, albumId = 99L), current, sameAlbumInQueue, nextDistinct1, duplicateNext1)
        val libraryNewestFirst = listOf(sameAsCurrentLib, newestLib, olderLib)

        val selected = selectFanStackTracks(
            currentTrack = current,
            queueTracks = queue,
            currentQueueIndex = 1,
            libraryTracksByRecent = libraryNewestFirst,
        )

        assertEquals(listOf(current, nextDistinct1, newestLib), selected)
        assertEquals(3, selected.map { it.albumId }.distinct().size)

        // If library only has 1 distinct album total, never repeats a cover
        val singleCoverOnly = selectFanStackTracks(
            currentTrack = current,
            queueTracks = listOf(current, sameAlbumInQueue),
            currentQueueIndex = 0,
            libraryTracksByRecent = listOf(current, sameAlbumInQueue),
        )
        assertEquals(listOf(current), singleCoverOnly)
    }

    @Test
    fun fullBleedHeroReadabilityScrim_meetsContrastInLightAndDarkThemes() {
        val pureWhitePixels = IntArray(16) { 0xFFFFFFFF.toInt() }
        val pureYellowPixels = IntArray(16) { 0xFFFFE600.toInt() }
        val testPalettes = listOf(
            CoverPalette.extract(CoverPixels(4, 4, pureWhitePixels), CoverAppearance.DARK),
            CoverPalette.extract(CoverPixels(4, 4, pureYellowPixels), CoverAppearance.DARK),
            CoverPalette.FALLBACK,
        )

        val overlays = buildList {
            add(resolveFullBleedReadabilityOverlayColor(dynamicArtworkEnabled = false, darkBackgroundToken = Color.Black))
            for (palette in testPalettes) {
                val darkBg = palette.toNowPlayingDarkVayuColors(dynamicArtworkEnabled = true).background
                add(resolveFullBleedReadabilityOverlayColor(dynamicArtworkEnabled = true, darkBackgroundToken = darkBg))
            }
        }

        val worstCaseBackdrops = listOf(
            Color.White,
            LightVayuColors.background,
            DarkVayuColors.background,
        )
        val alphas = listOf(READABILITY_ALPHA_AT_TITLE, READABILITY_ALPHA_AT_BOTTOM)

        for (backdrop in worstCaseBackdrops) {
            for (overlay in overlays) {
                for (alpha in alphas) {
                    val composite = compositeReadabilityBackground(
                        backdropColor = backdrop,
                        overlayColor = overlay,
                        overlayAlpha = alpha,
                    )
                    assertTrue(
                        "FULL_BLEED white title contrast failed on $backdrop / $overlay",
                        VayuGlassContrast.contrastRatio(NowPlayingPrimaryWhite, composite) >= 4.5f,
                    )
                    assertTrue(
                        "FULL_BLEED 75% white artist contrast failed on $backdrop / $overlay",
                        VayuGlassContrast.contrastRatio(NowPlayingSecondaryWhite, composite) >= 4.5f,
                    )
                }
            }
        }
    }
}
