package com.example.vayu.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.example.vayu.core.model.EqualizerCustomPreset
import com.example.vayu.core.model.EqualizerDeviceCapabilities
import com.example.vayu.core.model.EqualizerMapper
import com.example.vayu.core.model.EqualizerPresetSelection
import com.example.vayu.core.model.EqualizerPresetType
import com.example.vayu.core.model.EqualizerSettingsState
import com.example.vayu.core.model.PlaybackSpeedPitch
import com.example.vayu.core.model.RepeatMode
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.SavedPositionPolicy
import com.example.vayu.core.model.SleepTimerMath
import com.example.vayu.core.model.SleepTimerState
import com.example.vayu.core.model.TechnicalAudioInfo
import com.example.vayu.core.model.Track
import com.example.vayu.data.local.db.TrackDao
import com.example.vayu.data.repository.PreferencesRepository
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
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
    private val audioToolsBridge: PlaybackAudioToolsBridge,
    private val preferencesRepository: PreferencesRepository,
    private val playbackSourceRepository: PlaybackSourceRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val connectMutex = Mutex()

    private var mediaController: MediaController? = null
    private var positionTickerJob: Job? = null
    private var messageClearJob: Job? = null
    private var pendingMessageAction: (() -> Unit)? = null
    private var audioInfoJob: Job? = null
    private var queueDeriveJob: Job? = null
    private var syncGeneration: Long = 0L
    private var lastAudioInfoKey: String? = null

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    val sourcePlaylistId: StateFlow<Long?> = playbackSourceRepository.sourcePlaylistId
    val sourcePlaylistName: StateFlow<String?> = playbackSourceRepository.sourcePlaylistNameState

    data class PendingResumePrompt(
        val tracks: List<Track>,
        val startIndex: Int,
        val shuffleEnabled: Boolean?,
        val savedPositionMs: Long,
        val sourcePlaylistId: Long? = null,
    )

    private val _pendingResumePrompt = MutableStateFlow<PendingResumePrompt?>(null)
    val pendingResumePrompt: StateFlow<PendingResumePrompt?> = _pendingResumePrompt.asStateFlow()

    val sleepTimerState: StateFlow<SleepTimerState> = audioToolsBridge.sleepTimerState
    val equalizerCapabilities: StateFlow<EqualizerDeviceCapabilities> = audioToolsBridge.equalizerCapabilities

    val equalizerSettings: StateFlow<EqualizerSettingsState> =
        preferencesRepository.equalizerSettings.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = EqualizerSettingsState(),
        )

    val sleepTimerDefaultMinutes: StateFlow<Int> =
        preferencesRepository.sleepTimerDefaultMinutes.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = SleepTimerState.DEFAULT_TIMER_MINUTES,
        )

    val sleepTimerDefaultEndOfTrack: StateFlow<Boolean> =
        preferencesRepository.sleepTimerDefaultEndOfTrack.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = false,
        )

    val sleepTimerFadeEnabled: StateFlow<Boolean> =
        preferencesRepository.sleepTimerFadeEnabled.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = true,
        )

    val sleepTimerFadeDurationSec: StateFlow<Int> =
        preferencesRepository.sleepTimerFadeDurationSec.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = SleepTimerState.DEFAULT_FADE_DURATION_SEC,
        )

    val replayGainEnabled: StateFlow<Boolean> =
        preferencesRepository.replayGainEnabled.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = false,
        )

    val lastPlaybackError: StateFlow<String?> = audioToolsBridge.lastPlaybackError

    val replayGainMode: StateFlow<ReplayGainMode> =
        preferencesRepository.replayGainMode.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = ReplayGainMode.TRACK,
        )

    val resumePlaybackEnabled: StateFlow<Boolean> =
        preferencesRepository.resumePlaybackEnabled.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = true,
        )

    val playbackSpeed: StateFlow<Float> =
        preferencesRepository.playbackSpeed.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = PlaybackSpeedPitch.DEFAULT_SPEED,
        )

    val playbackPitchSemitones: StateFlow<Float> =
        preferencesRepository.playbackPitchSemitones.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = PlaybackSpeedPitch.DEFAULT_PITCH_SEMITONES,
        )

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

    fun playTracks(
        tracks: List<Track>,
        startIndex: Int,
        shuffleEnabled: Boolean? = null,
        sourcePlaylistId: Long? = null,
    ) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val picked = tracks[safeIndex]
        val isAlreadyCurrent = _uiState.value.currentTrack?.mediaStoreId == picked.mediaStoreId
        scope.launch {
            if (!isAlreadyCurrent && SavedPositionPolicy.isLongTrack(picked.durationMs)) {
                val savedPositionMs = persistenceManager.getSavedPositionMs(picked.mediaStoreId)
                if (SavedPositionPolicy.shouldPromptResume(
                        savedPositionMs = savedPositionMs,
                        durationMs = picked.durationMs,
                        isExplicitUserPick = true,
                        isAlreadyCurrentTrack = false,
                    )
                ) {
                    _pendingResumePrompt.value = PendingResumePrompt(
                        tracks = tracks,
                        startIndex = safeIndex,
                        shuffleEnabled = shuffleEnabled,
                        savedPositionMs = savedPositionMs!!,
                        sourcePlaylistId = sourcePlaylistId,
                    )
                    return@launch
                }
            }
            startTracksInternal(
                tracks = tracks,
                startIndex = safeIndex,
                shuffleEnabled = shuffleEnabled,
                startPositionMs = 0L,
                sourcePlaylistId = sourcePlaylistId,
            )
        }
    }

    fun confirmResumePrompt(resume: Boolean) {
        val prompt = _pendingResumePrompt.value ?: return
        _pendingResumePrompt.value = null
        val picked = prompt.tracks[prompt.startIndex]
        scope.launch {
            if (!resume) {
                persistenceManager.clearSavedPosition(picked.mediaStoreId)
            }
            startTracksInternal(
                tracks = prompt.tracks,
                startIndex = prompt.startIndex,
                shuffleEnabled = prompt.shuffleEnabled,
                startPositionMs = if (resume) prompt.savedPositionMs else 0L,
                sourcePlaylistId = prompt.sourcePlaylistId,
            )
        }
    }

    fun dismissResumePrompt() {
        _pendingResumePrompt.value = null
    }

    fun onAppBackgrounded() {
        val current = _uiState.value.currentTrack ?: return
        val controller = mediaController ?: return
        val positionMs = controller.currentPosition.coerceAtLeast(0L)
        val durationMs = controller.duration.takeIf { it > 0L } ?: current.durationMs
        scope.launch {
            persistenceManager.saveOrClearLongTrackPosition(
                trackId = current.mediaStoreId,
                title = current.title,
                artist = current.artist,
                durationMs = durationMs,
                positionMs = positionMs,
                ended = false,
            )
        }
    }

    private suspend fun startTracksInternal(
        tracks: List<Track>,
        startIndex: Int,
        shuffleEnabled: Boolean?,
        startPositionMs: Long,
        sourcePlaylistId: Long? = null,
    ) {
        val controller = getOrConnectController() ?: return
        val mediaItems = tracks.map { MediaItemMapper.toMediaItem(it) }
        if (shuffleEnabled != null) {
            controller.shuffleModeEnabled = shuffleEnabled
        }
        if (sourcePlaylistId != null && sourcePlaylistId > 0L) {
            playbackSourceRepository.setPlaylistSource(sourcePlaylistId)
        } else {
            playbackSourceRepository.clearSource()
        }
        controller.setMediaItems(mediaItems, startIndex, startPositionMs.coerceAtLeast(0L))
        controller.prepare()
        controller.play()
        syncFromController(controller)
        persistQueueSnapshot(controller)
    }

    fun playShuffled(
        tracks: List<Track>,
        sourcePlaylistId: Long? = null,
    ) {
        if (tracks.isEmpty()) return
        val orderedTracks = ShuffleQueueOrder.shuffledQueue(tracks)
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            val mediaItems = orderedTracks.map { MediaItemMapper.toMediaItem(it) }
            if (sourcePlaylistId != null && sourcePlaylistId > 0L) {
                playbackSourceRepository.setPlaylistSource(sourcePlaylistId)
            } else {
                playbackSourceRepository.clearSource()
            }
            controller.setMediaItems(mediaItems, 0, 0L)
            controller.shuffleModeEnabled = true
            controller.prepare()
            controller.play()
            syncFromController(controller)
            persistQueueSnapshot(controller)
        }
    }

    fun playNext(track: Track) {
        playNextTracks(listOf(track))
    }

    fun playOrInsertNext(track: Track) {
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            val count = controller.mediaItemCount
            if (count == 0) {
                playbackSourceRepository.clearSource()
                val item = MediaItemMapper.toMediaItem(track)
                controller.setMediaItems(listOf(item), 0, 0L)
                controller.prepare()
                controller.play()
                syncFromController(controller)
                persistQueueSnapshot(controller)
                return@launch
            }
            var existingIndex = -1
            for (i in 0 until count) {
                if (MediaItemMapper.toTrack(controller.getMediaItemAt(i)).mediaStoreId == track.mediaStoreId) {
                    existingIndex = i
                    break
                }
            }
            if (existingIndex >= 0) {
                controller.seekToDefaultPosition(existingIndex)
                controller.prepare()
                controller.play()
                syncFromController(controller)
            } else {
                val insertIndex = (controller.currentMediaItemIndex + 1).coerceIn(0, count)
                controller.addMediaItems(insertIndex, listOf(MediaItemMapper.toMediaItem(track)))
                controller.seekToDefaultPosition(insertIndex)
                controller.prepare()
                controller.play()
                syncFromController(controller)
                persistQueueSnapshot(controller)
            }
        }
    }

    fun playNextTracks(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            val items = tracks.map { MediaItemMapper.toMediaItem(it) }
            if (controller.mediaItemCount == 0) {
                playbackSourceRepository.clearSource()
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
                playbackSourceRepository.clearSource()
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

    fun showMessage(
        message: String,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
    ) {
        showTransientMessage(message, actionLabel, onAction)
    }

    fun invokeMessageAction() {
        val action = pendingMessageAction
        pendingMessageAction = null
        messageClearJob?.cancel()
        _uiState.update { it.copy(quietMessage = null, quietMessageActionLabel = null) }
        action?.invoke()
    }

    fun clearQueue() {
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            playbackSourceRepository.clearSource()
            controller.clearMediaItems()
            controller.stop()
            syncFromController(controller)
            persistQueueSnapshot(controller)
        }
    }

    fun playCurrent() {
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            if (controller.mediaItemCount == 0) return@launch
            if (controller.playbackState == Player.STATE_IDLE || controller.playerError != null) {
                controller.prepare()
            } else if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(controller.currentMediaItemIndex.coerceAtLeast(0), 0L)
            }
            if (!controller.isPlaying) {
                controller.play()
            }
            syncFromController(controller)
        }
    }

    fun playTracksFromSavedOrFallback(
        fallbackTracks: List<Track>,
        targetTrack: Track,
    ) {
        scope.launch {
            val savedQueue = persistenceManager.loadQueue()
            val savedState = persistenceManager.loadPlaybackState()
            val plan = resolveSavedQueueStartPlan(
                savedQueue = savedQueue,
                savedIndex = savedState.currentIndex,
                savedPositionMs = savedState.positionMs,
                fallbackTracks = fallbackTracks,
                targetTrack = targetTrack,
            )
            if (plan.tracks.isEmpty()) return@launch
            if (plan.tracks !== savedQueue) {
                playbackSourceRepository.clearSource()
            }
            val controller = getOrConnectController() ?: return@launch
            val mediaItems = plan.tracks.map { MediaItemMapper.toMediaItem(it) }
            controller.setMediaItems(mediaItems, plan.startIndex, plan.positionMs)
            controller.prepare()
            controller.play()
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
                if (controller.playbackState == Player.STATE_IDLE || controller.playerError != null) {
                    controller.prepare()
                } else if (controller.playbackState == Player.STATE_ENDED) {
                    controller.seekTo(controller.currentMediaItemIndex.coerceAtLeast(0), 0L)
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
            _positionMs.value = clamped
        }
    }

    fun toggleShuffle() {
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            controller.shuffleModeEnabled = !controller.shuffleModeEnabled
            syncFromController(controller)
        }
    }

    fun reshuffleQueue() {
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            if (!controller.shuffleModeEnabled || controller.mediaItemCount <= 1) return@launch
            controller.sendCustomCommand(
                SessionCommand(PlaybackAudioToolsBridge.ACTION_RESHUFFLE_QUEUE, android.os.Bundle.EMPTY),
                android.os.Bundle.EMPTY,
            ).awaitOnMain(context)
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

    fun startTimedSleepTimer(minutes: Int) {
        val safeMinutes = SleepTimerMath.clampTimerMinutes(minutes)
        val durationMs = safeMinutes * 60_000L
        val fadeEnabled = sleepTimerFadeEnabled.value
        val fadeSec = sleepTimerFadeDurationSec.value
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            controller.sendCustomCommand(
                SessionCommand(PlaybackAudioToolsBridge.ACTION_START_TIMED_SLEEP_TIMER, android.os.Bundle.EMPTY),
                PlaybackAudioToolsBridge.timedTimerBundle(
                    durationMs = durationMs,
                    fadeEnabled = fadeEnabled,
                    fadeDurationSec = fadeSec,
                ),
            ).awaitOnMain(context)
        }
    }

    fun startEndOfTrackSleepTimer() {
        val fadeEnabled = sleepTimerFadeEnabled.value
        val fadeSec = sleepTimerFadeDurationSec.value
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            controller.sendCustomCommand(
                SessionCommand(PlaybackAudioToolsBridge.ACTION_START_END_OF_TRACK_SLEEP_TIMER, android.os.Bundle.EMPTY),
                PlaybackAudioToolsBridge.endOfTrackBundle(
                    fadeEnabled = fadeEnabled,
                    fadeDurationSec = fadeSec,
                ),
            ).awaitOnMain(context)
        }
    }

    fun extendSleepTimer(minutes: Int) {
        if (minutes <= 0) return
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            controller.sendCustomCommand(
                SessionCommand(PlaybackAudioToolsBridge.ACTION_EXTEND_SLEEP_TIMER, android.os.Bundle.EMPTY),
                PlaybackAudioToolsBridge.extendTimerBundle(minutes * 60_000L),
            ).awaitOnMain(context)
        }
    }

    fun cancelSleepTimer() {
        scope.launch {
            val controller = getOrConnectController() ?: return@launch
            controller.sendCustomCommand(
                SessionCommand(PlaybackAudioToolsBridge.ACTION_CANCEL_SLEEP_TIMER, android.os.Bundle.EMPTY),
                android.os.Bundle.EMPTY,
            ).awaitOnMain(context)
        }
    }

    fun setSleepTimerFadeEnabled(enabled: Boolean) {
        scope.launch {
            preferencesRepository.setSleepTimerFadeEnabled(enabled)
            if (sleepTimerState.value.isActive) {
                val controller = getOrConnectController() ?: return@launch
                controller.sendCustomCommand(
                    SessionCommand(PlaybackAudioToolsBridge.ACTION_SET_SLEEP_TIMER_FADE, android.os.Bundle.EMPTY),
                    PlaybackAudioToolsBridge.fadeBundle(
                        fadeEnabled = enabled,
                        fadeDurationSec = sleepTimerFadeDurationSec.value,
                    ),
                ).awaitOnMain(context)
            }
        }
    }

    fun setSleepTimerFadeDurationSec(seconds: Int) {
        val clamped = SleepTimerMath.clampFadeDurationSec(seconds)
        scope.launch {
            preferencesRepository.setSleepTimerFadeDurationSec(clamped)
            if (sleepTimerState.value.isActive) {
                val controller = getOrConnectController() ?: return@launch
                controller.sendCustomCommand(
                    SessionCommand(PlaybackAudioToolsBridge.ACTION_SET_SLEEP_TIMER_FADE, android.os.Bundle.EMPTY),
                    PlaybackAudioToolsBridge.fadeBundle(
                        fadeEnabled = sleepTimerFadeEnabled.value,
                        fadeDurationSec = clamped,
                    ),
                ).awaitOnMain(context)
            }
        }
    }

    fun setEqualizerSheetOpen(open: Boolean) {
        audioToolsBridge.setEqualizerSheetOpen(open)
        if (open) {
            scope.launch {
                val controller = getOrConnectController() ?: return@launch
                runCatching {
                    controller.sendCustomCommand(
                        SessionCommand(PlaybackAudioToolsBridge.ACTION_SYNC_EQUALIZER, android.os.Bundle.EMPTY),
                        android.os.Bundle.EMPTY,
                    ).awaitOnMain(context)
                }
            }
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        scope.launch {
            preferencesRepository.setEqualizerEnabled(enabled)
            if (enabled) {
                getOrConnectController()
            }
        }
    }

    fun setEqualizerBandLevel(bandIndex: Int, levelMb: Int) {
        val caps = equalizerCapabilities.value
        val current = equalizerSettings.value
        val bandCount = maxOf(caps.bands.size, current.bandLevelsMb.size)
        if (bandIndex !in 0 until bandCount) return
        val base = EqualizerMapper.mapSavedBandsToDevice(
            savedLevelsMb = current.bandLevelsMb,
            bandCount = bandCount,
            minMb = caps.minLevelMb,
            maxMb = caps.maxLevelMb,
        ).toMutableList()
        base[bandIndex] = EqualizerMapper.clampBandLevel(levelMb, caps.minLevelMb, caps.maxLevelMb)
        scope.launch {
            preferencesRepository.setEqualizerBandsAndPreset(
                bandLevelsMb = base,
                selection = EqualizerPresetSelection(type = EqualizerPresetType.CUSTOM_UNSAVED),
            )
        }
    }

    fun selectFlatEqualizerPreset() {
        val caps = equalizerCapabilities.value
        val bandCount = maxOf(caps.bands.size, equalizerSettings.value.bandLevelsMb.size)
        val zero = EqualizerMapper.clampBandLevel(0, caps.minLevelMb, caps.maxLevelMb)
        val flatBands = List(bandCount) { zero }
        scope.launch {
            preferencesRepository.setEqualizerBandsAndPreset(
                bandLevelsMb = flatBands,
                selection = EqualizerPresetSelection(type = EqualizerPresetType.FLAT),
            )
        }
    }

    fun selectBuiltInEqualizerPreset(presetIndex: Int) {
        val caps = equalizerCapabilities.value
        val levels = audioToolsBridge.readBuiltInPresetLevels(presetIndex)
            ?: EqualizerMapper.mapSavedBandsToDevice(
                savedLevelsMb = equalizerSettings.value.bandLevelsMb,
                bandCount = caps.bands.size,
                minMb = caps.minLevelMb,
                maxMb = caps.maxLevelMb,
            )
        scope.launch {
            preferencesRepository.setEqualizerBandsAndPreset(
                bandLevelsMb = levels,
                selection = EqualizerPresetSelection(
                    type = EqualizerPresetType.BUILT_IN,
                    builtInIndex = presetIndex,
                ),
            )
        }
    }

    fun selectSavedCustomEqualizerPreset(presetId: String) {
        val current = equalizerSettings.value
        val preset = current.customPresets.firstOrNull { it.id == presetId } ?: return
        val caps = equalizerCapabilities.value
        val bandCount = maxOf(caps.bands.size, preset.bandLevelsMb.size)
        val mapped = EqualizerMapper.mapSavedBandsToDevice(
            savedLevelsMb = preset.bandLevelsMb,
            bandCount = bandCount,
            minMb = caps.minLevelMb,
            maxMb = caps.maxLevelMb,
        )
        scope.launch {
            preferencesRepository.setEqualizerState(
                current.copy(
                    bandLevelsMb = mapped,
                    presetSelection = EqualizerPresetSelection(
                        type = EqualizerPresetType.SAVED_CUSTOM,
                        savedCustomId = preset.id,
                    ),
                    bassBoostStrength = preset.bassBoostStrength,
                    virtualizerStrength = preset.virtualizerStrength,
                ),
            )
        }
    }

    fun saveCustomEqualizerPreset(name: String) {
        val trimmed = name.trim().take(40)
        if (trimmed.isEmpty()) return
        val caps = equalizerCapabilities.value
        val current = equalizerSettings.value
        val bandCount = maxOf(caps.bands.size, current.bandLevelsMb.size)
        val mapped = EqualizerMapper.mapSavedBandsToDevice(
            savedLevelsMb = current.bandLevelsMb,
            bandCount = bandCount,
            minMb = caps.minLevelMb,
            maxMb = caps.maxLevelMb,
        )
        val newPreset = EqualizerCustomPreset(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            bandLevelsMb = mapped,
            bassBoostStrength = current.bassBoostStrength,
            virtualizerStrength = current.virtualizerStrength,
        )
        val updatedPresets = current.customPresets
            .filterNot { it.name.equals(trimmed, ignoreCase = true) } + newPreset
        scope.launch {
            preferencesRepository.setEqualizerState(
                current.copy(
                    bandLevelsMb = mapped,
                    customPresets = updatedPresets,
                    presetSelection = EqualizerPresetSelection(
                        type = EqualizerPresetType.SAVED_CUSTOM,
                        savedCustomId = newPreset.id,
                    ),
                ),
            )
        }
    }

    fun deleteCustomEqualizerPreset(presetId: String) {
        val current = equalizerSettings.value
        val updatedPresets = current.customPresets.filterNot { it.id == presetId }
        val updatedSelection = if (current.presetSelection.type == EqualizerPresetType.SAVED_CUSTOM &&
            current.presetSelection.savedCustomId == presetId
        ) {
            EqualizerPresetSelection(type = EqualizerPresetType.CUSTOM_UNSAVED)
        } else {
            current.presetSelection
        }
        scope.launch {
            preferencesRepository.setEqualizerState(
                current.copy(
                    customPresets = updatedPresets,
                    presetSelection = updatedSelection,
                ),
            )
        }
    }

    fun resetEqualizer() {
        val caps = equalizerCapabilities.value
        val current = equalizerSettings.value
        val bandCount = maxOf(caps.bands.size, current.bandLevelsMb.size)
        val zero = EqualizerMapper.clampBandLevel(0, caps.minLevelMb, caps.maxLevelMb)
        scope.launch {
            preferencesRepository.setEqualizerState(
                current.copy(
                    bandLevelsMb = List(bandCount) { zero },
                    presetSelection = EqualizerPresetSelection(type = EqualizerPresetType.FLAT),
                    bassBoostStrength = 0,
                    virtualizerStrength = 0,
                ),
            )
        }
    }

    fun setBassBoostStrength(strength: Int) {
        scope.launch {
            preferencesRepository.setEqualizerBassBoostStrength(strength)
        }
    }

    fun setVirtualizerStrength(strength: Int) {
        scope.launch {
            preferencesRepository.setEqualizerVirtualizerStrength(strength)
        }
    }

    fun setReplayGainEnabled(enabled: Boolean) {
        scope.launch {
            preferencesRepository.setReplayGainEnabled(enabled)
        }
    }

    fun setVisualizerSurfaceActive(active: Boolean) {
        audioToolsBridge.setVisualizerSurfaceActive(active)
    }

    fun sampleVisualizerFrame(
        outBands: FloatArray,
        outWaveform: FloatArray,
        isPlaying: Boolean,
    ) {
        audioToolsBridge.sampleVisualizerFrame(
            outBands = outBands,
            outWaveform = outWaveform,
            isPlaying = isPlaying,
        )
    }

    fun sampleVisualizerFrame(
        outBands: FloatArray,
        outWaveform: FloatArray,
        outFeatures: FloatArray?,
        isPlaying: Boolean,
        dtMs: Float,
        reducedMotion: Boolean,
    ) {
        audioToolsBridge.sampleVisualizerFrame(
            outBands = outBands,
            outWaveform = outWaveform,
            outFeatures = outFeatures,
            isPlaying = isPlaying,
            dtMs = dtMs,
            reducedMotion = reducedMotion,
        )
    }

    fun setReplayGainMode(mode: ReplayGainMode) {
        scope.launch {
            preferencesRepository.setReplayGainMode(mode)
        }
    }

    fun setResumePlaybackEnabled(enabled: Boolean) {
        scope.launch {
            preferencesRepository.setResumePlaybackEnabled(enabled)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        scope.launch {
            preferencesRepository.setPlaybackSpeed(speed)
        }
    }

    fun setPlaybackPitchSemitones(semitones: Float) {
        scope.launch {
            preferencesRepository.setPlaybackPitchSemitones(semitones)
        }
    }

    fun resetPlaybackSpeedAndPitch() {
        scope.launch {
            preferencesRepository.resetPlaybackSpeedAndPitch()
        }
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

    private fun showTransientMessage(
        message: String,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
    ) {
        messageClearJob?.cancel()
        pendingMessageAction = if (actionLabel != null && onAction != null) onAction else null
        _uiState.update {
            it.copy(
                quietMessage = message,
                quietMessageActionLabel = if (pendingMessageAction != null) actionLabel else null,
            )
        }
        messageClearJob = scope.launch {
            delay(MESSAGE_AUTO_DISMISS_MS)
            pendingMessageAction = null
            _uiState.update { state ->
                if (state.quietMessage == message) {
                    state.copy(quietMessage = null, quietMessageActionLabel = null)
                } else {
                    state
                }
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
                val dur = resolveDurationMs(controller, _uiState.value.currentTrack)
                _positionMs.value = controller.currentPosition.coerceAtLeast(0L)
                if (_uiState.value.durationMs != dur) {
                    _uiState.update { state -> state.copy(durationMs = dur) }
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

        val shuffleEnabled = controller.shuffleModeEnabled
        val repeatMode = controller.repeatMode.toDomainRepeatMode()
        val timeline = controller.currentTimeline
        val generation = ++syncGeneration

        _positionMs.value = positionMs
        if (!shuffleEnabled || entries.size <= 1) {
            queueDeriveJob?.cancel()
            _uiState.update { state ->
                state.copy(
                    queue = entries,
                    currentIndex = currentIdx,
                    isPlaying = controller.isPlaying,
                    durationMs = durationMs,
                    shuffleEnabled = shuffleEnabled,
                    shuffledUpNextIndices = emptyList(),
                    repeatMode = repeatMode,
                    currentTrackAudioInfo = if (trackChanged) null else state.currentTrackAudioInfo,
                )
            }
        } else {
            _uiState.update { state ->
                state.copy(
                    queue = entries,
                    currentIndex = currentIdx,
                    isPlaying = controller.isPlaying,
                    durationMs = durationMs,
                    shuffleEnabled = shuffleEnabled,
                    shuffledUpNextIndices = state.shuffledUpNextIndices.filter { it in entries.indices && it != currentIdx },
                    repeatMode = repeatMode,
                    currentTrackAudioInfo = if (trackChanged) null else state.currentTrackAudioInfo,
                )
            }
            queueDeriveJob?.cancel()
            queueDeriveJob = scope.launch {
                val derivedIndices = kotlinx.coroutines.withContext(Dispatchers.Default) {
                    ShuffleQueueOrder.buildUpNextIndices(
                        timeline = timeline,
                        itemCount = entries.size,
                        currentIndex = currentIdx,
                        shuffleEnabled = true,
                        repeatMode = repeatMode,
                    )
                }
                if (generation == syncGeneration) {
                    _uiState.update { state ->
                        state.copy(shuffledUpNextIndices = derivedIndices)
                    }
                }
            }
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

    @OptIn(UnstableApi::class)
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

internal data class SavedQueueStartPlan(
    val tracks: List<Track>,
    val startIndex: Int,
    val positionMs: Long,
)

internal fun resolveSavedQueueStartPlan(
    savedQueue: List<Track>,
    savedIndex: Int,
    savedPositionMs: Long,
    fallbackTracks: List<Track>,
    targetTrack: Track,
): SavedQueueStartPlan {
    val savedAtIndex = savedQueue.getOrNull(savedIndex)
    if (savedQueue.isNotEmpty() && savedAtIndex?.mediaStoreId == targetTrack.mediaStoreId) {
        return SavedQueueStartPlan(
            tracks = savedQueue,
            startIndex = savedIndex,
            positionMs = savedPositionMs.coerceAtLeast(0L),
        )
    }
    val fallbackQueue = if (fallbackTracks.any { it.mediaStoreId == targetTrack.mediaStoreId }) {
        fallbackTracks
    } else {
        listOf(targetTrack)
    }
    val index = fallbackQueue.indexOfFirst { it.mediaStoreId == targetTrack.mediaStoreId }.coerceAtLeast(0)
    return SavedQueueStartPlan(
        tracks = fallbackQueue,
        startIndex = index,
        positionMs = 0L,
    )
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
