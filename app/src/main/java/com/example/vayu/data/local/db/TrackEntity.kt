package com.example.vayu.data.local.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.Track

@Entity(
    tableName = "tracks",
    indices = [
        Index(value = ["title"]),
        Index(value = ["artist"]),
        Index(value = ["albumId"]),
        Index(value = ["relativePath"]),
        Index(value = ["normalizedPath"]),
        Index(value = ["isVisible"]),
    ],
)
data class TrackEntity(
    @PrimaryKey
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
    val format: String,
    val displayName: String,
    val relativePath: String,
    @ColumnInfo(defaultValue = "")
    val normalizedPath: String = "",
    @ColumnInfo(defaultValue = "1")
    val isVisible: Boolean = true,
    val dateAddedSec: Long,
    val dateModifiedSec: Long,
    val isTagFallbackChecked: Boolean,
)

data class TrackSyncSnapshot(
    val mediaStoreId: Long,
    val dateModifiedSec: Long,
    val sizeBytes: Long,
    val isTagFallbackChecked: Boolean,
)

fun TrackEntity.toDomain(): Track = Track(
    mediaStoreId = mediaStoreId,
    contentUri = contentUri,
    title = title,
    artist = artist,
    artistId = artistId,
    album = album,
    albumId = albumId,
    albumArtist = albumArtist,
    genre = genre,
    trackNumber = trackNumber,
    year = year,
    durationMs = durationMs,
    sizeBytes = sizeBytes,
    mimeType = mimeType,
    format = AudioFormat.entries.firstOrNull { it.name == format } ?: AudioFormat.MP3,
    displayName = displayName,
    relativePath = relativePath,
    dateAddedSec = dateAddedSec,
    dateModifiedSec = dateModifiedSec,
    isTagFallbackChecked = isTagFallbackChecked,
)
