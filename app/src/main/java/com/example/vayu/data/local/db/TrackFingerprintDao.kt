package com.example.vayu.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface TrackFingerprintDao {
    @Query("SELECT * FROM track_fingerprint WHERE trackId = :trackId LIMIT 1")
    suspend fun getByTrackId(trackId: Long): TrackFingerprintEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TrackFingerprintEntity)

    @Query("DELETE FROM track_fingerprint WHERE trackId IN (:trackIds)")
    suspend fun deleteByTrackIds(trackIds: List<Long>)
}
