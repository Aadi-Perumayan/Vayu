package com.example.vayu.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface SavedPositionDao {
    @Query("SELECT * FROM saved_positions WHERE trackId = :trackId LIMIT 1")
    suspend fun getByTrackId(trackId: Long): SavedPositionEntity?

    @Query("SELECT * FROM saved_positions ORDER BY savedAt DESC")
    suspend fun getAllSync(): List<SavedPositionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedPositionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SavedPositionEntity>)

    @Query("DELETE FROM saved_positions WHERE trackId = :trackId")
    suspend fun deleteByTrackId(trackId: Long)

    @Query("DELETE FROM saved_positions WHERE trackId IN (:trackIds)")
    suspend fun deleteByTrackIds(trackIds: List<Long>)

    @Query(
        "DELETE FROM saved_positions WHERE trackId NOT IN (SELECT trackId FROM saved_positions ORDER BY savedAt DESC LIMIT :maxEntries)",
    )
    suspend fun trimOldestBeyond(maxEntries: Int)

    @Query("DELETE FROM saved_positions")
    suspend fun deleteAll()
}
