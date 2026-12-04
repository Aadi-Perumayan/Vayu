package com.example.vayu.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.vayu.MainActivity
import com.example.vayu.core.model.RepeatMode
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class VayuPlaybackService : MediaSessionService() {

    @Inject
    lateinit var embeddedArtworkLoader: EmbeddedArtworkLoader

    @Inject
    lateinit var persistenceManager: PlaybackPersistenceManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSession: MediaSession? = null
    private var positionCheckpointJob: Job? = null
    private var consecutiveErrorSkips = 0

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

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

        restoreSavedQueue(player)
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
        mediaSession?.player?.let { player ->
            persistStateAsync(player)
            player.removeListener(playerListener)
            player.release()
        }
        mediaSession?.release()
        mediaSession = null
        positionCheckpointJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun restoreSavedQueue(player: ExoPlayer) {
        serviceScope.launch {
            val savedQueue = persistenceManager.loadQueue()
            if (savedQueue.isEmpty() || player.mediaItemCount > 0) return@launch

            val savedState = persistenceManager.loadPlaybackState()
            val safeIndex = savedState.currentIndex.coerceIn(0, savedQueue.lastIndex)
            val mediaItems = savedQueue.map { MediaItemMapper.toMediaItem(it) }

            player.setMediaItems(mediaItems, safeIndex, savedState.positionMs)
            player.shuffleModeEnabled = savedState.shuffleEnabled
            player.repeatMode = savedState.repeatMode.toMedia3RepeatMode()
            player.playWhenReady = false
            player.prepare()
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val player = mediaSession?.player ?: return
            if (isPlaying) {
                consecutiveErrorSkips = 0
                recordCurrentTrackPlayed(player)
                startPositionCheckpointLoop(player)
            } else {
                positionCheckpointJob?.cancel()
                persistStateAsync(player)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val player = mediaSession?.player ?: return
            if (playbackState == Player.STATE_READY) {
                consecutiveErrorSkips = 0
            }
        }

        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
            val player = mediaSession?.player ?: return
            if (player.playWhenReady) {
                recordCurrentTrackPlayed(player)
            }
            persistStateAsync(player)
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                mediaSession?.player?.let(::persistStateAsync)
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            mediaSession?.player?.let(::persistStateAsync)
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            mediaSession?.player?.let(::persistStateAsync)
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

    private fun recordCurrentTrackPlayed(player: Player) {
        val item = player.currentMediaItem ?: return
        val track = MediaItemMapper.toTrack(item)
        if (track.mediaStoreId > 0L) {
            serviceScope.launch(Dispatchers.IO) {
                persistenceManager.recordRecentPlay(track.mediaStoreId)
            }
        }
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
