package com.example.vayu.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.Tracks
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.vayu.core.model.RepeatMode
import com.example.vayu.core.model.TechnicalAudioInfo
import com.example.vayu.core.model.Track
import com.example.vayu.data.local.db.TrackDao
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class PlaybackController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val persistenceManager: PlaybackPersistenceManager,
    private val audioTechnicalInfoReader: AudioTechnicalInfoReader,
    private val trackDao: TrackDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val connectMutex = Mutex()

    private var mediaController: MediaController? = null
    private var positionTickerJob: Job? = null
    private var messageClearJob: Job? = null
    private var audioInfoJob: Job? = null
    private var lastAudioInfoKey: String? = null

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    init {
        scope.launch {
            persistenceManager.quietMessage.collectLatest { message ->
                if (message != null) {
                    showTransientMessage(message)
                    persistenceManager.clearQuietMessage()
                }
            }
        }
    }

    fun ensureConnected() {
        scope.launch {
            getOrConnectController()
        }
    }

    fun playTracks(tracks: List<Track>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            val mediaItems = tracks.map { MediaItemMapper.toMediaItem(it) }
            controller.setMediaItems(mediaItems, safeIndex, 0L)
            controller.prepare()
            controller.play()
            syncFromController(controller)
            persistQueueSnapshot(controller)
        }
    }

    fun playShuffled(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val randomStart = tracks.indices.random()
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            val mediaItems = tracks.map { MediaItemMapper.toMediaItem(it) }
            controller.shuffleModeEnabled = true
            controller.setMediaItems(mediaItems, randomStart, 0L)
            controller.prepare()
            controller.play()
            syncFromController(controller)
            persistQueueSnapshot(controller)
        }
    }

    fun playNext(track: Track) {
        playNextTracks(listOf(track))
    }

    fun playNextTracks(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            val items = tracks.map { MediaItemMapper.toMediaItem(it) }
            if (controller.mediaItemCount == 0) {
                controller.setMediaItems(items, 0, 0L)
                controller.prepare()
                controller.play()
            } else {
                val insertIndex = (controller.currentMediaItemIndex + 1)
                    .coerceIn(0, controller.mediaItemCount)
                controller.addMediaItems(insertIndex, items)
                val msg = if (tracks.size == 1) {
                    "Playing next: ${tracks.first().title}"
                } else {
                    "Playing ${tracks.size} tracks next"
                }
                showTransientMessage(msg)
            }
            syncFromController(controller)
            persistQueueSnapshot(controller)
        }
    }

    fun addToQueue(track: Track) {
        addTracksToQueue(listOf(track))
    }

    fun addTracksToQueue(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            val items = tracks.map { MediaItemMapper.toMediaItem(it) }
            if (controller.mediaItemCount == 0) {
                controller.setMediaItems(items, 0, 0L)
                controller.prepare()
                controller.play()
            } else {
                controller.addMediaItems(items)
                val msg = if (tracks.size == 1) {
                    "Added to queue: ${tracks.first().title}"
                } else {
                    "Added ${tracks.size} tracks to queue"
                }
                showTransientMessage(msg)
            }
            syncFromController(controller)
            persistQueueSnapshot(controller)
        }
    }

    fun removeFromQueue(index: Int) {
        removeQueueIndices(setOf(index))
    }

    fun removeQueueIndices(indices: Set<Int>) {
        if (indices.isEmpty()) return
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            removeQueueIndicesInternal(controller, indices)
        }
    }

    fun removeTracksByMediaStoreIds(mediaStoreIds: Set<Long>) {
        if (mediaStoreIds.isEmpty()) return
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            val indices = buildSet {
                for (i in 0 until controller.mediaItemCount) {
                    val track = MediaItemMapper.toTrack(controller.getMediaItemAt(i))
                    if (track.mediaStoreId in mediaStoreIds) {
                        add(i)
                    }
                }
            }
            if (indices.isNotEmpty()) {
                removeQueueIndicesInternal(controller, indices)
            }
        }
    }

    private fun removeQueueIndicesInternal(
        controller: MediaController,
        indicesToRemove: Set<Int>,
    ) {
        val count = controller.mediaItemCount
        if (count == 0 || indicesToRemove.isEmpty()) return
        val validRemove = indicesToRemove.filter { it in 0 until count }.toSet()
        if (validRemove.isEmpty()) return

        val currentIdx = controller.currentMediaItemIndex
        val isCurrentRemoved = currentIdx in validRemove
        val wasPlaying = controller.isPlaying || controller.playWhenReady

        var targetOldIndexAfterCurrent: Int? = null
        if (isCurrentRemoved) {
            for (i in (currentIdx + 1) until count) {
                if (i !in validRemove) {
                    targetOldIndexAfterCurrent = i
                    break
                }
            }
        }

        for (idx in validRemove.sortedDescending()) {
            controller.removeMediaItem(idx)
        }

        if (controller.mediaItemCount == 0) {
            controller.stop()
        } else if (isCurrentRemoved) {
            if (targetOldIndexAfterCurrent != null) {
                val removedBeforeTarget = validRemove.count { it < targetOldIndexAfterCurrent }
                val newIndex = (targetOldIndexAfterCurrent - removedBeforeTarget)
                    .coerceIn(0, controller.mediaItemCount - 1)
                controller.seekToDefaultPosition(newIndex)
                controller.prepare()
                if (wasPlaying) controller.play() else controller.pause()
            } else {
                controller.pause()
                controller.stop()
                controller.seekToDefaultPosition(0)
            }
        }

        syncFromController(controller)
        persistQueueSnapshot(controller)
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            val count = controller.mediaItemCount
            if (fromIndex !in 0 until count || toIndex !in 0 until count) return@launch
            controller.moveMediaItem(fromIndex, toIndex)
            syncFromController(controller)
            persistQueueSnapshot(controller)
        }
    }

    fun jumpToQueueIndex(
        index: Int,
        isTrackAvailable: (Track) -> Boolean = { true },
    ) {
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            if (index !in 0 until controller.mediaItemCount) return@launch
            val track = MediaItemMapper.toTrack(controller.getMediaItemAt(index))
            if (!isTrackAvailable(track)) {
                showTransientMessage("Track unavailable · folder hidden")
                return@launch
            }
            controller.seekToDefaultPosition(index)
            controller.prepare()
            controller.play()
            syncFromController(controller)
        }
    }

    fun showMessage(message: String) {
        showTransientMessage(message)
    }

    fun clearQueue() {
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            controller.clearMediaItems()
            controller.stop()
            syncFromController(controller)
            persistQueueSnapshot(controller)
        }
    }

    fun togglePlayPause() {
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            if (controller.mediaItemCount == 0) return@launch
            if (controller.isPlaying) {
                controller.pause()
            } else {
                if (controller.playbackState == Player.STATE_IDLE) {
                    controller.prepare()
                }
                controller.play()
            }
            syncFromController(controller)
        }
    }

    fun skipNext() {
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            if (controller.mediaItemCount == 0) return@launch
            if (controller.playbackState == Player.STATE_IDLE) {
                controller.prepare()
            }
            controller.seekToNext()
            if (!controller.isPlaying) {
                controller.play()
            }
            syncFromController(controller)
        }
    }

    fun skipPrevious() {
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            if (controller.mediaItemCount == 0) return@launch
            if (controller.playbackState == Player.STATE_IDLE) {
                controller.prepare()
            }
            controller.seekToPrevious()
            if (!controller.isPlaying) {
                controller.play()
            }
            syncFromController(controller)
        }
    }

    fun seekTo(positionMs: Long) {
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            val clamped = positionMs.coerceAtLeast(0L)
            controller.seekTo(clamped)
            _uiState.update { it.copy(positionMs = clamped) }
        }
    }

    fun toggleShuffle() {
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            controller.shuffleModeEnabled = !controller.shuffleModeEnabled
            syncFromController(controller)
        }
    }

    fun cycleRepeatMode() {
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            val next = when (controller.repeatMode.toDomainRepeatMode()) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            controller.repeatMode = next.toMedia3RepeatMode()
            syncFromController(controller)
        }
    }

    fun dismissMessage() {
        messageClearJob?.cancel()
        _uiState.update { it.copy(quietMessage = null) }
    }

    suspend fun loadDetailedAudioInfo(track: Track): TechnicalAudioInfo {
        val controller = mediaController
        val isCurrentTrack = controller != null &&
            controller.isConnected &&
            _uiState.value.currentTrack?.mediaStoreId == track.mediaStoreId
        val hint = if (isCurrentTrack) extractPlayerTrackHint(controller) else null
        return audioTechnicalInfoReader.readForTrack(
            track = track,
            playerHint = hint,
            includeOutputRoute = true,
        )
    }

    private fun showTransientMessage(message: String) {
        messageClearJob?.cancel()
        _uiState.update { it.copy(quietMessage = message) }
        messageClearJob = scope.launch {
            delay(MESSAGE_AUTO_DISMISS_MS)
            _uiState.update { state ->
                if (state.quietMessage == message) state.copy(quietMessage = null) else state
            }
        }
    }

    private suspend fun getOrConnectController(): MediaController? {
        mediaController?.let { if (it.isConnected) return it }
        return connectMutex.withLock {
            mediaController?.let { if (it.isConnected) return@withLock it }
            runCatching {
                val token = SessionToken(
                    context,
                    ComponentName(context, VayuPlaybackService::class.java),
                )
                val controller = MediaController.Builder(context, token)
                    .buildAsync()
                    .awaitOnMain(context)
                controller.addListener(controllerListener)
                mediaController = controller
                syncFromController(controller)
                controller
            }.getOrNull()
        }
    }

    private val controllerListener = object : Player.Listener {
        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            mediaController?.let(::syncFromController)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            mediaController?.let(::syncFromController)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val controller = mediaController ?: return
            syncFromController(controller)
            if (isPlaying) {
                startPositionTicker(controller)
            } else {
                positionTickerJob?.cancel()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            mediaController?.let(::syncFromController)
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            mediaController?.let(::syncFromController)
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            mediaController?.let(::syncFromController)
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            mediaController?.let(::syncFromController)
        }

        override fun onTracksChanged(tracks: Tracks) {
            val controller = mediaController ?: return
            val currentTrack = _uiState.value.currentTrack ?: return
            refreshCurrentTrackAudioInfo(controller, currentTrack, forceRefresh = true)
        }
    }

    private fun startPositionTicker(controller: MediaController) {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (isActive && controller.isPlaying) {
                _uiState.update { state ->
                    val dur = resolveDurationMs(controller, state.currentTrack)
                    state.copy(
                        positionMs = controller.currentPosition.coerceAtLeast(0L),
                        durationMs = dur,
                    )
                }
                delay(POSITION_POLL_INTERVAL_MS)
            }
        }
    }

    private fun syncFromController(controller: MediaController) {
        val count = controller.mediaItemCount
        val entries = buildList(count) {
            for (i in 0 until count) {
                val item = controller.getMediaItemAt(i)
                add(
                    QueueEntry(
                        queueUid = MediaItemMapper.queueUidOf(item),
                        track = MediaItemMapper.toTrack(item),
                    ),
                )
            }
        }
        val currentIdx = if (entries.isEmpty()) -1 else controller.currentMediaItemIndex.coerceIn(0, entries.lastIndex)
        val currentTrack = entries.getOrNull(currentIdx)?.track
        val durationMs = resolveDurationMs(controller, currentTrack)
        val positionMs = if (entries.isEmpty()) 0L else controller.currentPosition.coerceAtLeast(0L)

        val trackChanged = _uiState.value.currentTrack?.mediaStoreId != currentTrack?.mediaStoreId ||
            _uiState.value.currentTrack?.contentUri != currentTrack?.contentUri

        _uiState.update { state ->
            state.copy(
                queue = entries,
                currentIndex = currentIdx,
                isPlaying = controller.isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode.toDomainRepeatMode(),
                currentTrackAudioInfo = if (trackChanged) null else state.currentTrackAudioInfo,
            )
        }

        if (currentTrack != null) {
            refreshCurrentTrackAudioInfo(controller, currentTrack, forceRefresh = trackChanged)
        } else {
            audioInfoJob?.cancel()
            lastAudioInfoKey = null
        }

        if (controller.isPlaying && positionTickerJob?.isActive != true) {
            startPositionTicker(controller)
        } else if (!controller.isPlaying) {
            positionTickerJob?.cancel()
        }
    }

    private fun refreshCurrentTrackAudioInfo(
        controller: MediaController,
        track: Track,
        forceRefresh: Boolean,
    ) {
        val key = "${track.mediaStoreId}_${track.contentUri}"
        if (!forceRefresh && key == lastAudioInfoKey && _uiState.value.currentTrackAudioInfo != null) {
            return
        }
        lastAudioInfoKey = key
        val hint = extractPlayerTrackHint(controller)
        audioInfoJob?.cancel()
        audioInfoJob = scope.launch {
            val info = audioTechnicalInfoReader.readForTrack(
                track = track,
                playerHint = hint,
                includeOutputRoute = false,
            )
            val codec = info.codec
            if (!codec.isNullOrBlank() && track.verifiedCodec != codec && track.mediaStoreId > 0L) {
                scope.launch(Dispatchers.IO) {
                    runCatching { trackDao.updateVerifiedCodec(track.mediaStoreId, codec) }
                }
            }
            _uiState.update { state ->
                if (state.currentTrack?.mediaStoreId == track.mediaStoreId &&
                    state.currentTrack?.contentUri == track.contentUri
                ) {
                    state.copy(currentTrackAudioInfo = info)
                } else {
                    state
                }
            }
        }
    }

    private fun extractPlayerTrackHint(controller: MediaController?): PlayerTrackFormatHint? {
        if (controller == null || !controller.isConnected) return null
        val audioGroup = controller.currentTracks.groups.firstOrNull { group ->
            group.type == C.TRACK_TYPE_AUDIO && group.isSelected && group.length > 0
        } ?: controller.currentTracks.groups.firstOrNull { group ->
            group.type == C.TRACK_TYPE_AUDIO && group.length > 0
        } ?: return null

        val format = audioGroup.getTrackFormat(0)
        return PlayerTrackFormatHint(
            mediaId = controller.currentMediaItem?.mediaId,
            sampleMimeType = format.sampleMimeType,
            codecs = format.codecs,
            sampleRateHz = format.sampleRate.takeIf { it != androidx.media3.common.Format.NO_VALUE && it > 0 },
            channelCount = format.channelCount.takeIf { it != androidx.media3.common.Format.NO_VALUE && it > 0 },
            bitrateBps = format.bitrate.takeIf { it != androidx.media3.common.Format.NO_VALUE && it > 0 },
            pcmEncoding = format.pcmEncoding.takeIf { it != androidx.media3.common.Format.NO_VALUE },
        )
    }

    private fun resolveDurationMs(controller: MediaController, track: Track?): Long {
        val playerDur = controller.duration
        return if (playerDur != C.TIME_UNSET && playerDur > 0L) {
            playerDur
        } else {
            track?.durationMs ?: 0L
        }
    }

    private fun persistQueueSnapshot(controller: MediaController) {
        val tracks = buildList(controller.mediaItemCount) {
            for (i in 0 until controller.mediaItemCount) {
                add(MediaItemMapper.toTrack(controller.getMediaItemAt(i)))
            }
        }
        scope.launch(Dispatchers.IO) {
            persistenceManager.saveQueue(tracks)
        }
    }

    private companion object {
        const val POSITION_POLL_INTERVAL_MS = 300L
        const val MESSAGE_AUTO_DISMISS_MS = 3_500L
    }
}

private suspend fun <T> ListenableFuture<T>.awaitOnMain(context: Context): T =
    suspendCancellableCoroutine { continuation ->
        addListener(
            {
                try {
                    continuation.resume(get())
                } catch (t: Throwable) {
                    continuation.resumeWithException(t.cause ?: t)
                }
            },
            ContextCompat.getMainExecutor(context),
        )
        continuation.invokeOnCancellation {
            cancel(false)
        }
    }
