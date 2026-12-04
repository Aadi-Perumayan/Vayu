package com.example.vayu.data.mediastore

import android.content.ContentUris
import android.content.Context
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
                ).toString()

                val normalizedPath = LibraryScopeFilter.normalizePath(relativePath)
                val isVisible = LibraryScopeFilter.isScopeIncluded(relativePath, scopeConfig)

                tracks += TrackEntity(
                    mediaStoreId = id,
                    contentUri = contentUri,
                    title = cleanTitle,
                    artist = if (artistMissing) UNKNOWN_ARTIST else rawArtist,
                    artistId = cursor.getLong(artistIdCol),
                    album = if (albumMissing) UNKNOWN_ALBUM else rawAlbum,
                    albumId = cursor.getLong(albumIdCol),
                    albumArtist = rawAlbumArtist,
                    genre = rawGenre,
                    trackNumber = normalizedTrack,
                    year = cursor.getInt(yearCol).coerceAtLeast(0),
                    durationMs = cursor.getLong(durationCol).coerceAtLeast(0L),
                    sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L),
                    mimeType = mimeType,
                    format = format.name,
                    displayName = displayName,
                    relativePath = relativePath,
                    normalizedPath = normalizedPath,
                    isVisible = isVisible,
                    dateAddedSec = cursor.getLong(dateAddedCol).coerceAtLeast(0L),
                    dateModifiedSec = cursor.getLong(dateModifiedCol).coerceAtLeast(0L),
                    isTagFallbackChecked = !needsTagFallback,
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
