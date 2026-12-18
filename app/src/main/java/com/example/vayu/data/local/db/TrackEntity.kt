package com.example.vayu.data.local.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.StatsTrackRow
import com.example.vayu.core.model.Track

@Entity(
    tableName = "tracks",
    indices = [
        Index(value = ["title"]),
        Index(value = ["artist"]),
        Index(value = ["album"]),
        Index(value = ["albumId"]),
        Index(value = ["relativePath"]),
        Index(value = ["normalizedPath"]),
        Index(value = ["isVisible"]),
        Index(value = ["dateAddedSec"]),
        Index(value = ["durationMs"]),
        Index(value = ["sizeBytes"]),
        Index(value = ["format"]),
        Index(value = ["genre"]),
        Index(value = ["isVisible", "dateAddedSec"]),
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
    val verifiedCodec: String? = null,
    val bitrateBps: Int? = null,
    val sampleRateHz: Int? = null,
    val bitDepth: Int? = null,
    @ColumnInfo(defaultValue = "0")
    val audioInfoChecked: Boolean = false,
)

data class TrackSyncSnapshot(
    val mediaStoreId: Long,
    val dateModifiedSec: Long,
    val sizeBytes: Long,
    val isTagFallbackChecked: Boolean,
    val verifiedCodec: String? = null,
    val bitrateBps: Int? = null,
)

data class TrackStatsProjection(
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
    val dateAddedSec: Long,
    val isVisible: Boolean,
)

fun TrackStatsProjection.toStatsRow(): StatsTrackRow = StatsTrackRow(
    mediaStoreId = mediaStoreId,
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
    dateAddedSec = dateAddedSec,
    isVisible = isVisible,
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
    verifiedCodec = verifiedCodec,
    bitrateBps = bitrateBps,
    sampleRateHz = sampleRateHz,
    bitDepth = bitDepth,
    audioInfoChecked = audioInfoChecked,
)
