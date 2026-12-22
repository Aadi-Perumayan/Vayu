package com.example.vayu.playback

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.vayu.MainActivity
import com.example.vayu.core.model.AudioOutputKind
import com.example.vayu.core.model.AutoResumePolicy
import com.example.vayu.core.model.EndOfTrackTimerEvaluator
import com.example.vayu.core.model.EndOfTrackTransitionAction
import com.example.vayu.core.model.EndOfTrackTransitionReason
import com.example.vayu.core.model.EqualizerSettingsState
import com.example.vayu.core.model.PendingAutoResumeState
import com.example.vayu.core.model.RepeatMode
import com.example.vayu.core.model.PlaybackSpeedPitch
import com.example.vayu.core.model.ReplayGainAdjustment
import com.example.vayu.core.model.ReplayGainCalculator
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.SavedPositionPolicy
import com.example.vayu.core.model.SleepTimerMath
import com.example.vayu.core.model.SleepTimerMode
import com.example.vayu.core.model.SleepTimerState
import com.example.vayu.data.local.db.TrackFingerprintDao
import com.example.vayu.data.local.db.TrackFingerprintEntity
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.widget.VayuWidgetUpdater
import com.example.vayu.widget.WidgetProgressLogic
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import android.os.Bundle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(UnstableApi::class)
@AndroidEntryPoint
class VayuPlaybackService : MediaSessionService() {

    @Inject
    lateinit var embeddedArtworkLoader: EmbeddedArtworkLoader

    @Inject
    lateinit var persistenceManager: PlaybackPersistenceManager

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    @Inject
    lateinit var replayGainReader: ReplayGainReader

    @Inject
    lateinit var audioToolsBridge: PlaybackAudioToolsBridge

    @Inject
    lateinit var listeningHistoryRecorder: ListeningHistoryRecorder

    @Inject
    lateinit var widgetUpdater: VayuWidgetUpdater

    @Inject
    lateinit var trackFingerprintDao: TrackFingerprintDao

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSession: MediaSession? = null
    private var positionCheckpointJob: Job? = null
    private var playThresholdJob: Job? = null
    private var replayGainJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var consecutiveErrorSkips = 0
    private var lastLongTrackSaveElapsedMs = 0L
    private val playSessionTracker = PlaySessionTracker { SystemClock.elapsedRealtime() }

    private var replayGainEnabled = false
    private var replayGainMode = ReplayGainMode.TRACK
    private var currentAdjustment = ReplayGainAdjustment()
    private val replayGainAudioProcessor = ReplayGainAudioProcessor()
    private val visualizerAudioProcessor = VisualizerAudioProcessor()
    private var sleepFadeMultiplier = 1f
    private var sleepTimerState = SleepTimerState()
    private var latestEqSettings = EqualizerSettingsState()
    private lateinit var sessionAudioEffectsController: SessionAudioEffectsController
    // Auto-resume on audio device reconnect works only while the app process is alive.
    private var autoResumeEnabled = false
    private var pendingAutoResumeState: PendingAutoResumeState? = null
    private var lastBecomingNoisyElapsedMs = 0L
    private var lastDisconnectedDeviceKind: AudioOutputKind? = null
    private var lastDisconnectedDeviceElapsedMs = 0L
    private var audioManager: AudioManager? = null
    private var audioDeviceCallback: AudioDeviceCallback? = null

    private var isRestoringState = false
    private var hasClientModifiedRepeatMode = false
    private var hasClientModifiedShuffleMode = false

    private val widgetTickHandler = Handler(Looper.getMainLooper())
    private var isScreenInteractive = true
    private var hasWidgetInstances = false
    private var screenReceiverRegistered = false
    private var isWidgetTickRunning = false

    private val widgetTickRunnable = object : Runnable {
        override fun run() {
            val player = mediaSession?.player
            if (player == null || !WidgetProgressLogic.shouldTickProgress(
                    isPlaying = player.isPlaying,
                    isScreenOn = isScreenInteractive,
                    hasWidgetInstances = hasWidgetInstances,
                )
            ) {
                isWidgetTickRunning = false
                return
            }
            val track = player.currentMediaItem?.let(MediaItemMapper::toTrack)
            widgetUpdater.onProgressTick(
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = resolvePlayerDurationMs(player, track),
            )
            widgetTickHandler.postDelayed(this, WIDGET_PROGRESS_TICK_MS)
        }
    }

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON -> {
                    isScreenInteractive = true
                    val player = mediaSession?.player
                    if (player != null) {
                        val track = player.currentMediaItem?.let(MediaItemMapper::toTrack)
                        widgetUpdater.onProgressTick(
                            positionMs = player.currentPosition.coerceAtLeast(0L),
                            durationMs = resolvePlayerDurationMs(player, track),
                        )
                    }
                    updateWidgetProgressTickSchedule(player)
                }
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                    stopWidgetProgressTick()
                }
            }
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        sessionAudioEffectsController = SessionAudioEffectsController(this)
        audioToolsBridge.registerPresetReader { presetIndex ->
            sessionAudioEffectsController.readBuiltInPresetLevels(presetIndex)
        }
        audioToolsBridge.registerVisualizerTap(
            analyzer = visualizerAudioProcessor.analyzer,
            setCollectionEnabled = visualizerAudioProcessor::setCollectionEnabled,
        )
        audioToolsBridge.registerFingerprintPersistence(
            onLoad = { trackId ->
                serviceScope.launch(Dispatchers.IO) {
                    val entity = runCatching { trackFingerprintDao.getByTrackId(trackId) }.getOrNull()
                    val fp = entity
                        ?.takeIf { it.version >= TrackFingerprint.CURRENT_VERSION }
                        ?.let {
                            TrackFingerprint(
                                bassShare = it.bassShare,
                                midShare = it.midShare,
                                trebleShare = it.trebleShare,
                                onsetRate = it.onsetRate,
                                onsetRegularity = it.onsetRegularity,
                                dynamicRange = it.dynamicRange,
                                avgLoudness = it.avgLoudness,
                                version = it.version,
                            )
                        }
                    audioToolsBridge.onFingerprintLoaded(trackId, fp)
                }
            },
            onSave = { trackId, fp ->
                val measuredAt = System.currentTimeMillis()
                serviceScope.launch(Dispatchers.IO) {
                    runCatching {
                        trackFingerprintDao.upsert(
                            TrackFingerprintEntity(
                                trackId = trackId,
                                bassShare = fp.bassShare,
                                midShare = fp.midShare,
                                trebleShare = fp.trebleShare,
                                onsetRate = fp.onsetRate,
                                onsetRegularity = fp.onsetRegularity,
                                dynamicRange = fp.dynamicRange,
                                avgLoudness = fp.avgLoudness,
                                version = fp.version,
                                measuredAt = measuredAt,
                            ),
                        )
                    }
                }
            },
        )

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        // DefaultExtractorsFactory preserves LAME/Xing gapless headers (MP3),
        // MP4 edit lists / iTunSMPB (AAC), and Ogg/Opus pre-skip by default.
        // Keep silence skipping disabled and audio offload disabled for gapless accuracy.
        val mediaSourceFactory = DefaultMediaSourceFactory(this, DefaultExtractorsFactory())
        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioOutputPlaybackParams: Boolean,
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf(replayGainAudioProcessor, visualizerAudioProcessor))
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioOutputPlaybackParams)
                    .build()
            }
        }
        val player = ExoPlayer.Builder(this)
            .setRenderersFactory(renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                skipSilenceEnabled = false
            }

        player.addListener(playerListener)

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .setBitmapLoader(VayuBitmapLoader(embeddedArtworkLoader, serviceScope))
            .setCallback(mediaSessionCallback)
            .build()

        restoreSavedStateAndQueue(player)
        observeReplayGainPreferences(player)
        observeSkipSilencePreference(player)
        observePlaybackParametersPreferences(player)
        observeEqualizerPreferences(player)
        observeListeningHistoryPreference(player)
        observeAutoResumePreference()
        listeningHistoryRecorder.tracker.onPlaybackSpeedChanged(player.playbackParameters.speed)
        isScreenInteractive = getSystemService(PowerManager::class.java)?.isInteractive ?: true
        syncWidgetProgressTicker(player)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            listeningHistoryRecorder.tracker.onStoppedOrDestroyed()
            stopSelf()
        } else {
            listeningHistoryRecorder.tracker.onCheckpoint()
        }
    }

    override fun onDestroy() {
        stopWidgetProgressTick()
        unregisterScreenStateReceiver()
        widgetUpdater.onServiceStopped()
        listeningHistoryRecorder.tracker.onStoppedOrDestroyed()
        playThresholdJob?.cancel()
        replayGainJob?.cancel()
        sleepTimerJob?.cancel()
        sleepFadeMultiplier = 1f
        audioToolsBridge.updateSleepTimerState(SleepTimerState())
        audioToolsBridge.registerPresetReader(null)
        audioToolsBridge.unregisterFingerprintPersistence()
        audioToolsBridge.unregisterVisualizerTap()
        unregisterAudioDeviceCallback()
        clearPendingAutoResume()
        sessionAudioEffectsController.release()
        mediaSession?.player?.let { player ->
            val index = player.currentMediaItemIndex
            val pos = player.currentPosition.coerceAtLeast(0L)
            val shuffle = player.shuffleModeEnabled
            val repeat = player.repeatMode.toDomainRepeatMode()
            val currentItem = player.currentMediaItem
            val currentDuration = resolvePlayerDurationMs(player)
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                persistenceManager.savePlaybackState(
                    currentIndex = index,
                    positionMs = pos,
                    shuffleEnabled = shuffle,
                    repeatMode = repeat,
                )
                saveLongTrackPositionFromItem(
                    item = currentItem,
                    durationMs = currentDuration,
                    positionMs = pos,
                    ended = false,
                )
            }
            player.removeListener(playerListener)
            player.release()
        }
        mediaSession?.release()
        mediaSession = null
        positionCheckpointJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun restoreSavedStateAndQueue(player: ExoPlayer) {
        serviceScope.launch {
            val resumeEnabled = preferencesRepository.isResumePlaybackEnabled()
            val savedState = persistenceManager.loadPlaybackState()
            val savedQueue = if (resumeEnabled) persistenceManager.loadQueue() else emptyList()

            isRestoringState = true
            try {
                if (resumeEnabled && savedQueue.isNotEmpty() && player.mediaItemCount == 0) {
                    val safeIndex = savedState.currentIndex.coerceIn(0, savedQueue.lastIndex)
                    val mediaItems = savedQueue.map { MediaItemMapper.toMediaItem(it) }
                    player.setMediaItems(mediaItems, safeIndex, savedState.positionMs)
                    player.playWhenReady = false
                    player.prepare()
                    updateReplayGainForCurrentItem(player)
                }
                if (!hasClientModifiedRepeatMode) {
                    player.repeatMode = savedState.repeatMode.toMedia3RepeatMode()
                }
                if (!hasClientModifiedShuffleMode) {
                    player.shuffleModeEnabled = savedState.shuffleEnabled
                }
            } finally {
                isRestoringState = false
                val restoredTrack = player.currentMediaItem?.let(MediaItemMapper::toTrack)
                widgetUpdater.onPlaybackStateChanged(
                    track = restoredTrack,
                    isPlaying = player.isPlaying,
                    positionMs = player.currentPosition.coerceAtLeast(0L),
                    durationMs = resolvePlayerDurationMs(player, restoredTrack),
                )
                syncWidgetProgressTicker(player)
            }
        }
    }

    private fun observeReplayGainPreferences(player: ExoPlayer) {
        serviceScope.launch {
            combine(
                preferencesRepository.replayGainEnabled,
                preferencesRepository.replayGainMode,
            ) { enabled, mode -> enabled to mode }
                .collect { (enabled, mode) ->
                    replayGainEnabled = enabled
                    replayGainMode = mode
                    updateReplayGainForCurrentItem(player)
                }
        }
    }

    private fun observeSkipSilencePreference(player: ExoPlayer) {
        serviceScope.launch {
            preferencesRepository.skipSilenceEnabled.collect { enabled ->
                if (player.skipSilenceEnabled != enabled) {
                    player.skipSilenceEnabled = enabled
                }
            }
        }
    }

    private fun observePlaybackParametersPreferences(player: ExoPlayer) {
        serviceScope.launch {
            combine(
                preferencesRepository.playbackSpeed,
                preferencesRepository.playbackPitchSemitones,
            ) { speed, pitchSemitones ->
                val clampedSpeed = PlaybackSpeedPitch.clampSpeed(speed)
                val pitchRatio = PlaybackSpeedPitch.semitonesToPitchRatio(pitchSemitones)
                PlaybackParameters(clampedSpeed, pitchRatio)
            }.collect { params ->
                if (player.playbackParameters != params) {
                    player.playbackParameters = params
                }
            }
        }
    }

    private fun observeEqualizerPreferences(player: ExoPlayer) {
        serviceScope.launch {
            combine(
                preferencesRepository.equalizerSettings,
                audioToolsBridge.isEqualizerSheetOpen,
            ) { settings, sheetOpen -> settings to sheetOpen }
                .collect { (settings, sheetOpen) ->
                    latestEqSettings = settings
                    syncEqualizerEffects(player, settings, sheetOpen)
                }
        }
    }

    private fun observeAutoResumePreference() {
        serviceScope.launch {
            preferencesRepository.autoResumeEnabled.collect { enabled ->
                autoResumeEnabled = enabled
                if (enabled) {
                    registerAudioDeviceCallbackIfNeeded()
                } else {
                    unregisterAudioDeviceCallback()
                    clearPendingAutoResume()
                }
            }
        }
    }

    private fun registerAudioDeviceCallbackIfNeeded() {
        if (audioDeviceCallback != null) return
        val manager = audioManager ?: (getSystemService(AUDIO_SERVICE) as? AudioManager)?.also {
            audioManager = it
        } ?: return
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                if (!autoResumeEnabled) return
                val reconnectedKind = addedDevices.firstNotNullOfOrNull(::classifyOutputDevice) ?: return
                val nowElapsed = SystemClock.elapsedRealtime()
                if (AutoResumePolicy.shouldResumeOnReconnect(
                        pending = pendingAutoResumeState,
                        reconnectedKind = reconnectedKind,
                        nowElapsedMs = nowElapsed,
                        enabled = autoResumeEnabled,
                    )
                ) {
                    clearPendingAutoResume()
                    mediaSession?.player?.play()
                } else if (AutoResumePolicy.isExpired(pendingAutoResumeState, nowElapsed)) {
                    clearPendingAutoResume()
                }
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                if (!autoResumeEnabled) return
                val kind = removedDevices.firstNotNullOfOrNull(::classifyOutputDevice) ?: return
                val nowElapsed = SystemClock.elapsedRealtime()
                lastDisconnectedDeviceKind = kind
                lastDisconnectedDeviceElapsedMs = nowElapsed
                val player = mediaSession?.player ?: return
                if (player.isPlaying || (nowElapsed - lastBecomingNoisyElapsedMs) <= DEVICE_NOISY_CORRELATION_MS) {
                    pendingAutoResumeState = AutoResumePolicy.onDeviceDisconnected(
                        kind = kind,
                        nowElapsedMs = nowElapsed,
                        enabled = autoResumeEnabled,
                    )
                }
            }
        }
        manager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        audioDeviceCallback = callback
    }

    private fun unregisterAudioDeviceCallback() {
        val callback = audioDeviceCallback ?: return
        audioManager?.unregisterAudioDeviceCallback(callback)
        audioDeviceCallback = null
    }

    private fun clearPendingAutoResume() {
        pendingAutoResumeState = null
        lastBecomingNoisyElapsedMs = 0L
        lastDisconnectedDeviceKind = null
        lastDisconnectedDeviceElapsedMs = 0L
    }

    private fun classifyOutputDevice(device: AudioDeviceInfo): AudioOutputKind? {
        if (!device.isSink) return null
        return when (device.type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
            AudioDeviceInfo.TYPE_HEARING_AID -> AudioOutputKind.BLUETOOTH
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_USB_DEVICE -> AudioOutputKind.WIRED_OR_USB
            else -> null
        }
    }

    private fun observeListeningHistoryPreference(player: ExoPlayer) {
        serviceScope.launch {
            var isFirst = true
            preferencesRepository.recordListeningHistory.collect { enabled ->
                if (isFirst) {
                    isFirst = false
                    listeningHistoryRecorder.tracker.setInitialRecordingEnabled(enabled)
                } else {
                    listeningHistoryRecorder.tracker.onRecordingEnabledChanged(
                        enabled = enabled,
                        currentTrack = player.currentMediaItem?.toListeningTrackSnapshot(player),
                        isPlaying = player.isPlaying,
                    )
                }
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun syncEqualizerEffects(
        player: ExoPlayer,
        settings: EqualizerSettingsState = latestEqSettings,
        sheetOpen: Boolean = audioToolsBridge.isEqualizerSheetOpen.value,
    ) {
        val capabilities = sessionAudioEffectsController.sync(
            playerSessionId = player.audioSessionId,
            settings = settings,
            isSheetOpen = sheetOpen,
        )
        audioToolsBridge.updateEqualizerCapabilities(capabilities)
    }

    private fun updateReplayGainForCurrentItem(player: Player) {
        replayGainJob?.cancel()
        if (!replayGainEnabled) {
            applyReplayGainAdjustment(player, ReplayGainAdjustment())
            return
        }

        val item = player.currentMediaItem
        val uri = item?.localConfiguration?.uri
        if (item == null || uri == null) {
            applyReplayGainAdjustment(player, ReplayGainAdjustment())
            return
        }

        val expectedMediaId = item.mediaId
        val format = MediaItemMapper.formatFromMetadata(item.mediaMetadata)
        val modeSnapshot = replayGainMode

        replayGainJob = serviceScope.launch {
            val tags = replayGainReader.readForUri(uri, format)
            if (!replayGainEnabled) {
                applyReplayGainAdjustment(player, ReplayGainAdjustment())
                return@launch
            }
            if (player.currentMediaItem?.mediaId != expectedMediaId) return@launch
            val adjustment = ReplayGainCalculator.calculate(
                tags = tags,
                mode = modeSnapshot,
                enabled = true,
            )
            applyReplayGainAdjustment(player, adjustment)
        }
    }

    @OptIn(UnstableApi::class)
    private fun applyReplayGainAdjustment(player: Player, adjustment: ReplayGainAdjustment) {
        currentAdjustment = adjustment
        replayGainAudioProcessor.setTargetLinearGain(adjustment.linearGain)
        applyEffectiveVolume(player)
    }

    private fun applyEffectiveVolume(player: Player) {
        player.volume = SleepTimerMath.effectiveVolume(
            replayGainMultiplier = currentAdjustment.volumeMultiplier,
            sleepFadeMultiplier = sleepFadeMultiplier,
        )
    }

    @OptIn(UnstableApi::class)
    private val mediaSessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                .add(SessionCommand(PlaybackAudioToolsBridge.ACTION_START_TIMED_SLEEP_TIMER, Bundle.EMPTY))
                .add(SessionCommand(PlaybackAudioToolsBridge.ACTION_START_END_OF_TRACK_SLEEP_TIMER, Bundle.EMPTY))
                .add(SessionCommand(PlaybackAudioToolsBridge.ACTION_EXTEND_SLEEP_TIMER, Bundle.EMPTY))
                .add(SessionCommand(PlaybackAudioToolsBridge.ACTION_CANCEL_SLEEP_TIMER, Bundle.EMPTY))
                .add(SessionCommand(PlaybackAudioToolsBridge.ACTION_SET_SLEEP_TIMER_FADE, Bundle.EMPTY))
                .add(SessionCommand(PlaybackAudioToolsBridge.ACTION_SYNC_EQUALIZER, Bundle.EMPTY))
                .add(SessionCommand(PlaybackAudioToolsBridge.ACTION_RESHUFFLE_QUEUE, Bundle.EMPTY))
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            val player = session.player
            when (customCommand.customAction) {
                PlaybackAudioToolsBridge.ACTION_START_TIMED_SLEEP_TIMER -> {
                    val durationMs = args.getLong(PlaybackAudioToolsBridge.EXTRA_DURATION_MS, 0L)
                    val fadeEnabled = args.getBoolean(PlaybackAudioToolsBridge.EXTRA_FADE_ENABLED, true)
                    val fadeDurationSec = args.getInt(
                        PlaybackAudioToolsBridge.EXTRA_FADE_DURATION_SEC,
                        SleepTimerState.DEFAULT_FADE_DURATION_SEC,
                    )
                    if (durationMs > 0L) {
                        startTimedSleepTimer(player, durationMs, fadeEnabled, fadeDurationSec)
                    }
                }
                PlaybackAudioToolsBridge.ACTION_START_END_OF_TRACK_SLEEP_TIMER -> {
                    val fadeEnabled = args.getBoolean(PlaybackAudioToolsBridge.EXTRA_FADE_ENABLED, true)
                    val fadeDurationSec = args.getInt(
                        PlaybackAudioToolsBridge.EXTRA_FADE_DURATION_SEC,
                        SleepTimerState.DEFAULT_FADE_DURATION_SEC,
                    )
                    startEndOfTrackSleepTimer(player, fadeEnabled, fadeDurationSec)
                }
                PlaybackAudioToolsBridge.ACTION_EXTEND_SLEEP_TIMER -> {
                    val addMs = args.getLong(PlaybackAudioToolsBridge.EXTRA_ADD_MS, 0L)
                    if (addMs > 0L) {
                        extendSleepTimer(player, addMs)
                    }
                }
                PlaybackAudioToolsBridge.ACTION_CANCEL_SLEEP_TIMER -> {
                    cancelSleepTimer(player)
                }
                PlaybackAudioToolsBridge.ACTION_SET_SLEEP_TIMER_FADE -> {
                    val fadeEnabled = args.getBoolean(PlaybackAudioToolsBridge.EXTRA_FADE_ENABLED, true)
                    val fadeDurationSec = args.getInt(
                        PlaybackAudioToolsBridge.EXTRA_FADE_DURATION_SEC,
                        SleepTimerState.DEFAULT_FADE_DURATION_SEC,
                    )
                    updateActiveSleepTimerFade(player, fadeEnabled, fadeDurationSec)
                }
                PlaybackAudioToolsBridge.ACTION_SYNC_EQUALIZER -> {
                    (player as? ExoPlayer)?.let { syncEqualizerEffects(it) }
                }
                PlaybackAudioToolsBridge.ACTION_RESHUFFLE_QUEUE -> {
                    (player as? ExoPlayer)?.let { reshuffleUpcoming(it) }
                }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    @OptIn(UnstableApi::class)
    private fun reshuffleUpcoming(player: ExoPlayer) {
        val count = player.mediaItemCount
        if (!player.shuffleModeEnabled || count <= 1) return
        val currentIdx = player.currentMediaItemIndex.coerceIn(0, count - 1)
        val previousUpcoming = ShuffleQueueOrder.buildUpNextIndices(
            timeline = player.currentTimeline,
            itemCount = count,
            currentIndex = currentIdx,
            shuffleEnabled = true,
            repeatMode = RepeatMode.ALL,
        )
        val newOrder = ShuffleQueueOrder.buildCurrentFirstShuffleOrder(
            itemCount = count,
            currentIndex = currentIdx,
            previousUpcoming = previousUpcoming,
        )
        player.setShuffleOrder(
            androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder(
                newOrder,
                System.nanoTime(),
            ),
        )
    }

    private fun startTimedSleepTimer(
        player: Player,
        durationMs: Long,
        fadeEnabled: Boolean,
        fadeDurationSec: Int,
    ) {
        sleepTimerJob?.cancel()
        (player as? ExoPlayer)?.pauseAtEndOfMediaItems = false
        sleepFadeMultiplier = 1f
        applyEffectiveVolume(player)
        sleepTimerState = SleepTimerMath.startTimed(
            durationMs = durationMs,
            nowElapsedMs = SystemClock.elapsedRealtime(),
            fadeEnabled = fadeEnabled,
            fadeDurationSec = fadeDurationSec,
        )
        publishSleepTimerState()
        launchTimedSleepTimerLoop(player)
    }

    private fun startEndOfTrackSleepTimer(
        player: Player,
        fadeEnabled: Boolean,
        fadeDurationSec: Int,
    ) {
        sleepTimerJob?.cancel()
        sleepFadeMultiplier = 1f
        applyEffectiveVolume(player)
        (player as? ExoPlayer)?.pauseAtEndOfMediaItems = true
        sleepTimerState = SleepTimerMath.startEndOfTrack(
            currentMediaId = player.currentMediaItem?.mediaId,
            fadeEnabled = fadeEnabled,
            fadeDurationSec = fadeDurationSec,
        )
        publishSleepTimerState()
        rescheduleEndOfTrackFade(player)
    }

    private fun extendSleepTimer(player: Player, addMs: Long) {
        if (!sleepTimerState.isActive || addMs <= 0L) return
        sleepTimerJob?.cancel()
        (player as? ExoPlayer)?.pauseAtEndOfMediaItems = false
        val now = SystemClock.elapsedRealtime()
        sleepTimerState = SleepTimerMath.extend(
            state = sleepTimerState,
            addMs = addMs,
            nowElapsedMs = now,
        )
        val rem = SleepTimerMath.remainingMs(sleepTimerState, now)
        sleepFadeMultiplier = SleepTimerMath.fadeMultiplier(
            remainingMs = rem,
            fadeDurationMs = sleepTimerState.fadeDurationMs,
            fadeEnabled = sleepTimerState.fadeEnabled,
        )
        applyEffectiveVolume(player)
        publishSleepTimerState()
        launchTimedSleepTimerLoop(player)
    }

    private fun updateActiveSleepTimerFade(
        player: Player,
        fadeEnabled: Boolean,
        fadeDurationSec: Int,
    ) {
        if (!sleepTimerState.isActive) return
        val fadeMs = if (fadeEnabled) SleepTimerMath.clampFadeDurationSec(fadeDurationSec) * 1_000L else 0L
        sleepTimerState = sleepTimerState.copy(
            fadeEnabled = fadeEnabled,
            fadeDurationMs = fadeMs,
        )
        if (!fadeEnabled || fadeMs <= 0L) {
            sleepFadeMultiplier = 1f
            sleepTimerState = sleepTimerState.copy(isFading = false)
            applyEffectiveVolume(player)
        }
        publishSleepTimerState()
        when (sleepTimerState.mode) {
            SleepTimerMode.TIMED -> {
                sleepTimerJob?.cancel()
                launchTimedSleepTimerLoop(player)
            }
            SleepTimerMode.END_OF_TRACK -> rescheduleEndOfTrackFade(player)
        }
    }

    private fun launchTimedSleepTimerLoop(player: Player) {
        sleepTimerJob = serviceScope.launch {
            while (isActive && sleepTimerState.isActive && sleepTimerState.mode == SleepTimerMode.TIMED) {
                val now = SystemClock.elapsedRealtime()
                val remaining = SleepTimerMath.remainingMs(sleepTimerState, now)
                if (remaining <= 0L) {
                    fireSleepTimer(player)
                    break
                }
                val newMultiplier = SleepTimerMath.fadeMultiplier(
                    remainingMs = remaining,
                    fadeDurationMs = sleepTimerState.fadeDurationMs,
                    fadeEnabled = sleepTimerState.fadeEnabled,
                )
                val nowFading = sleepTimerState.fadeEnabled &&
                    sleepTimerState.fadeDurationMs > 0L &&
                    remaining <= sleepTimerState.fadeDurationMs
                if (sleepFadeMultiplier != newMultiplier || sleepTimerState.isFading != nowFading) {
                    sleepFadeMultiplier = newMultiplier
                    sleepTimerState = sleepTimerState.copy(isFading = nowFading)
                    applyEffectiveVolume(player)
                    publishSleepTimerState()
                }
                val nextDelay = SleepTimerMath.nextDelayMs(sleepTimerState, now) ?: break
                if (nextDelay > 0L) {
                    delay(nextDelay)
                }
            }
        }
    }

    private fun rescheduleEndOfTrackFade(player: Player) {
        if (!sleepTimerState.isActive || sleepTimerState.mode != SleepTimerMode.END_OF_TRACK) return
        sleepTimerJob?.cancel()
        if (!sleepTimerState.fadeEnabled || sleepTimerState.fadeDurationMs <= 0L || !player.isPlaying) {
            if (sleepFadeMultiplier != 1f || sleepTimerState.isFading) {
                sleepFadeMultiplier = 1f
                sleepTimerState = sleepTimerState.copy(isFading = false)
                applyEffectiveVolume(player)
                publishSleepTimerState()
            }
            return
        }
        val durationMs = resolvePlayerDurationMs(player)
        if (durationMs <= 0L) return

        sleepTimerJob = serviceScope.launch {
            while (isActive && sleepTimerState.isActive && sleepTimerState.mode == SleepTimerMode.END_OF_TRACK && player.isPlaying) {
                val totalDur = resolvePlayerDurationMs(player)
                if (totalDur <= 0L) break
                val rem = (totalDur - player.currentPosition).coerceAtLeast(0L)
                val fadeDur = sleepTimerState.fadeDurationMs
                if (rem > fadeDur) {
                    if (sleepFadeMultiplier != 1f || sleepTimerState.isFading) {
                        sleepFadeMultiplier = 1f
                        sleepTimerState = sleepTimerState.copy(isFading = false)
                        applyEffectiveVolume(player)
                        publishSleepTimerState()
                    }
                    delay(rem - fadeDur)
                } else {
                    val mult = SleepTimerMath.fadeMultiplier(
                        remainingMs = rem,
                        fadeDurationMs = fadeDur,
                        fadeEnabled = true,
                    )
                    if (sleepFadeMultiplier != mult || !sleepTimerState.isFading) {
                        sleepFadeMultiplier = mult
                        sleepTimerState = sleepTimerState.copy(isFading = true)
                        applyEffectiveVolume(player)
                        publishSleepTimerState()
                    }
                    if (rem <= 0L) break
                    delay(minOf(rem, SleepTimerMath.FADE_STEP_INTERVAL_MS))
                }
            }
        }
    }

    private fun fireSleepTimer(player: Player) {
        sleepTimerJob?.cancel()
        (player as? ExoPlayer)?.pauseAtEndOfMediaItems = false
        player.pause()
        sleepFadeMultiplier = 1f
        applyEffectiveVolume(player)
        sleepTimerState = SleepTimerState()
        publishSleepTimerState()
    }

    private fun cancelSleepTimer(player: Player) {
        sleepTimerJob?.cancel()
        (player as? ExoPlayer)?.pauseAtEndOfMediaItems = false
        sleepFadeMultiplier = 1f
        applyEffectiveVolume(player)
        sleepTimerState = SleepTimerState()
        publishSleepTimerState()
    }

    private fun restoreFadeImmediatelyOnSkip(player: Player, reason: Int) {
        if (!sleepTimerState.isActive) return
        if (sleepTimerState.mode == SleepTimerMode.TIMED &&
            reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK &&
            sleepTimerState.isFading
        ) {
            sleepTimerJob?.cancel()
            sleepFadeMultiplier = 1f
            sleepTimerState = sleepTimerState.copy(fadeEnabled = false, fadeDurationMs = 0L, isFading = false)
            applyEffectiveVolume(player)
            publishSleepTimerState()
            launchTimedSleepTimerLoop(player)
        }
    }

    private fun publishSleepTimerState() {
        audioToolsBridge.updateSleepTimerState(sleepTimerState)
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val player = mediaSession?.player ?: return
            audioToolsBridge.setVisualizerPlayerPlaying(isPlaying)
            val track = player.currentMediaItem?.let(MediaItemMapper::toTrack)
            widgetUpdater.onPlaybackStateChanged(
                track = track,
                isPlaying = isPlaying,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = resolvePlayerDurationMs(player, track),
            )
            syncWidgetProgressTicker(player)
            listeningHistoryRecorder.tracker.onIsPlayingChanged(
                isPlaying = isPlaying,
                currentTrack = player.currentMediaItem?.toListeningTrackSnapshot(player),
            )
            if (sleepTimerState.isActive && sleepTimerState.mode == SleepTimerMode.END_OF_TRACK) {
                rescheduleEndOfTrackFade(player)
            }
            if (isPlaying) {
                consecutiveErrorSkips = 0
                syncTrackerTrackIfNeeded(player)
                val currentTrackId = track?.mediaStoreId ?: -1L
                if (currentTrackId > 0L) {
                    audioToolsBridge.ensureVisualizerTrack(currentTrackId)
                }
                playSessionTracker.onIsPlayingChanged(true)
                schedulePlayThresholdTimer(player)
                startPositionCheckpointLoop(player)
            } else {
                playThresholdJob?.cancel()
                val qualifiedId = playSessionTracker.onIsPlayingChanged(false)
                if (qualifiedId != null) {
                    persistQualifiedPlayAsync(qualifiedId)
                }
                positionCheckpointJob?.cancel()
                if (!isRestoringState) {
                    persistStateAsync(player)
                    saveCurrentLongTrackPositionAsync(player, ended = false)
                }
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            val player = mediaSession?.player ?: return
            if (autoResumeEnabled) {
                if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY) {
                    val nowElapsed = SystemClock.elapsedRealtime()
                    lastBecomingNoisyElapsedMs = nowElapsed
                    val disconnectedKind = lastDisconnectedDeviceKind
                    if (disconnectedKind != null && (nowElapsed - lastDisconnectedDeviceElapsedMs) <= DEVICE_NOISY_CORRELATION_MS) {
                        pendingAutoResumeState = AutoResumePolicy.onDeviceDisconnected(
                            kind = disconnectedKind,
                            nowElapsedMs = nowElapsed,
                            enabled = autoResumeEnabled,
                        )
                    }
                } else if (playWhenReady || reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) {
                    clearPendingAutoResume()
                }
            }
            if (!playWhenReady &&
                reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM
            ) {
                saveCurrentLongTrackPositionAsync(player, ended = true)
            }
            if (!playWhenReady &&
                reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM &&
                sleepTimerState.isActive &&
                sleepTimerState.mode == SleepTimerMode.END_OF_TRACK
            ) {
                listeningHistoryRecorder.tracker.onEndedNaturally()
                val qualifiedId = playSessionTracker.onIsPlayingChanged(false)
                if (qualifiedId != null) {
                    persistQualifiedPlayAsync(qualifiedId)
                }
                fireSleepTimer(player)
                if (player.repeatMode != Player.REPEAT_MODE_ONE && player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                    player.seekTo(0L)
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val player = mediaSession?.player ?: return
            if (playbackState == Player.STATE_ENDED) {
                listeningHistoryRecorder.tracker.onEndedNaturally()
                saveCurrentLongTrackPositionAsync(player, ended = true)
            }
            if (playbackState == Player.STATE_ENDED &&
                sleepTimerState.isActive &&
                sleepTimerState.mode == SleepTimerMode.END_OF_TRACK
            ) {
                fireSleepTimer(player)
            } else if (playbackState == Player.STATE_READY) {
                consecutiveErrorSkips = 0
                val durationMs = resolvePlayerDurationMs(player)
                if (durationMs > 0L) {
                    listeningHistoryRecorder.tracker.onDurationKnown(durationMs)
                    playSessionTracker.onDurationKnown(durationMs)
                    if (player.isPlaying) {
                        schedulePlayThresholdTimer(player)
                        if (sleepTimerState.isActive && sleepTimerState.mode == SleepTimerMode.END_OF_TRACK) {
                            rescheduleEndOfTrackFade(player)
                        }
                    }
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val player = mediaSession?.player ?: return
            if (!isRestoringState) {
                clearPendingAutoResume()
            }
            if (sleepTimerState.isActive) {
                when (sleepTimerState.mode) {
                    SleepTimerMode.END_OF_TRACK -> {
                        val domainReason = when (reason) {
                            Player.MEDIA_ITEM_TRANSITION_REASON_AUTO -> EndOfTrackTransitionReason.AUTO
                            Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT -> EndOfTrackTransitionReason.REPEAT
                            Player.MEDIA_ITEM_TRANSITION_REASON_SEEK -> EndOfTrackTransitionReason.SEEK
                            else -> EndOfTrackTransitionReason.PLAYLIST_CHANGED
                        }
                        when (
                            EndOfTrackTimerEvaluator.evaluateTransition(
                                state = sleepTimerState,
                                reason = domainReason,
                                newMediaId = mediaItem?.mediaId,
                            )
                        ) {
                            EndOfTrackTransitionAction.FIRE_AND_PAUSE -> {
                                fireSleepTimer(player)
                            }
                            EndOfTrackTransitionAction.RESTORE_FADE_AND_KEEP_ARMED -> {
                                sleepTimerJob?.cancel()
                                sleepFadeMultiplier = 1f
                                sleepTimerState = sleepTimerState.copy(
                                    targetTrackMediaId = mediaItem?.mediaId,
                                    isFading = false,
                                )
                                applyEffectiveVolume(player)
                                publishSleepTimerState()
                                rescheduleEndOfTrackFade(player)
                            }
                            EndOfTrackTransitionAction.RESTORE_FADE_AND_CLEAR -> {
                                cancelSleepTimer(player)
                            }
                            EndOfTrackTransitionAction.NONE -> Unit
                        }
                    }
                    SleepTimerMode.TIMED -> {
                        restoreFadeImmediatelyOnSkip(player, reason)
                    }
                }
            }
            updateReplayGainForCurrentItem(player)
            playThresholdJob?.cancel()
            val track = mediaItem?.let(MediaItemMapper::toTrack)
            audioToolsBridge.onVisualizerTrackChanged(track?.mediaStoreId ?: -1L)
            val durationMs = resolvePlayerDurationMs(player, track)
            widgetUpdater.onPlaybackStateChanged(
                track = track,
                isPlaying = player.isPlaying,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = durationMs,
            )
            syncWidgetProgressTicker(player)
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT && track != null) {
                playSessionTracker.onRepeatRestart(
                    durationMs = durationMs,
                    isPlaying = player.isPlaying,
                )
            } else {
                playSessionTracker.onTrackChanged(
                    mediaStoreId = track?.mediaStoreId ?: -1L,
                    sessionKey = sessionKeyFor(mediaItem, track),
                    durationMs = durationMs,
                    isPlaying = player.isPlaying,
                )
            }
            if (player.isPlaying) {
                schedulePlayThresholdTimer(player)
            }
            if (!isRestoringState) {
                val naturalEnd = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
                listeningHistoryRecorder.tracker.onItemTransition(
                    newTrack = mediaItem?.toListeningTrackSnapshot(player),
                    naturalEnd = naturalEnd,
                    isPlaying = player.isPlaying,
                )
                persistStateAsync(player)
            }
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            listeningHistoryRecorder.tracker.onPlaybackSpeedChanged(playbackParameters.speed)
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            val player = mediaSession?.player ?: return
            if (!isRestoringState && reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) {
                clearPendingAutoResume()
            }
            if (!isRestoringState && timeline.isEmpty) {
                persistStateAsync(player)
            }
        }

        @OptIn(UnstableApi::class)
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            val player = mediaSession?.player ?: return
            (player as? ExoPlayer)?.let { syncEqualizerEffects(it) }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            val player = mediaSession?.player
            if (!isRestoringState && oldPosition.mediaItem != null &&
                (oldPosition.mediaItemIndex != newPosition.mediaItemIndex || reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION)
            ) {
                val oldItem = oldPosition.mediaItem
                val oldTrack = oldItem?.let(MediaItemMapper::toTrack)
                val oldDur = oldTrack?.durationMs ?: 0L
                val oldPosMs = oldPosition.positionMs.coerceAtLeast(0L)
                val ended = reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION
                serviceScope.launch(Dispatchers.IO) {
                    saveLongTrackPositionFromItem(
                        item = oldItem,
                        durationMs = oldDur,
                        positionMs = oldPosMs,
                        ended = ended,
                    )
                }
            }
            if (!isRestoringState && reason == Player.DISCONTINUITY_REASON_SEEK && player != null) {
                if (newPosition.positionMs < oldPosition.positionMs) {
                    audioToolsBridge.onVisualizerBackwardSeek()
                }
                clearPendingAutoResume()
                persistStateAsync(player)
                if (sleepTimerState.isActive && sleepTimerState.mode == SleepTimerMode.END_OF_TRACK) {
                    rescheduleEndOfTrackFade(player)
                }
                val track = player.currentMediaItem?.let(MediaItemMapper::toTrack)
                widgetUpdater.onProgressTick(
                    positionMs = player.currentPosition.coerceAtLeast(0L),
                    durationMs = resolvePlayerDurationMs(player, track),
                )
            }
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            val player = mediaSession?.player ?: return
            val track = player.currentMediaItem?.let(MediaItemMapper::toTrack)
            widgetUpdater.onPlaybackStateChanged(
                track = track,
                isPlaying = player.isPlaying,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = resolvePlayerDurationMs(player, track),
            )
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            if (!isRestoringState) {
                hasClientModifiedShuffleMode = true
                mediaSession?.player?.let(::persistStateAsync)
            }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            if (!isRestoringState) {
                hasClientModifiedRepeatMode = true
                mediaSession?.player?.let(::persistStateAsync)
            }
        }

        @OptIn(UnstableApi::class)
        override fun onPlayerError(error: PlaybackException) {
            val player = mediaSession?.player ?: return
            val codeName = error.errorCodeName
            Log.w("VayuPlaybackService", "Player error: $codeName")
            audioToolsBridge.recordPlaybackError(codeName, java.time.Instant.now().toString())

            val wasPlaying = player.playWhenReady || player.isPlaying
            val isAudioTrackError = error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_OFFLOAD_INIT_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_OFFLOAD_WRITE_FAILED

            consecutiveErrorSkips++
            if (consecutiveErrorSkips <= 2) {
                runCatching {
                    player.playbackParameters = PlaybackParameters.DEFAULT
                }
                sessionAudioEffectsController.release()
                if (isAudioTrackError) {
                    runCatching { player.stop() }
                }
                runCatching {
                    player.prepare()
                    if (wasPlaying) {
                        player.play()
                    }
                }
                return
            }

            persistenceManager.emitQuietMessage("Playback problem. Try again.")
            consecutiveErrorSkips = 0
            runCatching { player.pause() }
        }
    }

    private fun syncTrackerTrackIfNeeded(player: Player) {
        val item = player.currentMediaItem
        val track = item?.let(MediaItemMapper::toTrack)
        val key = sessionKeyFor(item, track)
        if (key != playSessionTracker.currentSessionKey()) {
            playSessionTracker.onTrackChanged(
                mediaStoreId = track?.mediaStoreId ?: -1L,
                sessionKey = key,
                durationMs = resolvePlayerDurationMs(player, track),
                isPlaying = player.isPlaying,
            )
        } else {
            val dur = resolvePlayerDurationMs(player, track)
            if (dur > 0L) {
                playSessionTracker.onDurationKnown(dur)
            }
        }
    }

    private fun schedulePlayThresholdTimer(player: Player) {
        playThresholdJob?.cancel()
        val remainingMs = playSessionTracker.remainingDelayMs() ?: return
        val expectedKey = playSessionTracker.currentSessionKey()
        playThresholdJob = serviceScope.launch {
            if (remainingMs > 0L) {
                delay(remainingMs)
            }
            if (!player.isPlaying) return@launch
            if (playSessionTracker.currentSessionKey() != expectedKey) return@launch
            val qualifiedId = playSessionTracker.onTimerFired()
            if (qualifiedId != null) {
                persistQualifiedPlayAsync(qualifiedId)
            }
        }
    }

    private fun persistQualifiedPlayAsync(mediaStoreId: Long) {
        if (mediaStoreId <= 0L) return
        serviceScope.launch(Dispatchers.IO) {
            persistenceManager.recordQualifiedPlay(mediaStoreId)
        }
    }

    private fun MediaItem.toListeningTrackSnapshot(player: Player): ListeningTrackSnapshot {
        val track = MediaItemMapper.toTrack(this)
        val meta = mediaMetadata
        return ListeningTrackSnapshot(
            trackId = track.mediaStoreId.takeIf { it > 0L },
            title = meta.title?.toString()?.takeIf { it.isNotBlank() },
            artist = meta.artist?.toString()?.takeIf { it.isNotBlank() },
            album = meta.albumTitle?.toString()?.takeIf { it.isNotBlank() },
            genre = meta.genre?.toString()?.takeIf { it.isNotBlank() },
            durationMs = resolvePlayerDurationMs(player, track),
        )
    }

    private fun resolvePlayerDurationMs(
        player: Player,
        track: com.example.vayu.core.model.Track? = player.currentMediaItem?.let(MediaItemMapper::toTrack),
    ): Long {
        val playerDur = player.duration
        return if (playerDur != C.TIME_UNSET && playerDur > 0L) {
            playerDur
        } else {
            track?.durationMs ?: 0L
        }
    }

    private fun sessionKeyFor(
        item: MediaItem?,
        track: com.example.vayu.core.model.Track?,
    ): String? {
        if (item == null || track == null || track.mediaStoreId <= 0L) return null
        return "${track.mediaStoreId}_${item.mediaId}_${track.contentUri}"
    }

    private fun startPositionCheckpointLoop(player: Player) {
        positionCheckpointJob?.cancel()
        lastLongTrackSaveElapsedMs = SystemClock.elapsedRealtime()
        positionCheckpointJob = serviceScope.launch {
            while (isActive) {
                delay(POSITION_CHECKPOINT_INTERVAL_MS)
                if (player.isPlaying) {
                    persistState(player)
                    val nowElapsed = SystemClock.elapsedRealtime()
                    if (nowElapsed - lastLongTrackSaveElapsedMs >= SavedPositionPolicy.SAVE_INTERVAL_MS) {
                        lastLongTrackSaveElapsedMs = nowElapsed
                        saveCurrentLongTrackPosition(player, ended = false)
                    }
                }
            }
        }
    }

    private fun saveCurrentLongTrackPositionAsync(
        player: Player,
        ended: Boolean,
    ) {
        val item = player.currentMediaItem ?: return
        val durationMs = resolvePlayerDurationMs(player)
        val positionMs = player.currentPosition.coerceAtLeast(0L)
        serviceScope.launch(Dispatchers.IO) {
            saveLongTrackPositionFromItem(
                item = item,
                durationMs = durationMs,
                positionMs = positionMs,
                ended = ended,
            )
        }
    }

    private suspend fun saveCurrentLongTrackPosition(
        player: Player,
        ended: Boolean,
    ) {
        val item = player.currentMediaItem ?: return
        val durationMs = resolvePlayerDurationMs(player)
        val positionMs = player.currentPosition.coerceAtLeast(0L)
        saveLongTrackPositionFromItem(
            item = item,
            durationMs = durationMs,
            positionMs = positionMs,
            ended = ended,
        )
    }

    private suspend fun saveLongTrackPositionFromItem(
        item: MediaItem?,
        durationMs: Long,
        positionMs: Long,
        ended: Boolean,
    ) {
        val track = item?.let(MediaItemMapper::toTrack) ?: return
        val effectiveDuration = if (durationMs > 0L) durationMs else track.durationMs
        persistenceManager.saveOrClearLongTrackPosition(
            trackId = track.mediaStoreId,
            title = track.title,
            artist = track.artist,
            durationMs = effectiveDuration,
            positionMs = positionMs,
            ended = ended,
        )
    }

    private fun persistStateAsync(player: Player) {
        val index = player.currentMediaItemIndex
        val pos = player.currentPosition.coerceAtLeast(0L)
        val shuffle = player.shuffleModeEnabled
        val repeat = player.repeatMode.toDomainRepeatMode()
        serviceScope.launch(Dispatchers.IO) {
            persistenceManager.savePlaybackState(
                currentIndex = index,
                positionMs = pos,
                shuffleEnabled = shuffle,
                repeatMode = repeat,
            )
        }
    }

    private suspend fun persistState(player: Player) {
        persistenceManager.savePlaybackState(
            currentIndex = player.currentMediaItemIndex,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = player.repeatMode.toDomainRepeatMode(),
        )
    }

    private fun syncWidgetProgressTicker(player: Player?) {
        serviceScope.launch {
            val placed = widgetUpdater.hasAnyWidgetInstances()
            hasWidgetInstances = placed
            if (placed) {
                registerScreenStateReceiver()
                isScreenInteractive = getSystemService(PowerManager::class.java)?.isInteractive ?: true
            } else {
                unregisterScreenStateReceiver()
            }
            updateWidgetProgressTickSchedule(player)
        }
    }

    private fun updateWidgetProgressTickSchedule(player: Player?) {
        val shouldTick = WidgetProgressLogic.shouldTickProgress(
            isPlaying = player?.isPlaying == true,
            isScreenOn = isScreenInteractive,
            hasWidgetInstances = hasWidgetInstances,
        )
        if (shouldTick) {
            if (!isWidgetTickRunning) {
                isWidgetTickRunning = true
                widgetTickHandler.postDelayed(widgetTickRunnable, WIDGET_PROGRESS_TICK_MS)
            }
        } else {
            stopWidgetProgressTick()
        }
    }

    private fun stopWidgetProgressTick() {
        widgetTickHandler.removeCallbacks(widgetTickRunnable)
        isWidgetTickRunning = false
    }

    private fun registerScreenStateReceiver() {
        if (screenReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        ContextCompat.registerReceiver(
            this,
            screenStateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        screenReceiverRegistered = true
    }

    private fun unregisterScreenStateReceiver() {
        if (!screenReceiverRegistered) return
        runCatching { unregisterReceiver(screenStateReceiver) }
        screenReceiverRegistered = false
    }

    private companion object {
        const val POSITION_CHECKPOINT_INTERVAL_MS = 5_000L
        const val DEVICE_NOISY_CORRELATION_MS = 2_000L
        const val WIDGET_PROGRESS_TICK_MS = 5_000L
    }
}

fun RepeatMode.toMedia3RepeatMode(): Int = when (this) {
    RepeatMode.OFF -> Player.REPEAT_MODE_OFF
    RepeatMode.ALL -> Player.REPEAT_MODE_ALL
    RepeatMode.ONE -> Player.REPEAT_MODE_ONE
}

fun Int.toDomainRepeatMode(): RepeatMode = when (this) {
    Player.REPEAT_MODE_ALL -> RepeatMode.ALL
    Player.REPEAT_MODE_ONE -> RepeatMode.ONE
    else -> RepeatMode.OFF
}
