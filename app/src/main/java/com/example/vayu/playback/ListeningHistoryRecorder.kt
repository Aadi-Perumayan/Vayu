package com.example.vayu.playback

import android.os.SystemClock
import com.example.vayu.data.local.db.PlayHistoryDao
import com.example.vayu.data.local.db.PlayHistoryEntity
import com.example.vayu.data.local.db.TrackDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

private object AndroidListeningHistoryClock : ListeningHistoryClock {
    override fun elapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()
    override fun currentTimeMillis(): Long = System.currentTimeMillis()
}

@Singleton
class RoomListeningHistorySink @Inject constructor(
    private val playHistoryDao: PlayHistoryDao,
    private val trackDao: TrackDao,
) : ListeningHistorySink {

    override suspend fun upsertSession(record: ListeningSessionRecord): Long {
        val track = record.trackId?.let { id ->
            trackDao.getTracksByIdsSync(listOf(id)).firstOrNull()
        }
        val entity = PlayHistoryEntity(
            id = record.id,
            trackId = record.trackId,
            title = record.title ?: track?.title?.takeIf { it.isNotBlank() },
            artist = record.artist ?: track?.artist?.takeIf { it.isNotBlank() },
            album = record.album ?: track?.album?.takeIf { it.isNotBlank() },
            genre = track?.genre?.takeIf { it.isNotBlank() } ?: record.genre,
            trackAddedAt = track?.dateAddedSec?.takeIf { it > 0L }?.times(1_000L),
            startedAt = record.startedAt,
            utcOffsetMinutes = record.utcOffsetMinutes,
            listenedMs = record.listenedMs,
            durationMs = record.durationMs,
            endReason = record.endReason,
            counted = record.counted,
        )
        return playHistoryDao.upsertById(entity)
    }

    override suspend fun deleteAll() {
        playHistoryDao.deleteAll()
    }
}

@Singleton
class ListeningHistoryRecorder @Inject constructor(
    sink: RoomListeningHistorySink,
    private val playHistoryDao: PlayHistoryDao,
) {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val tracker: ListeningHistoryTracker = ListeningHistoryTracker(
        clock = AndroidListeningHistoryClock,
        sink = sink,
        scope = ioScope,
    )

    fun observeCountedPlayCount(): Flow<Int> = playHistoryDao.observeCountedPlayCount()

    suspend fun clearHistory() {
        tracker.clearHistoryAndAwait()
    }
}
