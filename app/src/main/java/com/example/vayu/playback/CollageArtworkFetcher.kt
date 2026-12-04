package com.example.vayu.playback

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.key.Keyer
import coil3.request.Options
import com.example.vayu.core.model.Track
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okio.Buffer
import java.io.ByteArrayOutputStream
import kotlin.math.max

data class CollageArtworkRequest(
    val groupKey: String,
    val tracks: List<Track>,
) {
    val signature: String by lazy(LazyThreadSafetyMode.NONE) {
        tracks.take(16).joinToString("_") { "${it.mediaStoreId}:${it.albumId}" }
    }
}

sealed interface CollageLayoutPlan<T> {
    data class Empty<T>(val unused: Unit = Unit) : CollageLayoutPlan<T>
    data class SingleDominant<T>(val art: T) : CollageLayoutPlan<T>
    data class Grid2x2<T>(val quadrants: List<T>) : CollageLayoutPlan<T>
}

object CollageLayoutSelector {
    /**
     * Chooses between an empty placeholder, a single dominant artwork, or a 2x2 collage grid.
     * [artKeyOfTrack] maps a track to an identifier of its loaded artwork (or null if unavailable).
     */
    fun <T : Any> selectPlan(
        tracks: List<Track>,
        artKeyOfTrack: (Track) -> String?,
        artByKey: Map<String, T>,
    ): CollageLayoutPlan<T> {
        val countsByKey = linkedMapOf<String, Int>()
        var totalTracksWithArt = 0

        for (track in tracks) {
            val key = artKeyOfTrack(track) ?: continue
            if (key !in artByKey) continue
            countsByKey[key] = (countsByKey[key] ?: 0) + 1
            totalTracksWithArt++
        }

        if (totalTracksWithArt == 0 || countsByKey.isEmpty()) {
            return CollageLayoutPlan.Empty()
        }

        if (countsByKey.size == 1) {
            val onlyKey = countsByKey.keys.first()
            return CollageLayoutPlan.SingleDominant(artByKey.getValue(onlyKey))
        }

        val sortedByCount = countsByKey.entries.sortedByDescending { it.value }
        val topEntry = sortedByCount.first()
        // If one artwork represents strictly more than half of all tracks with art (when 3+ tracks have art),
        // treat it as the dominant artwork rather than repeating it into a 2x2 grid.
        if (totalTracksWithArt >= 3 && topEntry.value * 2 > totalTracksWithArt) {
            return CollageLayoutPlan.SingleDominant(artByKey.getValue(topEntry.key))
        }

        val distinctArts = sortedByCount.map { artByKey.getValue(it.key) }
        val quadrants = when (distinctArts.size) {
            2 -> listOf(distinctArts[0], distinctArts[1], distinctArts[1], distinctArts[0])
            3 -> listOf(distinctArts[0], distinctArts[1], distinctArts[2], distinctArts[0])
            else -> distinctArts.take(4)
        }
        return CollageLayoutPlan.Grid2x2(quadrants)
    }
}

class CollageArtworkKeyer : Keyer<CollageArtworkRequest> {
    override fun key(data: CollageArtworkRequest, options: Options): String =
        "collage_${data.groupKey}_${data.signature}"
}

class CollageArtworkFetcher(
    private val embeddedArtworkLoader: EmbeddedArtworkLoader,
    private val data: CollageArtworkRequest,
    private val options: Options,
) : Fetcher {

    override suspend fun fetch(): FetchResult? = withContext(ArtworkExtractionDispatcher.dispatcher) {
        if (data.tracks.isEmpty()) return@withContext null

        val artByKey = linkedMapOf<String, Bitmap>()
        val trackToArtKey = hashMapOf<Long, String>()

        for (track in data.tracks) {
            coroutineContext.ensureActive()
            val key = if (track.albumId > 0L) "album_${track.albumId}" else "track_${track.mediaStoreId}"
            val existing = artByKey[key]
            if (existing != null) {
                trackToArtKey[track.mediaStoreId] = key
                continue
            }
            if (artByKey.size >= MAX_DISTINCT_CANDIDATES) {
                continue
            }
            val bitmap = embeddedArtworkLoader.loadBitmap(
                albumArtUri = track.albumArtUri?.let(Uri::parse),
                trackContentUri = Uri.parse(track.contentUri),
                format = track.format,
                maxDimensionPx = CELL_BITMAP_DIM_PX,
            )
            if (bitmap != null) {
                artByKey[key] = bitmap
                trackToArtKey[track.mediaStoreId] = key
            }
        }

        val plan = CollageLayoutSelector.selectPlan(
            tracks = data.tracks,
            artKeyOfTrack = { trackToArtKey[it.mediaStoreId] },
            artByKey = artByKey,
        )

        val outputBitmap = when (plan) {
            is CollageLayoutPlan.Empty -> null
            is CollageLayoutPlan.SingleDominant -> renderDominantWithSoftBlur(plan.art)
            is CollageLayoutPlan.Grid2x2 -> renderGrid2x2(plan.quadrants)
        }

        for (bmp in artByKey.values) {
            bmp.recycle()
        }

        if (outputBitmap == null) return@withContext null

        val jpegBytes = ByteArrayOutputStream().use { out ->
            outputBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            outputBitmap.recycle()
            out.toByteArray()
        }

        SourceFetchResult(
            source = ImageSource(Buffer().write(jpegBytes), options.fileSystem),
            mimeType = "image/jpeg",
            dataSource = DataSource.DISK,
        )
    }

    private fun renderDominantWithSoftBlur(art: Bitmap): Bitmap {
        val size = OUTPUT_SIZE_PX
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // Fast soft blur via downscale + bilinear upscale
        val tinyBlur = Bitmap.createScaledBitmap(art, 20, 20, true)
        canvas.drawBitmap(tinyBlur, null, Rect(0, 0, size, size), paint)
        tinyBlur.recycle()

        // Gentle translucent veil so foreground cover pops cleanly
        val veilPaint = Paint().apply { color = 0x44000000 }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), veilPaint)

        val inset = size * 0.12f
        val dst = RectF(inset, inset, size - inset, size - inset)
        val cornerRadius = size * 0.08f
        val path = android.graphics.Path().apply {
            addRoundRect(dst, cornerRadius, cornerRadius, android.graphics.Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(path)
        drawCenterCropped(canvas, art, dst, paint)
        canvas.restore()

        return output
    }

    private fun renderGrid2x2(quadrants: List<Bitmap>): Bitmap {
        val size = OUTPUT_SIZE_PX
        val half = size / 2f
        val gap = 2f
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val rects = listOf(
            RectF(0f, 0f, half - gap / 2f, half - gap / 2f),
            RectF(half + gap / 2f, 0f, size.toFloat(), half - gap / 2f),
            RectF(0f, half + gap / 2f, half - gap / 2f, size.toFloat()),
            RectF(half + gap / 2f, half + gap / 2f, size.toFloat(), size.toFloat()),
        )

        quadrants.take(4).forEachIndexed { idx, bmp ->
            drawCenterCropped(canvas, bmp, rects[idx], paint)
        }
        return output
    }

    private fun drawCenterCropped(
        canvas: Canvas,
        bitmap: Bitmap,
        dest: RectF,
        paint: Paint,
    ) {
        val bw = bitmap.width.toFloat()
        val bh = bitmap.height.toFloat()
        val dw = dest.width()
        val dh = dest.height()
        if (bw <= 0f || bh <= 0f || dw <= 0f || dh <= 0f) return

        val scale = max(dw / bw, dh / bh)
        val srcWidth = dw / scale
        val srcHeight = dh / scale
        val srcLeft = ((bw - srcWidth) / 2f).toInt().coerceAtLeast(0)
        val srcTop = ((bh - srcHeight) / 2f).toInt().coerceAtLeast(0)
        val srcRect = Rect(
            srcLeft,
            srcTop,
            (srcLeft + srcWidth).toInt().coerceAtMost(bitmap.width),
            (srcTop + srcHeight).toInt().coerceAtMost(bitmap.height),
        )
        canvas.drawBitmap(bitmap, srcRect, dest, paint)
    }

    class Factory(
        private val embeddedArtworkLoader: EmbeddedArtworkLoader,
    ) : Fetcher.Factory<CollageArtworkRequest> {
        override fun create(
            data: CollageArtworkRequest,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher = CollageArtworkFetcher(embeddedArtworkLoader, data, options)
    }

    private companion object {
        const val MAX_DISTINCT_CANDIDATES = 6
        const val CELL_BITMAP_DIM_PX = 256
        const val OUTPUT_SIZE_PX = 512
    }
}
