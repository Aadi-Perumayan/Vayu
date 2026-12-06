package com.example.vayu.core.model

import androidx.compose.runtime.Immutable
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

const val MIN_STATS_TRACK_MS: Long = 60_000L
private const val MIN_VALID_ERA_YEAR = 1900

@Immutable
data class StatsTrackRow(
    val mediaStoreId: Long,
    val title: String,
    val artist: String,
    val albumId: Long,
    val album: String,
    val albumArtist: String?,
    val year: Int,
    val durationMs: Long,
    val sizeBytes: Long,
    val bitrateBps: Int?,
    val mimeType: String,
    val format: String,
    val displayName: String,
)

enum class AudioQualityBucket(val label: String) {
    FLAC("FLAC"),
    OTHER_LOSSLESS("Other lossless"),
    MP3("MP3"),
    OTHER_LOSSY("Other lossy"),
}

@Immutable
data class PlaytimeSummary(
    val headline: String,
    val detailedBreakdown: String,
)

@Immutable
data class AudioQualitySegment(
    val bucket: AudioQualityBucket,
    val count: Int,
    val percentage: Int,
)

@Immutable
data class AudioQualityStats(
    val segments: List<AudioQualitySegment>,
    val losslessPercentage: Int,
    val averageBitrateKbps: Int?,
    val hasUnscannedBitrate: Boolean,
)

@Immutable
data class EraBucket(
    val decadeStart: Int?, // null represents Unknown
    val label: String,
    val count: Int,
    val percentage: Int,
)

@Immutable
data class MusicalErasStats(
    val rows: List<EraBucket>,
    val maxCount: Int,
    val topDecadeLabel: String?,
    val hasUnscannedYear: Boolean,
)

@Immutable
data class TrackLengthItem(
    val mediaStoreId: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val formattedDuration: String,
)

@Immutable
data class LengthExtremesStats(
    val longest: TrackLengthItem?,
    val shortest: TrackLengthItem?,
    val averageDurationFormatted: String?,
)

@Immutable
data class StorageArtistItem(
    val name: String,
    val totalSizeBytes: Long,
    val sharePercentage: Int,
)

@Immutable
data class StorageAlbumItem(
    val albumKey: String,
    val title: String,
    val artist: String,
    val totalSizeBytes: Long,
    val sharePercentage: Int,
)

@Immutable
data class StorageHeavyweightsStats(
    val totalKnownSizeBytes: Long,
    val topArtists: List<StorageArtistItem>,
    val topAlbums: List<StorageAlbumItem>,
    val hasUnknownSize: Boolean,
)

@Immutable
data class LibraryStatistics(
    val isEmpty: Boolean,
    val trackCount: Int,
    val artistCount: Int,
    val totalDurationMs: Long,
    val playtime: PlaytimeSummary,
    val audioQuality: AudioQualityStats,
    val musicalEras: MusicalErasStats,
    val lengthExtremes: LengthExtremesStats,
    val storageHeavyweights: StorageHeavyweightsStats,
)

fun artistGroupingName(artist: String, albumArtist: String?): String {
    val trimmedAlbumArtist = albumArtist?.trim().orEmpty()
    if (trimmedAlbumArtist.isNotEmpty()) return trimmedAlbumArtist
    return artist.trim()
}

fun artistGroupingKey(artist: String, albumArtist: String?): String =
    artistGroupingName(artist, albumArtist).lowercase(Locale.ROOT)

fun countDistinctArtists(tracks: List<StatsTrackRow>): Int {
    if (tracks.isEmpty()) return 0
    val keys = HashSet<String>(tracks.size)
    for (track in tracks) {
        val key = artistGroupingKey(track.artist, track.albumArtist)
        if (key.isNotEmpty()) {
            keys.add(key)
        }
    }
    return keys.size
}

fun formatPlaytime(
    totalDurationMs: Long,
    locale: Locale = Locale.getDefault(),
): PlaytimeSummary {
    val safeMs = totalDurationMs.coerceAtLeast(0L)
    val intFmt = NumberFormat.getIntegerInstance(locale)
    val decFmt = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 1
        maximumFractionDigits = 1
    }

    val oneHourMs = 3_600_000L
    val tenHoursMs = 10L * oneHourMs
    val oneDayMs = 86_400_000L
    val tenDaysMs = 10L * oneDayMs

    val headline = when {
        safeMs < oneHourMs -> {
            val mins = (safeMs / 60_000L).toInt()
            val unit = if (mins == 1) "minute" else "minutes"
            "${intFmt.format(mins)} $unit of non-stop music"
        }
        safeMs < oneDayMs -> {
            if (safeMs < tenHoursMs) {
                val tenths = ((safeMs * 10.0) / oneHourMs.toDouble()).roundToLong()
                if (tenths >= 100L) {
                    "${intFmt.format(10)} hours of non-stop music"
                } else {
                    val value = tenths / 10.0
                    val unit = if (tenths == 10L) "hour" else "hours"
                    "${decFmt.format(value)} $unit of non-stop music"
                }
            } else {
                val roundedHours = (safeMs.toDouble() / oneHourMs.toDouble()).roundToLong()
                val unit = if (roundedHours == 1L) "hour" else "hours"
                "${intFmt.format(roundedHours)} $unit of non-stop music"
            }
        }
        else -> {
            if (safeMs < tenDaysMs) {
                val tenths = ((safeMs * 10.0) / oneDayMs.toDouble()).roundToLong()
                if (tenths >= 100L) {
                    "${intFmt.format(10)} days of non-stop music"
                } else {
                    val value = tenths / 10.0
                    val unit = if (tenths == 10L) "day" else "days"
                    "${decFmt.format(value)} $unit of non-stop music"
                }
            } else {
                val roundedDays = (safeMs.toDouble() / oneDayMs.toDouble()).roundToLong()
                val unit = if (roundedDays == 1L) "day" else "days"
                "${intFmt.format(roundedDays)} $unit of non-stop music"
            }
        }
    }

    val totalMinutes = safeMs / 60_000L
    val days = totalMinutes / (24L * 60L)
    val hours = (totalMinutes % (24L * 60L)) / 60L
    val minutes = totalMinutes % 60L

    val parts = buildList {
        if (days > 0L) {
            add("${intFmt.format(days)} ${if (days == 1L) "day" else "days"}")
        }
        if (hours > 0L) {
            add("${intFmt.format(hours)} ${if (hours == 1L) "hour" else "hours"}")
        }
        if (minutes > 0L || isEmpty()) {
            add("${intFmt.format(minutes)} ${if (minutes == 1L) "minute" else "minutes"}")
        }
    }

    return PlaytimeSummary(
        headline = headline,
        detailedBreakdown = parts.joinToString(" "),
    )
}

fun classifyAudioQuality(
    mimeType: String?,
    displayName: String?,
    format: String? = null,
): AudioQualityBucket {
    val ext = displayName
        ?.substringAfterLast('.', missingDelimiterValue = "")
        ?.trim()
        ?.lowercase(Locale.ROOT)
        .orEmpty()
    val mime = mimeType?.trim()?.lowercase(Locale.ROOT).orEmpty()
    val fmt = format?.trim()?.lowercase(Locale.ROOT).orEmpty()

    return when {
        ext == "flac" ||
            mime == "audio/flac" ||
            mime == "audio/x-flac" ||
            mime == "application/x-flac" ||
            fmt == "flac" -> AudioQualityBucket.FLAC

        ext == "wav" ||
            ext == "wave" ||
            mime == "audio/wav" ||
            mime == "audio/x-wav" ||
            mime == "audio/vnd.wave" ||
            fmt == "wav" ||
            ext == "aiff" ||
            ext == "aif" ||
            ext == "aifc" ||
            mime == "audio/aiff" ||
            mime == "audio/x-aiff" ||
            ext == "alac" ||
            mime.contains("alac") -> AudioQualityBucket.OTHER_LOSSLESS

        ext == "mp3" ||
            mime == "audio/mpeg" ||
            mime == "audio/mp3" ||
            fmt == "mp3" -> AudioQualityBucket.MP3

        else -> AudioQualityBucket.OTHER_LOSSY
    }
}

fun largestRemainderPercentages(counts: List<Int>): List<Int> {
    if (counts.isEmpty()) return emptyList()
    val safeCounts = counts.map { it.coerceAtLeast(0) }
    val total = safeCounts.sum()
    if (total <= 0) return List(counts.size) { 0 }

    val floors = IntArray(safeCounts.size)
    val remainders = DoubleArray(safeCounts.size)
    var floorSum = 0
    for (i in safeCounts.indices) {
        val exact = safeCounts[i].toDouble() * 100.0 / total.toDouble()
        val floorVal = kotlin.math.floor(exact).toInt()
        floors[i] = floorVal
        remainders[i] = exact - floorVal
        floorSum += floorVal
    }

    val remaining = (100 - floorSum).coerceAtLeast(0)
    if (remaining > 0) {
        val order = safeCounts.indices
            .filter { safeCounts[it] > 0 }
            .sortedWith(
                compareByDescending<Int> { remainders[it] }
                    .thenBy { it },
            )
        for (i in 0 until minOf(remaining, order.size)) {
            floors[order[i]] += 1
        }
    }

    return floors.toList()
}

fun computeAudioQualityStats(tracks: List<StatsTrackRow>): AudioQualityStats {
    if (tracks.isEmpty()) {
        return AudioQualityStats(
            segments = emptyList(),
            losslessPercentage = 0,
            averageBitrateKbps = null,
            hasUnscannedBitrate = false,
        )
    }

    val bucketOrder = AudioQualityBucket.entries
    val counts = IntArray(bucketOrder.size)
    var knownBitrateSum = 0L
    var knownBitrateCount = 0
    var hasUnscannedBitrate = false

    for (track in tracks) {
        val bucket = classifyAudioQuality(
            mimeType = track.mimeType,
            displayName = track.displayName,
            format = track.format,
        )
        counts[bucket.ordinal] += 1

        val bitrate = track.bitrateBps
        if (bitrate == null) {
            hasUnscannedBitrate = true
        } else if (bitrate > 0) {
            knownBitrateSum += bitrate.toLong()
            knownBitrateCount += 1
        }
    }

    val percentages = largestRemainderPercentages(counts.toList())
    val segments = buildList {
        for (i in bucketOrder.indices) {
            if (counts[i] > 0) {
                add(
                    AudioQualitySegment(
                        bucket = bucketOrder[i],
                        count = counts[i],
                        percentage = percentages[i],
                    ),
                )
            }
        }
    }

    val losslessPct = segments
        .filter { it.bucket == AudioQualityBucket.FLAC || it.bucket == AudioQualityBucket.OTHER_LOSSLESS }
        .sumOf { it.percentage }

    val avgBitrateKbps = if (knownBitrateCount > 0) {
        ((knownBitrateSum.toDouble() / knownBitrateCount.toDouble()) / 1000.0).roundToInt()
    } else {
        null
    }

    return AudioQualityStats(
        segments = segments,
        losslessPercentage = losslessPct,
        averageBitrateKbps = avgBitrateKbps,
        hasUnscannedBitrate = hasUnscannedBitrate,
    )
}

fun bucketMusicalEras(
    tracks: List<StatsTrackRow>,
    currentYear: Int,
): MusicalErasStats {
    if (tracks.isEmpty()) {
        return MusicalErasStats(
            rows = emptyList(),
            maxCount = 0,
            topDecadeLabel = null,
            hasUnscannedYear = false,
        )
    }

    val maxValidYear = currentYear + 1
    val decadeCounts = sortedMapOf<Int, Int>()
    var unknownCount = 0
    var hasUnscannedYear = false

    for (track in tracks) {
        if (track.bitrateBps == null && track.year <= 0) {
            hasUnscannedYear = true
            continue
        }
        val year = track.year
        if (year in MIN_VALID_ERA_YEAR..maxValidYear) {
            val decade = (year / 10) * 10
            decadeCounts[decade] = (decadeCounts[decade] ?: 0) + 1
        } else {
            unknownCount += 1
        }
    }

    val rawKeys = mutableListOf<Int?>()
    val rawCounts = mutableListOf<Int>()
    for ((decade, count) in decadeCounts) {
        rawKeys.add(decade)
        rawCounts.add(count)
    }
    if (unknownCount > 0) {
        rawKeys.add(null)
        rawCounts.add(unknownCount)
    }

    val percentages = largestRemainderPercentages(rawCounts)
    val rows = rawKeys.mapIndexed { idx, decade ->
        EraBucket(
            decadeStart = decade,
            label = if (decade != null) "${decade}s" else "Unknown",
            count = rawCounts[idx],
            percentage = percentages[idx],
        )
    }

    val maxCount = rows.maxOfOrNull { it.count } ?: 0
    val topDecadeLabel = rows
        .filter { it.decadeStart != null }
        .maxByOrNull { it.count }
        ?.label

    return MusicalErasStats(
        rows = rows,
        maxCount = maxCount,
        topDecadeLabel = topDecadeLabel,
        hasUnscannedYear = hasUnscannedYear,
    )
}

fun formatStatsDuration(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun computeLengthExtremes(tracks: List<StatsTrackRow>): LengthExtremesStats {
    if (tracks.isEmpty()) {
        return LengthExtremesStats(
            longest = null,
            shortest = null,
            averageDurationFormatted = null,
        )
    }

    val longestRow = tracks.maxWithOrNull(
        compareBy<StatsTrackRow> { it.durationMs.coerceAtLeast(0L) }
            .thenByDescending { it.mediaStoreId },
    )
    val longestItem = longestRow?.let {
        TrackLengthItem(
            mediaStoreId = it.mediaStoreId,
            title = it.title,
            artist = it.artist,
            durationMs = it.durationMs.coerceAtLeast(0L),
            formattedDuration = formatStatsDuration(it.durationMs),
        )
    }

    val qualifying = tracks.filter { it.durationMs >= MIN_STATS_TRACK_MS }
    val shortestRow = qualifying.minWithOrNull(
        compareBy<StatsTrackRow> { it.durationMs }
            .thenBy { it.mediaStoreId },
    )
    val shortestItem = shortestRow?.let {
        TrackLengthItem(
            mediaStoreId = it.mediaStoreId,
            title = it.title,
            artist = it.artist,
            durationMs = it.durationMs,
            formattedDuration = formatStatsDuration(it.durationMs),
        )
    }

    val averageFormatted = if (qualifying.isNotEmpty()) {
        val avgMs = (qualifying.sumOf { it.durationMs }.toDouble() / qualifying.size.toDouble()).roundToLong()
        formatStatsDuration(avgMs)
    } else {
        null
    }

    return LengthExtremesStats(
        longest = longestItem,
        shortest = shortestItem,
        averageDurationFormatted = averageFormatted,
    )
}

fun computeStorageHeavyweights(tracks: List<StatsTrackRow>): StorageHeavyweightsStats {
    if (tracks.isEmpty()) {
        return StorageHeavyweightsStats(
            totalKnownSizeBytes = 0L,
            topArtists = emptyList(),
            topAlbums = emptyList(),
            hasUnknownSize = false,
        )
    }

    var totalKnownSizeBytes = 0L
    var hasUnknownSize = false

    class ArtistAccum(var displayName: String, var sizeBytes: Long)
    class AlbumAccum(val key: String, val title: String, val artist: String, var sizeBytes: Long)

    val artistMap = HashMap<String, ArtistAccum>()
    val albumMap = HashMap<String, AlbumAccum>()

    for (track in tracks) {
        if (track.sizeBytes <= 0L) {
            hasUnknownSize = true
            continue
        }
        val size = track.sizeBytes
        totalKnownSizeBytes += size

        val artistDisplay = artistGroupingName(track.artist, track.albumArtist)
        val artistKey = artistDisplay.lowercase(Locale.ROOT)
        if (artistKey.isNotEmpty()) {
            val existingArtist = artistMap[artistKey]
            if (existingArtist == null) {
                artistMap[artistKey] = ArtistAccum(artistDisplay, size)
            } else {
                existingArtist.sizeBytes += size
            }
        }

        val albumKey = if (track.albumId > 0L) {
            "id_${track.albumId}"
        } else {
            "name_${track.album.trim().lowercase(Locale.ROOT)}_$artistKey"
        }
        val existingAlbum = albumMap[albumKey]
        if (existingAlbum == null) {
            albumMap[albumKey] = AlbumAccum(
                key = albumKey,
                title = track.album,
                artist = artistDisplay,
                sizeBytes = size,
            )
        } else {
            existingAlbum.sizeBytes += size
        }
    }

    val topArtists = artistMap.values
        .sortedWith(
            compareByDescending<ArtistAccum> { it.sizeBytes }
                .thenBy { it.displayName.lowercase(Locale.ROOT) },
        )
        .take(3)
        .map { acc ->
            StorageArtistItem(
                name = acc.displayName,
                totalSizeBytes = acc.sizeBytes,
                sharePercentage = computeSharePercentage(acc.sizeBytes, totalKnownSizeBytes),
            )
        }

    val topAlbums = albumMap.values
        .sortedWith(
            compareByDescending<AlbumAccum> { it.sizeBytes }
                .thenBy { it.title.lowercase(Locale.ROOT) }
                .thenBy { it.key },
        )
        .take(3)
        .map { acc ->
            StorageAlbumItem(
                albumKey = acc.key,
                title = acc.title,
                artist = acc.artist,
                totalSizeBytes = acc.sizeBytes,
                sharePercentage = computeSharePercentage(acc.sizeBytes, totalKnownSizeBytes),
            )
        }

    return StorageHeavyweightsStats(
        totalKnownSizeBytes = totalKnownSizeBytes,
        topArtists = topArtists,
        topAlbums = topAlbums,
        hasUnknownSize = hasUnknownSize,
    )
}

private fun computeSharePercentage(part: Long, total: Long): Int {
    if (part <= 0L || total <= 0L) return 0
    return ((part.toDouble() * 100.0) / total.toDouble()).roundToInt().coerceIn(0, 100)
}

fun computeLibraryStatistics(
    tracks: List<StatsTrackRow>,
    currentYear: Int,
    locale: Locale = Locale.getDefault(),
): LibraryStatistics {
    if (tracks.isEmpty()) {
        return LibraryStatistics(
            isEmpty = true,
            trackCount = 0,
            artistCount = 0,
            totalDurationMs = 0L,
            playtime = formatPlaytime(0L, locale),
            audioQuality = computeAudioQualityStats(emptyList()),
            musicalEras = bucketMusicalEras(emptyList(), currentYear),
            lengthExtremes = computeLengthExtremes(emptyList()),
            storageHeavyweights = computeStorageHeavyweights(emptyList()),
        )
    }

    val totalDurationMs = tracks.sumOf { it.durationMs.coerceAtLeast(0L) }
    return LibraryStatistics(
        isEmpty = false,
        trackCount = tracks.size,
        artistCount = countDistinctArtists(tracks),
        totalDurationMs = totalDurationMs,
        playtime = formatPlaytime(totalDurationMs, locale),
        audioQuality = computeAudioQualityStats(tracks),
        musicalEras = bucketMusicalEras(tracks, currentYear),
        lengthExtremes = computeLengthExtremes(tracks),
        storageHeavyweights = computeStorageHeavyweights(tracks),
    )
}
