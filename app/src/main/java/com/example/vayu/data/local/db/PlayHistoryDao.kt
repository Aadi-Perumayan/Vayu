package com.example.vayu.data.local.db

import androidx.room.Dao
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

    @Query("DELETE FROM play_history")
    abstract suspend fun deleteAll()
}
