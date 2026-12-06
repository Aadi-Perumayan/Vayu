package com.example.vayu.core.model

import com.example.vayu.data.local.db.VayuDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class LibraryStatisticsTest {

    @Test
    fun formatPlaytime_handlesAllThresholdsPluralsAndRounding() {
        val zero = formatPlaytime(0L, Locale.US)
        assertEquals("0 minutes of non-stop music", zero.headline)
        assertEquals("0 minutes", zero.detailedBreakdown)

        val oneMin = formatPlaytime(60_000L, Locale.US)
        assertEquals("1 minute of non-stop music", oneMin.headline)
        assertEquals("1 minute", oneMin.detailedBreakdown)

        val fortyTwoMins = formatPlaytime(42L * 60_000L, Locale.US)
        assertEquals("42 minutes of non-stop music", fortyTwoMins.headline)
        assertEquals("42 minutes", fortyTwoMins.detailedBreakdown)

        // 1 to under 10 hours -> 1 decimal place
        val oneAndHalfHours = formatPlaytime(90L * 60_000L, Locale.US)
        assertEquals("1.5 hours of non-stop music", oneAndHalfHours.headline)
        assertEquals("1 hour 30 minutes", oneAndHalfHours.detailedBreakdown)

        // 10 to under 24 hours -> rounded to nearest hour
        val thirteenPointSixHours = formatPlaytime((13 * 60L + 36L) * 60_000L, Locale.US)
        assertEquals("14 hours of non-stop music", thirteenPointSixHours.headline)
        assertEquals("13 hours 36 minutes", thirteenPointSixHours.detailedBreakdown)

        // 24 hours to under 10 days -> 1 decimal place
        val fourDaysThreeHoursTwelveMins = formatPlaytime(
            ((4L * 24L + 3L) * 60L + 12L) * 60_000L,
            Locale.US,
        )
        assertEquals("4.1 days of non-stop music", fourDaysThreeHoursTwelveMins.headline)
        assertEquals("4 days 3 hours 12 minutes", fourDaysThreeHoursTwelveMins.detailedBreakdown)

        // 10 days or more -> rounded integer days
        val twelvePointSevenDays = formatPlaytime(
            ((12L * 24L + 17L) * 60L) * 60_000L,
            Locale.US,
        )
        assertEquals("13 days of non-stop music", twelvePointSevenDays.headline)
        assertEquals("12 days 17 hours", twelvePointSevenDays.detailedBreakdown)
    }

    @Test
    fun classifyAudioQuality_handlesAllFormatsMimeTypesCaseAndUnknown() {
        assertEquals(AudioQualityBucket.FLAC, classifyAudioQuality("audio/flac", "song.flac"))
        assertEquals(AudioQualityBucket.FLAC, classifyAudioQuality("AUDIO/X-FLAC", "SONG.FLAC"))
        assertEquals(AudioQualityBucket.FLAC, classifyAudioQuality("", "track.FlAc"))

        assertEquals(AudioQualityBucket.OTHER_LOSSLESS, classifyAudioQuality("audio/wav", "clip.wav"))
        assertEquals(AudioQualityBucket.OTHER_LOSSLESS, classifyAudioQuality("AUDIO/X-WAV", "clip.WAVE"))
        assertEquals(AudioQualityBucket.OTHER_LOSSLESS, classifyAudioQuality("audio/aiff", "master.aif"))
        assertEquals(AudioQualityBucket.OTHER_LOSSLESS, classifyAudioQuality("", "master.AIFF"))
        assertEquals(AudioQualityBucket.OTHER_LOSSLESS, classifyAudioQuality("audio/alac", "lossless.m4a"))
        assertEquals(AudioQualityBucket.OTHER_LOSSLESS, classifyAudioQuality("audio/mp4", "lossless.ALAC"))

        assertEquals(AudioQualityBucket.MP3, classifyAudioQuality("audio/mpeg", "hit.mp3"))
        assertEquals(AudioQualityBucket.MP3, classifyAudioQuality("AUDIO/MP3", "HIT.MP3"))

        assertEquals(AudioQualityBucket.OTHER_LOSSY, classifyAudioQuality("audio/ogg", "song.ogg"))
        assertEquals(AudioQualityBucket.OTHER_LOSSY, classifyAudioQuality("audio/opus", "song.OPUS"))
        assertEquals(AudioQualityBucket.OTHER_LOSSY, classifyAudioQuality("audio/mp4", "song.m4a"))
        assertEquals(AudioQualityBucket.OTHER_LOSSY, classifyAudioQuality("audio/aac", "song.aac"))
        assertEquals(AudioQualityBucket.OTHER_LOSSY, classifyAudioQuality("application/octet-stream", "mystery.xyz"))
    }

    @Test
    fun largestRemainderPercentages_alwaysTotals100WithZerosAndTies() {
        val withZeros = largestRemainderPercentages(listOf(1, 0, 1, 1))
        assertEquals(listOf(34, 0, 33, 33), withZeros)
        assertEquals(100, withZeros.sum())

        val uneven = largestRemainderPercentages(listOf(7, 3, 2))
        assertEquals(100, uneven.sum())
        assertEquals(listOf(58, 25, 17), uneven)

        val allZero = largestRemainderPercentages(listOf(0, 0, 0))
        assertEquals(listOf(0, 0, 0), allZero)
    }

    @Test
    fun bucketMusicalEras_validatesBoundariesAscendingDecadesUnknownAndTopDecade() {
        val currentYear = 2026
        val rows = listOf(
            fakeRow(id = 1, year = 1899), // invalid -> Unknown
            fakeRow(id = 2, year = 1900), // valid boundary -> 1900s
            fakeRow(id = 3, year = 1994), // 1990s
            fakeRow(id = 4, year = 1998), // 1990s
            fakeRow(id = 5, year = 2027), // valid boundary (currentYear + 1) -> 2020s
            fakeRow(id = 6, year = 2028), // invalid -> Unknown
            fakeRow(id = 7, year = 0, bitrateBps = 320_000), // scanned no year -> Unknown
        )

        val stats = bucketMusicalEras(rows, currentYear = currentYear)
        assertFalse(stats.hasUnscannedYear)
        assertEquals(listOf("1900s", "1990s", "2020s", "Unknown"), stats.rows.map { it.label })
        assertEquals(listOf(1, 2, 1, 3), stats.rows.map { it.count })
        assertEquals(100, stats.rows.sumOf { it.percentage })
        assertEquals("1990s", stats.topDecadeLabel)

        // Only Unknown -> topDecadeLabel is null
        val onlyUnknown = bucketMusicalEras(
            listOf(fakeRow(id = 10, year = 0, bitrateBps = 0)),
            currentYear = currentYear,
        )
        assertNull(onlyUnknown.topDecadeLabel)
        assertEquals(listOf("Unknown"), onlyUnknown.rows.map { it.label })

        // Unscanned track (bitrateBps == null && year <= 0) sets flag and is excluded
        val withUnscanned = bucketMusicalEras(
            listOf(fakeRow(id = 11, year = 0, bitrateBps = null)),
            currentYear = currentYear,
        )
        assertTrue(withUnscanned.hasUnscannedYear)
        assertTrue(withUnscanned.rows.isEmpty())
    }

    @Test
    fun lengthExtremes_respectsThresholdTiesAndFormatting() {
        assertEquals("0:42", formatStatsDuration(42_000L))
        assertEquals("3:05", formatStatsDuration(185_000L))
        assertEquals("1:02:03", formatStatsDuration(3_723_000L))

        val underThresholdOnly = listOf(
            fakeRow(id = 1, title = "Intro", durationMs = 59_999L),
            fakeRow(id = 2, title = "Outro", durationMs = 30_000L),
        )
        val noneQualify = computeLengthExtremes(underThresholdOnly)
        assertEquals(1L, noneQualify.longest?.mediaStoreId)
        assertNull(noneQualify.shortest)
        assertNull(noneQualify.averageDurationFormatted)

        // Ties broken by lowest id; exactly at 60_000 qualifies
        val mixed = listOf(
            fakeRow(id = 50, title = "Exact B", durationMs = MIN_STATS_TRACK_MS),
            fakeRow(id = 10, title = "Exact A", durationMs = MIN_STATS_TRACK_MS),
            fakeRow(id = 20, title = "Short", durationMs = 59_999L),
            fakeRow(id = 40, title = "Long B", durationMs = 300_000L),
            fakeRow(id = 5, title = "Long A", durationMs = 300_000L),
        )
        val result = computeLengthExtremes(mixed)
        assertEquals(5L, result.longest?.mediaStoreId)
        assertEquals("5:00", result.longest?.formattedDuration)
        assertEquals(10L, result.shortest?.mediaStoreId)
        assertEquals("1:00", result.shortest?.formattedDuration)
        // Average over 60s, 60s, 300s, 300s = 180s = 3:00
        assertEquals("3:00", result.averageDurationFormatted)
    }

    @Test
    fun storageHeavyweights_handlesTiesUnknownSizesFewerThanThreeAndArtistGrouping() {
        val tracks = listOf(
            fakeRow(id = 1, artist = "Artist B", albumArtist = null, albumId = 100L, album = "Album B", sizeBytes = 200L),
            fakeRow(id = 2, artist = "Artist A", albumArtist = null, albumId = 200L, album = "Album A", sizeBytes = 200L),
            fakeRow(id = 3, artist = "artist a", albumArtist = "Artist A", albumId = 0L, album = "Single", sizeBytes = 100L),
            fakeRow(id = 4, artist = "Unknown Size", albumArtist = null, albumId = 300L, album = "Missing", sizeBytes = 0L),
        )
        val stats = computeStorageHeavyweights(tracks)
        assertTrue(stats.hasUnknownSize)
        assertEquals(500L, stats.totalKnownSizeBytes)
        // Fewer than 3 artists (2 known-size artists)
        assertEquals(2, stats.topArtists.size)
        assertEquals("Artist A", stats.topArtists[0].name)
        assertEquals(300L, stats.topArtists[0].totalSizeBytes)
        assertEquals(60, stats.topArtists[0].sharePercentage)
        assertEquals("Artist B", stats.topArtists[1].name)

        // Tie on size (200 vs 200) -> alphabetical tiebreak ("Album A" before "Album B")
        assertEquals(3, stats.topAlbums.size)
        assertEquals("Album A", stats.topAlbums[0].title)
        assertEquals("Album B", stats.topAlbums[1].title)
        assertEquals("Single", stats.topAlbums[2].title)

        // Artist grouping count across all 4 tracks (case-insensitive + albumArtist)
        assertEquals(3, countDistinctArtists(tracks))
    }

    @Test
    fun computeLibraryStatistics_handlesEmptyLibraryAndMigrationVersion() {
        val empty = computeLibraryStatistics(emptyList(), currentYear = 2026, locale = Locale.US)
        assertTrue(empty.isEmpty)
        assertEquals(0, empty.trackCount)
        assertEquals(0, empty.artistCount)
        assertNull(empty.audioQuality.averageBitrateKbps)
        assertTrue(empty.audioQuality.segments.isEmpty())
        assertTrue(empty.musicalEras.rows.isEmpty())
        assertNull(empty.lengthExtremes.longest)
        assertTrue(empty.storageHeavyweights.topArtists.isEmpty())

        assertEquals(7, VayuDatabase.MIGRATION_7_8.startVersion)
        assertEquals(8, VayuDatabase.MIGRATION_7_8.endVersion)
    }

    private fun fakeRow(
        id: Long,
        title: String = "Track $id",
        artist: String = "Artist $id",
        albumId: Long = id,
        album: String = "Album $id",
        albumArtist: String? = null,
        year: Int = 2020,
        durationMs: Long = 180_000L,
        sizeBytes: Long = 1_000_000L,
        bitrateBps: Int? = 320_000,
        mimeType: String = "audio/flac",
        format: String = "FLAC",
        displayName: String = "track_$id.flac",
    ): StatsTrackRow = StatsTrackRow(
        mediaStoreId = id,
        title = title,
        artist = artist,
        albumId = albumId,
        album = album,
        albumArtist = albumArtist,
        year = year,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        bitrateBps = bitrateBps,
        mimeType = mimeType,
        format = format,
        displayName = displayName,
    )
}
