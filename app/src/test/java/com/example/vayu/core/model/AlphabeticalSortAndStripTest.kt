package com.example.vayu.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlphabeticalSortAndStripTest {

    private fun track(
        id: Long,
        title: String,
        artist: String = "Artist $id",
        album: String = "Album $id",
        trackNumber: Int = 1,
    ): Track = Track(
        mediaStoreId = id,
        contentUri = "content://media/external/audio/media/$id",
        title = title,
        artist = artist,
        artistId = id,
        album = album,
        albumId = id,
        albumArtist = null,
        genre = "Rock",
        trackNumber = trackNumber,
        year = 2024,
        durationMs = 180_000L,
        sizeBytes = 10_000_000L,
        mimeType = "audio/flac",
        format = AudioFormat.FLAC,
        displayName = "track_$id.flac",
        relativePath = "Music/",
        dateAddedSec = 1_000L,
        dateModifiedSec = 1_000L,
        isTagFallbackChecked = true,
    )

    @Test
    fun sortKey_dropsLeadingNonAlphanumeric_andPreservesArticlesAndMiddleChars() {
        assertEquals("Don't) Stop", AlphabeticalSort.sortKey("(Don't) Stop"))
        assertEquals("Live] Song", AlphabeticalSort.sortKey("  [Live] Song"))
        assertEquals("Hello'", AlphabeticalSort.sortKey("'Hello'"))
        assertEquals("Air\"", AlphabeticalSort.sortKey("\"Air\""))
        assertEquals("Ready for It?", AlphabeticalSort.sortKey("...Ready for It?"))
        assertEquals("Intro -", AlphabeticalSort.sortKey("- Intro -"))
        assertEquals("Star", AlphabeticalSort.sortKey("★ Star"))
        assertEquals("Money", AlphabeticalSort.sortKey("\$Money"))
        assertEquals("123 Go", AlphabeticalSort.sortKey("123 Go"))
        assertEquals("99) Balloons", AlphabeticalSort.sortKey("(99) Balloons"))
        assertEquals("Élan", AlphabeticalSort.sortKey("Élan"))
        assertEquals("Café)", AlphabeticalSort.sortKey("  (Café)"))
        assertEquals("The Beatles", AlphabeticalSort.sortKey("The Beatles"))
        assertEquals("A-B-C", AlphabeticalSort.sortKey("A-B-C"))
        assertEquals("", AlphabeticalSort.sortKey(""))
        assertEquals("", AlphabeticalSort.sortKey("!!!"))
        assertEquals("", AlphabeticalSort.sortKey("   ---   "))
        assertEquals("東京", AlphabeticalSort.sortKey("東京"))
    }

    @Test
    fun groupLetter_returnsUppercaseLatinOrHash() {
        assertEquals("D", AlphabeticalSort.groupLetter("(Don't) Stop"))
        assertEquals("E", AlphabeticalSort.groupLetter("éclair"))
        assertEquals("E", AlphabeticalSort.groupLetter("  [Élan]"))
        assertEquals("T", AlphabeticalSort.groupLetter("The Doors"))
        assertEquals("#", AlphabeticalSort.groupLetter("123 Go"))
        assertEquals("#", AlphabeticalSort.groupLetter("[99] Balloons"))
        assertEquals("#", AlphabeticalSort.groupLetter("!!!"))
        assertEquals("#", AlphabeticalSort.groupLetter(""))
        assertEquals("#", AlphabeticalSort.groupLetter("東京"))
        assertEquals("#", AlphabeticalSort.groupLetter("Привет"))
    }

    @Test
    fun comparator_ordersDigitsAndSymbolsFirst_latinNext_otherScriptsLast_andIsDeterministic() {
        val tSymOnly = track(10L, "!!!")
        val tDigit = track(20L, "1999")
        val tBracketDigit = track(30L, "[2020]")
        val tApple = track(40L, "apple")
        val tCafeAccent = track(50L, "Café")
        val tCafePlainUpper = track(51L, "Cafe")
        val tCafePlainLower = track(52L, "cafe")
        val tCafeDupId1 = track(53L, "cafe")
        val tDonStop = track(60L, "(Don't) Stop")
        val tTheDoors = track(70L, "The Doors")
        val tOtherScript = track(80L, "東京")

        val input = listOf(
            tOtherScript,
            tTheDoors,
            tCafeDupId1,
            tCafePlainLower,
            tCafePlainUpper,
            tCafeAccent,
            tDonStop,
            tApple,
            tBracketDigit,
            tDigit,
            tSymOnly,
        )

        val sortedAsc = TrackAndAlbumSorter.sortTracks(input, TrackSortSpec(TrackSortOption.TITLE, ascending = true))
        val expectedAsc = listOf(
            tSymOnly,
            tDigit,
            tBracketDigit,
            tApple,
            tCafePlainUpper,
            tCafeAccent,
            tCafePlainLower,
            tCafeDupId1,
            tDonStop,
            tTheDoors,
            tOtherScript,
        )
        assertEquals(expectedAsc.map { it.mediaStoreId }, sortedAsc.map { it.mediaStoreId })

        val sortedDesc = TrackAndAlbumSorter.sortTracks(input, TrackSortSpec(TrackSortOption.TITLE, ascending = false))
        assertEquals(expectedAsc.reversed().map { it.mediaStoreId }, sortedDesc.map { it.mediaStoreId })
    }

    @Test
    fun albumSort_usesSymbolIgnoringComparator_andReversesExactly() {
        val aSym = AlbumSummary("k1", 1L, "???", "Artist", 2020, 1, 1000L, track(1L, "t1"))
        val aBracket = AlbumSummary("k2", 2L, "(Alive)", "Zed", 2020, 1, 1000L, track(2L, "t2"))
        val aBeta = AlbumSummary("k3", 3L, "Beta", "Amy", 2020, 1, 1000L, track(3L, "t3"))
        val aOther = AlbumSummary("k4", 4L, "東京", "Mid", 2020, 1, 1000L, track(4L, "t4"))

        val asc = TrackAndAlbumSorter.sortAlbums(listOf(aOther, aBeta, aBracket, aSym), AlbumSortSpec(AlbumSortOption.TITLE, true))
        assertEquals(listOf(aSym, aBracket, aBeta, aOther), asc)

        val desc = TrackAndAlbumSorter.sortAlbums(listOf(aOther, aBeta, aBracket, aSym), AlbumSortSpec(AlbumSortOption.TITLE, false))
        assertEquals(asc.reversed(), desc)
    }

    @Test
    fun playlistNameComparator_ignoresLeadingSymbolsAndReverses() {
        val p1 = Playlist(1L, "(Chill)", null, null, 0, 0L, null, emptyList(), 0L, 0L)
        val p2 = Playlist(2L, "Ambient", null, null, 0, 0L, null, emptyList(), 0L, 0L)
        val p3 = Playlist(3L, "100% Hits", null, null, 0, 0L, null, emptyList(), 0L, 0L)

        val asc = listOf(p1, p2, p3).sortedWith(AlphabeticalSort.playlistNameComparator(ascending = true))
        assertEquals(listOf(p3, p2, p1), asc)

        val desc = listOf(p1, p2, p3).sortedWith(AlphabeticalSort.playlistNameComparator(ascending = false))
        assertEquals(asc.reversed(), desc)
    }

    @Test
    fun buildIndex_supportsAscendingAndDescending_firstHashRun_andHeaderOffset() {
        val tracks = listOf(
            track(1L, "1999"),
            track(2L, "2000"),
            track(3L, "Alpha"),
            track(4L, "(Alpha 2)"),
            track(5L, "Charlie"),
            track(6L, "東京"),
        )

        val ascIndex = AlphabetIndexBuilder.buildIndex(
            tracks = tracks,
            sortSpec = TrackSortSpec(TrackSortOption.TITLE, ascending = true),
        )
        assertEquals("#", ascIndex.letters.first())
        assertEquals("Z", ascIndex.letters.last())
        assertEquals(0, ascIndex.letterToTrackIndex["#"]) // First run of "#" at start
        assertEquals(2, ascIndex.letterToTrackIndex["A"])
        assertEquals(4, ascIndex.letterToTrackIndex["C"])
        assertNull(ascIndex.letterToTrackIndex["B"])
        assertEquals(4 + 2, ascIndex.lazyListIndexFor("A", headerItemCount = 4))
        assertEquals(4 + 4, ascIndex.lazyListIndexFor("C", headerItemCount = 4))

        val reversed = tracks.reversed()
        val descIndex = AlphabetIndexBuilder.buildIndex(
            tracks = reversed,
            sortSpec = TrackSortSpec(TrackSortOption.TITLE, ascending = false),
        )
        assertEquals("Z", descIndex.letters.first())
        assertEquals("#", descIndex.letters.last())
        assertEquals(0, descIndex.letterToTrackIndex["#"]) // First run in displayed order
        assertEquals(1, descIndex.letterToTrackIndex["C"])
        assertEquals(2, descIndex.letterToTrackIndex["A"])

        val emptyIndex = AlphabetIndexBuilder.buildIndex(
            tracks = emptyList(),
            sortSpec = TrackSortSpec(TrackSortOption.TITLE, ascending = true),
        )
        assertFalse(emptyIndex.isAvailable)
        assertTrue(emptyIndex.letterToTrackIndex.isEmpty())
    }

    @Test
    fun buildIndex_usesArtistOrAlbumFieldRespectively() {
        val t1 = track(1L, title = "Z Song", artist = "Alpha Artist", album = "Middle Album")
        val t2 = track(2L, title = "A Song", artist = "Zed Artist", album = "(First) Album")

        val byArtist = AlphabetIndexBuilder.buildIndex(
            tracks = listOf(t1, t2),
            sortSpec = TrackSortSpec(TrackSortOption.ARTIST, ascending = true),
        )
        assertEquals(0, byArtist.letterToTrackIndex["A"])
        assertEquals(1, byArtist.letterToTrackIndex["Z"])

        val byAlbum = AlphabetIndexBuilder.buildIndex(
            tracks = listOf(t2, t1),
            sortSpec = TrackSortSpec(TrackSortOption.ALBUM, ascending = true),
        )
        assertEquals(0, byAlbum.letterToTrackIndex["F"])
        assertEquals(1, byAlbum.letterToTrackIndex["M"])
    }

    @Test
    fun touchYMapping_andEveryOtherDisplay_preserveFullListAccuracy() {
        val fullLetters = AlphabetIndexBuilder.ASCENDING_LETTERS
        val fullDisplay = AlphabetIndexBuilder.resolveDisplayedSlots(
            fullLetters = fullLetters,
            availableHeightPx = 500f,
            minSlotHeightPx = 14f,
        )
        assertEquals(27, fullDisplay.size)

        val compactDisplay = AlphabetIndexBuilder.resolveDisplayedSlots(
            fullLetters = fullLetters,
            availableHeightPx = 250f,
            minSlotHeightPx = 14f,
        )
        assertEquals(14, compactDisplay.size)
        assertEquals("#", compactDisplay.first().letter)
        assertEquals("B", compactDisplay[1].letter)
        assertEquals("Z", compactDisplay.last().letter)

        // Touching near slot index 1 ("A", fullIndex = 1) still maps to full list index 1
        val stripHeight = 270f
        val mappedA = AlphabetIndexBuilder.touchYToFullLetterIndex(
            touchY = 15f,
            stripHeightPx = stripHeight,
            fullLetterCount = fullLetters.size,
        )
        assertEquals(1, mappedA)
        assertEquals(0, AlphabetIndexBuilder.touchYToFullLetterIndex(-10f, stripHeight, fullLetters.size))
        assertEquals(26, AlphabetIndexBuilder.touchYToFullLetterIndex(999f, stripHeight, fullLetters.size))
    }

    @Test
    fun resolveJump_missingLetterJumpsNext_orFallsBackToLastAvailable() {
        val tracks = listOf(
            track(1L, "Alpha"),
            track(2L, "Delta"),
            track(3L, "Mike"),
        )
        val index = AlphabetIndexBuilder.buildIndex(
            tracks = tracks,
            sortSpec = TrackSortSpec(TrackSortOption.TITLE, ascending = true),
        )
        // '#' (fullIndex 0) missing -> jumps to 'A' (fullIndex 1, trackIndex 0)
        val jumpHash = AlphabetIndexBuilder.resolveJump(0, index)
        assertEquals("A", jumpHash?.letter)
        assertEquals(0, jumpHash?.trackIndex)

        // 'B' (fullIndex 2) missing -> jumps to 'D' (fullIndex 4, trackIndex 1)
        val jumpB = AlphabetIndexBuilder.resolveJump(2, index)
        assertEquals("D", jumpB?.letter)
        assertEquals(4, jumpB?.fullIndex)
        assertEquals(1, jumpB?.trackIndex)

        // 'Z' (fullIndex 26) missing and nothing after -> falls back to 'M' (last available)
        val jumpZ = AlphabetIndexBuilder.resolveJump(26, index)
        assertEquals("M", jumpZ?.letter)
        assertEquals(2, jumpZ?.trackIndex)
    }

    @Test
    fun neighborScaleForDistance_matchesExpectedScaleCurve() {
        assertEquals(2.2f, AlphabetIndexBuilder.neighborScaleForDistance(0), 0.001f)
        assertEquals(1.8f, AlphabetIndexBuilder.neighborScaleForDistance(1), 0.001f)
        assertEquals(1.3f, AlphabetIndexBuilder.neighborScaleForDistance(2), 0.001f)
        assertEquals(1.0f, AlphabetIndexBuilder.neighborScaleForDistance(3), 0.001f)
        assertEquals(1.0f, AlphabetIndexBuilder.neighborScaleForDistance(10), 0.001f)
    }

    @Test
    fun stripAvailability_dependsOnSortAndSearchState() {
        assertTrue(AlphabetIndexBuilder.isAlphabetStripAvailable(TrackSortOption.TITLE, ""))
        assertTrue(AlphabetIndexBuilder.isAlphabetStripAvailable(TrackSortOption.ARTIST, "   "))
        assertTrue(AlphabetIndexBuilder.isAlphabetStripAvailable(TrackSortOption.ALBUM, ""))
        assertFalse(AlphabetIndexBuilder.isAlphabetStripAvailable(TrackSortOption.TITLE, "love"))
        assertFalse(AlphabetIndexBuilder.isAlphabetStripAvailable(TrackSortOption.RECENTLY_ADDED, ""))
        assertFalse(AlphabetIndexBuilder.isAlphabetStripAvailable(TrackSortOption.RECENTLY_PLAYED, ""))
        assertFalse(AlphabetIndexBuilder.isAlphabetStripAvailable(TrackSortOption.MOST_PLAYED, ""))
        assertFalse(AlphabetIndexBuilder.isAlphabetStripAvailable(TrackSortOption.DURATION, ""))
        assertFalse(AlphabetIndexBuilder.isAlphabetStripAvailable(TrackSortOption.FILE_SIZE, ""))
        assertFalse(AlphabetIndexBuilder.isAlphabetStripAvailable(TrackSortOption.TITLE, "", hasTracks = false))
    }
}
