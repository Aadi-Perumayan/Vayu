package com.example.vayu.playback

import android.graphics.Bitmap
import android.net.Uri
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

@UnstableApi
class VayuBitmapLoader(
    private val embeddedArtworkLoader: EmbeddedArtworkLoader,
    private val scope: CoroutineScope,
) : BitmapLoader {

    override fun supportsMimeType(mimeType: String): Boolean =
        mimeType.startsWith("image/")

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> =
        launchBitmapFuture {
            embeddedArtworkLoader.decodeSampledBitmap(data)
                ?: throw IllegalArgumentException("Failed to decode artwork bytes")
        }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> =
        launchBitmapFuture {
            embeddedArtworkLoader.loadBitmap(
                albumArtUri = uri,
                trackContentUri = null,
                format = com.example.vayu.core.model.AudioFormat.MP3,
            ) ?: throw IllegalStateException("Artwork not found at $uri")
        }

    override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap>? {
        val albumArtUri = metadata.artworkUri
        val trackUri = MediaItemMapper.contentUriFromMetadata(metadata)
        val format = MediaItemMapper.formatFromMetadata(metadata)
        val inlineBytes = metadata.artworkData

        if (inlineBytes != null) {
            return decodeBitmap(inlineBytes)
        }
        if (albumArtUri == null && trackUri == null) {
            return null
        }

        return launchBitmapFuture {
            embeddedArtworkLoader.loadBitmap(
                albumArtUri = albumArtUri,
                trackContentUri = trackUri,
                format = format,
            ) ?: throw IllegalStateException("No artwork available for track")
        }
    }

    private fun launchBitmapFuture(block: () -> Bitmap): ListenableFuture<Bitmap> {
        val future = CoroutineListenableFuture<Bitmap>()
        scope.launch(Dispatchers.IO) {
            try {
                future.complete(block())
            } catch (t: Throwable) {
                future.completeExceptionally(t)
            }
        }
        return future
    }
}

private class CoroutineListenableFuture<T> : ListenableFuture<T> {
    private val delegate = CompletableFuture<T>()
    private val listeners = CopyOnWriteArrayList<Pair<Runnable, Executor>>()

    fun complete(value: T) {
        if (delegate.complete(value)) {
            notifyListeners()
        }
    }

    fun completeExceptionally(throwable: Throwable) {
        if (delegate.completeExceptionally(throwable)) {
            notifyListeners()
        }
    }

    private fun notifyListeners() {
        for ((listener, executor) in listeners) {
            executor.execute(listener)
        }
        listeners.clear()
    }

    override fun addListener(listener: Runnable, executor: Executor) {
        if (delegate.isDone) {
            executor.execute(listener)
        } else {
            listeners += listener to executor
            if (delegate.isDone) {
                notifyListeners()
            }
        }
    }

    override fun cancel(mayInterruptIfRunning: Boolean): Boolean {
        val cancelled = delegate.cancel(mayInterruptIfRunning)
        if (cancelled) notifyListeners()
        return cancelled
    }

    override fun isCancelled(): Boolean = delegate.isCancelled
    override fun isDone(): Boolean = delegate.isDone
    override fun get(): T = delegate.get()
    override fun get(timeout: Long, unit: TimeUnit): T = delegate.get(timeout, unit)
}
