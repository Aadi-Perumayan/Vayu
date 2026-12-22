package com.example.vayu.data.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.sqlite.db.SupportSQLiteQuery
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LibraryScopeFilter
import com.example.vayu.core.model.LibraryScopeMode
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks WHERE isVisible = 1 ORDER BY mediaStoreId ASC")
    fun observeAllTracks(): Flow<List<TrackEntity>>

    @RawQuery(observedEntities = [TrackEntity::class, RecentPlayEntity::class, FavoriteEntity::class])
    fun observeTracksRaw(query: SupportSQLiteQuery): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE isVisible = 1 ORDER BY dateAddedSec DESC, mediaStoreId DESC LIMIT :limit")
    fun observeRecentlyAddedTracks(limit: Int): Flow<List<TrackEntity>>

    @Query("SELECT DISTINCT TRIM(genre) FROM tracks WHERE isVisible = 1 AND genre IS NOT NULL AND TRIM(genre) != '' ORDER BY TRIM(genre) COLLATE NOCASE ASC")
    fun observeAvailableGenres(): Flow<List<String>>

    @Query("SELECT DISTINCT normalizedPath FROM tracks WHERE isVisible = 1 ORDER BY normalizedPath COLLATE NOCASE ASC")
    fun observeAvailableFolders(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM tracks WHERE isVisible = 1")
    fun observeTrackCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM tracks")
    fun observeTotalTrackCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM tracks")
    suspend fun getTrackCountSync(): Int

    @Query("SELECT * FROM tracks ORDER BY mediaStoreId ASC")
    suspend fun getAllTracksSync(): List<TrackEntity>

    @Query("SELECT mediaStoreId, dateModifiedSec, sizeBytes, isTagFallbackChecked, verifiedCodec, bitrateBps FROM tracks")
    suspend fun getSyncSnapshots(): List<TrackSyncSnapshot>

    @Query(
        """
        SELECT mediaStoreId, title, artist, albumId, album, albumArtist, year, durationMs, sizeBytes, bitrateBps, mimeType, format, displayName, dateAddedSec, isVisible
        FROM tracks
        WHERE isVisible = 1
        ORDER BY mediaStoreId ASC
        """,
    )
    fun observeStatsTracks(): Flow<List<TrackStatsProjection>>

    @Query(
        """
        SELECT mediaStoreId, artist, albumArtist, album, albumId, contentUri, relativePath, dateModifiedSec
        FROM tracks
        WHERE isVisible = 1
        ORDER BY mediaStoreId ASC
        """,
    )
    fun observeArtistTrackProjections(): Flow<List<ArtistTrackProjection>>

    @Query(
        """
        UPDATE tracks
        SET year = :year,
            sizeBytes = :sizeBytes,
            bitrateBps = :bitrateBps
        WHERE mediaStoreId = :mediaStoreId
        """,
    )
    suspend fun updateStatsMetadata(
        mediaStoreId: Long,
        year: Int,
        sizeBytes: Long,
        bitrateBps: Int,
    )

    @Query("SELECT * FROM tracks WHERE mediaStoreId IN (:ids)")
    suspend fun getTracksByIdsSync(ids: List<Long>): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE mediaStoreId = :mediaStoreId LIMIT 1")
    fun observeTrackById(mediaStoreId: Long): Flow<TrackEntity?>

    @Query("UPDATE tracks SET verifiedCodec = :verifiedCodec WHERE mediaStoreId = :mediaStoreId")
    suspend fun updateVerifiedCodec(mediaStoreId: Long, verifiedCodec: String)

    @Query("SELECT * FROM tracks WHERE isTagFallbackChecked = 0 ORDER BY CASE WHEN format = 'FLAC' THEN 0 ELSE 1 END, title COLLATE NOCASE ASC LIMIT :limit")
    suspend fun getTracksNeedingTagFallback(limit: Int): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE audioInfoChecked = 0 ORDER BY CASE WHEN format IN ('FLAC', 'WAV') THEN 0 ELSE 1 END, mediaStoreId ASC LIMIT :limit")
    suspend fun getTracksNeedingAudioInfo(limit: Int): List<TrackEntity>

    @Query(
        """
        UPDATE tracks
        SET sampleRateHz = :sampleRateHz,
            bitDepth = :bitDepth,
            bitrateBps = CASE WHEN :bitrateBps IS NOT NULL AND :bitrateBps > 0 THEN :bitrateBps ELSE bitrateBps END,
            audioInfoChecked = 1
        WHERE mediaStoreId = :mediaStoreId
        """,
    )
    suspend fun updateAudioInfo(
        mediaStoreId: Long,
        sampleRateHz: Int?,
        bitDepth: Int?,
        bitrateBps: Int?,
    )

    @Query("SELECT mediaStoreId FROM tracks WHERE audioInfoChecked = 0")
    fun observeUncheckedAudioInfoIds(): Flow<List<Long>>

    @Upsert
    suspend fun upsertTracks(tracks: List<TrackEntity>)

    @Query("DELETE FROM tracks WHERE mediaStoreId IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM tracks")
    suspend fun deleteAll()

    @Query("UPDATE tracks SET isVisible = 1 WHERE isVisible != 1")
    suspend fun setAllTracksVisible()

    @Query("UPDATE tracks SET isVisible = 0 WHERE isVisible != 0")
    suspend fun setAllTracksHidden()

    @Query("UPDATE tracks SET isVisible = :visible WHERE normalizedPath = :normalizedPath COLLATE NOCASE")
    suspend fun setExactPathVisibility(normalizedPath: String, visible: Boolean)

    @Query(
        """
        UPDATE tracks
        SET isVisible = :visible
        WHERE normalizedPath = :normalizedPath COLLATE NOCASE
           OR LOWER(normalizedPath) LIKE :escapedLowerPrefix ESCAPE '\'
        """,
    )
    suspend fun setSubtreePathVisibility(
        normalizedPath: String,
        escapedLowerPrefix: String,
        visible: Boolean,
    )

    @Transaction
    suspend fun applyScopeVisibility(config: LibraryScopeConfig) {
        when (config.mode) {
            LibraryScopeMode.ALL -> {
                setAllTracksVisible()
            }
            LibraryScopeMode.WHITELIST -> {
                setAllTracksHidden()
                for (rule in config.whitelistFolders) {
                    applyRuleVisibility(rule.path, rule.includeSubfolders, visible = true)
                }
            }
            LibraryScopeMode.BLACKLIST -> {
                setAllTracksVisible()
                for (rule in config.blacklistFolders) {
                    applyRuleVisibility(rule.path, rule.includeSubfolders, visible = false)
                }
            }
        }
    }

    private suspend fun applyRuleVisibility(
        rawPath: String,
        includeSubfolders: Boolean,
        visible: Boolean,
    ) {
        val normalized = LibraryScopeFilter.normalizePath(rawPath)
        if (normalized.isEmpty()) {
            if (includeSubfolders) {
                if (visible) setAllTracksVisible() else setAllTracksHidden()
            } else {
                setExactPathVisibility("", visible)
            }
        } else if (includeSubfolders) {
            val escaped = escapeLikePrefix(normalized)
            setSubtreePathVisibility(normalized, escaped, visible)
        } else {
            setExactPathVisibility(normalized, visible)
        }
    }

    @Query(
        """
        UPDATE tracks
        SET title = :title,
            artist = :artist,
            album = :album,
            albumArtist = :albumArtist,
            genre = :genre,
            trackNumber = :trackNumber,
            isTagFallbackChecked = :isTagFallbackChecked
        WHERE mediaStoreId = :mediaStoreId
        """,
    )
    suspend fun updateTagMetadata(
        mediaStoreId: Long,
        title: String,
        artist: String,
        album: String,
        albumArtist: String?,
        genre: String?,
        trackNumber: Int,
        isTagFallbackChecked: Boolean,
    )

    @Transaction
    suspend fun applySyncDiff(
        toUpsert: List<TrackEntity>,
        toDeleteIds: List<Long>,
        toBackfillStats: List<TrackStatsBackfill> = emptyList(),
    ) {
        if (toUpsert.isNotEmpty()) {
            upsertTracks(toUpsert)
        }
        if (toBackfillStats.isNotEmpty()) {
            for (item in toBackfillStats) {
                updateStatsMetadata(
                    mediaStoreId = item.mediaStoreId,
                    year = item.year,
                    sizeBytes = item.sizeBytes,
                    bitrateBps = item.bitrateBps,
                )
            }
        }
        if (toDeleteIds.isNotEmpty()) {
            toDeleteIds.chunked(SQLITE_MAX_BIND_PARAMS).forEach { chunk ->
                deleteByIds(chunk)
            }
        }
    }

    data class ArtistTrackProjection(
        val mediaStoreId: Long,
        val artist: String,
        val albumArtist: String?,
        val album: String,
        val albumId: Long,
        val contentUri: String,
        val relativePath: String,
        val dateModifiedSec: Long,
    )

    data class TrackStatsBackfill(
        val mediaStoreId: Long,
        val year: Int,
        val sizeBytes: Long,
        val bitrateBps: Int,
    )

    companion object {
        private const val SQLITE_MAX_BIND_PARAMS = 500

        internal fun escapeLikePrefix(normalizedPath: String): String {
            val escaped = normalizedPath.lowercase()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
            return "$escaped/%"
        }
    }
}
