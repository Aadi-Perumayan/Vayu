package com.example.vayu.core.model

import androidx.compose.runtime.Immutable

@Immutable
data class Track(
    val mediaStoreId: Long,
    val contentUri: String,
    val title: String,
    val artist: String,
    val artistId: Long,
    val album: String,
    val albumId: Long,
    val albumArtist: String?,
    val genre: String?,
    val trackNumber: Int,
    val year: Int,
    val durationMs: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val format: AudioFormat,
    val displayName: String,
    val relativePath: String,
    val dateAddedSec: Long,
    val dateModifiedSec: Long,
    val isTagFallbackChecked: Boolean,
    val verifiedCodec: String? = null,
    val bitrateBps: Int? = null,
    val sampleRateHz: Int? = null,
    val bitDepth: Int? = null,
    val audioInfoChecked: Boolean = false,
) {
    val albumArtUri: String?
        get() = if (albumId > 0L) {
            "content://media/external/audio/albumart/$albumId"
        } else {
            null
        }
}
