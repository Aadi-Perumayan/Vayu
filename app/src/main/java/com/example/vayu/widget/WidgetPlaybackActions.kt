package com.example.vayu.widget

import android.app.ForegroundServiceStartNotAllowedException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.vayu.BuildConfig
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.glance.GlanceId
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.vayu.MainActivity
import com.example.vayu.playback.MediaItemMapper
import com.example.vayu.playback.VayuPlaybackService
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object WidgetNavigation {
    val EXTRA_OPEN_NOW_PLAYING: String = "${BuildConfig.APPLICATION_ID}.EXTRA_OPEN_NOW_PLAYING"

    fun openNowPlayingIntent(context: Context): Intent =
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(EXTRA_OPEN_NOW_PLAYING, true)
        }

    fun openAppIntent(context: Context): Intent =
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }

    fun openNowPlayingAction(context: Context): Action =
        actionStartActivity(openNowPlayingIntent(context))

    fun openAppAction(context: Context): Action =
        actionStartActivity(openAppIntent(context))
}

abstract class BaseWidgetPlaybackAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val appContext = context.applicationContext
        val serviceIntent = Intent(appContext, VayuPlaybackService::class.java)
        try {
            ContextCompat.startForegroundService(appContext, serviceIntent)
        } catch (e: ForegroundServiceStartNotAllowedException) {
            Log.w(TAG, "Service foreground start blocked: ${e::class.java.simpleName}")
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Service start failed: ${e::class.java.simpleName}")
        } catch (e: SecurityException) {
            Log.w(TAG, "Service start denied: ${e::class.java.simpleName}")
        }

        val completed = withTimeoutOrNull(COMMAND_TIMEOUT_MS) {
            val sessionToken = SessionToken(
                appContext,
                ComponentName(appContext, VayuPlaybackService::class.java),
            )
            val controllerFuture = withContext(Dispatchers.Main) {
                MediaController.Builder(appContext, sessionToken).buildAsync()
            }
            var controller: MediaController? = null
            try {
                controller = awaitController(controllerFuture) ?: return@withTimeoutOrNull true
                val stateChanged = CompletableDeferred<Unit>()
                val listener = object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        stateChanged.complete(Unit)
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        stateChanged.complete(Unit)
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        stateChanged.complete(Unit)
                    }
                }
                withContext(Dispatchers.Main) {
                    controller.addListener(listener)
                    executeCommand(appContext, controller)
                }
                withTimeoutOrNull(STATE_CHANGE_WAIT_MS) {
                    stateChanged.await()
                }
                val playbackSnapshot = withContext(Dispatchers.Main) {
                    controller.removeListener(listener)
                    val currentTrack = controller.currentMediaItem?.let { MediaItemMapper.toTrack(it) }
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L } ?: (currentTrack?.durationMs ?: 0L)
                    Triple(currentTrack, controller.isPlaying, pos to dur)
                }
                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    WidgetEntryPoint::class.java,
                )
                entryPoint.widgetUpdater().refreshFromPlayback(
                    track = playbackSnapshot.first,
                    isPlaying = playbackSnapshot.second,
                    positionMs = playbackSnapshot.third.first,
                    durationMs = playbackSnapshot.third.second,
                )
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                Log.w(TAG, "Playback command failed: ${t::class.java.simpleName}")
            } finally {
                withContext(NonCancellable + Dispatchers.Main) {
                    if (controller != null) {
                        controller.release()
                    } else {
                        MediaController.releaseFuture(controllerFuture)
                    }
                }
            }
            true
        }
        if (completed == null) {
            Log.w(TAG, "Controller connection timed out")
        }
    }

    protected abstract suspend fun executeCommand(context: Context, controller: MediaController)

    private suspend fun awaitController(future: ListenableFuture<MediaController>): MediaController? {
        return try {
            suspendCancellableCoroutine { cont ->
                future.addListener(
                    {
                        try {
                            cont.resume(future.get())
                        } catch (t: Throwable) {
                            cont.resumeWithException(t)
                        }
                    },
                    { runnable -> runnable.run() },
                )
                cont.invokeOnCancellation { future.cancel(true) }
            }
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            Log.w(TAG, "Controller connection failed: ${t::class.java.simpleName}")
            null
        }
    }

    companion object {
        private const val TAG: String = "VayuWidgetAction"
        private const val COMMAND_TIMEOUT_MS: Long = 5_000L
        private const val STATE_CHANGE_WAIT_MS: Long = 2_000L
    }
}

class WidgetPreviousAction : BaseWidgetPlaybackAction() {
    override suspend fun executeCommand(context: Context, controller: MediaController) {
        if (controller.mediaItemCount > 0) {
            controller.seekToPrevious()
        }
    }
}

class WidgetNextAction : BaseWidgetPlaybackAction() {
    override suspend fun executeCommand(context: Context, controller: MediaController) {
        if (controller.mediaItemCount > 0) {
            controller.seekToNext()
        }
    }
}

class WidgetPlayPauseAction : BaseWidgetPlaybackAction() {
    override suspend fun executeCommand(context: Context, controller: MediaController) {
        if (controller.isPlaying) {
            controller.pause()
            return
        }
        if (controller.mediaItemCount > 0) {
            if (controller.playbackState == Player.STATE_IDLE || controller.playerError != null) {
                controller.prepare()
            } else if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(controller.currentMediaItemIndex.coerceAtLeast(0), 0L)
            }
            controller.play()
            return
        }
        // Queue is empty: resume last played queue/track at 0:00 (non-shuffled), or shuffle all, or open app.
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java,
        )
        val (savedQueue, persistedState, widgetState, libraryTracks) = withContext(Dispatchers.IO) {
            val queue = entryPoint.playbackPersistenceManager().loadQueue()
            val pState = entryPoint.playbackPersistenceManager().loadPlaybackState()
            val wState = entryPoint.widgetStateStore().read()
            val tracks = entryPoint.libraryRepository().tracks.first()
            Quad(queue, pState, wState, tracks)
        }
        val plan = WidgetResumeLogic.decide(
            savedQueueTrackIds = savedQueue.map { it.mediaStoreId },
            savedQueueIndex = persistedState.currentIndex,
            rememberedTrackId = widgetState.lastPlayedTrackId,
            libraryTrackIds = libraryTracks.map { it.mediaStoreId },
        )
        when (plan.strategy) {
            WidgetResumeStrategy.RESTORE_SAVED_QUEUE -> {
                val mediaItems = savedQueue.map { MediaItemMapper.toMediaItem(it) }
                controller.shuffleModeEnabled = false
                controller.setMediaItems(mediaItems, plan.startIndex, 0L)
                controller.prepare()
                controller.play()
            }
            WidgetResumeStrategy.PLAY_REMEMBERED_TRACK -> {
                val track = libraryTracks[plan.startIndex]
                val mediaItem = MediaItemMapper.toMediaItem(track)
                entryPoint.playbackSourceRepository().clearSource()
                controller.shuffleModeEnabled = false
                controller.setMediaItems(listOf(mediaItem), 0, 0L)
                controller.prepare()
                controller.play()
                withContext(Dispatchers.IO) {
                    entryPoint.playbackPersistenceManager().saveQueue(listOf(track))
                }
            }
            WidgetResumeStrategy.SHUFFLE_LIBRARY -> {
                val mediaItems = libraryTracks.map { MediaItemMapper.toMediaItem(it) }
                val randomStart = libraryTracks.indices.random()
                entryPoint.playbackSourceRepository().clearSource()
                controller.shuffleModeEnabled = true
                controller.setMediaItems(mediaItems, randomStart, 0L)
                controller.prepare()
                controller.play()
                withContext(Dispatchers.IO) {
                    entryPoint.playbackPersistenceManager().saveQueue(libraryTracks)
                }
            }
            WidgetResumeStrategy.OPEN_APP -> {
                context.startActivity(WidgetNavigation.openAppIntent(context))
            }
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}

enum class WidgetResumeStrategy {
    RESTORE_SAVED_QUEUE,
    PLAY_REMEMBERED_TRACK,
    SHUFFLE_LIBRARY,
    OPEN_APP,
}

data class WidgetResumePlan(
    val strategy: WidgetResumeStrategy,
    val startIndex: Int = 0,
)

object WidgetResumeLogic {
    fun decide(
        savedQueueTrackIds: List<Long>,
        savedQueueIndex: Int,
        rememberedTrackId: Long?,
        libraryTrackIds: List<Long>,
    ): WidgetResumePlan {
        if (savedQueueTrackIds.isNotEmpty() && rememberedTrackId != null) {
            val idx = savedQueueTrackIds.indexOf(rememberedTrackId)
            if (idx >= 0) {
                return WidgetResumePlan(WidgetResumeStrategy.RESTORE_SAVED_QUEUE, idx)
            }
        }
        if (savedQueueTrackIds.isNotEmpty() && savedQueueIndex in savedQueueTrackIds.indices) {
            return WidgetResumePlan(WidgetResumeStrategy.RESTORE_SAVED_QUEUE, savedQueueIndex)
        }
        if (rememberedTrackId != null && rememberedTrackId in libraryTrackIds) {
            return WidgetResumePlan(
                strategy = WidgetResumeStrategy.PLAY_REMEMBERED_TRACK,
                startIndex = libraryTrackIds.indexOf(rememberedTrackId),
            )
        }
        if (libraryTrackIds.isNotEmpty()) {
            return WidgetResumePlan(WidgetResumeStrategy.SHUFFLE_LIBRARY)
        }
        return WidgetResumePlan(WidgetResumeStrategy.OPEN_APP)
    }
}
