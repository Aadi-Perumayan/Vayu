package com.example.vayu.data.local.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.Playlist
import com.example.vayu.core.model.PlaylistTrackEntry
import com.example.vayu.core.model.Track

@Entity(
    tableName = "playlists",
    indices = [
        Index(value = ["updatedAtMs"]),
    ],
)
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val description: String?,
    val customCoverPath: String? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val pinnedAt: Long? = null,
)

@Entity(
    tableName = "playlist_tracks",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["playlistId", "positionOrder"]),
    ],
)
data class PlaylistTrackEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val playlistId: Long,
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

data class PlaylistWithTracks(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "playlistId",
    )
    val tracks: List<PlaylistTrackEntity>,
)

fun PlaylistTrackEntity.toDomainTrack(): Track = Track(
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

fun Track.toPlaylistTrackEntity(playlistId: Long, positionOrder: Int): PlaylistTrackEntity =
    PlaylistTrackEntity(
        playlistId = playlistId,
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

fun PlaylistWithTracks.toDomainPlaylist(): Playlist {
    val sorted = tracks.sortedBy { it.positionOrder }
    val coverEntity = sorted.firstOrNull { it.albumId > 0L } ?: sorted.firstOrNull()
    val domainTracks = sorted.map { it.toDomainTrack() }
    return Playlist(
        id = playlist.id,
        name = playlist.name,
        description = playlist.description,
        customCoverPath = playlist.customCoverPath,
        trackCount = sorted.size,
        totalDurationMs = sorted.sumOf { it.durationMs.coerceAtLeast(0L) },
        coverTrack = coverEntity?.toDomainTrack(),
        coverTracks = domainTracks.take(16),
        createdAtMs = playlist.createdAtMs,
        updatedAtMs = playlist.updatedAtMs,
        pinnedAt = playlist.pinnedAt,
    )
}

fun PlaylistTrackEntity.toDomainEntry(): PlaylistTrackEntry = PlaylistTrackEntry(
    entryId = id,
    playlistId = playlistId,
    positionOrder = positionOrder,
    track = toDomainTrack(),
)
