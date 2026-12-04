package com.example.vayu.playback

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.key.Keyer
import coil3.request.Options
import com.example.vayu.core.model.AudioFormat
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okio.Buffer
import java.io.ByteArrayOutputStream
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.roundToInt

data class TrackArtworkRequest(
    val mediaStoreId: Long,
    val dateModifiedSec: Long,
    val albumArtUri: String?,
    val contentUri: String,
    val format: AudioFormat,
    val relativePath: String = "",
    val displayName: String = "",
    val maxDimensionPx: Int = THUMBNAIL_DIM_PX,
) {
    companion object {
        const val THUMBNAIL_DIM_PX = 128
        const val ALBUM_CARD_DIM_PX = 384
        const val FULL_ART_DIM_PX = 1024
    }
}

class TrackArtworkKeyer : Keyer<TrackArtworkRequest> {
    override fun key(data: TrackArtworkRequest, options: Options): String =
        buildKey(
            mediaStoreId = data.mediaStoreId,
            dateModifiedSec = data.dateModifiedSec,
            albumArtUri = data.albumArtUri,
            maxDimensionPx = data.maxDimensionPx,
            allFilesGranted = Environment.isExternalStorageManager(),
        )

    companion object {
        fun buildKey(
            mediaStoreId: Long,
            dateModifiedSec: Long,
            albumArtUri: String?,
            maxDimensionPx: Int,
            allFilesGranted: Boolean = false,
        ): String {
            val base = "track_art_${mediaStoreId}_${dateModifiedSec}_${maxDimensionPx}_${albumArtUri ?: "embedded"}"
            return if (allFilesGranted) "${base}_af" else base
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal object ArtworkExtractionDispatcher {
    val dispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(2)
}

class TrackArtworkFetcher(
    private val context: Context,
    private val embeddedArtworkLoader: EmbeddedArtworkLoader,
    private val sidecarCoverLoader: SidecarCoverLoader?,
    private val data: TrackArtworkRequest,
    private val options: Options,
) : Fetcher {

    override suspend fun fetch(): FetchResult? = withContext(ArtworkExtractionDispatcher.dispatcher) {
        coroutineContext.ensureActive()

        val rawBytes = readSourceBytes() ?: return@withContext null
        if (rawBytes.isEmpty()) return@withContext null

        coroutineContext.ensureActive()

        if (data.maxDimensionPx <= THUMBNAIL_CACHE_MAX_DIM_PX) {
            val sampled = embeddedArtworkLoader.decodeSampledBitmap(rawBytes, data.maxDimensionPx)
                ?: return@withContext null
            val targetBitmap = downscaleIfNeeded(sampled, data.maxDimensionPx)
            if (targetBitmap !== sampled) {
                sampled.recycle()
            }
            val thumbBytes = ByteArrayOutputStream().use { out ->
                targetBitmap.compress(Bitmap.CompressFormat.JPEG, THUMBNAIL_JPEG_QUALITY, out)
                targetBitmap.recycle()
                out.toByteArray()
            }
            return@withContext SourceFetchResult(
                source = ImageSource(Buffer().write(thumbBytes), options.fileSystem),
                mimeType = "image/jpeg",
                dataSource = DataSource.DISK,
            )
        }

        SourceFetchResult(
            source = ImageSource(Buffer().write(rawBytes), options.fileSystem),
            mimeType = null,
            dataSource = DataSource.DISK,
        )
    }

    private suspend fun readSourceBytes(): ByteArray? {
        val albumUri = data.albumArtUri?.let(Uri::parse)
        if (albumUri != null) {
            coroutineContext.ensureActive()
            val bytes = runCatching {
                context.contentResolver.openInputStream(albumUri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null && bytes.isNotEmpty()) {
                return bytes
            }
        }
        coroutineContext.ensureActive()
        val embedded = embeddedArtworkLoader.extractArtBytes(Uri.parse(data.contentUri), data.format)
        if (embedded != null && embedded.isNotEmpty()) {
            return embedded
        }
        coroutineContext.ensureActive()
        return sidecarCoverLoader?.loadCoverBytes(
            contentUri = data.contentUri,
            relativePath = data.relativePath,
            displayName = data.displayName,
        )
    }

    private fun downscaleIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim || largest <= 0) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    class Factory(
        private val context: Context,
        private val embeddedArtworkLoader: EmbeddedArtworkLoader,
        private val sidecarCoverLoader: SidecarCoverLoader? = null,
    ) : Fetcher.Factory<TrackArtworkRequest> {
        override fun create(
            data: TrackArtworkRequest,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher = TrackArtworkFetcher(context, embeddedArtworkLoader, sidecarCoverLoader, data, options)
    }

    private companion object {
        const val THUMBNAIL_CACHE_MAX_DIM_PX = 384
        const val THUMBNAIL_JPEG_QUALITY = 82
    }
}
