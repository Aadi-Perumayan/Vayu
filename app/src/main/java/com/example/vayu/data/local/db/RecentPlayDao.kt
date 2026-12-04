package com.example.vayu.data.local.db

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "recent_plays",
    indices = [
        Index(value = ["playedAtMs"]),
        Index(value = ["playCount"]),
    ],
)
data class RecentPlayEntity(
    @PrimaryKey
    val mediaStoreId: Long,
    val playedAtMs: Long,
    @ColumnInfo(defaultValue = "1")
    val playCount: Int = 1,
)

@Dao
interface RecentPlayDao {
    @Upsert
    suspend fun upsert(entry: RecentPlayEntity)

    @Query(
        """
        INSERT INTO recent_plays (mediaStoreId, playedAtMs, playCount)
        VALUES (:mediaStoreId, :playedAtMs, 1)
        ON CONFLICT(mediaStoreId) DO UPDATE SET
            playedAtMs = excluded.playedAtMs,
            playCount = recent_plays.playCount + 1
        """,
    )
    suspend fun recordQualifiedPlay(mediaStoreId: Long, playedAtMs: Long)

    @Query("SELECT * FROM recent_plays")
    fun observeAllPlayStats(): Flow<List<RecentPlayEntity>>

    @Query(
        """
        SELECT t.* FROM tracks t
        INNER JOIN recent_plays r ON t.mediaStoreId = r.mediaStoreId
        WHERE t.isVisible = 1
        ORDER BY r.playedAtMs DESC
        LIMIT :limit
        """,
    )
    fun observeRecentTracks(limit: Int): Flow<List<TrackEntity>>

    @Query("DELETE FROM recent_plays WHERE mediaStoreId IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM recent_plays")
    suspend fun clearAll()
}
