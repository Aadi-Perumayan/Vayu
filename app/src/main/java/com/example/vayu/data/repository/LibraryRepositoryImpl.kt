package com.example.vayu.data.repository

import android.net.Uri
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.SyncState
import com.example.vayu.core.model.Track
import com.example.vayu.data.local.db.RecentPlayDao
import com.example.vayu.data.local.db.RecentPlayEntity
import com.example.vayu.data.local.db.TrackDao
import com.example.vayu.data.local.db.TrackEntity
import com.example.vayu.data.local.db.toDomain
import com.example.vayu.data.mediastore.FlacTagReader
import com.example.vayu.data.mediastore.MediaStoreAudioSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private val trackDao: TrackDao,
    private val recentPlayDao: RecentPlayDao,
    private val mediaStoreSource: MediaStoreAudioSource,
    private val flacTagReader: FlacTagReader,
) : LibraryRepository {

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    private var tagEnrichmentJob: Job? = null

    private val _syncState = MutableStateFlow(SyncState())
    override val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    override val tracks: Flow<List<Track>> = trackDao.observeAllTracks().map { entities ->
        entities.map { it.toDomain() }
    }

    override val trackCount: Flow<Int> = trackDao.observeTrackCount()

    override fun observeRecentlyPlayed(limit: Int): Flow<List<Track>> =
        recentPlayDao.observeRecentTracks(limit).map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun recordTrackPlayed(mediaStoreId: Long) {
        if (mediaStoreId <= 0L) return
        withContext(Dispatchers.IO) {
            recentPlayDao.upsert(
                RecentPlayEntity(
                    mediaStoreId = mediaStoreId,
                    playedAtMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    override suspend fun syncLibrary() {
        syncMutex.withLock {
            _syncState.update { it.copy(isScanning = true, errorMessage = null) }
            try {
                val scanResult = mediaStoreSource.queryAllAudio()
                val existingSnapshots = withContext(Dispatchers.IO) {
                    trackDao.getSyncSnapshots().associateBy { it.mediaStoreId }
                }

                val currentIds = HashSet<Long>(scanResult.tracks.size)
                val toUpsert = mutableListOf<TrackEntity>()

                for (scanned in scanResult.tracks) {
                    currentIds.add(scanned.mediaStoreId)
                    val existing = existingSnapshots[scanned.mediaStoreId]
                    if (existing == null ||
                        existing.dateModifiedSec != scanned.dateModifiedSec ||
                        existing.sizeBytes != scanned.sizeBytes
                    ) {
                        toUpsert += scanned
                    }
                }

                val toDeleteIds = existingSnapshots.keys.filter { it !in currentIds }

                if (toUpsert.isNotEmpty() || toDeleteIds.isNotEmpty()) {
                    withContext(Dispatchers.IO) {
                        trackDao.applySyncDiff(
                            toUpsert = toUpsert,
                            toDeleteIds = toDeleteIds,
                        )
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

    private companion object {
        const val TAG_FALLBACK_BATCH_SIZE = 25
    }
}
