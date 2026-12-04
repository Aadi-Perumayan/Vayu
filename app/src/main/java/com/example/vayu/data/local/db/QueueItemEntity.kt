package com.example.vayu.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.Track

@Entity(
    tableName = "queue_items",
    indices = [
        Index(value = ["positionOrder"]),
    ],
)
data class QueueItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val positionOrder: Int,
    val mediaStoreId: Long,
    val contentUri: String,
    val title: String,
    val artist: String,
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
)

fun Track.toQueueItemEntity(positionOrder: Int): QueueItemEntity = QueueItemEntity(
    positionOrder = positionOrder,
    mediaStoreId = mediaStoreId,
    contentUri = contentUri,
    title = title,
    artist = artist,
    album = album,
    albumId = albumId,
    albumArtist = albumArtist,
    genre = genre,
    trackNumber = trackNumber,
    year = year,
    durationMs = durationMs,
    sizeBytes = sizeBytes,
    mimeType = mimeType,
    format = format.name,
    displayName = displayName,
    relativePath = relativePath,
)

fun QueueItemEntity.toDomainTrack(): Track = Track(
    mediaStoreId = mediaStoreId,
    contentUri = contentUri,
    title = title,
    artist = artist,
    artistId = 0L,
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
    dateAddedSec = 0L,
    dateModifiedSec = 0L,
    isTagFallbackChecked = true,
)
