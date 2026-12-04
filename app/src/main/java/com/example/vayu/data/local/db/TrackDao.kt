package com.example.vayu.data.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY title COLLATE NOCASE ASC, artist COLLATE NOCASE ASC")
    fun observeAllTracks(): Flow<List<TrackEntity>>

    @Query("SELECT COUNT(*) FROM tracks")
    fun observeTrackCount(): Flow<Int>

    @Query("SELECT mediaStoreId, dateModifiedSec, sizeBytes, isTagFallbackChecked FROM tracks")
    suspend fun getSyncSnapshots(): List<TrackSyncSnapshot>

    @Query("SELECT * FROM tracks WHERE isTagFallbackChecked = 0 ORDER BY CASE WHEN format = 'FLAC' THEN 0 ELSE 1 END, title COLLATE NOCASE ASC LIMIT :limit")
    suspend fun getTracksNeedingTagFallback(limit: Int): List<TrackEntity>

    @Upsert
    suspend fun upsertTracks(tracks: List<TrackEntity>)

    @Query("DELETE FROM tracks WHERE mediaStoreId IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query(
        """
        UPDATE tracks
        SET title = :title,
            artist = :artist,
            album = :album,
            albumArtist = :albumArtist,
            genre = :genre,
            trackNumber = :trackNumber,
            isTagFallbackChecked = :isTagFallbackChecked
        WHERE mediaStoreId = :mediaStoreId
        """,
    )
    suspend fun updateTagMetadata(
        mediaStoreId: Long,
        title: String,
        artist: String,
        album: String,
        albumArtist: String?,
        genre: String?,
        trackNumber: Int,
        isTagFallbackChecked: Boolean,
    )

    @Transaction
    suspend fun applySyncDiff(
        toUpsert: List<TrackEntity>,
        toDeleteIds: List<Long>,
    ) {
        if (toUpsert.isNotEmpty()) {
            upsertTracks(toUpsert)
        }
        if (toDeleteIds.isNotEmpty()) {
            toDeleteIds.chunked(SQLITE_MAX_BIND_PARAMS).forEach { chunk ->
                deleteByIds(chunk)
            }
        }
    }

    companion object {
        private const val SQLITE_MAX_BIND_PARAMS = 500
    }
}
