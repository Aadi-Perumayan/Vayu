package com.example.vayu.widget

import android.app.ForegroundServiceStartNotAllowedException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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
    const val EXTRA_OPEN_NOW_PLAYING: String = "com.example.vayu.EXTRA_OPEN_NOW_PLAYING"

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
            controller.play()
            return
        }
        // Queue is empty: shuffle all library songs via the same path as Home/Tracks "Shuffle all".
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java,
        )
        val tracks = withContext(Dispatchers.IO) {
            entryPoint.libraryRepository().tracks.first()
        }
        if (tracks.isEmpty()) {
            context.startActivity(WidgetNavigation.openAppIntent(context))
            return
        }
        val mediaItems = tracks.map { MediaItemMapper.toMediaItem(it) }
        val randomStart = tracks.indices.random()
        controller.shuffleModeEnabled = true
        controller.setMediaItems(mediaItems, randomStart, 0L)
        controller.prepare()
        controller.play()
        withContext(Dispatchers.IO) {
            entryPoint.playbackPersistenceManager().saveQueue(tracks)
        }
    }
}
