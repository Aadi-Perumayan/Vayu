package com.example.vayu.playback

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.Track
import java.util.concurrent.atomic.AtomicLong

object MediaItemMapper {
    private const val EXTRA_MEDIA_STORE_ID = "vayu.media_store_id"
    private const val EXTRA_ALBUM_ID = "vayu.album_id"
    private const val EXTRA_DURATION_MS = "vayu.duration_ms"
    private const val EXTRA_FORMAT = "vayu.format"
    private const val EXTRA_MIME_TYPE = "vayu.mime_type"
    private const val EXTRA_DISPLAY_NAME = "vayu.display_name"
    private const val EXTRA_RELATIVE_PATH = "vayu.relative_path"
    private const val EXTRA_SIZE_BYTES = "vayu.size_bytes"
    private const val EXTRA_YEAR = "vayu.year"
    private const val EXTRA_CONTENT_URI = "vayu.content_uri"
    private const val EXTRA_QUEUE_UID = "vayu.queue_uid"

    private val uidGenerator = AtomicLong(1L)

    fun toMediaItem(track: Track, queueUid: Long = uidGenerator.getAndIncrement()): MediaItem {
        val extras = Bundle().apply {
            putLong(EXTRA_MEDIA_STORE_ID, track.mediaStoreId)
            putLong(EXTRA_ALBUM_ID, track.albumId)
            putLong(EXTRA_DURATION_MS, track.durationMs)
            putString(EXTRA_FORMAT, track.format.name)
            putString(EXTRA_MIME_TYPE, track.mimeType)
            putString(EXTRA_DISPLAY_NAME, track.displayName)
            putString(EXTRA_RELATIVE_PATH, track.relativePath)
            putLong(EXTRA_SIZE_BYTES, track.sizeBytes)
            putInt(EXTRA_YEAR, track.year)
            putString(EXTRA_CONTENT_URI, track.contentUri)
            putLong(EXTRA_QUEUE_UID, queueUid)
        }

        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .setAlbumArtist(track.albumArtist)
            .setGenre(track.genre)
            .setTrackNumber(track.trackNumber.takeIf { it > 0 })
            .setArtworkUri(track.albumArtUri?.let(Uri::parse))
            .setExtras(extras)
            .build()

        return MediaItem.Builder()
            .setMediaId("${track.mediaStoreId}_$queueUid")
            .setUri(Uri.parse(track.contentUri))
            .setMediaMetadata(metadata)
            .build()
    }

    fun toTrack(mediaItem: MediaItem): Track {
        val meta = mediaItem.mediaMetadata
        val extras = meta.extras
        val contentUriStr = extras?.getString(EXTRA_CONTENT_URI)
            ?: mediaItem.localConfiguration?.uri?.toString()
            ?: ""
        val formatRaw = extras?.getString(EXTRA_FORMAT)
        val format = AudioFormat.entries.firstOrNull { it.name == formatRaw } ?: AudioFormat.MP3

        return Track(
            mediaStoreId = extras?.getLong(EXTRA_MEDIA_STORE_ID) ?: 0L,
            contentUri = contentUriStr,
            title = meta.title?.toString()?.takeIf { it.isNotBlank() } ?: "Unknown Title",
            artist = meta.artist?.toString()?.takeIf { it.isNotBlank() } ?: "Unknown Artist",
            artistId = 0L,
            album = meta.albumTitle?.toString()?.takeIf { it.isNotBlank() } ?: "Unknown Album",
            albumId = extras?.getLong(EXTRA_ALBUM_ID) ?: 0L,
            albumArtist = meta.albumArtist?.toString(),
            genre = meta.genre?.toString(),
            trackNumber = meta.trackNumber ?: 0,
            year = extras?.getInt(EXTRA_YEAR) ?: 0,
            durationMs = extras?.getLong(EXTRA_DURATION_MS) ?: 0L,
            sizeBytes = extras?.getLong(EXTRA_SIZE_BYTES) ?: 0L,
            mimeType = extras?.getString(EXTRA_MIME_TYPE).orEmpty(),
            format = format,
            displayName = extras?.getString(EXTRA_DISPLAY_NAME).orEmpty(),
            relativePath = extras?.getString(EXTRA_RELATIVE_PATH).orEmpty(),
            dateAddedSec = 0L,
            dateModifiedSec = 0L,
            isTagFallbackChecked = true,
        )
    }

    fun queueUidOf(mediaItem: MediaItem): Long =
        mediaItem.mediaMetadata.extras?.getLong(EXTRA_QUEUE_UID)
            ?: mediaItem.mediaId.hashCode().toLong()

    fun contentUriFromMetadata(metadata: MediaMetadata): Uri? =
        metadata.extras?.getString(EXTRA_CONTENT_URI)?.takeIf { it.isNotBlank() }?.let(Uri::parse)

    fun formatFromMetadata(metadata: MediaMetadata): AudioFormat {
        val raw = metadata.extras?.getString(EXTRA_FORMAT)
        return AudioFormat.entries.firstOrNull { it.name == raw } ?: AudioFormat.MP3
    }
}
