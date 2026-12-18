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
    val pinnedAt: Long? = null,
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

fun sortPlaylistsWithPinnedFirst(playlists: List<Playlist>): List<Playlist> =
    playlists.sortedWith(
        compareByDescending<Playlist> { it.pinnedAt != null }
            .thenByDescending { it.pinnedAt ?: Long.MIN_VALUE }
            .thenByDescending { it.updatedAtMs }
            .thenByDescending { it.id },
    )

data class PlaylistDuplicateCheck(
    val existingIds: Set<Long>,
    val duplicateCount: Int,
    val totalCount: Int,
    val newTracks: List<Track>,
) {
    val hasDuplicates: Boolean get() = duplicateCount > 0
}

fun checkPlaylistDuplicates(
    selectedTracks: List<Track>,
    existingTrackIds: Set<Long>,
): PlaylistDuplicateCheck {
    val duplicateCount = selectedTracks.count { it.mediaStoreId in existingTrackIds }
    val newTracks = selectedTracks.filter { it.mediaStoreId !in existingTrackIds }
    return PlaylistDuplicateCheck(
        existingIds = existingTrackIds,
        duplicateCount = duplicateCount,
        totalCount = selectedTracks.size,
        newTracks = newTracks,
    )
}
