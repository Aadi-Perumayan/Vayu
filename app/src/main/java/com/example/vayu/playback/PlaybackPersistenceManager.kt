package com.example.vayu.playback

import com.example.vayu.core.model.RepeatMode
import com.example.vayu.core.model.SavedPositionPolicy
import com.example.vayu.core.model.Track
import com.example.vayu.data.local.db.PlaybackHistoryDao
import com.example.vayu.data.local.db.QueueDao
import com.example.vayu.data.local.db.RecentPlayDao
import com.example.vayu.data.local.db.SavedPositionDao
import com.example.vayu.data.local.db.SavedPositionEntity
import com.example.vayu.data.local.db.toDomainTrack
import com.example.vayu.data.local.db.toQueueItemEntity
import com.example.vayu.data.preferences.AppPreferencesDataStore
import com.example.vayu.data.preferences.PersistedPlaybackState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaybackPersistenceManager @Inject constructor(
    private val queueDao: QueueDao,
    private val recentPlayDao: RecentPlayDao,
    private val playbackHistoryDao: PlaybackHistoryDao,
    private val savedPositionDao: SavedPositionDao,
    private val preferencesDataStore: AppPreferencesDataStore,
) {
    private val _quietMessage = MutableStateFlow<String?>(null)
    val quietMessage: StateFlow<String?> = _quietMessage.asStateFlow()

    fun emitQuietMessage(message: String) {
        _quietMessage.value = message
    }

    fun clearQuietMessage() {
        _quietMessage.value = null
    }

    suspend fun loadQueue(): List<Track> = withContext(Dispatchers.IO) {
        queueDao.getQueueItems().map { it.toDomainTrack() }
    }

    suspend fun saveQueue(tracks: List<Track>) = withContext(Dispatchers.IO) {
        val entities = tracks.mapIndexed { index, track ->
            track.toQueueItemEntity(positionOrder = index)
        }
        queueDao.replaceQueue(entities)
    }

    suspend fun loadPlaybackState(): PersistedPlaybackState =
        preferencesDataStore.getPersistedPlaybackState()

    suspend fun savePlaybackState(
        currentIndex: Int,
        positionMs: Long,
        shuffleEnabled: Boolean,
        repeatMode: RepeatMode,
    ) {
        preferencesDataStore.savePlaybackState(
            currentIndex = currentIndex,
            positionMs = positionMs,
            shuffleEnabled = shuffleEnabled,
            repeatMode = repeatMode,
        )
    }

    suspend fun recordRecentPlay(mediaStoreId: Long) {
        recordQualifiedPlay(mediaStoreId)
    }

    suspend fun recordQualifiedPlay(mediaStoreId: Long) {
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

    suspend fun getSavedPositionMs(trackId: Long): Long? = withContext(Dispatchers.IO) {
        if (trackId <= 0L) return@withContext null
        savedPositionDao.getByTrackId(trackId)?.positionMs
    }

    suspend fun clearSavedPosition(trackId: Long) = withContext(Dispatchers.IO) {
        if (trackId <= 0L) return@withContext
        savedPositionDao.deleteByTrackId(trackId)
    }

    suspend fun saveOrClearLongTrackPosition(
        trackId: Long,
        title: String,
        artist: String,
        durationMs: Long,
        positionMs: Long,
        ended: Boolean = false,
    ) = withContext(Dispatchers.IO) {
        if (trackId <= 0L || !SavedPositionPolicy.isLongTrack(durationMs)) return@withContext
        if (SavedPositionPolicy.shouldClearPosition(durationMs = durationMs, positionMs = positionMs, ended = ended)) {
            savedPositionDao.deleteByTrackId(trackId)
            return@withContext
        }
        if (SavedPositionPolicy.shouldSavePosition(durationMs = durationMs, positionMs = positionMs)) {
            savedPositionDao.upsert(
                SavedPositionEntity(
                    trackId = trackId,
                    positionMs = positionMs,
                    savedAt = System.currentTimeMillis(),
                    title = title,
                    artist = artist,
                    durationMs = durationMs,
                ),
            )
            savedPositionDao.trimOldestBeyond(SavedPositionPolicy.MAX_SAVED_POSITIONS)
        }
    }
}
