package com.example.vayu.data.repository

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.FolderHierarchyBuilder
import com.example.vayu.core.model.AlphabeticalSort
import com.example.vayu.core.model.ArtistSummary
import com.example.vayu.core.model.FolderScopeRule
import com.example.vayu.core.model.artistGroupingKey
import com.example.vayu.core.model.artistGroupingName
import com.example.vayu.core.model.HistorySmartListRow
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.PlaybackHistoryEntry
import com.example.vayu.core.model.PostcardHistoryRow
import com.example.vayu.core.model.StatsPlayHistoryRow
import com.example.vayu.core.model.StatsTrackRow
import com.example.vayu.core.model.SyncState
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.TrackAndAlbumSorter
import com.example.vayu.core.model.TrackFilterState
import com.example.vayu.core.model.TrackPlayStats
import com.example.vayu.core.model.TrackSortOption
import com.example.vayu.core.model.TrackSortSpec
import com.example.vayu.data.local.db.FavoriteDao
import com.example.vayu.data.local.db.FavoriteEntity
import com.example.vayu.data.local.db.LyricsDao
import com.example.vayu.data.local.db.PlayHistoryDao
import com.example.vayu.data.local.db.PlaybackHistoryDao
import com.example.vayu.data.local.db.PlaylistDao
import com.example.vayu.data.local.db.QueueDao
import com.example.vayu.data.local.db.RecentPlayDao
import com.example.vayu.data.local.db.SavedPositionDao
import com.example.vayu.data.local.db.TrackDao
import com.example.vayu.data.local.db.TrackEntity
import com.example.vayu.data.local.db.TrackFingerprintDao
import com.example.vayu.data.local.db.TrackQueryBuilder
import com.example.vayu.data.local.db.toDomain
import com.example.vayu.data.local.db.toStatsRow
import com.example.vayu.data.mediastore.FlacTagReader
import com.example.vayu.data.mediastore.MediaStoreAudioSource
import com.example.vayu.data.mediastore.NonMusicAudioFilter
import com.example.vayu.lyrics.sidecar.TrackFileLocator
import com.example.vayu.playback.AudioTechnicalInfoReader
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibraryRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val trackDao: TrackDao,
    private val recentPlayDao: RecentPlayDao,
    private val favoriteDao: FavoriteDao,
    private val playbackHistoryDao: PlaybackHistoryDao,
    private val playHistoryDao: PlayHistoryDao,
    private val playlistDao: PlaylistDao,
    private val queueDao: QueueDao,
    private val lyricsDao: LyricsDao,
    private val savedPositionDao: SavedPositionDao,
    private val trackFingerprintDao: TrackFingerprintDao,
    private val mediaStoreSource: MediaStoreAudioSource,
    private val flacTagReader: FlacTagReader,
    private val trackFileLocator: TrackFileLocator,
    private val preferencesRepository: PreferencesRepository,
    private val audioTechnicalInfoReader: AudioTechnicalInfoReader,
) : LibraryRepository {

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    private val scopeUpdateMutex = Mutex()
    private var tagEnrichmentJob: Job? = null
    private var audioInfoBackfillJob: Job? = null
    private val isAppInForeground = MutableStateFlow(false)

    private val _syncState = MutableStateFlow(SyncState())
    override val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    override val tracks: Flow<List<Track>> = trackDao.observeAllTracks()
        .map { entities ->
            TrackAndAlbumSorter.sortTracks(
                tracks = entities.map { it.toDomain() },
                sortSpec = TrackSortSpec(option = TrackSortOption.TITLE, ascending = true),
            )
        }
        .flowOn(Dispatchers.Default)

    override val trackCount: Flow<Int> = trackDao.observeTrackCount()

    override val totalTrackCount: Flow<Int> = trackDao.observeTotalTrackCount()

    override val favoriteIds: Flow<Set<Long>> = favoriteDao.observeAllFavoriteIds().map { it.toSet() }

    override val favoriteCount: Flow<Int> = favoriteDao.observeVisibleFavoriteCount()

    override fun observeTracks(
        sortSpec: TrackSortSpec,
        filterState: TrackFilterState,
        searchQuery: String,
    ): Flow<List<Track>> {
        val isAlphabetical = sortSpec.option == TrackSortOption.TITLE ||
            sortSpec.option == TrackSortOption.ARTIST ||
            sortSpec.option == TrackSortOption.ALBUM
        return trackDao
            .observeTracksRaw(TrackQueryBuilder.buildTracksQuery(sortSpec, filterState, searchQuery))
            .map { entities ->
                val domain = entities.map { it.toDomain() }
                if (isAlphabetical) {
                    TrackAndAlbumSorter.sortTracks(domain, sortSpec)
                } else {
                    domain
                }
            }
            .flowOn(Dispatchers.Default)
    }

    override fun observeStatsTracks(): Flow<List<StatsTrackRow>> =
        trackDao.observeStatsTracks()
            .map { projections -> projections.map { it.toStatsRow() } }
            .flowOn(Dispatchers.Default)

    override fun observeArtistSummaries(): Flow<List<ArtistSummary>> =
        trackDao.observeArtistTrackProjections()
            .map { projections -> buildArtistSummaries(projections) }
            .flowOn(Dispatchers.Default)

    override fun observeStatsPlayHistory(): Flow<List<StatsPlayHistoryRow>> =
        playHistoryDao.observeStatsHistory()
            .map { projections -> projections.map { it.toStatsRow() } }
            .flowOn(Dispatchers.Default)

    override fun observeStatsPlayHistoryInRange(startMs: Long, endMs: Long): Flow<List<StatsPlayHistoryRow>> =
        playHistoryDao.observeStatsHistoryInRange(startMs = startMs, endMs = endMs)
            .map { projections -> projections.map { it.toStatsRow() } }
            .flowOn(Dispatchers.Default)

    override fun observeEarliestPlayTimestamp(): Flow<Long?> =
        playHistoryDao.observeEarliestStartedAt()

    override suspend fun getPostcardHistory(): List<PostcardHistoryRow> =
        withContext(Dispatchers.IO) {
            playHistoryDao.getPostcardHistorySync().map { row ->
                PostcardHistoryRow(
                    startedAt = row.startedAt,
                    trackId = row.trackId,
                )
            }
        }

    override suspend fun getTrackById(mediaStoreId: Long): Track? =
        withContext(Dispatchers.IO) {
            if (mediaStoreId <= 0L) return@withContext null
            trackDao.getTracksByIdsSync(listOf(mediaStoreId)).firstOrNull()?.toDomain()
        }

    override fun observeHistorySmartListRows(): Flow<List<HistorySmartListRow>> =
        playHistoryDao.observeCountedHistoryForSmartLists()
            .map { projections ->
                projections.map { row ->
                    HistorySmartListRow(
                        id = row.id,
                        trackId = row.trackId,
                        startedAt = row.startedAt,
                        counted = row.counted,
                    )
                }
            }
            .flowOn(Dispatchers.Default)

    override fun observeRecentlyAdded(limit: Int): Flow<List<Track>> =
        trackDao.observeRecentlyAddedTracks(limit).map { entities ->
            entities.map { it.toDomain() }
        }

    override fun observeAvailableGenres(): Flow<List<String>> =
        trackDao.observeAvailableGenres()

    override fun observeAvailableFolders(): Flow<List<String>> =
        trackDao.observeAvailableFolders()

    override fun observeFavoriteTracks(): Flow<List<Track>> =
        favoriteDao.observeVisibleFavoriteTracks().map { entities ->
            entities.map { it.toDomain() }
        }

    override fun observePlayStats(): Flow<Map<Long, TrackPlayStats>> =
        recentPlayDao.observeAllPlayStats().map { rows ->
            rows.associate { row ->
                row.mediaStoreId to TrackPlayStats(
                    mediaStoreId = row.mediaStoreId,
                    lastPlayedAtMs = row.playedAtMs,
                    playCount = row.playCount,
                )
            }
        }

    override fun observePlaybackHistory(limit: Int): Flow<List<PlaybackHistoryEntry>> =
        playbackHistoryDao.observeHistory(limit).map { rows ->
            rows.map { row ->
                PlaybackHistoryEntry(
                    historyId = row.historyId,
                    track = row.track.toDomain(),
                    playedAtMs = row.playedAtMs,
                )
            }
        }

    override fun observeRecentlyPlayed(limit: Int): Flow<List<Track>> =
        recentPlayDao.observeRecentTracks(limit).map { entities ->
            entities.map { it.toDomain() }
        }

    override fun observeMostRecentPlayHistoryTrack(): Flow<Track?> =
        playHistoryDao.observeMostRecentExistingTrack().map { it?.toDomain() }

    override suspend fun recordTrackPlayed(mediaStoreId: Long) {
        if (mediaStoreId <= 0L) return
        val now = System.currentTimeMillis()
        withContext(Dispatchers.IO) {
            recentPlayDao.recordQualifiedPlay(
                mediaStoreId = mediaStoreId,
                playedAtMs = now,
            )
            playbackHistoryDao.recordAndTrim(
                mediaStoreId = mediaStoreId,
                playedAtMs = now,
                maxEntries = PlaybackHistoryDao.MAX_HISTORY_ENTRIES,
            )
        }
    }

    override suspend fun toggleFavorite(track: Track): Boolean {
        if (track.mediaStoreId <= 0L) return false
        return withContext(Dispatchers.IO) {
            val currentlyFav = favoriteDao.isFavoriteSync(track.mediaStoreId)
            if (currentlyFav) {
                favoriteDao.deleteByIds(listOf(track.mediaStoreId))
                false
            } else {
                favoriteDao.upsertAll(
                    listOf(
                        FavoriteEntity(
                            mediaStoreId = track.mediaStoreId,
                            normalizedPath = FolderHierarchyBuilder.normalizePath(track.relativePath),
                            displayName = track.displayName,
                            favoritedAtMs = System.currentTimeMillis(),
                        ),
                    ),
                )
                true
            }
        }
    }

    override suspend fun setFavorites(tracks: List<Track>, favorite: Boolean) {
        val valid = tracks.filter { it.mediaStoreId > 0L }
        if (valid.isEmpty()) return
        withContext(Dispatchers.IO) {
            if (favorite) {
                val now = System.currentTimeMillis()
                val entities = valid.mapIndexed { idx, track ->
                    FavoriteEntity(
                        mediaStoreId = track.mediaStoreId,
                        normalizedPath = FolderHierarchyBuilder.normalizePath(track.relativePath),
                        displayName = track.displayName,
                        favoritedAtMs = now + idx,
                    )
                }
                favoriteDao.upsertAll(entities)
            } else {
                valid.map { it.mediaStoreId }.chunked(500).forEach { chunk ->
                    favoriteDao.deleteByIds(chunk)
                }
            }
        }
    }

    override suspend fun clearPlaybackHistory() {
        withContext(Dispatchers.IO) {
            playbackHistoryDao.clearAll()
            recentPlayDao.clearAll()
        }
    }

    override suspend fun updateVerifiedCodec(mediaStoreId: Long, codec: String) {
        if (mediaStoreId <= 0L || codec.isBlank()) return
        withContext(Dispatchers.IO) {
            trackDao.updateVerifiedCodec(mediaStoreId, codec)
        }
    }

    override fun hasAllFilesAccess(): Boolean = trackFileLocator.hasAllFilesAccess()

    override suspend fun deleteTracksDirectly(tracks: List<Track>): DeviceDeleteResult {
        if (tracks.isEmpty()) return DeviceDeleteResult()
        return withContext(Dispatchers.IO) {
            val deleted = mutableListOf<Track>()
            val failed = mutableListOf<Track>()

            for (track in tracks) {
                val uri = runCatching { Uri.parse(track.contentUri) }.getOrNull()
                val resolvedFile = trackFileLocator.resolveAudioFile(
                    contentUri = track.contentUri,
                    relativePath = track.relativePath,
                    displayName = track.displayName,
                )

                var fileDeleted = false
                if (resolvedFile != null && resolvedFile.exists()) {
                    fileDeleted = runCatching { resolvedFile.delete() }.getOrDefault(false)
                }

                val mediaStoreDeleted = if (uri != null) {
                    runCatching {
                        context.contentResolver.delete(uri, null, null) > 0
                    }.getOrDefault(false)
                } else {
                    false
                }

                val stillExistsInMediaStore = uri != null && mediaStoreEntryExists(uri)
                val stillExistsOnDisk = resolvedFile != null && resolvedFile.exists()

                if ((fileDeleted || mediaStoreDeleted) && !stillExistsOnDisk && !stillExistsInMediaStore) {
                    deleted += track
                } else if (!stillExistsOnDisk && !stillExistsInMediaStore) {
                    // File was already absent on disk and MediaStore
                    deleted += track
                } else {
                    failed += track
                }
            }

            if (deleted.isNotEmpty()) {
                cleanupDeletedTracks(deleted)
            }

            DeviceDeleteResult(
                deletedTracks = deleted,
                failedTracks = failed,
            )
        }
    }

    override suspend fun verifyAndCleanupMediaStoreDeletion(
        requestedTracks: List<Track>,
    ): DeviceDeleteResult {
        if (requestedTracks.isEmpty()) return DeviceDeleteResult()
        return withContext(Dispatchers.IO) {
            val deleted = mutableListOf<Track>()
            val failed = mutableListOf<Track>()

            for (track in requestedTracks) {
                val uri = runCatching { Uri.parse(track.contentUri) }.getOrNull()
                val exists = uri != null && mediaStoreEntryExists(uri)
                if (exists) {
                    failed += track
                } else {
                    deleted += track
                }
            }

            if (deleted.isNotEmpty()) {
                cleanupDeletedTracks(deleted)
            }

            DeviceDeleteResult(
                deletedTracks = deleted,
                failedTracks = failed,
            )
        }
    }

    private fun mediaStoreEntryExists(uri: Uri): Boolean = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(MediaStore.MediaColumns._ID),
            null,
            null,
            null,
        )?.use { cursor ->
            cursor.moveToFirst()
        } ?: false
    }.getOrDefault(false)

    private suspend fun cleanupDeletedTracks(deletedTracks: List<Track>) {
        val ids = deletedTracks.map { it.mediaStoreId }.distinct()
        if (ids.isEmpty()) return
        val now = System.currentTimeMillis()
        ids.chunked(500).forEach { chunk ->
            queueDao.deleteByMediaStoreIds(chunk)
            favoriteDao.deleteByIds(chunk)
            recentPlayDao.deleteByIds(chunk)
            playbackHistoryDao.deleteByIds(chunk)
            savedPositionDao.deleteByTrackIds(chunk)
            trackFingerprintDao.deleteByTrackIds(chunk)
            trackDao.deleteByIds(chunk)
        }
        playlistDao.removeTracksByMediaStoreIds(ids, now)
        lyricsDao.deleteTracksLyricsAndOrphans(ids)
    }

    override fun setAppInForeground(inForeground: Boolean) {
        isAppInForeground.value = inForeground
    }

    override fun observeUncheckedAudioInfoCount(trackIds: Collection<Long>): Flow<Int> {
        if (trackIds.isEmpty()) return kotlinx.coroutines.flow.flowOf(0)
        val idSet = if (trackIds is Set<Long>) trackIds else trackIds.toHashSet()
        return trackDao.observeUncheckedAudioInfoIds()
            .map { uncheckedIds ->
                if (uncheckedIds.isEmpty()) 0 else uncheckedIds.count { it in idSet }
            }
            .flowOn(Dispatchers.Default)
    }

    override fun observeTrackLibraryDetails(mediaStoreId: Long): Flow<TrackLibraryDetails> =
        combine(
            trackDao.observeTrackById(mediaStoreId),
            playHistoryDao.observeCountedPlayCountForTrack(mediaStoreId),
            playHistoryDao.observeLastPlayedAtForTrack(mediaStoreId),
            favoriteIds,
            playlistDao.observePlaylistCountForTrack(mediaStoreId),
        ) { entity, countedPlays, lastPlayedAtMs, favIds, playlistCount ->
            TrackLibraryDetails(
                track = entity?.toDomain(),
                countedPlays = countedPlays,
                lastPlayedAtMs = lastPlayedAtMs,
                isFavorite = mediaStoreId in favIds,
                playlistCount = playlistCount,
            )
        }.flowOn(Dispatchers.Default)

    override suspend fun syncLibrary() {
        runSync(fullRebuild = false)
    }

    override suspend fun rebuildLibrary() {
        runSync(fullRebuild = true)
    }

    override suspend fun queryDeviceFolderStats(): Map<String, Int> {
        val config = preferencesRepository.getLibraryScopeConfig()
        return mediaStoreSource.queryFolderStats(config.disabledDefaultExclusions)
    }

    override suspend fun setScopeMode(mode: LibraryScopeMode) {
        scopeUpdateMutex.withLock {
            preferencesRepository.setLibraryScopeMode(mode)
            val updated = preferencesRepository.getLibraryScopeConfig()
            withContext(Dispatchers.IO) {
                trackDao.applyScopeVisibility(updated)
            }
        }
    }

    override suspend fun setWhitelistFolders(rules: List<FolderScopeRule>) {
        scopeUpdateMutex.withLock {
            preferencesRepository.setWhitelistFolders(rules)
            val updated = preferencesRepository.getLibraryScopeConfig()
            withContext(Dispatchers.IO) {
                trackDao.applyScopeVisibility(updated)
            }
        }
    }

    override suspend fun setBlacklistFolders(rules: List<FolderScopeRule>) {
        scopeUpdateMutex.withLock {
            preferencesRepository.setBlacklistFolders(rules)
            val updated = preferencesRepository.getLibraryScopeConfig()
            withContext(Dispatchers.IO) {
                trackDao.applyScopeVisibility(updated)
            }
        }
    }

    override suspend fun setDefaultExclusionEnabled(name: String, enabled: Boolean) {
        val canonical = NonMusicAudioFilter.DEFAULT_EXCLUDED_FOLDER_NAMES
            .firstOrNull { it.equals(name, ignoreCase = true) } ?: name
        scopeUpdateMutex.withLock {
            val current = preferencesRepository.getLibraryScopeConfig().disabledDefaultExclusions
            val next = current.filterNot { it.equals(canonical, ignoreCase = true) }.toMutableSet()
            if (!enabled) {
                next.add(canonical)
            }
            preferencesRepository.setDisabledDefaultExclusions(next)
        }
        syncLibrary()
    }

    override suspend fun restoreLibraryDefaults() {
        scopeUpdateMutex.withLock {
            preferencesRepository.resetLibraryScopeDefaults()
            val updated = preferencesRepository.getLibraryScopeConfig()
            withContext(Dispatchers.IO) {
                trackDao.applyScopeVisibility(updated)
            }
        }
        syncLibrary()
    }

    private suspend fun runSync(fullRebuild: Boolean) {
        syncMutex.withLock {
            _syncState.update { it.copy(isScanning = true, errorMessage = null) }
            try {
                if (fullRebuild) {
                    tagEnrichmentJob?.cancel()
                    audioInfoBackfillJob?.cancel()
                }
                val initialScope = preferencesRepository.getLibraryScopeConfig()
                val scanResult = mediaStoreSource.queryAllAudio(initialScope)

                if (fullRebuild) {
                    withContext(Dispatchers.IO) {
                        trackDao.deleteAll()
                        if (scanResult.tracks.isNotEmpty()) {
                            trackDao.upsertTracks(scanResult.tracks)
                        }
                    }
                } else {
                    val existingSnapshots = withContext(Dispatchers.IO) {
                        trackDao.getSyncSnapshots().associateBy { it.mediaStoreId }
                    }

                    val currentIds = HashSet<Long>(scanResult.tracks.size)
                    val toUpsert = mutableListOf<TrackEntity>()
                    val toBackfillStats = mutableListOf<TrackDao.TrackStatsBackfill>()

                    for (scanned in scanResult.tracks) {
                        currentIds.add(scanned.mediaStoreId)
                        val existing = existingSnapshots[scanned.mediaStoreId]
                        if (existing == null ||
                            existing.dateModifiedSec != scanned.dateModifiedSec ||
                            existing.sizeBytes != scanned.sizeBytes
                        ) {
                            toUpsert += scanned
                        } else if (existing.bitrateBps == null) {
                            toBackfillStats += TrackDao.TrackStatsBackfill(
                                mediaStoreId = scanned.mediaStoreId,
                                year = scanned.year,
                                sizeBytes = scanned.sizeBytes,
                                bitrateBps = scanned.bitrateBps ?: 0,
                            )
                        }
                    }

                    val toDeleteIds = existingSnapshots.keys.filter { it !in currentIds }

                    val finalUpsert = if (toUpsert.size in 1..INLINE_AUDIO_SCAN_LIMIT) {
                        withContext(Dispatchers.IO) {
                            toUpsert.map { enrichAudioInfoAtInsert(it) }
                        }
                    } else {
                        toUpsert
                    }

                    if (finalUpsert.isNotEmpty() || toBackfillStats.isNotEmpty() || toDeleteIds.isNotEmpty()) {
                        withContext(Dispatchers.IO) {
                            trackDao.applySyncDiff(
                                toUpsert = finalUpsert,
                                toDeleteIds = toDeleteIds,
                                toBackfillStats = toBackfillStats,
                            )
                        }
                    }
                }

                withContext(Dispatchers.IO) {
                    reconcileFavoritesIfNeeded(scanResult.tracks)
                }

                // Reconcile visibility in case scope rules were updated while MediaStore query ran.
                scopeUpdateMutex.withLock {
                    val latestScope = preferencesRepository.getLibraryScopeConfig()
                    withContext(Dispatchers.IO) {
                        trackDao.applyScopeVisibility(latestScope)
                    }
                }

                _syncState.update {
                    it.copy(
                        isScanning = false,
                        hasCompletedInitialSync = true,
                        skippedUnsupportedCount = scanResult.skippedUnsupportedCount,
                        errorMessage = null,
                    )
                }

                scheduleLazyTagFallback()
                scheduleAudioInfoBackfill()
            } catch (e: SecurityException) {
                _syncState.update {
                    it.copy(
                        isScanning = false,
                        hasCompletedInitialSync = true,
                        errorMessage = "Audio permission required to scan library.",
                    )
                }
            } catch (e: Exception) {
                _syncState.update {
                    it.copy(
                        isScanning = false,
                        hasCompletedInitialSync = true,
                        errorMessage = e.message ?: "Unable to scan audio library.",
                    )
                }
            }
        }
    }

    private suspend fun reconcileFavoritesIfNeeded(scannedTracks: List<TrackEntity>) {
        if (scannedTracks.isEmpty()) return
        val existingFavorites = favoriteDao.getAllFavoritesSync()
        if (existingFavorites.isEmpty()) return

        val currentIds = HashSet<Long>(scannedTracks.size)
        val byPathAndName = HashMap<Pair<String, String>, TrackEntity>(scannedTracks.size)
        for (track in scannedTracks) {
            currentIds.add(track.mediaStoreId)
            val key = track.normalizedPath.lowercase() to track.displayName.lowercase()
            byPathAndName.putIfAbsent(key, track)
        }

        val toDeleteOld = mutableListOf<Long>()
        val toInsertUpdated = mutableListOf<FavoriteEntity>()
        for (fav in existingFavorites) {
            if (fav.mediaStoreId in currentIds) continue
            if (fav.displayName.isBlank()) continue
            val key = fav.normalizedPath.lowercase() to fav.displayName.lowercase()
            val match = byPathAndName[key]
            if (match != null && existingFavorites.none { it.mediaStoreId == match.mediaStoreId }) {
                toDeleteOld += fav.mediaStoreId
                toInsertUpdated += FavoriteEntity(
                    mediaStoreId = match.mediaStoreId,
                    normalizedPath = match.normalizedPath,
                    displayName = match.displayName,
                    favoritedAtMs = fav.favoritedAtMs,
                )
            }
        }

        if (toDeleteOld.isNotEmpty() && toInsertUpdated.isNotEmpty()) {
            favoriteDao.reconcileIds(toDeleteOld, toInsertUpdated)
        }
    }

    private fun scheduleLazyTagFallback() {
        if (tagEnrichmentJob?.isActive == true) return
        tagEnrichmentJob = syncScope.launch {
            while (true) {
                val batch = trackDao.getTracksNeedingTagFallback(TAG_FALLBACK_BATCH_SIZE)
                if (batch.isEmpty()) break

                for (entity in batch) {
                    val format = AudioFormat.entries.firstOrNull { it.name == entity.format }
                        ?: AudioFormat.MP3
                    val parsed = flacTagReader.readTags(Uri.parse(entity.contentUri), format)

                    val updatedTitle = resolveTagValue(
                        current = entity.title,
                        fallback = parsed?.title,
                        fileName = entity.displayName,
                        isTitle = true,
                        preferFallback = format == AudioFormat.FLAC,
                    )
                    val updatedArtist = resolveTagValue(
                        current = entity.artist,
                        fallback = parsed?.artist,
                        fileName = entity.displayName,
                        isTitle = false,
                        preferFallback = format == AudioFormat.FLAC,
                    )
                    val updatedAlbum = resolveTagValue(
                        current = entity.album,
                        fallback = parsed?.album,
                        fileName = entity.displayName,
                        isTitle = false,
                        preferFallback = format == AudioFormat.FLAC,
                    )
                    val updatedAlbumArtist = parsed?.albumArtist ?: entity.albumArtist
                    val updatedGenre = parsed?.genre ?: entity.genre
                    val updatedTrackNumber = parsed?.trackNumber ?: entity.trackNumber

                    trackDao.updateTagMetadata(
                        mediaStoreId = entity.mediaStoreId,
                        title = updatedTitle,
                        artist = updatedArtist,
                        album = updatedAlbum,
                        albumArtist = updatedAlbumArtist,
                        genre = updatedGenre,
                        trackNumber = updatedTrackNumber,
                        isTagFallbackChecked = true,
                    )
                    yield()
                }
            }
        }
    }

    private fun resolveTagValue(
        current: String,
        fallback: String?,
        fileName: String,
        isTitle: Boolean,
        preferFallback: Boolean,
    ): String {
        val candidate = fallback?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals(MediaStoreAudioSource.UNKNOWN_TOKEN, ignoreCase = true)
        } ?: return current

        if (preferFallback) return candidate

        val fileStem = fileName.substringBeforeLast('.', missingDelimiterValue = fileName).trim()
        val isPlaceholder = if (isTitle) {
            current.equals(MediaStoreAudioSource.UNKNOWN_TITLE, ignoreCase = true) ||
                current.equals(fileStem, ignoreCase = true)
        } else {
            current.equals(MediaStoreAudioSource.UNKNOWN_ARTIST, ignoreCase = true) ||
                current.equals(MediaStoreAudioSource.UNKNOWN_ALBUM, ignoreCase = true)
        }
        return if (isPlaceholder) candidate else current
    }

    private fun buildArtistSummaries(
        projections: List<TrackDao.ArtistTrackProjection>,
    ): List<ArtistSummary> {
        if (projections.isEmpty()) return emptyList()
        val grouped = LinkedHashMap<String, MutableList<TrackDao.ArtistTrackProjection>>()
        for (row in projections) {
            val key = artistGroupingKey(row.artist, row.albumArtist)
            if (key.isEmpty()) continue
            grouped.getOrPut(key) { mutableListOf() }.add(row)
        }
        return grouped.entries.map { (key, rows) ->
            val rep = rows.firstOrNull { it.albumId > 0L } ?: rows.first()
            val displayName = artistGroupingName(rep.artist, rep.albumArtist)
            val albumCount = rows.map { it.album.trim().lowercase(java.util.Locale.ROOT) }.distinct().size
            ArtistSummary(
                artistKey = key,
                name = displayName,
                albumCount = albumCount,
                songCount = rows.size,
                representativeTrack = Track(
                    mediaStoreId = rep.mediaStoreId,
                    contentUri = rep.contentUri,
                    title = "",
                    artist = rep.artist,
                    artistId = 0L,
                    album = rep.album,
                    albumId = rep.albumId,
                    albumArtist = rep.albumArtist,
                    genre = null,
                    trackNumber = 0,
                    year = 0,
                    durationMs = 0L,
                    sizeBytes = 0L,
                    mimeType = "",
                    format = com.example.vayu.core.model.AudioFormat.MP3,
                    displayName = "",
                    relativePath = rep.relativePath,
                    dateAddedSec = 0L,
                    dateModifiedSec = rep.dateModifiedSec,
                    isTagFallbackChecked = true,
                ),
            )
        }.sortedWith(
            Comparator { a, b ->
                val cmp = AlphabeticalSort.compareText(a.name, b.name)
                if (cmp != 0) cmp else a.artistKey.compareTo(b.artistKey)
            },
        )
    }

    private fun enrichAudioInfoAtInsert(entity: TrackEntity): TrackEntity {
        val format = AudioFormat.entries.firstOrNull { it.name == entity.format } ?: AudioFormat.MP3
        val scanned = runCatching {
            audioTechnicalInfoReader.scanAudioInfo(entity.contentUri, format)
        }.getOrNull()
        val resolvedBitrate = scanned?.bitrateBps?.takeIf { it > 0 } ?: entity.bitrateBps
        return entity.copy(
            sampleRateHz = scanned?.sampleRateHz,
            bitDepth = scanned?.bitDepth,
            bitrateBps = resolvedBitrate,
            audioInfoChecked = true,
        )
    }

    private fun scheduleAudioInfoBackfill() {
        if (audioInfoBackfillJob?.isActive == true) return
        audioInfoBackfillJob = syncScope.launch {
            runCatching {
                android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND)
            }
            delay(AUDIO_INFO_STARTUP_DELAY_MS)
            while (true) {
                if (!isAppInForeground.value) {
                    isAppInForeground.first { it }
                }
                val batch = trackDao.getTracksNeedingAudioInfo(AUDIO_INFO_BACKFILL_BATCH_SIZE)
                if (batch.isEmpty()) break

                for (entity in batch) {
                    if (!isAppInForeground.value) {
                        isAppInForeground.first { it }
                    }
                    val format = AudioFormat.entries.firstOrNull { it.name == entity.format }
                        ?: AudioFormat.MP3
                    val scanned = runCatching {
                        audioTechnicalInfoReader.scanAudioInfo(entity.contentUri, format)
                    }.getOrNull()
                    trackDao.updateAudioInfo(
                        mediaStoreId = entity.mediaStoreId,
                        sampleRateHz = scanned?.sampleRateHz,
                        bitDepth = scanned?.bitDepth,
                        bitrateBps = scanned?.bitrateBps,
                    )
                    yield()
                    delay(AUDIO_INFO_ITEM_DELAY_MS)
                }
            }
        }
    }

    private companion object {
        const val TAG_FALLBACK_BATCH_SIZE = 25
        const val AUDIO_INFO_BACKFILL_BATCH_SIZE = 50
        const val INLINE_AUDIO_SCAN_LIMIT = 10
        const val AUDIO_INFO_STARTUP_DELAY_MS = 2_000L
        const val AUDIO_INFO_ITEM_DELAY_MS = 10L
    }
}
