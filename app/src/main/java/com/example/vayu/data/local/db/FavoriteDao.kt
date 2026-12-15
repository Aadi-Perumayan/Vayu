package com.example.vayu.data.local.db

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "favorites",
    indices = [
        Index(value = ["favoritedAtMs"]),
        Index(value = ["normalizedPath", "displayName"]),
    ],
)
data class FavoriteEntity(
    @PrimaryKey
    val mediaStoreId: Long,
    @ColumnInfo(defaultValue = "")
    val normalizedPath: String = "",
    @ColumnInfo(defaultValue = "")
    val displayName: String = "",
    val favoritedAtMs: Long,
)

@Dao
interface FavoriteDao {
    @Query("SELECT mediaStoreId FROM favorites")
    fun observeAllFavoriteIds(): Flow<List<Long>>

    @Query(
        """
        SELECT t.* FROM tracks t
        INNER JOIN favorites f ON t.mediaStoreId = f.mediaStoreId
        WHERE t.isVisible = 1
        ORDER BY f.favoritedAtMs DESC, t.title COLLATE NOCASE ASC
        """,
    )
    fun observeVisibleFavoriteTracks(): Flow<List<TrackEntity>>

    @Query(
        """
        SELECT COUNT(*) FROM tracks t
        INNER JOIN favorites f ON t.mediaStoreId = f.mediaStoreId
        WHERE t.isVisible = 1
        """,
    )
    fun observeVisibleFavoriteCount(): Flow<Int>

    @Query("SELECT * FROM favorites")
    suspend fun getAllFavoritesSync(): List<FavoriteEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE mediaStoreId = :mediaStoreId)")
    suspend fun isFavoriteSync(mediaStoreId: Long): Boolean

    @Upsert
    suspend fun upsertAll(entries: List<FavoriteEntity>)

    @Query("DELETE FROM favorites WHERE mediaStoreId IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM favorites")
    suspend fun deleteAll()

    @Transaction
    suspend fun reconcileIds(
        toDeleteOldIds: List<Long>,
        toInsertUpdated: List<FavoriteEntity>,
    ) {
        if (toDeleteOldIds.isNotEmpty()) {
            toDeleteOldIds.chunked(500).forEach { deleteByIds(it) }
        }
        if (toInsertUpdated.isNotEmpty()) {
            upsertAll(toInsertUpdated)
        }
    }
}
