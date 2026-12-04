package com.example.vayu.playback

import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.LoudnessEnhancer
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.vayu.MainActivity
import com.example.vayu.core.model.RepeatMode
import com.example.vayu.core.model.ReplayGainAdjustment
import com.example.vayu.core.model.ReplayGainCalculator
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.data.repository.PreferencesRepository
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

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSession: MediaSession? = null
    private var positionCheckpointJob: Job? = null
    private var playThresholdJob: Job? = null
    private var replayGainJob: Job? = null
    private var consecutiveErrorSkips = 0
    private val playSessionTracker = PlaySessionTracker { SystemClock.elapsedRealtime() }

    private var replayGainEnabled = false
    private var replayGainMode = ReplayGainMode.TRACK
    private var currentAdjustment = ReplayGainAdjustment()
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var loudnessEnhancerSessionId: Int = C.AUDIO_SESSION_ID_UNSET

    private var isRestoringState = false
    private var hasClientModifiedRepeatMode = false
    private var hasClientModifiedShuffleMode = false

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        // DefaultExtractorsFactory preserves LAME/Xing gapless headers (MP3),
        // MP4 edit lists / iTunSMPB (AAC), and Ogg/Opus pre-skip by default.
        // Keep silence skipping disabled and audio offload disabled for gapless accuracy.
        val mediaSourceFactory = DefaultMediaSourceFactory(this, DefaultExtractorsFactory())
        val player = ExoPlayer.Builder(this)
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
            .build()

        restoreSavedStateAndQueue(player)
        observeReplayGainPreferences(player)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        playThresholdJob?.cancel()
        replayGainJob?.cancel()
        releaseLoudnessEnhancer()
        mediaSession?.player?.let { player ->
            val index = player.currentMediaItemIndex
            val pos = player.currentPosition.coerceAtLeast(0L)
            val shuffle = player.shuffleModeEnabled
            val repeat = player.repeatMode.toDomainRepeatMode()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                persistenceManager.savePlaybackState(
                    currentIndex = index,
                    positionMs = pos,
                    shuffleEnabled = shuffle,
                    repeatMode = repeat,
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
            val savedState = persistenceManager.loadPlaybackState()
            val savedQueue = persistenceManager.loadQueue()

            isRestoringState = true
            try {
                if (savedQueue.isNotEmpty() && player.mediaItemCount == 0) {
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
        player.volume = adjustment.volumeMultiplier

        val exoPlayer = player as? ExoPlayer ?: return
        val sessionId = exoPlayer.audioSessionId
        if (adjustment.loudnessGainMillibels > 0 && sessionId != C.AUDIO_SESSION_ID_UNSET) {
            runCatching {
                val enhancer = ensureLoudnessEnhancer(sessionId)
                enhancer?.setTargetGain(adjustment.loudnessGainMillibels)
                enhancer?.enabled = true
            }
        } else {
            runCatching {
                loudnessEnhancer?.enabled = false
            }
        }
    }

    private fun ensureLoudnessEnhancer(sessionId: Int): LoudnessEnhancer? {
        if (loudnessEnhancer != null && loudnessEnhancerSessionId == sessionId) {
            return loudnessEnhancer
        }
        releaseLoudnessEnhancer()
        return runCatching {
            LoudnessEnhancer(sessionId).also { enhancer ->
                loudnessEnhancer = enhancer
                loudnessEnhancerSessionId = sessionId
            }
        }.getOrNull()
    }

    private fun releaseLoudnessEnhancer() {
        runCatching {
            loudnessEnhancer?.enabled = false
            loudnessEnhancer?.release()
        }
        loudnessEnhancer = null
        loudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val player = mediaSession?.player ?: return
            if (isPlaying) {
                consecutiveErrorSkips = 0
                syncTrackerTrackIfNeeded(player)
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
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val player = mediaSession?.player ?: return
            if (playbackState == Player.STATE_READY) {
                consecutiveErrorSkips = 0
                val durationMs = resolvePlayerDurationMs(player)
                if (durationMs > 0L) {
                    playSessionTracker.onDurationKnown(durationMs)
                    if (player.isPlaying) {
                        schedulePlayThresholdTimer(player)
                    }
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val player = mediaSession?.player ?: return
            updateReplayGainForCurrentItem(player)
            playThresholdJob?.cancel()
            val track = mediaItem?.let(MediaItemMapper::toTrack)
            val durationMs = resolvePlayerDurationMs(player, track)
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
                persistStateAsync(player)
            }
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            val player = mediaSession?.player ?: return
            if (!isRestoringState && timeline.isEmpty) {
                persistStateAsync(player)
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            val player = mediaSession?.player ?: return
            if (currentAdjustment.loudnessGainMillibels > 0) {
                applyReplayGainAdjustment(player, currentAdjustment)
            }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            if (!isRestoringState && reason == Player.DISCONTINUITY_REASON_SEEK) {
                mediaSession?.player?.let(::persistStateAsync)
            }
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

        override fun onPlayerError(error: PlaybackException) {
            val player = mediaSession?.player ?: return
            val failedTitle = player.currentMediaItem?.mediaMetadata?.title?.toString()
                ?.takeIf { it.isNotBlank() } ?: "audio file"

            val reasonPrefix = when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> "Skipped missing file"
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES -> "Skipped unsupported format"
                else -> "Skipped corrupt file"
            }

            consecutiveErrorSkips++
            val totalItems = player.mediaItemCount
            if (totalItems > 1 && consecutiveErrorSkips < totalItems && player.hasNextMediaItem()) {
                persistenceManager.emitQuietMessage("$reasonPrefix: $failedTitle")
                player.seekToNextMediaItem()
                player.prepare()
                player.play()
            } else {
                persistenceManager.emitQuietMessage("$reasonPrefix: $failedTitle")
                consecutiveErrorSkips = 0
                player.pause()
            }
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
        positionCheckpointJob = serviceScope.launch {
            while (isActive) {
                delay(POSITION_CHECKPOINT_INTERVAL_MS)
                if (player.isPlaying) {
                    persistState(player)
                }
            }
        }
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

    private companion object {
        const val POSITION_CHECKPOINT_INTERVAL_MS = 5_000L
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
