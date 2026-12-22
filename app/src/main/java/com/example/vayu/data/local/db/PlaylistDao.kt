package com.example.vayu.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Transaction
    @Query("SELECT * FROM playlists ORDER BY updatedAtMs DESC, id DESC")
    fun observePlaylistsWithTracks(): Flow<List<PlaylistWithTracks>>

    @Transaction
    @Query("SELECT * FROM playlists ORDER BY createdAtMs ASC, id ASC")
    suspend fun getAllPlaylistsWithTracksSync(): List<PlaylistWithTracks>

    @Query("DELETE FROM playlists")
    suspend fun deleteAllPlaylists()

    @Query("DELETE FROM playlist_tracks")
    suspend fun deleteAllPlaylistTracks()

    @Transaction
    @Query("SELECT * FROM playlists WHERE id = :playlistId")
    fun observePlaylistWithTracks(playlistId: Long): Flow<PlaylistWithTracks?>

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("SELECT customCoverPath FROM playlists WHERE id = :playlistId")
    suspend fun getPlaylistCoverPath(playlistId: Long): String?

    @Query("UPDATE playlists SET name = :name, description = :description, updatedAtMs = :updatedAtMs WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, name: String, description: String?, updatedAtMs: Long)

    @Query("UPDATE playlists SET customCoverPath = :customCoverPath, updatedAtMs = :updatedAtMs WHERE id = :playlistId")
    suspend fun updateCustomCoverPath(playlistId: Long, customCoverPath: String?, updatedAtMs: Long)

    @Query("UPDATE playlists SET updatedAtMs = :updatedAtMs WHERE id = :playlistId")
    suspend fun touchPlaylist(playlistId: Long, updatedAtMs: Long)

    @Query("UPDATE playlists SET pinnedAt = :pinnedAt WHERE id = :playlistId")
    suspend fun setPinnedAt(playlistId: Long, pinnedAt: Long?)

    @Query("UPDATE playlist_tracks SET positionOrder = positionOrder + 1 WHERE playlistId = :playlistId AND positionOrder >= :fromOrder")
    suspend fun shiftTrackPositionsUp(playlistId: Long, fromOrder: Int)

    @Transaction
    suspend fun restoreTrackAtPosition(
        playlistId: Long,
        entity: PlaylistTrackEntity,
        updatedAtMs: Long,
    ) {
        val maxOrder = getMaxPositionOrder(playlistId)
        val clampedOrder = entity.positionOrder.coerceIn(0, maxOrder + 1)
        shiftTrackPositionsUp(playlistId, clampedOrder)
        insertPlaylistTracks(listOf(entity.copy(id = 0L, positionOrder = clampedOrder)))
        touchPlaylist(playlistId, updatedAtMs)
    }

    @Transaction
    suspend fun restoreTracksAtPositions(
        playlistId: Long,
        entities: List<PlaylistTrackEntity>,
        updatedAtMs: Long,
    ) {
        if (entities.isEmpty()) return
        for (entity in entities.sortedBy { it.positionOrder }) {
            val maxOrder = getMaxPositionOrder(playlistId)
            val clampedOrder = entity.positionOrder.coerceIn(0, maxOrder + 1)
            shiftTrackPositionsUp(playlistId, clampedOrder)
            insertPlaylistTracks(listOf(entity.copy(id = 0L, positionOrder = clampedOrder)))
        }
        touchPlaylist(playlistId, updatedAtMs)
    }

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("SELECT COALESCE(MAX(positionOrder), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getMaxPositionOrder(playlistId: Long): Int

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY positionOrder ASC, id ASC")
    suspend fun getPlaylistTracksSync(playlistId: Long): List<PlaylistTrackEntity>

    @Query("SELECT mediaStoreId FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getPlaylistTrackIds(playlistId: Long): List<Long>

    @Insert
    suspend fun insertPlaylistTracks(items: List<PlaylistTrackEntity>)

    @Query("DELETE FROM playlist_tracks WHERE id = :entryId")
    suspend fun deletePlaylistTrackById(entryId: Long)

    @Query("UPDATE playlist_tracks SET positionOrder = :positionOrder WHERE id = :entryId")
    suspend fun updateTrackPosition(entryId: Long, positionOrder: Int)

    @Transaction
    suspend fun appendTracksToPlaylist(playlistId: Long, itemsBuilder: (startOrder: Int) -> List<PlaylistTrackEntity>, updatedAtMs: Long) {
        val startOrder = getMaxPositionOrder(playlistId) + 1
        val items = itemsBuilder(startOrder)
        if (items.isNotEmpty()) {
            insertPlaylistTracks(items)
            touchPlaylist(playlistId, updatedAtMs)
        }
    }

    @Transaction
    suspend fun moveTrackInPlaylist(playlistId: Long, fromIndex: Int, toIndex: Int, updatedAtMs: Long) {
        val current = getPlaylistTracksSync(playlistId).toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val moved = current.removeAt(fromIndex)
        current.add(toIndex, moved)
        current.forEachIndexed { idx, entity ->
            if (entity.positionOrder != idx) {
                updateTrackPosition(entity.id, idx)
            }
        }
        touchPlaylist(playlistId, updatedAtMs)
    }

    @Query("SELECT DISTINCT playlistId FROM playlist_tracks WHERE mediaStoreId IN (:mediaStoreIds)")
    suspend fun getPlaylistIdsForTracks(mediaStoreIds: List<Long>): List<Long>

    @Query("SELECT COUNT(DISTINCT playlistId) FROM playlist_tracks WHERE mediaStoreId = :mediaStoreId")
    fun observePlaylistCountForTrack(mediaStoreId: Long): Flow<Int>

    @Query("DELETE FROM playlist_tracks WHERE mediaStoreId IN (:mediaStoreIds)")
    suspend fun deleteTracksByMediaStoreIds(mediaStoreIds: List<Long>)

    @Transaction
    suspend fun removeTracksByMediaStoreIds(mediaStoreIds: List<Long>, updatedAtMs: Long) {
        if (mediaStoreIds.isEmpty()) return
        val affectedPlaylists = linkedSetOf<Long>()
        mediaStoreIds.chunked(500).forEach { chunk ->
            affectedPlaylists.addAll(getPlaylistIdsForTracks(chunk))
            deleteTracksByMediaStoreIds(chunk)
        }
        for (playlistId in affectedPlaylists) {
            val remaining = getPlaylistTracksSync(playlistId)
            remaining.forEachIndexed { idx, entity ->
                if (entity.positionOrder != idx) {
                    updateTrackPosition(entity.id, idx)
                }
            }
            touchPlaylist(playlistId, updatedAtMs)
        }
    }

    @Query("DELETE FROM playlist_tracks WHERE id IN (:entryIds)")
    suspend fun deletePlaylistTracksByIds(entryIds: List<Long>)

    @Transaction
    suspend fun removeTracksAndReindex(playlistId: Long, entryIds: Set<Long>, updatedAtMs: Long) {
        if (entryIds.isEmpty()) return
        entryIds.toList().chunked(500).forEach { chunk ->
            deletePlaylistTracksByIds(chunk)
        }
        val remaining = getPlaylistTracksSync(playlistId)
        remaining.forEachIndexed { idx, entity ->
            if (entity.positionOrder != idx) {
                updateTrackPosition(entity.id, idx)
            }
        }
        touchPlaylist(playlistId, updatedAtMs)
    }

    @Transaction
    suspend fun removeTrackAndReindex(playlistId: Long, entryId: Long, updatedAtMs: Long) {
        deletePlaylistTrackById(entryId)
        val remaining = getPlaylistTracksSync(playlistId)
        remaining.forEachIndexed { idx, entity ->
            if (entity.positionOrder != idx) {
                updateTrackPosition(entity.id, idx)
            }
        }
        touchPlaylist(playlistId, updatedAtMs)
    }

    @Query("SELECT COUNT(*) FROM playlists")
    fun observePlaylistCount(): Flow<Int>

    @Query(
        """
        SELECT COUNT(DISTINCT pt.mediaStoreId)
        FROM playlist_tracks pt
        INNER JOIN tracks t ON pt.mediaStoreId = t.mediaStoreId
        WHERE t.isVisible = 1
        """,
    )
    fun observeDistinctLibraryTrackCountInPlaylists(): Flow<Int>

    @Query(
        """
        SELECT COALESCE(SUM(t.durationMs), 0)
        FROM tracks t
        WHERE t.isVisible = 1
          AND t.mediaStoreId IN (SELECT DISTINCT mediaStoreId FROM playlist_tracks)
        """,
    )
    fun observeDistinctLibraryDurationInPlaylists(): Flow<Long>

    @Query(
        """
        SELECT p.name AS name, COUNT(t.mediaStoreId) AS trackCount
        FROM playlists p
        LEFT JOIN playlist_tracks pt ON pt.playlistId = p.id
        LEFT JOIN tracks t ON pt.mediaStoreId = t.mediaStoreId AND t.isVisible = 1
        GROUP BY p.id
        ORDER BY COUNT(t.mediaStoreId) DESC, p.updatedAtMs DESC, p.name COLLATE NOCASE ASC
        LIMIT 1
        """,
    )
    fun observeLargestPlaylist(): Flow<LargestPlaylistProjection?>

    @Query(
        """
        SELECT
            p.id AS playlistId,
            p.name AS name,
            COUNT(t.mediaStoreId) AS trackCount,
            COALESCE(SUM(t.durationMs), 0) AS totalDurationMs
        FROM playlists p
        LEFT JOIN playlist_tracks pt ON pt.playlistId = p.id
        LEFT JOIN tracks t ON pt.mediaStoreId = t.mediaStoreId AND t.isVisible = 1
        GROUP BY p.id
        """,
    )
    fun observePerPlaylistSummary(): Flow<List<PlaylistSummaryProjection>>

    @Query(
        """
        SELECT
            pt.playlistId AS playlistId,
            COUNT(DISTINCT h.id) AS playCount
        FROM (SELECT DISTINCT playlistId, mediaStoreId FROM playlist_tracks) pt
        INNER JOIN tracks t ON pt.mediaStoreId = t.mediaStoreId AND t.isVisible = 1
        INNER JOIN play_history h ON h.trackId = t.mediaStoreId AND h.counted = 1
        GROUP BY pt.playlistId
        """,
    )
    fun observePlaylistPlayCountsAllTime(): Flow<List<PlaylistPlayCountProjection>>

    @Query(
        """
        SELECT
            pt.playlistId AS playlistId,
            COUNT(DISTINCT h.id) AS playCount
        FROM (SELECT DISTINCT playlistId, mediaStoreId FROM playlist_tracks) pt
        INNER JOIN tracks t ON pt.mediaStoreId = t.mediaStoreId AND t.isVisible = 1
        INNER JOIN play_history h ON h.trackId = t.mediaStoreId AND h.counted = 1
        WHERE h.startedAt >= :startMs AND h.startedAt < :endMs
        GROUP BY pt.playlistId
        """,
    )
    fun observePlaylistPlayCountsInRange(
        startMs: Long,
        endMs: Long,
    ): Flow<List<PlaylistPlayCountProjection>>

    @Query(
        """
        WITH track_plays AS (
            SELECT
                pt.playlistId AS playlistId,
                t.mediaStoreId AS trackId,
                t.title AS title,
                COUNT(DISTINCT h.id) AS playCount,
                MAX(h.startedAt) AS lastPlayedAt
            FROM (SELECT DISTINCT playlistId, mediaStoreId FROM playlist_tracks) pt
            INNER JOIN tracks t ON pt.mediaStoreId = t.mediaStoreId AND t.isVisible = 1
            INNER JOIN play_history h ON h.trackId = t.mediaStoreId AND h.counted = 1
            GROUP BY pt.playlistId, t.mediaStoreId
        ),
        ranked AS (
            SELECT
                playlistId,
                title,
                ROW_NUMBER() OVER (
                    PARTITION BY playlistId
                    ORDER BY playCount DESC, lastPlayedAt DESC, trackId DESC
                ) AS rn
            FROM track_plays
        )
        SELECT playlistId, title AS topTrackTitle
        FROM ranked
        WHERE rn = 1
        """,
    )
    fun observePlaylistTopTracksAllTime(): Flow<List<PlaylistTopTrackProjection>>

    @Query(
        """
        WITH track_plays AS (
            SELECT
                pt.playlistId AS playlistId,
                t.mediaStoreId AS trackId,
                t.title AS title,
                COUNT(DISTINCT h.id) AS playCount,
                MAX(h.startedAt) AS lastPlayedAt
            FROM (SELECT DISTINCT playlistId, mediaStoreId FROM playlist_tracks) pt
            INNER JOIN tracks t ON pt.mediaStoreId = t.mediaStoreId AND t.isVisible = 1
            INNER JOIN play_history h ON h.trackId = t.mediaStoreId AND h.counted = 1
            WHERE h.startedAt >= :startMs AND h.startedAt < :endMs
            GROUP BY pt.playlistId, t.mediaStoreId
        ),
        ranked AS (
            SELECT
                playlistId,
                title,
                ROW_NUMBER() OVER (
                    PARTITION BY playlistId
                    ORDER BY playCount DESC, lastPlayedAt DESC, trackId DESC
                ) AS rn
            FROM track_plays
        )
        SELECT playlistId, title AS topTrackTitle
        FROM ranked
        WHERE rn = 1
        """,
    )
    fun observePlaylistTopTracksInRange(
        startMs: Long,
        endMs: Long,
    ): Flow<List<PlaylistTopTrackProjection>>
}

data class LargestPlaylistProjection(
    val name: String,
    val trackCount: Int,
)

data class PlaylistSummaryProjection(
    val playlistId: Long,
    val name: String,
    val trackCount: Int,
    val totalDurationMs: Long,
)

data class PlaylistPlayCountProjection(
    val playlistId: Long,
    val playCount: Int,
)

data class PlaylistTopTrackProjection(
    val playlistId: Long,
    val topTrackTitle: String,
)
