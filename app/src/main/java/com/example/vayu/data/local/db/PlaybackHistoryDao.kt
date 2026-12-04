package com.example.vayu.data.local.db

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "playback_history",
    indices = [
        Index(value = ["playedAtMs"]),
        Index(value = ["mediaStoreId"]),
    ],
)
data class PlaybackHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val mediaStoreId: Long,
    val playedAtMs: Long,
)

data class PlaybackHistoryRow(
    @Embedded val track: TrackEntity,
    val historyId: Long,
    val playedAtMs: Long,
)

@Dao
interface PlaybackHistoryDao {
    @Insert
    suspend fun insertEntry(entry: PlaybackHistoryEntity): Long

    @Query(
        """
        DELETE FROM playback_history
        WHERE id NOT IN (
            SELECT id FROM playback_history
            ORDER BY playedAtMs DESC, id DESC
            LIMIT :maxEntries
        )
        """,
    )
    suspend fun trimToLimit(maxEntries: Int)

    @Transaction
    suspend fun recordAndTrim(
        mediaStoreId: Long,
        playedAtMs: Long,
        maxEntries: Int = MAX_HISTORY_ENTRIES,
    ) {
        insertEntry(
            PlaybackHistoryEntity(
                mediaStoreId = mediaStoreId,
                playedAtMs = playedAtMs,
            ),
        )
        trimToLimit(maxEntries)
    }

    @Query(
        """
        SELECT t.*, h.id AS historyId, h.playedAtMs AS playedAtMs
        FROM playback_history h
        INNER JOIN tracks t ON h.mediaStoreId = t.mediaStoreId
        WHERE t.isVisible = 1
        ORDER BY h.playedAtMs DESC, h.id DESC
        LIMIT :limit
        """,
    )
    fun observeHistory(limit: Int = MAX_HISTORY_ENTRIES): Flow<List<PlaybackHistoryRow>>

    @Query("SELECT COUNT(*) FROM playback_history")
    suspend fun countSync(): Int

    @Query("SELECT * FROM playback_history ORDER BY playedAtMs DESC, id DESC")
    suspend fun getAllSync(): List<PlaybackHistoryEntity>

    @Query("DELETE FROM playback_history WHERE mediaStoreId IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM playback_history")
    suspend fun clearAll()

    companion object {
        const val MAX_HISTORY_ENTRIES = 500
    }
}
