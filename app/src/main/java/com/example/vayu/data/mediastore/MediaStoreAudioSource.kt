package com.example.vayu.data.mediastore

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LibraryScopeFilter
import com.example.vayu.data.local.db.TrackEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class MediaStoreScanResult(
    val tracks: List<TrackEntity>,
    val skippedUnsupportedCount: Int,
)

@Singleton
class MediaStoreAudioSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    suspend fun queryAllAudio(
        scopeConfig: LibraryScopeConfig = LibraryScopeConfig(),
    ): MediaStoreScanResult = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<TrackEntity>()
        var skippedUnsupported = 0

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ARTIST_ID,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.ALBUM_ARTIST,
            MediaStore.Audio.Media.GENRE,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.BITRATE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.IS_RINGTONE,
            MediaStore.Audio.Media.IS_ALARM,
            MediaStore.Audio.Media.IS_NOTIFICATION,
            MediaStore.Audio.Media.IS_RECORDING,
        )

        val selection = "${MediaStore.Audio.Media.DURATION} > 0 AND " +
            "${MediaStore.Audio.Media.IS_PODCAST} = 0"

        var skippedExcludedFolder = 0

        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            "${MediaStore.Audio.Media._ID} ASC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val artistIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val albumArtistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ARTIST)
            val genreCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.GENRE)
            val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val bitrateCol = cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val displayNameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val relativePathCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val dateModifiedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val isRingtoneCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_RINGTONE)
            val isAlarmCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_ALARM)
            val isNotificationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_NOTIFICATION)
            val isRecordingCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_RECORDING)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val mimeType = cursor.getString(mimeCol).orEmpty()
                val displayName = cursor.getString(displayNameCol).orEmpty()
                val format = AudioFormat.fromMediaStore(mimeType, displayName)
                if (format == null) {
                    skippedUnsupported++
                    continue
                }

                val relativePath = cursor.getString(relativePathCol).orEmpty()
                val isRingtone = cursor.getInt(isRingtoneCol) != 0
                val isAlarm = cursor.getInt(isAlarmCol) != 0
                val isNotification = cursor.getInt(isNotificationCol) != 0
                val isRecording = cursor.getInt(isRecordingCol) != 0

                if (!NonMusicAudioFilter.shouldIncludeAudioTrack(
                        relativePath = relativePath,
                        displayName = displayName,
                        isRingtone = isRingtone,
                        isNotification = isNotification,
                        isAlarm = isAlarm,
                        isPodcast = false,
                        isRecording = isRecording,
                        disabledExclusions = scopeConfig.disabledDefaultExclusions,
                    )
                ) {
                    skippedExcludedFolder++
                    continue
                }

                val rawTitle = cursor.getString(titleCol)?.trim().orEmpty()
                val rawArtist = cursor.getString(artistCol)?.trim().orEmpty()
                val rawAlbum = cursor.getString(albumCol)?.trim().orEmpty()
                val rawAlbumArtist = cursor.getString(albumArtistCol)?.trim()?.takeIf {
                    it.isNotEmpty() && !it.equals(UNKNOWN_TOKEN, ignoreCase = true)
                }
                val rawGenre = cursor.getString(genreCol)?.trim()?.takeIf {
                    it.isNotEmpty() && !it.equals(UNKNOWN_TOKEN, ignoreCase = true)
                }

                val fileStem = displayName.substringBeforeLast('.', missingDelimiterValue = displayName).trim()
                val cleanTitle = rawTitle.takeIf { it.isNotEmpty() }
                    ?: fileStem.takeIf { it.isNotEmpty() }
                    ?: UNKNOWN_TITLE
                val artistMissing = rawArtist.isEmpty() || rawArtist.equals(UNKNOWN_TOKEN, ignoreCase = true)
                val albumMissing = rawAlbum.isEmpty() || rawAlbum.equals(UNKNOWN_TOKEN, ignoreCase = true)
                val titleSuspicious = rawTitle.isEmpty() || rawTitle.equals(fileStem, ignoreCase = true)

                val rawTrack = cursor.getInt(trackCol)
                val normalizedTrack = normalizeMediaStoreTrackNumber(rawTrack)

                val needsTagFallback = format == AudioFormat.FLAC ||
                    artistMissing ||
                    albumMissing ||
                    titleSuspicious

                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id,
                )
                val msYear = cursor.getInt(yearCol).coerceAtLeast(0)
                val msSize = cursor.getLong(sizeCol).coerceAtLeast(0L)
                val msBitrate = if (bitrateCol >= 0) cursor.getInt(bitrateCol).coerceAtLeast(0) else 0
                val fallback = if (msYear <= 0 || msSize <= 0L || msBitrate <= 0) {
                    readFallbackStatsMetadata(
                        contentUri = contentUri,
                        needYear = msYear <= 0,
                        needSize = msSize <= 0L,
                        needBitrate = msBitrate <= 0,
                    )
                } else {
                    null
                }
                val finalYear = if (msYear > 0) msYear else (fallback?.year ?: 0)
                val finalSize = if (msSize > 0L) msSize else (fallback?.sizeBytes ?: 0L)
                val finalBitrate = if (msBitrate > 0) msBitrate else (fallback?.bitrateBps ?: 0)

                val normalizedPath = LibraryScopeFilter.normalizePath(relativePath)
                val isVisible = LibraryScopeFilter.isScopeIncluded(relativePath, scopeConfig)

                tracks += TrackEntity(
                    mediaStoreId = id,
                    contentUri = contentUri.toString(),
                    title = cleanTitle,
                    artist = if (artistMissing) UNKNOWN_ARTIST else rawArtist,
                    artistId = cursor.getLong(artistIdCol),
                    album = if (albumMissing) UNKNOWN_ALBUM else rawAlbum,
                    albumId = cursor.getLong(albumIdCol),
                    albumArtist = rawAlbumArtist,
                    genre = rawGenre,
                    trackNumber = normalizedTrack,
                    year = finalYear,
                    durationMs = cursor.getLong(durationCol).coerceAtLeast(0L),
                    sizeBytes = finalSize,
                    mimeType = mimeType,
                    format = format.name,
                    displayName = displayName,
                    relativePath = relativePath,
                    normalizedPath = normalizedPath,
                    isVisible = isVisible,
                    dateAddedSec = cursor.getLong(dateAddedCol).coerceAtLeast(0L),
                    dateModifiedSec = cursor.getLong(dateModifiedCol).coerceAtLeast(0L),
                    isTagFallbackChecked = !needsTagFallback,
                    bitrateBps = finalBitrate,
                )
            }
        }

        if (com.example.vayu.BuildConfig.DEBUG) {
            android.util.Log.d(
                "MediaStoreAudioSource",
                "Scan complete. Indexed: ${tracks.size}, Skipped non-music folder: $skippedExcludedFolder, Skipped unsupported format: $skippedUnsupported",
            )
        }

        MediaStoreScanResult(
            tracks = tracks,
            skippedUnsupportedCount = skippedUnsupported,
        )
    }

    suspend fun queryFolderStats(
        disabledDefaultExclusions: Set<String> = emptySet(),
    ): Map<String, Int> = withContext(Dispatchers.IO) {
        val counts = linkedMapOf<String, Int>()
        val projection = arrayOf(
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.IS_RINGTONE,
            MediaStore.Audio.Media.IS_ALARM,
            MediaStore.Audio.Media.IS_NOTIFICATION,
            MediaStore.Audio.Media.IS_RECORDING,
        )
        val selection = "${MediaStore.Audio.Media.DURATION} > 0 AND " +
            "${MediaStore.Audio.Media.IS_PODCAST} = 0"

        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            null,
        )?.use { cursor ->
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val displayNameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val relativePathCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            val isRingtoneCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_RINGTONE)
            val isAlarmCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_ALARM)
            val isNotificationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_NOTIFICATION)
            val isRecordingCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_RECORDING)

            while (cursor.moveToNext()) {
                val mimeType = cursor.getString(mimeCol).orEmpty()
                val displayName = cursor.getString(displayNameCol).orEmpty()
                if (AudioFormat.fromMediaStore(mimeType, displayName) == null) continue

                val relativePath = cursor.getString(relativePathCol).orEmpty()
                val isRingtone = cursor.getInt(isRingtoneCol) != 0
                val isAlarm = cursor.getInt(isAlarmCol) != 0
                val isNotification = cursor.getInt(isNotificationCol) != 0
                val isRecording = cursor.getInt(isRecordingCol) != 0

                if (!NonMusicAudioFilter.shouldIncludeAudioTrack(
                        relativePath = relativePath,
                        displayName = displayName,
                        isRingtone = isRingtone,
                        isNotification = isNotification,
                        isAlarm = isAlarm,
                        isPodcast = false,
                        isRecording = isRecording,
                        disabledExclusions = disabledDefaultExclusions,
                    )
                ) {
                    continue
                }

                val normalized = LibraryScopeFilter.normalizePath(relativePath)
                counts[normalized] = (counts[normalized] ?: 0) + 1
            }
        }
        counts
    }

    private data class FallbackStatsMetadata(
        val year: Int,
        val sizeBytes: Long,
        val bitrateBps: Int,
    )

    private fun readFallbackStatsMetadata(
        contentUri: Uri,
        needYear: Boolean,
        needSize: Boolean,
        needBitrate: Boolean,
    ): FallbackStatsMetadata {
        var resolvedYear = 0
        var resolvedBitrate = 0
        var resolvedSize = 0L

        if (needYear || needBitrate) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, contentUri)
                if (needYear) {
                    val rawYear = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                        ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)
                    resolvedYear = parseMetadataYear(rawYear)
                }
                if (needBitrate) {
                    resolvedBitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                        ?.trim()
                        ?.toIntOrNull()
                        ?.coerceAtLeast(0)
                        ?: 0
                }
            } catch (_: Exception) {
                // Keep 0 so scanned rows are not treated as unscanned (null).
            } finally {
                runCatching { retriever.release() }
            }
        }

        if (needSize) {
            resolvedSize = runCatching {
                context.contentResolver.openAssetFileDescriptor(contentUri, "r")?.use { afd ->
                    afd.length.coerceAtLeast(0L)
                } ?: 0L
            }.getOrDefault(0L)
        }

        return FallbackStatsMetadata(
            year = resolvedYear,
            sizeBytes = resolvedSize,
            bitrateBps = resolvedBitrate,
        )
    }

    private fun parseMetadataYear(raw: String?): Int {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.length < 4) return 0
        val fourDigits = trimmed.take(4)
        return fourDigits.toIntOrNull()?.coerceAtLeast(0) ?: 0
    }

    private fun normalizeMediaStoreTrackNumber(rawTrack: Int): Int {
        if (rawTrack <= 0) return 0
        return if (rawTrack >= 1000) {
            val remainder = rawTrack % 1000
            if (remainder > 0) remainder else rawTrack
        } else {
            rawTrack
        }
    }

    companion object {
        const val UNKNOWN_TOKEN = "<unknown>"
        const val UNKNOWN_TITLE = "Unknown Title"
        const val UNKNOWN_ARTIST = "Unknown Artist"
        const val UNKNOWN_ALBUM = "Unknown Album"
    }
}
