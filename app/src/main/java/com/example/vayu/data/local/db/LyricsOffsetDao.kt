package com.example.vayu.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LyricsOffsetDao {
    @Query("SELECT offsetMs FROM lyrics_offsets WHERE trackId = :trackId LIMIT 1")
    fun observeOffsetMs(trackId: Long): Flow<Long?>

    @Query("SELECT * FROM lyrics_offsets WHERE trackId = :trackId LIMIT 1")
    suspend fun getByTrackId(trackId: Long): LyricsOffsetEntity?

    @Query("SELECT * FROM lyrics_offsets ORDER BY trackId ASC")
    suspend fun getAllSync(): List<LyricsOffsetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LyricsOffsetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<LyricsOffsetEntity>)

    @Query("DELETE FROM lyrics_offsets WHERE trackId = :trackId")
    suspend fun deleteByTrackId(trackId: Long)

    @Query("DELETE FROM lyrics_offsets WHERE trackId IN (:trackIds)")
    suspend fun deleteByTrackIds(trackIds: List<Long>)

    @Query("DELETE FROM lyrics_offsets")
    suspend fun deleteAll()
}
