package com.example.vayu.lyrics.parser

import com.example.vayu.lyrics.model.MatchQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LyricsNormalizerTest {

    @Test
    fun cleanTitleStripsFeatBracketedMetadataAndExtraSpaces() {
        assertEquals(
            "Get Lucky",
            LyricsNormalizer.cleanTitleForSearch("Get Lucky (feat. Pharrell Williams & Nile Rodgers) [Radio Edit]"),
        )
        assertEquals(
            "Time",
            LyricsNormalizer.cleanTitleForSearch("Time   (2011 Remastered Version)"),
        )
        assertEquals(
            "Hotel California",
            LyricsNormalizer.cleanTitleForSearch("Hotel California - Live at The Forum"),
        )
        assertEquals(
            "Midnight City",
            LyricsNormalizer.cleanTitleForSearch("Midnight City (Deluxe Edition)"),
        )
    }

    @Test
    fun extractPrimaryArtistSplitsCollaborators() {
        assertEquals("Daft Punk", LyricsNormalizer.extractPrimaryArtist("Daft Punk feat. Pharrell Williams"))
        assertEquals("Kendrick Lamar", LyricsNormalizer.extractPrimaryArtist("Kendrick Lamar, SZA"))
        assertEquals("Simon", LyricsNormalizer.extractPrimaryArtist("Simon & Garfunkel"))
    }

    @Test
    fun buildSearchVariantsFallsBackToPrimaryArtistAndDropsAlbum() {
        val variants = LyricsNormalizer.buildSearchVariants(
            rawTitle = "Starboy (Deluxe)",
            rawArtist = "The Weeknd, Daft Punk",
            rawAlbum = "Starboy (Deluxe)",
        )
        assertEquals(4, variants.size)
        assertEquals("Starboy (Deluxe)", variants[0].album)
        assertEquals("Starboy", variants[1].title)
        assertEquals("The Weeknd, Daft Punk", variants[1].artist)
        assertEquals("The Weeknd", variants[2].artist)
        assertEquals("Starboy", variants[2].album)
        assertNull(variants[3].album)
        assertEquals("The Weeknd", variants[3].artist)

        val featVariants = LyricsNormalizer.buildSearchVariants(
            rawTitle = "Starboy (Deluxe)",
            rawArtist = "The Weeknd ft. Daft Punk",
            rawAlbum = "Starboy (Deluxe)",
        )
        assertEquals(3, featVariants.size)
        assertEquals("The Weeknd", featVariants[1].artist)
        assertNull(featVariants[2].album)
    }

    @Test
    fun evaluateMatchEnforcesDurationToleranceWithinTwoSeconds() {
        val exact = LyricsNormalizer.evaluateMatch(
            queryTitle = "Get Lucky",
            queryArtist = "Daft Punk",
            queryDurationMs = 369_000L,
            candidateTitle = "Get Lucky",
            candidateArtist = "Daft Punk",
            candidateDurationMs = 367_000L,
        )
        assertEquals(MatchQuality.EXACT, exact)

        val withinTolerance = LyricsNormalizer.evaluateMatch(
            queryTitle = "Get Lucky (Radio Edit)",
            queryArtist = "Daft Punk feat. Pharrell",
            queryDurationMs = 248_000L,
            candidateTitle = "Get Lucky",
            candidateArtist = "Daft Punk",
            candidateDurationMs = 249_900L,
        )
        assertEquals(MatchQuality.NORMALIZED, withinTolerance)

        val outsideTolerance = LyricsNormalizer.evaluateMatch(
            queryTitle = "Get Lucky",
            queryArtist = "Daft Punk",
            queryDurationMs = 369_000L,
            candidateTitle = "Get Lucky",
            candidateArtist = "Daft Punk",
            candidateDurationMs = 366_900L,
        )
        assertNull(outsideTolerance)
    }

    @Test
    fun evaluateMatchRejectsWrongTitleOrArtistEvenIfDurationMatches() {
        val wrongTitle = LyricsNormalizer.evaluateMatch(
            queryTitle = "Instant Crush",
            queryArtist = "Daft Punk",
            queryDurationMs = 337_000L,
            candidateTitle = "Lose Yourself to Dance",
            candidateArtist = "Daft Punk",
            candidateDurationMs = 337_000L,
        )
        assertNull(wrongTitle)

        val wrongArtist = LyricsNormalizer.evaluateMatch(
            queryTitle = "Hello",
            queryArtist = "Adele",
            queryDurationMs = 295_000L,
            candidateTitle = "Hello",
            candidateArtist = "Lionel Richie",
            candidateDurationMs = 295_000L,
        )
        assertNull(wrongArtist)

        val nullDurationFallback = LyricsNormalizer.evaluateMatch(
            queryTitle = "Yellow",
            queryArtist = "Coldplay",
            queryDurationMs = 266_000L,
            candidateTitle = "Yellow",
            candidateArtist = "Coldplay",
            candidateDurationMs = null,
        )
        assertNotNull(nullDurationFallback)
    }
}
