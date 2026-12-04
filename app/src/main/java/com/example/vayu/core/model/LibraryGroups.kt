package com.example.vayu.core.model

import androidx.compose.runtime.Immutable

@Immutable
data class AlbumSummary(
    val albumKey: String,
    val albumId: Long,
    val title: String,
    val artist: String,
    val year: Int,
    val trackCount: Int,
    val totalDurationMs: Long,
    val representativeTrack: Track,
    val coverTracks: List<Track> = emptyList(),
    val latestDateAddedSec: Long = 0L,
)

@Immutable
data class FolderItem(
    val path: String,
    val name: String,
    val trackCount: Int,
)

@Immutable
data class Playlist(
    val id: Long,
    val name: String,
    val description: String?,
    val customCoverPath: String? = null,
    val trackCount: Int,
    val totalDurationMs: Long,
    val coverTrack: Track?,
    val coverTracks: List<Track> = emptyList(),
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Immutable
data class PlaylistTrackEntry(
    val entryId: Long,
    val playlistId: Long,
    val positionOrder: Int,
    val track: Track,
)

fun Track.albumGroupingKey(): String =
    if (albumId > 0L) {
        "id_$albumId"
    } else {
        val artistPart = (albumArtist ?: artist).trim().lowercase()
        "name_${album.trim().lowercase()}_$artistPart"
    }
