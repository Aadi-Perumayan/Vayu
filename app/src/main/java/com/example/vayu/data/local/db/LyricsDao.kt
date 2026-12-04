package com.example.vayu.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

data class LyricsCacheTextProjection(
    val plainText: String?,
    val syncedLrc: String?,
)

@Dao
interface LyricsDao {

    @Query(
        """
        SELECT
            t.mediaStoreId AS mediaStoreId,
            t.status AS status,
            t.lastCheckedAtMs AS lastCheckedAtMs,
            t.matchQuality AS matchQuality,
            c.contentId AS contentId,
            c.plainText AS plainText,
            c.syncedLrc AS syncedLrc,
            c.isInstrumental AS isInstrumental,
            c.sourceId AS sourceId,
            c.sourceLabel AS sourceLabel,
            c.isUserProvided AS isUserProvided,
            c.createdAtMs AS createdAtMs
        FROM track_lyrics t
        LEFT JOIN lyrics_content c ON t.contentId = c.contentId
        WHERE t.mediaStoreId = :mediaStoreId
        LIMIT 1
        """,
    )
    suspend fun getTrackLyrics(mediaStoreId: Long): TrackLyricsJoined?

    @Query("SELECT * FROM lyrics_content WHERE contentHash = :contentHash LIMIT 1")
    suspend fun findContentByHash(contentHash: String): LyricsContentEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertContent(entity: LyricsContentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackLyrics(entity: TrackLyricsEntity)

    @Query(
        """
        DELETE FROM track_lyrics
        WHERE contentId IS NULL
           OR contentId IN (SELECT contentId FROM lyrics_content WHERE isUserProvided = 0)
        """,
    )
    suspend fun deleteAutoCachedTrackLinks(): Int

    @Query(
        """
        DELETE FROM lyrics_content
        WHERE contentId NOT IN (
            SELECT DISTINCT contentId FROM track_lyrics WHERE contentId IS NOT NULL
        )
        """,
    )
    suspend fun deleteOrphanedContent(): Int

    @Query("DELETE FROM track_lyrics WHERE mediaStoreId IN (:mediaStoreIds)")
    suspend fun deleteTrackLyricsByIds(mediaStoreIds: List<Long>)

    @Transaction
    suspend fun deleteTracksLyricsAndOrphans(mediaStoreIds: List<Long>) {
        if (mediaStoreIds.isEmpty()) return
        mediaStoreIds.chunked(500).forEach { chunk ->
            deleteTrackLyricsByIds(chunk)
        }
        deleteOrphanedContent()
    }

    @Transaction
    suspend fun clearAutomaticCache(): Int {
        val removedLinks = deleteAutoCachedTrackLinks()
        deleteOrphanedContent()
        return removedLinks
    }

    @Query(
        """
        SELECT COUNT(*) FROM track_lyrics
        WHERE contentId IS NULL
           OR contentId IN (SELECT contentId FROM lyrics_content WHERE isUserProvided = 0)
        """,
    )
    suspend fun countAutoCachedEntries(): Int

    @Query("SELECT plainText, syncedLrc FROM lyrics_content WHERE isUserProvided = 0")
    suspend fun getAutoCachedContentTexts(): List<LyricsCacheTextProjection>

    @Transaction
    suspend fun saveTrackLyrics(
        mediaStoreId: Long,
        status: String,
        lastCheckedAtMs: Long,
        matchQuality: String?,
        content: LyricsContentEntity?,
    ) {
        val resolvedContentId = if (content != null) {
            val existing = findContentByHash(content.contentHash)
            if (existing != null) {
                existing.contentId
            } else {
                val insertedId = insertContent(content)
                if (insertedId != -1L) {
                    insertedId
                } else {
                    findContentByHash(content.contentHash)?.contentId
                }
            }
        } else {
            null
        }

        upsertTrackLyrics(
            TrackLyricsEntity(
                mediaStoreId = mediaStoreId,
                contentId = resolvedContentId,
                status = status,
                lastCheckedAtMs = lastCheckedAtMs,
                matchQuality = matchQuality,
            ),
        )
        deleteOrphanedContent()
    }
}
