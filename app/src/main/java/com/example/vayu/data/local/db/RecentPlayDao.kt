package com.example.vayu.data.local.db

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
    ],
)
data class RecentPlayEntity(
    @PrimaryKey
    val mediaStoreId: Long,
    val playedAtMs: Long,
)

@Dao
interface RecentPlayDao {
    @Upsert
    suspend fun upsert(entry: RecentPlayEntity)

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
}
