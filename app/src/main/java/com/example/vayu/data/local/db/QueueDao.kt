package com.example.vayu.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface QueueDao {
    @Query("SELECT COUNT(*) FROM queue_items")
    fun observeQueueCount(): Flow<Int>

    @Query("SELECT * FROM queue_items ORDER BY positionOrder ASC")
    suspend fun getQueueItems(): List<QueueItemEntity>

    @Insert
    suspend fun insertAll(items: List<QueueItemEntity>): List<Long>

    @Query("DELETE FROM queue_items WHERE mediaStoreId IN (:mediaStoreIds)")
    suspend fun deleteByMediaStoreIds(mediaStoreIds: List<Long>)

    @Query("DELETE FROM queue_items")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceQueue(items: List<QueueItemEntity>): List<Long> {
        clearAll()
        return if (items.isNotEmpty()) {
            insertAll(items)
        } else {
            emptyList()
        }
    }
}
