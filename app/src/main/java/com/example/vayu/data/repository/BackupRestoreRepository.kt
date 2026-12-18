package com.example.vayu.data.repository

import android.content.Context
import android.net.Uri
import android.util.JsonReader
import android.util.JsonWriter
import androidx.room.withTransaction
import com.example.vayu.BuildConfig
import com.example.vayu.core.backup.AndroidJsonStreamReader
import com.example.vayu.core.backup.AndroidJsonStreamWriter
import com.example.vayu.core.backup.BACKUP_FORMAT_VERSION
import com.example.vayu.core.backup.BackupHeader
import com.example.vayu.core.backup.BackupHistoryRow
import com.example.vayu.core.backup.BackupInvalidFileException
import com.example.vayu.core.backup.BackupJsonCodec
import com.example.vayu.core.backup.BackupLyricsOffset
import com.example.vayu.core.backup.BackupNewerVersionException
import com.example.vayu.core.backup.BackupPlaylist
import com.example.vayu.core.backup.BackupPreferenceEntry
import com.example.vayu.core.backup.BackupRestoreMode
import com.example.vayu.core.backup.BackupRestoreSummary
import com.example.vayu.core.backup.BackupSavedPosition
import com.example.vayu.core.backup.BackupTrackMatcher
import com.example.vayu.core.backup.BackupTrackRef
import com.example.vayu.core.backup.HistoryDedupKey
import com.example.vayu.core.backup.MatchableTrack
import com.example.vayu.core.backup.buildTrackFilePath
import com.example.vayu.core.backup.historyDedupKey
import com.example.vayu.core.model.LyricsTimingNudge
import com.example.vayu.core.model.SavedPositionPolicy
import com.example.vayu.data.local.db.FavoriteEntity
import com.example.vayu.data.local.db.LyricsOffsetEntity
import com.example.vayu.data.local.db.PlayHistoryEntity
import com.example.vayu.data.local.db.PlaylistEntity
import com.example.vayu.data.local.db.PlaylistTrackEntity
import com.example.vayu.data.local.db.SavedPositionEntity
import com.example.vayu.data.local.db.TrackEntity
import com.example.vayu.data.local.db.VayuDatabase
import com.example.vayu.data.local.db.toDomain
import com.example.vayu.data.local.db.toPlaylistTrackEntity
import com.example.vayu.playback.SessionEndReason
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import javax.inject.Inject
import javax.inject.Singleton

sealed interface RestoreValidationResult {
    data object Valid : RestoreValidationResult
    data object LibraryEmpty : RestoreValidationResult
    data object NewerVersion : RestoreValidationResult
    data object InvalidFile : RestoreValidationResult
    data class Error(val message: String) : RestoreValidationResult
}

@Singleton
class BackupRestoreRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: VayuDatabase,
    private val preferencesRepository: PreferencesRepository,
) {
    private val trackDao = database.trackDao()
    private val playlistDao = database.playlistDao()
    private val favoriteDao = database.favoriteDao()
    private val playHistoryDao = database.playHistoryDao()
    private val savedPositionDao = database.savedPositionDao()
    private val lyricsOffsetDao = database.lyricsOffsetDao()

    suspend fun exportToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val tracksById = trackDao.getAllTracksSync().associateBy { it.mediaStoreId }
            val playlistsWithTracks = playlistDao.getAllPlaylistsWithTracksSync()
            val favorites = favoriteDao.getAllFavoritesSync()
            val historyRows = playHistoryDao.getAllHistorySync()
            val savedPositions = savedPositionDao.getAllSync()
            val lyricsOffsets = lyricsOffsetDao.getAllSync()
            val preferences = preferencesRepository.exportAllPreferences()

            val header = BackupHeader(
                formatVersion = BACKUP_FORMAT_VERSION,
                appVersionName = BuildConfig.VERSION_NAME,
                createdAtEpochMs = System.currentTimeMillis(),
            )

            val playlistSeq = playlistsWithTracks.asSequence().map { pwt ->
                val sorted = pwt.tracks.sortedBy { it.positionOrder }
                BackupPlaylist(
                    name = pwt.playlist.name,
                    description = pwt.playlist.description,
                    createdAt = pwt.playlist.createdAtMs,
                    updatedAt = pwt.playlist.updatedAtMs,
                    pinnedAt = pwt.playlist.pinnedAt,
                    tracks = sorted.map { pt ->
                        val live = tracksById[pt.mediaStoreId]
                        if (live != null) {
                            live.toBackupTrackRef()
                        } else {
                            BackupTrackRef(
                                filePath = buildTrackFilePath(pt.relativePath, pt.displayName),
                                title = pt.title,
                                artist = pt.artist,
                                album = pt.album,
                                durationMs = pt.durationMs,
                            )
                        }
                    },
                )
            }

            val favSeq = favorites.asSequence().map { fav ->
                val live = tracksById[fav.mediaStoreId]
                if (live != null) {
                    live.toBackupTrackRef()
                } else {
                    BackupTrackRef(
                        filePath = buildTrackFilePath(fav.normalizedPath, fav.displayName),
                        title = fav.displayName,
                        artist = "",
                        album = "",
                        durationMs = 0L,
                    )
                }
            }

            val historySeq = historyRows.asSequence().map { row ->
                val live = row.trackId?.let { tracksById[it] }
                val trackRef = live?.toBackupTrackRef() ?: BackupTrackRef(
                    filePath = "",
                    title = row.title.orEmpty(),
                    artist = row.artist.orEmpty(),
                    album = row.album.orEmpty(),
                    durationMs = row.durationMs,
                )
                BackupHistoryRow(
                    startedAt = row.startedAt,
                    utcOffsetMinutes = row.utcOffsetMinutes,
                    listenedMs = row.listenedMs,
                    durationMs = row.durationMs,
                    endReason = row.endReason.name,
                    counted = row.counted,
                    trackAddedAt = row.trackAddedAt,
                    genre = row.genre,
                    track = trackRef,
                )
            }

            val savedPositionSeq = savedPositions.asSequence().map { row ->
                val live = tracksById[row.trackId]
                val trackRef = live?.toBackupTrackRef() ?: BackupTrackRef(
                    filePath = "",
                    title = row.title,
                    artist = row.artist,
                    album = "",
                    durationMs = row.durationMs,
                )
                BackupSavedPosition(
                    positionMs = row.positionMs,
                    savedAt = row.savedAt,
                    track = trackRef,
                )
            }

            val lyricsOffsetSeq = lyricsOffsets.asSequence().map { row ->
                val live = tracksById[row.trackId]
                val trackRef = live?.toBackupTrackRef() ?: BackupTrackRef(
                    filePath = "",
                    title = row.title,
                    artist = row.artist,
                    album = "",
                    durationMs = row.durationMs,
                )
                BackupLyricsOffset(
                    offsetMs = row.offsetMs,
                    track = trackRef,
                )
            }

            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Could not open destination file")
            outputStream.use { stream ->
                AndroidJsonStreamWriter(JsonWriter(OutputStreamWriter(stream, Charsets.UTF_8))).use { writer ->
                    BackupJsonCodec.writeBackup(
                        writer = writer,
                        header = header,
                        playlists = playlistSeq,
                        favourites = favSeq,
                        history = historySeq,
                        settings = preferences.asSequence(),
                        savedPositions = savedPositionSeq,
                        lyricsOffsets = lyricsOffsetSeq,
                    )
                }
            }
        }
    }

    suspend fun validateBackupUri(uri: Uri): RestoreValidationResult = withContext(Dispatchers.IO) {
        try {
            if (trackDao.getTrackCountSync() == 0) {
                return@withContext RestoreValidationResult.LibraryEmpty
            }
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext RestoreValidationResult.InvalidFile
            inputStream.use { stream ->
                AndroidJsonStreamReader(JsonReader(InputStreamReader(stream, Charsets.UTF_8))).use { reader ->
                    BackupJsonCodec.readFormatVersion(reader)
                }
            }
            RestoreValidationResult.Valid
        } catch (_: BackupNewerVersionException) {
            RestoreValidationResult.NewerVersion
        } catch (_: BackupInvalidFileException) {
            RestoreValidationResult.InvalidFile
        } catch (t: Throwable) {
            RestoreValidationResult.Error(t.message ?: "Unable to read backup file")
        }
    }

    suspend fun restoreFromUri(
        uri: Uri,
        mode: BackupRestoreMode,
    ): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val allTracks = trackDao.getAllTracksSync()
            if (allTracks.isEmpty()) {
                throw IllegalStateException("Scan your library first, then restore so songs can be matched.")
            }
            val tracksById = allTracks.associateBy { it.mediaStoreId }
            val matcher = BackupTrackMatcher(
                allTracks.map { entity ->
                    MatchableTrack(
                        mediaStoreId = entity.mediaStoreId,
                        filePath = buildTrackFilePath(entity.relativePath, entity.displayName),
                        title = entity.title,
                        artist = entity.artist,
                        album = entity.album,
                        durationMs = entity.durationMs,
                        dateAddedSec = entity.dateAddedSec,
                    )
                },
            )

            val settingsToApply = mutableListOf<BackupPreferenceEntry>()
            var playlistsRestored = 0
            var favouritesRestored = 0
            var playsRestored = 0
            var skippedTracks = 0

            database.withTransaction {
                val nowMs = System.currentTimeMillis()
                val existingPlaylistsByName = if (mode == BackupRestoreMode.REPLACE) {
                    playlistDao.deleteAllPlaylistTracks()
                    playlistDao.deleteAllPlaylists()
                    favoriteDao.deleteAll()
                    playHistoryDao.deleteAll()
                    savedPositionDao.deleteAll()
                    lyricsOffsetDao.deleteAll()
                    mutableMapOf()
                } else {
                    playlistDao.getAllPlaylistsWithTracksSync()
                        .associateBy { it.playlist.name }
                        .toMutableMap()
                }

                val existingFavoriteIds: MutableSet<Long> = if (mode == BackupRestoreMode.REPLACE) {
                    mutableSetOf()
                } else {
                    favoriteDao.getAllFavoritesSync().map { it.mediaStoreId }.toMutableSet()
                }

                val existingHistoryKeys: MutableSet<HistoryDedupKey> = if (mode == BackupRestoreMode.REPLACE) {
                    mutableSetOf()
                } else {
                    playHistoryDao.getAllHistorySync()
                        .map { historyDedupKey(it.startedAt, it.trackId, it.title, it.artist) }
                        .toMutableSet()
                }

                val existingSavedPositionIds: MutableSet<Long> = if (mode == BackupRestoreMode.REPLACE) {
                    mutableSetOf()
                } else {
                    savedPositionDao.getAllSync().map { it.trackId }.toMutableSet()
                }

                val existingLyricsOffsetIds: MutableSet<Long> = if (mode == BackupRestoreMode.REPLACE) {
                    mutableSetOf()
                } else {
                    lyricsOffsetDao.getAllSync().map { it.trackId }.toMutableSet()
                }

                val favoriteBatch = ArrayList<FavoriteEntity>(DB_BATCH_SIZE)
                val historyBatch = ArrayList<PlayHistoryEntity>(DB_BATCH_SIZE)
                val savedPositionBatch = ArrayList<SavedPositionEntity>(DB_BATCH_SIZE)
                val lyricsOffsetBatch = ArrayList<LyricsOffsetEntity>(DB_BATCH_SIZE)

                suspend fun flushFavorites() {
                    if (favoriteBatch.isNotEmpty()) {
                        favoriteDao.upsertAll(favoriteBatch)
                        favoriteBatch.clear()
                    }
                }

                suspend fun flushHistory() {
                    if (historyBatch.isNotEmpty()) {
                        playHistoryDao.insertAll(historyBatch)
                        historyBatch.clear()
                    }
                }

                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: throw BackupInvalidFileException("Could not open backup file")

                inputStream.use { stream ->
                    AndroidJsonStreamReader(JsonReader(InputStreamReader(stream, Charsets.UTF_8))).use { reader ->
                        BackupJsonCodec.streamRestore(
                            reader = reader,
                            onPlaylist = { backupPlaylist ->
                                val existing = existingPlaylistsByName[backupPlaylist.name]
                                if (existing == null) {
                                    val newId = playlistDao.insertPlaylist(
                                        PlaylistEntity(
                                            name = backupPlaylist.name,
                                            description = backupPlaylist.description,
                                            createdAtMs = backupPlaylist.createdAt ?: nowMs,
                                            updatedAtMs = backupPlaylist.updatedAt ?: nowMs,
                                            pinnedAt = resolveRestoredPlaylistPinnedAt(
                                                existingPinnedAt = null,
                                                backupPinnedAt = backupPlaylist.pinnedAt,
                                                mode = mode,
                                            ),
                                        ),
                                    )
                                    val trackBatch = ArrayList<PlaylistTrackEntity>(DB_BATCH_SIZE)
                                    var pos = 0
                                    for (ref in backupPlaylist.tracks) {
                                        val matched = matcher.match(ref)
                                        val entity = matched?.let { tracksById[it.mediaStoreId] }
                                        if (entity == null) {
                                            skippedTracks++
                                            continue
                                        }
                                        trackBatch += entity.toDomain().toPlaylistTrackEntity(newId, pos++)
                                        if (trackBatch.size >= DB_BATCH_SIZE) {
                                            playlistDao.insertPlaylistTracks(trackBatch)
                                            trackBatch.clear()
                                        }
                                    }
                                    if (trackBatch.isNotEmpty()) {
                                        playlistDao.insertPlaylistTracks(trackBatch)
                                    }
                                    playlistsRestored++
                                } else {
                                    val existingTrackIds = existing.tracks.map { it.mediaStoreId }.toMutableSet()
                                    var nextPos = (existing.tracks.maxOfOrNull { it.positionOrder } ?: -1) + 1
                                    val trackBatch = ArrayList<PlaylistTrackEntity>(DB_BATCH_SIZE)
                                    var addedAny = false
                                    for (ref in backupPlaylist.tracks) {
                                        val matched = matcher.match(ref)
                                        val entity = matched?.let { tracksById[it.mediaStoreId] }
                                        if (entity == null) {
                                            skippedTracks++
                                            continue
                                        }
                                        if (existingTrackIds.add(entity.mediaStoreId)) {
                                            trackBatch += entity.toDomain().toPlaylistTrackEntity(existing.playlist.id, nextPos++)
                                            addedAny = true
                                            if (trackBatch.size >= DB_BATCH_SIZE) {
                                                playlistDao.insertPlaylistTracks(trackBatch)
                                                trackBatch.clear()
                                            }
                                        }
                                    }
                                    if (trackBatch.isNotEmpty()) {
                                        playlistDao.insertPlaylistTracks(trackBatch)
                                    }
                                    if (addedAny) {
                                        playlistDao.touchPlaylist(existing.playlist.id, nowMs)
                                    }
                                    playlistsRestored++
                                }
                            },
                            onFavourite = { ref ->
                                val matched = matcher.match(ref)
                                val entity = matched?.let { tracksById[it.mediaStoreId] }
                                if (entity == null) {
                                    skippedTracks++
                                } else if (existingFavoriteIds.add(entity.mediaStoreId)) {
                                    favoriteBatch += FavoriteEntity(
                                        mediaStoreId = entity.mediaStoreId,
                                        normalizedPath = entity.normalizedPath,
                                        displayName = entity.displayName,
                                        favoritedAtMs = nowMs,
                                    )
                                    favouritesRestored++
                                    if (favoriteBatch.size >= DB_BATCH_SIZE) {
                                        flushFavorites()
                                    }
                                }
                            },
                            onHistoryRow = { row ->
                                val matched = matcher.match(row.track)
                                val matchedEntity = matched?.let { tracksById[it.mediaStoreId] }
                                val resolvedTitle = matchedEntity?.title ?: row.track.title.takeIf { it.isNotBlank() }
                                val resolvedArtist = matchedEntity?.artist ?: row.track.artist.takeIf { it.isNotBlank() }
                                val resolvedAlbum = matchedEntity?.album ?: row.track.album.takeIf { it.isNotBlank() }
                                val key = historyDedupKey(
                                    startedAt = row.startedAt,
                                    trackId = matchedEntity?.mediaStoreId,
                                    title = resolvedTitle,
                                    artist = resolvedArtist,
                                )
                                if (existingHistoryKeys.add(key)) {
                                    val endReason = SessionEndReason.entries.firstOrNull { it.name == row.endReason }
                                        ?: SessionEndReason.STOPPED
                                    historyBatch += PlayHistoryEntity(
                                        trackId = matchedEntity?.mediaStoreId,
                                        title = resolvedTitle,
                                        artist = resolvedArtist,
                                        album = resolvedAlbum,
                                        genre = row.genre ?: matchedEntity?.genre,
                                        trackAddedAt = row.trackAddedAt ?: matchedEntity?.dateAddedSec,
                                        startedAt = row.startedAt,
                                        utcOffsetMinutes = row.utcOffsetMinutes,
                                        listenedMs = row.listenedMs,
                                        durationMs = row.durationMs,
                                        endReason = endReason,
                                        counted = row.counted,
                                    )
                                    playsRestored++
                                    if (historyBatch.size >= DB_BATCH_SIZE) {
                                        flushHistory()
                                    }
                                }
                            },
                            onSetting = { entry ->
                                settingsToApply += entry
                            },
                            onSavedPosition = { saved ->
                                val matched = matcher.match(saved.track)
                                val entity = matched?.let { tracksById[it.mediaStoreId] }
                                if (entity != null &&
                                    SavedPositionPolicy.shouldSavePosition(entity.durationMs, saved.positionMs) &&
                                    existingSavedPositionIds.add(entity.mediaStoreId)
                                ) {
                                    savedPositionBatch += SavedPositionEntity(
                                        trackId = entity.mediaStoreId,
                                        positionMs = saved.positionMs,
                                        savedAt = saved.savedAt,
                                        title = entity.title,
                                        artist = entity.artist,
                                        durationMs = entity.durationMs,
                                    )
                                    if (savedPositionBatch.size >= DB_BATCH_SIZE) {
                                        savedPositionDao.insertAll(savedPositionBatch)
                                        savedPositionBatch.clear()
                                    }
                                }
                            },
                            onLyricsOffset = { offset ->
                                val matched = matcher.match(offset.track)
                                val entity = matched?.let { tracksById[it.mediaStoreId] }
                                val clampedOffset = LyricsTimingNudge.clampOffsetMs(offset.offsetMs)
                                if (entity != null &&
                                    clampedOffset != 0L &&
                                    existingLyricsOffsetIds.add(entity.mediaStoreId)
                                ) {
                                    lyricsOffsetBatch += LyricsOffsetEntity(
                                        trackId = entity.mediaStoreId,
                                        offsetMs = clampedOffset,
                                        title = entity.title,
                                        artist = entity.artist,
                                        durationMs = entity.durationMs,
                                    )
                                    if (lyricsOffsetBatch.size >= DB_BATCH_SIZE) {
                                        lyricsOffsetDao.insertAll(lyricsOffsetBatch)
                                        lyricsOffsetBatch.clear()
                                    }
                                }
                            },
                        )
                    }
                }

                flushFavorites()
                flushHistory()
                if (savedPositionBatch.isNotEmpty()) {
                    savedPositionDao.insertAll(savedPositionBatch)
                    savedPositionBatch.clear()
                }
                savedPositionDao.trimOldestBeyond(SavedPositionPolicy.MAX_SAVED_POSITIONS)
                if (lyricsOffsetBatch.isNotEmpty()) {
                    lyricsOffsetDao.insertAll(lyricsOffsetBatch)
                    lyricsOffsetBatch.clear()
                }
            }

            preferencesRepository.applyBackupPreferences(
                entries = settingsToApply,
                replace = (mode == BackupRestoreMode.REPLACE),
            )

            BackupRestoreSummary(
                playlistsRestored = playlistsRestored,
                favouritesRestored = favouritesRestored,
                playsRestored = playsRestored,
                skippedTracks = skippedTracks,
            )
        }
    }

    private fun TrackEntity.toBackupTrackRef(): BackupTrackRef = BackupTrackRef(
        filePath = buildTrackFilePath(relativePath, displayName),
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
    )

    companion object {
        private const val DB_BATCH_SIZE = 500

        fun resolveRestoredPlaylistPinnedAt(
            existingPinnedAt: Long?,
            backupPinnedAt: Long?,
            mode: BackupRestoreMode,
        ): Long? = when (mode) {
            BackupRestoreMode.REPLACE -> backupPinnedAt
            BackupRestoreMode.MERGE -> existingPinnedAt ?: backupPinnedAt
        }
    }
}
