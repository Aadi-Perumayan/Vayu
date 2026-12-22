package com.example.vayu.core.model

import androidx.compose.runtime.Immutable
import com.example.vayu.playback.SessionEndReason
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlin.math.roundToLong

const val MIN_STATS_TRACK_MS: Long = 60_000L
const val MIN_STREAKS_COUNTED_PLAYS: Int = 1
const val MIN_PEAK_HOURS_LISTENED_MS: Long = 10L * 60_000L
const val MIN_SESSIONS_FOR_RANKING: Int = 3
const val FORGOTTEN_MIN_AGE_DAYS: Int = 30
private const val MIN_VALID_ERA_YEAR = 1900
private const val MS_PER_MINUTE = 60_000L
private const val MS_PER_HOUR = 3_600_000L
private const val MS_PER_DAY = 86_400_000L
private const val HOURS_PER_DAY = 24
private const val STREAK_WINDOW_DAYS = 7
private const val SKIP_RATE_LIST_LIMIT = 3
private const val FORGOTTEN_GEMS_LIST_LIMIT = 5
private const val TOP_ROTATION_LIST_LIMIT = 5
private const val TOP_ROTATION_WINDOW_DAYS = 30L
private const val FORGOTTEN_DAYS_THRESHOLD = 60
private const val DAYS_PER_APPROX_MONTH = 30
private const val FORGOTTEN_MONTHS_THRESHOLD = 24
private const val DAYS_PER_YEAR = 365
private const val MINUTES_TWO_HOURS = 120L
private const val MINUTES_PER_HOUR = 60L

interface StatsClock {
    fun nowEpochMs(): Long
    fun currentUtcOffsetMinutes(epochMs: Long = nowEpochMs()): Int
    fun currentYear(epochMs: Long = nowEpochMs()): Int
    fun currentZoneId(): ZoneId = ZoneId.systemDefault()
}

@Singleton
class SystemStatsClock @Inject constructor() : StatsClock {
    override fun nowEpochMs(): Long = System.currentTimeMillis()

    override fun currentUtcOffsetMinutes(epochMs: Long): Int =
        Instant.ofEpochMilli(epochMs)
            .atZone(ZoneId.systemDefault())
            .offset
            .totalSeconds / 60

    override fun currentYear(epochMs: Long): Int =
        Instant.ofEpochMilli(epochMs)
            .atZone(ZoneId.systemDefault())
            .year
}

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
    val dateAddedSec: Long = 0L,
    val isVisible: Boolean = true,
)

fun normalizeDateAddedSecToMs(dateAddedSec: Long): Long? =
    if (dateAddedSec > 0L) dateAddedSec * 1_000L else null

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

@Immutable
data class StatsPlayHistoryRow(
    val trackId: Long?,
    val title: String?,
    val artist: String?,
    val genre: String?,
    val startedAt: Long,
    val utcOffsetMinutes: Int,
    val listenedMs: Long,
    val endReason: SessionEndReason,
    val counted: Boolean,
    val trackAddedAt: Long? = null,
)

@Immutable
data class StreakDayDot(
    val dayKey: Long,
    val weekdayInitial: String,
    val isListeningDay: Boolean,
    val isToday: Boolean,
)

@Immutable
data class ListeningStreaksStats(
    val hasEnoughData: Boolean,
    val currentStreak: Int,
    val bestStreak: Int,
    val totalListeningDays: Int,
    val last7Days: List<StreakDayDot>,
    val listenedDaysInLast7: Int,
)

enum class ListeningHabitBlock(
    val label: String,
) {
    EARLY_BIRD("Early Bird"),
    DAYTIME_LISTENER("Daytime Listener"),
    EVENING_LISTENER("Evening Listener"),
    NIGHT_OWL("Night Owl"),
}

@Immutable
data class PeakListeningHoursStats(
    val hasEnoughData: Boolean,
    val totalListenedMs: Long,
    val hourlyMinutes: List<Double>,
    val maxHourlyMinutes: Double,
    val peakHour: Int,
    val formattedPeakHour: String,
    val axisLabels: List<String>,
    val habitBlock: ListeningHabitBlock,
)

@Immutable
data class SkipRateItem(
    val groupKey: String,
    val trackId: Long?,
    val title: String,
    val artist: String,
    val percentage: Int,
    val sessionCount: Int,
)

@Immutable
data class SkipRateStats(
    val hasEnoughData: Boolean,
    val overallSkipPercentage: Int,
    val skippedSessionCount: Int,
    val totalSessionCount: Int,
    val mostSkipped: List<SkipRateItem>,
    val mostFinished: List<SkipRateItem>,
)

enum class ForgottenAgeUnit {
    DAYS,
    MONTHS,
    YEARS,
}

@Immutable
data class ForgottenAge(
    val unit: ForgottenAgeUnit,
    val count: Int,
)

@Immutable
data class ForgottenGemItem(
    val mediaStoreId: Long,
    val title: String,
    val artist: String,
    val dateAddedMs: Long,
    val age: ForgottenAge,
    val formattedAddedAgo: String,
)

@Immutable
data class ForgottenGemsStats(
    val hasEnoughData: Boolean,
    val totalQualifyingCount: Int,
    val items: List<ForgottenGemItem>,
    val listeningSinceDateFormatted: String,
)

enum class TopRotationMetric {
    PLAYS,
    MINUTES,
}

enum class TopRotationRange {
    ALL_TIME,
    LAST_30_DAYS,
}

@Immutable
data class TopRotationRow(
    val groupKey: String,
    val rank: Int,
    val name: String,
    val subtitle: String?,
    val plays: Int,
    val minutes: Long,
    val totalListenedMs: Long,
    val formattedValue: String,
    val fractionOfTop: Float,
    val trackId: Long? = null,
)

@Immutable
data class TopRotationStats(
    val hasEnoughData: Boolean,
    val metric: TopRotationMetric,
    val range: TopRotationRange,
    val tracks: List<TopRotationRow>,
    val artists: List<TopRotationRow>,
    val genres: List<TopRotationRow>,
)

@Immutable
data class ListeningStatistics(
    val streaks: ListeningStreaksStats,
    val peakHours: PeakListeningHoursStats,
    val skipRate: SkipRateStats,
    val forgottenGems: ForgottenGemsStats? = null,
    val topRotation: TopRotationStats,
)

fun localCalendarDayKey(
    epochMs: Long,
    utcOffsetMinutes: Int,
): Long = Math.floorDiv(epochMs + utcOffsetMinutes.toLong() * MS_PER_MINUTE, MS_PER_DAY)

fun computeListeningStreaks(
    sessions: List<StatsPlayHistoryRow>,
    todayDayKey: Long,
    locale: Locale = Locale.getDefault(),
): ListeningStreaksStats {
    val countedDays = HashSet<Long>()
    var countedPlayCount = 0
    for (session in sessions) {
        if (session.counted) {
            countedPlayCount += 1
            countedDays.add(localCalendarDayKey(session.startedAt, session.utcOffsetMinutes))
        }
    }

    val last7Days = ((todayDayKey - (STREAK_WINDOW_DAYS - 1L))..todayDayKey).map { dayKey ->
        val initial = LocalDate.ofEpochDay(dayKey)
            .dayOfWeek
            .getDisplayName(TextStyle.NARROW_STANDALONE, locale)
        StreakDayDot(
            dayKey = dayKey,
            weekdayInitial = initial,
            isListeningDay = dayKey in countedDays,
            isToday = dayKey == todayDayKey,
        )
    }

    if (countedPlayCount < MIN_STREAKS_COUNTED_PLAYS) {
        return ListeningStreaksStats(
            hasEnoughData = false,
            currentStreak = 0,
            bestStreak = 0,
            totalListeningDays = 0,
            last7Days = last7Days,
            listenedDaysInLast7 = 0,
        )
    }

    val sortedDays = countedDays.sorted()
    var bestStreak = 0
    var run = 0
    var prevDay: Long? = null
    for (day in sortedDays) {
        run = if (prevDay != null && day == prevDay + 1L) run + 1 else 1
        if (run > bestStreak) {
            bestStreak = run
        }
        prevDay = day
    }

    val anchorDay = when {
        todayDayKey in countedDays -> todayDayKey
        (todayDayKey - 1L) in countedDays -> todayDayKey - 1L
        else -> null
    }
    var currentStreak = 0
    if (anchorDay != null) {
        var cursor = anchorDay
        while (cursor in countedDays) {
            currentStreak += 1
            cursor -= 1L
        }
    }

    return ListeningStreaksStats(
        hasEnoughData = true,
        currentStreak = currentStreak,
        bestStreak = bestStreak,
        totalListeningDays = countedDays.size,
        last7Days = last7Days,
        listenedDaysInLast7 = last7Days.count { it.isListeningDay },
    )
}

fun habitBlockForHour(hour: Int): ListeningHabitBlock = when (((hour % HOURS_PER_DAY) + HOURS_PER_DAY) % HOURS_PER_DAY) {
    in 5..10 -> ListeningHabitBlock.EARLY_BIRD
    in 11..16 -> ListeningHabitBlock.DAYTIME_LISTENER
    in 17..21 -> ListeningHabitBlock.EVENING_LISTENER
    else -> ListeningHabitBlock.NIGHT_OWL
}

fun formatHourLabel(
    hour: Int,
    is24Hour: Boolean,
    locale: Locale = Locale.getDefault(),
): String {
    val safeHour = ((hour % HOURS_PER_DAY) + HOURS_PER_DAY) % HOURS_PER_DAY
    val time = LocalTime.of(safeHour, 0)
    return if (is24Hour) {
        DateTimeFormatter.ofPattern("HH:mm", locale).format(time)
    } else {
        DateTimeFormatter.ofPattern("h a", locale).format(time).lowercase(locale)
    }
}

fun computePeakListeningHours(
    sessions: List<StatsPlayHistoryRow>,
    is24Hour: Boolean = false,
    locale: Locale = Locale.getDefault(),
): PeakListeningHoursStats {
    val bucketMinutes = DoubleArray(HOURS_PER_DAY)
    var totalListenedMs = 0L

    for (session in sessions) {
        val listened = session.listenedMs
        if (listened <= 0L) continue
        totalListenedMs += listened

        val localStartMs = session.startedAt + session.utcOffsetMinutes.toLong() * MS_PER_MINUTE
        var cursorMs = Math.floorMod(localStartMs, MS_PER_DAY)
        var remainingMs = listened
        while (remainingMs > 0L) {
            val hour = ((cursorMs / MS_PER_HOUR) % HOURS_PER_DAY).toInt()
            val msIntoHour = cursorMs % MS_PER_HOUR
            val msAvailableInHour = MS_PER_HOUR - msIntoHour
            val chunkMs = minOf(remainingMs, msAvailableInHour)
            bucketMinutes[hour] += chunkMs.toDouble() / MS_PER_MINUTE.toDouble()
            remainingMs -= chunkMs
            cursorMs = (cursorMs + chunkMs) % MS_PER_DAY
        }
    }

    val axisLabels = listOf(0, 6, 12, 18).map { formatHourLabel(it, is24Hour, locale) }
    val hasEnoughData = totalListenedMs >= MIN_PEAK_HOURS_LISTENED_MS

    if (!hasEnoughData) {
        return PeakListeningHoursStats(
            hasEnoughData = false,
            totalListenedMs = totalListenedMs,
            hourlyMinutes = bucketMinutes.toList(),
            maxHourlyMinutes = 0.0,
            peakHour = 0,
            formattedPeakHour = formatHourLabel(0, is24Hour, locale),
            axisLabels = axisLabels,
            habitBlock = ListeningHabitBlock.EARLY_BIRD,
        )
    }

    var peakHour = 0
    var maxHourlyMinutes = bucketMinutes[0]
    for (hour in 1 until HOURS_PER_DAY) {
        if (bucketMinutes[hour] > maxHourlyMinutes) {
            maxHourlyMinutes = bucketMinutes[hour]
            peakHour = hour
        }
    }

    val blockTotals = DoubleArray(ListeningHabitBlock.entries.size)
    for (hour in 0 until HOURS_PER_DAY) {
        blockTotals[habitBlockForHour(hour).ordinal] += bucketMinutes[hour]
    }
    var winningBlock = ListeningHabitBlock.EARLY_BIRD
    var winningMinutes = -1.0
    for (block in ListeningHabitBlock.entries) {
        val total = blockTotals[block.ordinal]
        if (total > winningMinutes) {
            winningMinutes = total
            winningBlock = block
        }
    }

    return PeakListeningHoursStats(
        hasEnoughData = true,
        totalListenedMs = totalListenedMs,
        hourlyMinutes = bucketMinutes.toList(),
        maxHourlyMinutes = maxHourlyMinutes,
        peakHour = peakHour,
        formattedPeakHour = formatHourLabel(peakHour, is24Hour, locale),
        axisLabels = axisLabels,
        habitBlock = winningBlock,
    )
}

private const val UNKNOWN_DISPLAY_TITLE = "Unknown Title"
private const val UNKNOWN_DISPLAY_ARTIST = "Unknown Artist"

internal fun buildTrackGroupKey(session: StatsPlayHistoryRow): String {
    val id = session.trackId
    if (id != null) return "id:$id"
    val normTitle = session.title.orEmpty().trim().lowercase(Locale.ROOT)
    val normArtist = session.artist.orEmpty().trim().lowercase(Locale.ROOT)
    return "meta:$normTitle\u0000$normArtist"
}

internal fun cleanTrackTitle(raw: String?): String =
    raw?.trim()?.takeIf { it.isNotEmpty() } ?: UNKNOWN_DISPLAY_TITLE

internal fun cleanTrackArtist(raw: String?): String =
    raw?.trim()?.takeIf { it.isNotEmpty() } ?: UNKNOWN_DISPLAY_ARTIST

private fun normalizeNonUnknownSnapshotValue(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    val lower = trimmed.lowercase(Locale.ROOT)
    if (lower == "<unknown>" ||
        lower == "unknown" ||
        lower == "unknown artist" ||
        lower == "unknown genre" ||
        (lower.startsWith("<") && lower.endsWith(">") && lower.contains("unknown"))
    ) {
        return null
    }
    return trimmed
}

private data class SkipTrackAccum(
    val groupKey: String,
    val trackId: Long?,
    var title: String,
    var artist: String,
    var latestStartedAt: Long,
    var latestIndex: Int,
    var totalSessions: Int = 0,
    var skippedCount: Int = 0,
    var finishedCount: Int = 0,
)

fun computeSkipRateStats(
    sessions: List<StatsPlayHistoryRow>,
): SkipRateStats {
    if (sessions.isEmpty()) {
        return SkipRateStats(
            hasEnoughData = false,
            overallSkipPercentage = 0,
            skippedSessionCount = 0,
            totalSessionCount = 0,
            mostSkipped = emptyList(),
            mostFinished = emptyList(),
        )
    }

    var skippedTotal = 0
    val groups = HashMap<String, SkipTrackAccum>()

    sessions.forEachIndexed { index, session ->
        if (session.endReason == SessionEndReason.SKIPPED) {
            skippedTotal += 1
        }
        val key = buildTrackGroupKey(session)
        val existing = groups[key]
        if (existing == null) {
            groups[key] = SkipTrackAccum(
                groupKey = key,
                trackId = session.trackId,
                title = cleanTrackTitle(session.title),
                artist = cleanTrackArtist(session.artist),
                latestStartedAt = session.startedAt,
                latestIndex = index,
                totalSessions = 1,
                skippedCount = if (session.endReason == SessionEndReason.SKIPPED) 1 else 0,
                finishedCount = if (session.endReason == SessionEndReason.FINISHED) 1 else 0,
            )
        } else {
            existing.totalSessions += 1
            if (session.endReason == SessionEndReason.SKIPPED) {
                existing.skippedCount += 1
            } else if (session.endReason == SessionEndReason.FINISHED) {
                existing.finishedCount += 1
            }
            if (session.startedAt > existing.latestStartedAt ||
                (session.startedAt == existing.latestStartedAt && index >= existing.latestIndex)
            ) {
                existing.latestStartedAt = session.startedAt
                existing.latestIndex = index
                existing.title = cleanTrackTitle(session.title)
                existing.artist = cleanTrackArtist(session.artist)
            }
        }
    }

    val eligible = groups.values.filter { it.totalSessions >= MIN_SESSIONS_FOR_RANKING }

    fun rankByShare(countSelector: (SkipTrackAccum) -> Int): List<SkipRateItem> =
        eligible
            .filter { countSelector(it) > 0 }
            .sortedWith { a, b ->
                val aCount = countSelector(a).toLong()
                val bCount = countSelector(b).toLong()
                val shareCmp = (bCount * a.totalSessions.toLong()).compareTo(aCount * b.totalSessions.toLong())
                if (shareCmp != 0) return@sortedWith shareCmp
                val sessionCmp = b.totalSessions.compareTo(a.totalSessions)
                if (sessionCmp != 0) return@sortedWith sessionCmp
                val titleCmp = a.title.lowercase(Locale.ROOT).compareTo(b.title.lowercase(Locale.ROOT))
                if (titleCmp != 0) return@sortedWith titleCmp
                val idCmp = (a.trackId ?: Long.MAX_VALUE).compareTo(b.trackId ?: Long.MAX_VALUE)
                if (idCmp != 0) return@sortedWith idCmp
                a.groupKey.compareTo(b.groupKey)
            }
            .take(SKIP_RATE_LIST_LIMIT)
            .map { acc ->
                val count = countSelector(acc)
                val pct = ((count.toDouble() * 100.0) / acc.totalSessions.toDouble())
                    .roundToInt()
                    .coerceIn(0, 100)
                SkipRateItem(
                    groupKey = acc.groupKey,
                    trackId = acc.trackId,
                    title = acc.title,
                    artist = acc.artist,
                    percentage = pct,
                    sessionCount = acc.totalSessions,
                )
            }

    val totalSessionCount = sessions.size
    val overallSkipPct = ((skippedTotal.toDouble() * 100.0) / totalSessionCount.toDouble())
        .roundToInt()
        .coerceIn(0, 100)

    return SkipRateStats(
        hasEnoughData = true,
        overallSkipPercentage = overallSkipPct,
        skippedSessionCount = skippedTotal,
        totalSessionCount = totalSessionCount,
        mostSkipped = rankByShare { it.skippedCount },
        mostFinished = rankByShare { it.finishedCount },
    )
}

fun computeForgottenAge(ageMs: Long): ForgottenAge {
    val ageDays = (ageMs.coerceAtLeast(0L) / MS_PER_DAY).toInt()
    if (ageDays < FORGOTTEN_DAYS_THRESHOLD) {
        return ForgottenAge(unit = ForgottenAgeUnit.DAYS, count = ageDays)
    }
    val months = ageDays / DAYS_PER_APPROX_MONTH
    if (months < FORGOTTEN_MONTHS_THRESHOLD) {
        return ForgottenAge(unit = ForgottenAgeUnit.MONTHS, count = months)
    }
    val years = (ageDays / DAYS_PER_YEAR).coerceAtLeast(2)
    return ForgottenAge(unit = ForgottenAgeUnit.YEARS, count = years)
}

fun formatForgottenAge(
    ageMs: Long,
    locale: Locale = Locale.getDefault(),
): String {
    val age = computeForgottenAge(ageMs)
    val numText = NumberFormat.getIntegerInstance(locale).format(age.count)
    val unitLabel = when (age.unit) {
        ForgottenAgeUnit.DAYS -> if (age.count == 1) "day" else "days"
        ForgottenAgeUnit.MONTHS -> if (age.count == 1) "month" else "months"
        ForgottenAgeUnit.YEARS -> if (age.count == 1) "year" else "years"
    }
    return "Added $numText $unitLabel ago"
}

fun computeForgottenGemsStats(
    tracks: List<StatsTrackRow>,
    sessions: List<StatsPlayHistoryRow>,
    nowEpochMs: Long,
    locale: Locale = Locale.getDefault(),
): ForgottenGemsStats {
    if (sessions.isEmpty()) {
        return ForgottenGemsStats(
            hasEnoughData = false,
            totalQualifyingCount = 0,
            items = emptyList(),
            listeningSinceDateFormatted = "",
        )
    }

    val earliestSession = sessions.minBy { it.startedAt }
    val zoneOffset = ZoneOffset.ofTotalSeconds(earliestSession.utcOffsetMinutes * 60)
    val earliestDate = Instant.ofEpochMilli(earliestSession.startedAt).atZone(zoneOffset).toLocalDate()
    val sinceFormatted = DateTimeFormatter
        .ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(locale)
        .format(earliestDate)

    val playedTrackIds = HashSet<Long>()
    for (session in sessions) {
        val id = session.trackId
        if (session.counted && id != null) {
            playedTrackIds.add(id)
        }
    }

    val minAgeMs = FORGOTTEN_MIN_AGE_DAYS.toLong() * MS_PER_DAY
    val qualifying = buildList {
        for (track in tracks) {
            if (!track.isVisible) continue
            val addedMs = normalizeDateAddedSecToMs(track.dateAddedSec) ?: continue
            val ageMs = nowEpochMs - addedMs
            if (ageMs <= minAgeMs) continue
            if (track.mediaStoreId in playedTrackIds) continue
            add(track to addedMs)
        }
    }.sortedWith(
        compareBy<Pair<StatsTrackRow, Long>> { it.second }
            .thenBy { it.first.mediaStoreId },
    )

    val items = qualifying
        .take(FORGOTTEN_GEMS_LIST_LIMIT)
        .map { (track, addedMs) ->
            val ageMs = nowEpochMs - addedMs
            ForgottenGemItem(
                mediaStoreId = track.mediaStoreId,
                title = track.title,
                artist = track.artist,
                dateAddedMs = addedMs,
                age = computeForgottenAge(ageMs),
                formattedAddedAgo = formatForgottenAge(ageMs, locale),
            )
        }

    return ForgottenGemsStats(
        hasEnoughData = true,
        totalQualifyingCount = qualifying.size,
        items = items,
        listeningSinceDateFormatted = sinceFormatted,
    )
}

fun formatRotationMinutes(
    totalListenedMs: Long,
    locale: Locale = Locale.getDefault(),
): String {
    val intFmt = NumberFormat.getIntegerInstance(locale)
    val totalMinutes = totalListenedMs.coerceAtLeast(0L) / MS_PER_MINUTE
    if (totalMinutes < MINUTES_TWO_HOURS) {
        return "${intFmt.format(totalMinutes)} min"
    }
    val hours = totalMinutes / MINUTES_PER_HOUR
    val remainingMinutes = totalMinutes % MINUTES_PER_HOUR
    return if (remainingMinutes == 0L) {
        "${intFmt.format(hours)} hr"
    } else {
        "${intFmt.format(hours)} hr ${intFmt.format(remainingMinutes)} min"
    }
}

private data class RotationAccum(
    val groupKey: String,
    val idForTieBreak: Long,
    var name: String,
    var subtitle: String?,
    var latestStartedAt: Long,
    var latestIndex: Int,
    var plays: Int = 0,
    var totalListenedMs: Long = 0L,
)

fun computeTopRotationStats(
    sessions: List<StatsPlayHistoryRow>,
    metric: TopRotationMetric,
    range: TopRotationRange,
    nowEpochMs: Long,
    locale: Locale = Locale.getDefault(),
): TopRotationStats {
    if (sessions.isEmpty()) {
        return TopRotationStats(
            hasEnoughData = false,
            metric = metric,
            range = range,
            tracks = emptyList(),
            artists = emptyList(),
            genres = emptyList(),
        )
    }

    val cutoffMs = nowEpochMs - TOP_ROTATION_WINDOW_DAYS * MS_PER_DAY
    val intFmt = NumberFormat.getIntegerInstance(locale)

    val trackGroups = HashMap<String, RotationAccum>()
    val artistGroups = HashMap<String, RotationAccum>()
    val genreGroups = HashMap<String, RotationAccum>()

    fun accumulate(
        map: MutableMap<String, RotationAccum>,
        key: String,
        idForTieBreak: Long,
        name: String,
        subtitle: String?,
        session: StatsPlayHistoryRow,
        index: Int,
    ) {
        val listened = session.listenedMs.coerceAtLeast(0L)
        val countedDelta = if (session.counted) 1 else 0
        val existing = map[key]
        if (existing == null) {
            map[key] = RotationAccum(
                groupKey = key,
                idForTieBreak = idForTieBreak,
                name = name,
                subtitle = subtitle,
                latestStartedAt = session.startedAt,
                latestIndex = index,
                plays = countedDelta,
                totalListenedMs = listened,
            )
        } else {
            existing.plays += countedDelta
            existing.totalListenedMs += listened
            if (session.startedAt > existing.latestStartedAt ||
                (session.startedAt == existing.latestStartedAt && index >= existing.latestIndex)
            ) {
                existing.latestStartedAt = session.startedAt
                existing.latestIndex = index
                existing.name = name
                existing.subtitle = subtitle
            }
        }
    }

    sessions.forEachIndexed { index, session ->
        if (range == TopRotationRange.LAST_30_DAYS && session.startedAt < cutoffMs) {
            return@forEachIndexed
        }

        accumulate(
            map = trackGroups,
            key = buildTrackGroupKey(session),
            idForTieBreak = session.trackId ?: Long.MAX_VALUE,
            name = cleanTrackTitle(session.title),
            subtitle = cleanTrackArtist(session.artist),
            session = session,
            index = index,
        )

        val artistName = normalizeNonUnknownSnapshotValue(session.artist)
        if (artistName != null) {
            accumulate(
                map = artistGroups,
                key = artistName.lowercase(Locale.ROOT),
                idForTieBreak = Long.MAX_VALUE,
                name = artistName,
                subtitle = null,
                session = session,
                index = index,
            )
        }

        val genreName = normalizeNonUnknownSnapshotValue(session.genre)
        if (genreName != null) {
            accumulate(
                map = genreGroups,
                key = genreName.lowercase(Locale.ROOT),
                idForTieBreak = Long.MAX_VALUE,
                name = genreName,
                subtitle = null,
                session = session,
                index = index,
            )
        }
    }

    fun rankGroups(map: Map<String, RotationAccum>): List<TopRotationRow> {
        fun minutesOf(acc: RotationAccum): Long = acc.totalListenedMs / MS_PER_MINUTE
        fun primaryValueOf(acc: RotationAccum): Long = when (metric) {
            TopRotationMetric.PLAYS -> acc.plays.toLong()
            TopRotationMetric.MINUTES -> minutesOf(acc)
        }

        val sorted = map.values
            .filter { primaryValueOf(it) > 0L }
            .sortedWith { a, b ->
                val aPrimary = primaryValueOf(a)
                val bPrimary = primaryValueOf(b)
                val primaryCmp = bPrimary.compareTo(aPrimary)
                if (primaryCmp != 0) return@sortedWith primaryCmp

                val secondaryCmp = when (metric) {
                    TopRotationMetric.PLAYS -> {
                        val minCmp = minutesOf(b).compareTo(minutesOf(a))
                        if (minCmp != 0) minCmp else b.totalListenedMs.compareTo(a.totalListenedMs)
                    }
                    TopRotationMetric.MINUTES -> b.plays.compareTo(a.plays)
                }
                if (secondaryCmp != 0) return@sortedWith secondaryCmp

                val nameCmp = a.name.lowercase(Locale.ROOT).compareTo(b.name.lowercase(Locale.ROOT))
                if (nameCmp != 0) return@sortedWith nameCmp

                val idCmp = a.idForTieBreak.compareTo(b.idForTieBreak)
                if (idCmp != 0) return@sortedWith idCmp

                a.groupKey.compareTo(b.groupKey)
            }
            .take(TOP_ROTATION_LIST_LIMIT)

        val maxPrimary = sorted.firstOrNull()?.let { primaryValueOf(it) } ?: 0L
        return sorted.mapIndexed { idx, acc ->
            val minutes = minutesOf(acc)
            val primary = primaryValueOf(acc)
            val fraction = if (maxPrimary > 0L) {
                (primary.toFloat() / maxPrimary.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            val formatted = when (metric) {
                TopRotationMetric.PLAYS -> {
                    val unit = if (acc.plays == 1) "play" else "plays"
                    "${intFmt.format(acc.plays)} $unit"
                }
                TopRotationMetric.MINUTES -> formatRotationMinutes(acc.totalListenedMs, locale)
            }
            TopRotationRow(
                groupKey = acc.groupKey,
                rank = idx + 1,
                name = acc.name,
                subtitle = acc.subtitle,
                plays = acc.plays,
                minutes = minutes,
                totalListenedMs = acc.totalListenedMs,
                formattedValue = formatted,
                fractionOfTop = fraction,
                trackId = acc.idForTieBreak.takeIf { it != Long.MAX_VALUE && it > 0L },
            )
        }
    }

    return TopRotationStats(
        hasEnoughData = true,
        metric = metric,
        range = range,
        tracks = rankGroups(trackGroups),
        artists = rankGroups(artistGroups),
        genres = rankGroups(genreGroups),
    )
}

fun computeListeningStatistics(
    sessions: List<StatsPlayHistoryRow>,
    nowEpochMs: Long,
    currentUtcOffsetMinutes: Int,
    tracks: List<StatsTrackRow>? = null,
    topRotationMetric: TopRotationMetric = TopRotationMetric.PLAYS,
    topRotationRange: TopRotationRange = TopRotationRange.ALL_TIME,
    is24Hour: Boolean = false,
    locale: Locale = Locale.getDefault(),
): ListeningStatistics {
    val todayDayKey = localCalendarDayKey(nowEpochMs, currentUtcOffsetMinutes)
    return ListeningStatistics(
        streaks = computeListeningStreaks(
            sessions = sessions,
            todayDayKey = todayDayKey,
            locale = locale,
        ),
        peakHours = computePeakListeningHours(
            sessions = sessions,
            is24Hour = is24Hour,
            locale = locale,
        ),
        skipRate = computeSkipRateStats(sessions = sessions),
        forgottenGems = tracks?.let {
            computeForgottenGemsStats(
                tracks = it,
                sessions = sessions,
                nowEpochMs = nowEpochMs,
                locale = locale,
            )
        },
        topRotation = computeTopRotationStats(
            sessions = sessions,
            metric = topRotationMetric,
            range = topRotationRange,
            nowEpochMs = nowEpochMs,
            locale = locale,
        ),
    )
}
