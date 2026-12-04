package com.example.vayu.data.local.db

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import com.example.vayu.core.model.FolderHierarchyBuilder
import com.example.vayu.core.model.TrackFilterState
import com.example.vayu.core.model.TrackSortOption
import com.example.vayu.core.model.TrackSortSpec

object TrackQueryBuilder {

    fun buildTracksQuery(
        sortSpec: TrackSortSpec,
        filterState: TrackFilterState,
        searchQuery: String,
    ): SupportSQLiteQuery {
        val args = mutableListOf<Any>()
        val needsPlayStatsJoin = sortSpec.option == TrackSortOption.RECENTLY_PLAYED ||
            sortSpec.option == TrackSortOption.MOST_PLAYED

        val sql = StringBuilder()
        sql.append("SELECT t.* FROM tracks t")
        if (needsPlayStatsJoin) {
            sql.append(" LEFT JOIN recent_plays rp ON t.mediaStoreId = rp.mediaStoreId")
        }
        sql.append(" WHERE t.isVisible = 1")

        if (filterState.formats.isNotEmpty()) {
            val placeholders = filterState.formats.joinToString(", ") { "?" }
            sql.append(" AND t.format IN (").append(placeholders).append(')')
            filterState.formats.forEach { args += it.name }
        }

        if (filterState.genres.isNotEmpty()) {
            val normalizedGenres = filterState.genres.map { it.trim().lowercase() }.distinct()
            val placeholders = normalizedGenres.joinToString(", ") { "?" }
            sql.append(" AND t.genre IS NOT NULL AND LOWER(TRIM(t.genre)) IN (").append(placeholders).append(')')
            args.addAll(normalizedGenres)
        }

        if (filterState.folders.isNotEmpty()) {
            val normalizedFolders = filterState.folders
                .map { FolderHierarchyBuilder.normalizePath(it).lowercase() }
                .distinct()
            val placeholders = normalizedFolders.joinToString(", ") { "?" }
            sql.append(" AND LOWER(t.normalizedPath) IN (").append(placeholders).append(')')
            args.addAll(normalizedFolders)
        }

        if (filterState.favoritesOnly) {
            sql.append(" AND EXISTS (SELECT 1 FROM favorites f WHERE f.mediaStoreId = t.mediaStoreId)")
        }

        if (filterState.losslessOnly) {
            sql.append(
                """
                 AND (
                    t.format = 'FLAC'
                    OR (t.format = 'WAV' AND (t.verifiedCodec IS NULL OR UPPER(t.verifiedCodec) = 'PCM'))
                    OR (t.format = 'M4A' AND (LOWER(t.mimeType) LIKE '%alac%' OR UPPER(t.verifiedCodec) = 'ALAC'))
                )
                """.trimIndent(),
            )
        }

        val trimmedSearch = searchQuery.trim()
        if (trimmedSearch.isNotEmpty()) {
            val pattern = "%${escapeLike(trimmedSearch.lowercase())}%"
            sql.append(
                """
                 AND (
                    LOWER(t.title) LIKE ? ESCAPE '\'
                    OR LOWER(t.artist) LIKE ? ESCAPE '\'
                    OR LOWER(t.album) LIKE ? ESCAPE '\'
                    OR LOWER(COALESCE(t.albumArtist, '')) LIKE ? ESCAPE '\'
                    OR LOWER(t.relativePath) LIKE ? ESCAPE '\'
                    OR LOWER(COALESCE(t.genre, '')) LIKE ? ESCAPE '\'
                )
                """.trimIndent(),
            )
            repeat(6) { args += pattern }
        }

        val dir = if (sortSpec.ascending) "ASC" else "DESC"
        sql.append(" ORDER BY ")
        when (sortSpec.option) {
            TrackSortOption.TITLE ->
                sql.append("t.title COLLATE NOCASE $dir, t.artist COLLATE NOCASE ASC")
            TrackSortOption.ARTIST ->
                sql.append("t.artist COLLATE NOCASE $dir, t.title COLLATE NOCASE ASC")
            TrackSortOption.ALBUM ->
                sql.append("t.album COLLATE NOCASE $dir, CASE WHEN t.trackNumber > 0 THEN t.trackNumber ELSE 2147483647 END ASC, t.title COLLATE NOCASE ASC")
            TrackSortOption.RECENTLY_ADDED ->
                sql.append("t.dateAddedSec $dir, t.title COLLATE NOCASE ASC")
            TrackSortOption.RECENTLY_PLAYED ->
                sql.append("COALESCE(rp.playedAtMs, 0) $dir, t.title COLLATE NOCASE ASC")
            TrackSortOption.MOST_PLAYED ->
                sql.append("COALESCE(rp.playCount, 0) $dir, COALESCE(rp.playedAtMs, 0) DESC, t.title COLLATE NOCASE ASC")
            TrackSortOption.DURATION ->
                sql.append("t.durationMs $dir, t.title COLLATE NOCASE ASC")
            TrackSortOption.FILE_SIZE ->
                sql.append("t.sizeBytes $dir, t.title COLLATE NOCASE ASC")
            TrackSortOption.TRACK_NUMBER ->
                sql.append("CASE WHEN t.trackNumber > 0 THEN t.trackNumber ELSE 2147483647 END $dir, t.title COLLATE NOCASE ASC")
            TrackSortOption.CUSTOM_ORDER ->
                sql.append("t.title COLLATE NOCASE $dir, t.artist COLLATE NOCASE ASC")
        }

        return SimpleSQLiteQuery(sql.toString(), args.toTypedArray())
    }

    internal fun escapeLike(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
}
