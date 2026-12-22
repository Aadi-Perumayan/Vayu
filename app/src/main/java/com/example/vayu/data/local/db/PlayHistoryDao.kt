package com.example.vayu.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
abstract class PlayHistoryDao {
    @Upsert
    internal abstract suspend fun upsertInternal(entry: PlayHistoryEntity): Long

    open suspend fun upsertById(entry: PlayHistoryEntity): Long {
        val rowId = upsertInternal(entry)
        return if (rowId > 0L) rowId else entry.id
    }

    @Query("SELECT COUNT(*) FROM play_history WHERE counted = 1")
    abstract fun observeCountedPlayCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM play_history WHERE trackId = :trackId AND counted = 1")
    abstract fun observeCountedPlayCountForTrack(trackId: Long): Flow<Int>

    @Query("SELECT MAX(startedAt) FROM play_history WHERE trackId = :trackId AND counted = 1")
    abstract fun observeLastPlayedAtForTrack(trackId: Long): Flow<Long?>

    @Query(
        """
        SELECT trackId, title, artist, genre, trackAddedAt, startedAt, utcOffsetMinutes, listenedMs, endReason, counted
        FROM play_history
        ORDER BY startedAt ASC, id ASC
        """,
    )
    abstract fun observeStatsHistory(): Flow<List<PlayHistoryStatsProjection>>

    @Query(
        """
        SELECT trackId, title, artist, genre, trackAddedAt, startedAt, utcOffsetMinutes, listenedMs, endReason, counted
        FROM play_history
        WHERE startedAt >= :startMs AND startedAt < :endMs
        ORDER BY startedAt ASC, id ASC
        """,
    )
    abstract fun observeStatsHistoryInRange(
        startMs: Long,
        endMs: Long,
    ): Flow<List<PlayHistoryStatsProjection>>

    @Query("SELECT MIN(startedAt) FROM play_history")
    abstract fun observeEarliestStartedAt(): Flow<Long?>

    @Query(
        """
        SELECT t.* FROM play_history h
        INNER JOIN tracks t ON h.trackId = t.mediaStoreId
        WHERE t.isVisible = 1
        ORDER BY h.startedAt DESC, h.id DESC
        LIMIT 1
        """,
    )
    abstract fun observeMostRecentExistingTrack(): Flow<TrackEntity?>

    @Query(
        """
        SELECT id, trackId, startedAt, counted
        FROM play_history
        WHERE counted = 1 AND trackId IS NOT NULL
        ORDER BY startedAt DESC, id DESC
        """,
    )
    abstract fun observeCountedHistoryForSmartLists(): Flow<List<PlayHistorySmartListProjection>>

    @Query(
        """
        SELECT startedAt, trackId
        FROM play_history
        ORDER BY startedAt ASC, id ASC
        """,
    )
    abstract suspend fun getPostcardHistorySync(): List<PlayHistoryPostcardProjection>

    @Query("SELECT * FROM play_history ORDER BY startedAt ASC, id ASC")
    abstract suspend fun getAllHistorySync(): List<PlayHistoryEntity>

    @Insert
    abstract suspend fun insertAll(entries: List<PlayHistoryEntity>)

    @Query("DELETE FROM play_history")
    abstract suspend fun deleteAll()
}

data class PlayHistoryPostcardProjection(
    val startedAt: Long,
    val trackId: Long?,
)

data class PlayHistorySmartListProjection(
    val id: Long,
    val trackId: Long?,
    val startedAt: Long,
    val counted: Boolean,
)
