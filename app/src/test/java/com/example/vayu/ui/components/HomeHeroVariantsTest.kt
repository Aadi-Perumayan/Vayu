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
                previous = HeroVariant.FULL_BLEED,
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
        assertEquals(listOf(HeroVariant.COLLAGE), noArtEligible)
        val forbidden = setOf(HeroVariant.FULL_BLEED)

        val random = Random(2026)
        var previous: HeroVariant? = null
        repeat(200) {
            val picked = pickNextVariant(
                previous = previous,
                eligible = noArtEligible,
                random = random,
            )
            assertTrue("Picked forbidden variant $picked", picked !in forbidden)
            assertEquals(HeroVariant.COLLAGE, picked)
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

        // Switching to an artwork-less track only picks COLLAGE.
        val second = holder.onTrackChanged(track2NoArt)
        assertEquals(2L, second.trackId)
        assertEquals(HeroVariant.COLLAGE, second.variant)
        assertEquals(2, checkerCalls)

        // Same media id again does not re-pick.
        assertEquals(second, holder.onTrackChanged(track2NoArt))
        assertEquals(2, checkerCalls)

        // Switching to track 3 picks a variant different from track 2's variant (FULL_BLEED).
        val third = holder.onTrackChanged(track3)
        assertEquals(3L, third.trackId)
        assertNotEquals(second.variant, third.variant)
        assertEquals(HeroVariant.FULL_BLEED, third.variant)
        assertEquals(3, checkerCalls)

        // Idle with no track and no history resets to COLLAGE.
        val cleared = holder.onTrackChanged(null)
        assertEquals(HeroVariantSelection(trackId = null, variant = HeroVariant.COLLAGE), cleared)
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
