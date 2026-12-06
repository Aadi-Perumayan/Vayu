package com.example.vayu.playback

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToLong

enum class SessionEndReason {
    FINISHED,
    SKIPPED,
    STOPPED,
}

object ListeningHistoryPolicy {
    const val MIN_SESSION_LISTENED_MS = 1_000L
    const val COUNTED_PLAY_THRESHOLD_MS = 30_000L
    const val SHORT_TRACK_DURATION_LIMIT_MS = 60_000L
    const val SKIPPED_THRESHOLD_MS = 10_000L

    fun isCountedPlay(listenedMs: Long, durationMs: Long): Boolean {
        if (listenedMs <= 0L) return false
        val thresholdMs = if (durationMs in 1L until SHORT_TRACK_DURATION_LIMIT_MS) {
            (durationMs / 2L).coerceAtLeast(1L)
        } else {
            COUNTED_PLAY_THRESHOLD_MS
        }
        return listenedMs >= thresholdMs
    }

    fun classifyEnd(naturalEnd: Boolean, listenedMs: Long): SessionEndReason = when {
        naturalEnd -> SessionEndReason.FINISHED
        listenedMs < SKIPPED_THRESHOLD_MS -> SessionEndReason.SKIPPED
        else -> SessionEndReason.STOPPED
    }
}

interface ListeningHistoryClock {
    fun elapsedRealtimeMs(): Long
    fun currentTimeMillis(): Long
    fun utcOffsetMinutes(epochMs: Long): Int =
        Instant.ofEpochMilli(epochMs)
            .atZone(ZoneId.systemDefault())
            .offset
            .totalSeconds / 60
}

data class ListeningTrackSnapshot(
    val trackId: Long?,
    val title: String?,
    val artist: String?,
    val album: String?,
    val genre: String?,
    val durationMs: Long,
)

data class ListeningSessionRecord(
    val id: Long = 0L,
    val trackId: Long?,
    val title: String?,
    val artist: String?,
    val album: String?,
    val genre: String?,
    val trackAddedAt: Long?,
    val startedAt: Long,
    val utcOffsetMinutes: Int,
    val listenedMs: Long,
    val durationMs: Long,
    val endReason: SessionEndReason,
    val counted: Boolean,
)

interface ListeningHistorySink {
    suspend fun upsertSession(record: ListeningSessionRecord): Long
    suspend fun deleteAll()
}

class ListeningHistoryTracker(
    private val clock: ListeningHistoryClock,
    private val sink: ListeningHistorySink,
    private val scope: CoroutineScope,
    initialRecordingEnabled: Boolean = true,
) {
    private class SessionHandle(var persistedId: Long = 0L)

    private data class ActiveSession(
        val handle: SessionHandle,
        val track: ListeningTrackSnapshot,
        val startedAt: Long,
        val utcOffsetMinutes: Int,
        var durationMs: Long,
        var accumulatedListenedMs: Double = 0.0,
        var playingSinceElapsedMs: Long? = null,
        var lastWrittenRecord: ListeningSessionRecord? = null,
    )

    private sealed interface WriteCommand {
        data class Upsert(
            val handle: SessionHandle,
            val record: ListeningSessionRecord,
            val generation: Long,
        ) : WriteCommand

        data class Clear(
            val ack: CompletableDeferred<Unit>?,
        ) : WriteCommand
    }

    private val stateLock = Any()
    private val generation = AtomicLong(0L)
    private val writeChannel = Channel<WriteCommand>(Channel.UNLIMITED)

    private var recordingEnabled: Boolean = initialRecordingEnabled
    private var currentSpeed: Float = 1f
    private var activeSession: ActiveSession? = null
    private var pendingTrack: ListeningTrackSnapshot? = null

    init {
        scope.launch {
            for (cmd in writeChannel) {
                when (cmd) {
                    is WriteCommand.Upsert -> {
                        if (cmd.generation == generation.get()) {
                            val recordToWrite = cmd.record.copy(id = cmd.handle.persistedId)
                            val savedId = runCatching { sink.upsertSession(recordToWrite) }.getOrNull()
                            if (savedId != null && savedId > 0L) {
                                cmd.handle.persistedId = savedId
                            }
                        }
                    }
                    is WriteCommand.Clear -> {
                        runCatching { sink.deleteAll() }
                        cmd.ack?.complete(Unit)
                    }
                }
            }
        }
    }

    fun setInitialRecordingEnabled(enabled: Boolean) {
        synchronized(stateLock) {
            recordingEnabled = enabled
            if (!enabled) {
                activeSession = null
                pendingTrack = null
            }
        }
    }

    fun onRecordingEnabledChanged(
        enabled: Boolean,
        currentTrack: ListeningTrackSnapshot? = null,
        isPlaying: Boolean = false,
    ) {
        synchronized(stateLock) {
            if (enabled == recordingEnabled) return
            recordingEnabled = enabled
            if (!enabled) {
                activeSession = null
                pendingTrack = null
            } else {
                pendingTrack = currentTrack
                if (currentTrack != null && isPlaying) {
                    activeSession = createActiveSession(currentTrack, isPlaying = true)
                }
            }
        }
    }

    fun onItemTransition(
        newTrack: ListeningTrackSnapshot?,
        naturalEnd: Boolean,
        isPlaying: Boolean,
    ) {
        synchronized(stateLock) {
            activeSession?.let { current ->
                finalizeSessionLocked(current, naturalEnd = naturalEnd)
                activeSession = null
            }
            pendingTrack = newTrack
            if (recordingEnabled && newTrack != null && isPlaying) {
                activeSession = createActiveSession(newTrack, isPlaying = true)
            }
        }
    }

    fun onIsPlayingChanged(
        isPlaying: Boolean,
        currentTrack: ListeningTrackSnapshot? = null,
    ) {
        synchronized(stateLock) {
            if (currentTrack != null && activeSession == null) {
                pendingTrack = currentTrack
            }
            if (!recordingEnabled) return

            val nowElapsed = clock.elapsedRealtimeMs()
            val session = activeSession
            if (isPlaying) {
                if (session != null) {
                    if (session.playingSinceElapsedMs == null) {
                        session.playingSinceElapsedMs = nowElapsed
                    }
                } else {
                    val trackToStart = currentTrack ?: pendingTrack
                    if (trackToStart != null) {
                        activeSession = createActiveSession(trackToStart, isPlaying = true, nowElapsed = nowElapsed)
                    }
                }
            } else {
                if (session == null) return
                accumulateUpToLocked(session, nowElapsed)
                session.playingSinceElapsedMs = null
                val listenedMs = session.accumulatedListenedMs.roundToLong()
                if (listenedMs >= ListeningHistoryPolicy.MIN_SESSION_LISTENED_MS) {
                    enqueueUpsertIfChangedLocked(
                        session = session,
                        record = buildRecord(session, listenedMs, SessionEndReason.STOPPED),
                    )
                }
            }
        }
    }

    fun onPlaybackSpeedChanged(speed: Float) {
        synchronized(stateLock) {
            val sanitized = if (speed.isFinite() && speed > 0f) speed else 1f
            val session = activeSession
            if (session != null && session.playingSinceElapsedMs != null) {
                accumulateUpToLocked(session, clock.elapsedRealtimeMs())
            }
            currentSpeed = sanitized
        }
    }

    fun onDurationKnown(durationMs: Long) {
        if (durationMs <= 0L) return
        synchronized(stateLock) {
            pendingTrack = pendingTrack?.copy(durationMs = durationMs)
            activeSession?.let { it.durationMs = durationMs }
        }
    }

    fun onEndedNaturally() {
        synchronized(stateLock) {
            val session = activeSession ?: return
            finalizeSessionLocked(session, naturalEnd = true)
            activeSession = null
            pendingTrack = null
        }
    }

    fun onStoppedOrDestroyed() {
        synchronized(stateLock) {
            activeSession?.let { current ->
                finalizeSessionLocked(current, naturalEnd = false)
            }
            activeSession = null
            pendingTrack = null
        }
    }

    fun onCheckpoint() {
        synchronized(stateLock) {
            if (!recordingEnabled) return
            val session = activeSession ?: return
            if (session.playingSinceElapsedMs != null) {
                accumulateUpToLocked(session, clock.elapsedRealtimeMs())
            }
            val listenedMs = session.accumulatedListenedMs.roundToLong()
            if (listenedMs >= ListeningHistoryPolicy.MIN_SESSION_LISTENED_MS) {
                enqueueUpsertIfChangedLocked(
                    session = session,
                    record = buildRecord(session, listenedMs, SessionEndReason.STOPPED),
                )
            }
        }
    }

    fun onHistoryCleared() {
        synchronized(stateLock) {
            generation.incrementAndGet()
            activeSession = null
            pendingTrack = null
            writeChannel.trySend(WriteCommand.Clear(ack = null))
        }
    }

    suspend fun clearHistoryAndAwait() {
        val ack = CompletableDeferred<Unit>()
        synchronized(stateLock) {
            generation.incrementAndGet()
            activeSession = null
            pendingTrack = null
            writeChannel.trySend(WriteCommand.Clear(ack = ack))
        }
        ack.await()
    }

    private fun createActiveSession(
        track: ListeningTrackSnapshot,
        isPlaying: Boolean,
        nowElapsed: Long = clock.elapsedRealtimeMs(),
    ): ActiveSession {
        val startedAt = clock.currentTimeMillis()
        return ActiveSession(
            handle = SessionHandle(),
            track = track,
            startedAt = startedAt,
            utcOffsetMinutes = clock.utcOffsetMinutes(startedAt),
            durationMs = track.durationMs.coerceAtLeast(0L),
            playingSinceElapsedMs = if (isPlaying) nowElapsed else null,
        )
    }

    private fun accumulateUpToLocked(session: ActiveSession, nowElapsedMs: Long) {
        val startedElapsed = session.playingSinceElapsedMs ?: return
        val deltaMs = (nowElapsedMs - startedElapsed).coerceAtLeast(0L)
        if (deltaMs > 0L) {
            session.accumulatedListenedMs += deltaMs.toDouble() * currentSpeed.toDouble()
        }
        session.playingSinceElapsedMs = nowElapsedMs
    }

    private fun finalizeSessionLocked(session: ActiveSession, naturalEnd: Boolean) {
        if (session.playingSinceElapsedMs != null) {
            accumulateUpToLocked(session, clock.elapsedRealtimeMs())
            session.playingSinceElapsedMs = null
        }
        val listenedMs = session.accumulatedListenedMs.roundToLong()
        if (listenedMs < ListeningHistoryPolicy.MIN_SESSION_LISTENED_MS) {
            return
        }
        val endReason = ListeningHistoryPolicy.classifyEnd(
            naturalEnd = naturalEnd,
            listenedMs = listenedMs,
        )
        enqueueUpsertIfChangedLocked(
            session = session,
            record = buildRecord(session, listenedMs, endReason),
        )
    }

    private fun buildRecord(
        session: ActiveSession,
        listenedMs: Long,
        endReason: SessionEndReason,
    ): ListeningSessionRecord = ListeningSessionRecord(
        id = session.handle.persistedId,
        trackId = session.track.trackId,
        title = session.track.title,
        artist = session.track.artist,
        album = session.track.album,
        genre = session.track.genre,
        trackAddedAt = null,
        startedAt = session.startedAt,
        utcOffsetMinutes = session.utcOffsetMinutes,
        listenedMs = listenedMs,
        durationMs = session.durationMs.coerceAtLeast(0L),
        endReason = endReason,
        counted = ListeningHistoryPolicy.isCountedPlay(
            listenedMs = listenedMs,
            durationMs = session.durationMs.coerceAtLeast(0L),
        ),
    )

    private fun enqueueUpsertIfChangedLocked(
        session: ActiveSession,
        record: ListeningSessionRecord,
    ) {
        val prev = session.lastWrittenRecord
        if (prev != null &&
            prev.listenedMs == record.listenedMs &&
            prev.durationMs == record.durationMs &&
            prev.endReason == record.endReason &&
            prev.counted == record.counted
        ) {
            return
        }
        session.lastWrittenRecord = record
        writeChannel.trySend(
            WriteCommand.Upsert(
                handle = session.handle,
                record = record,
                generation = generation.get(),
            ),
        )
    }
}
