package com.example.vayu.ui.player

import android.graphics.Bitmap
import android.os.Environment
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.Track
import com.example.vayu.playback.TrackArtworkKeyer
import com.example.vayu.playback.TrackArtworkRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

internal const val BLUR_SOURCE_MAX_DIM_PX = 96
internal const val BLUR_RADIUS_PX = 12
internal const val BLUR_BOX_PASSES = 3
internal const val BLURRED_COVER_CACHE_MAX_ENTRIES = 3
internal const val BLUR_CROSSFADE_DURATION_MS = 420
internal val NOW_PLAYING_FALLBACK_BG = Color(0xFF0A0A0C)

internal class BlurredCoverLruCache<V>(
    val maxEntries: Int = BLURRED_COVER_CACHE_MAX_ENTRIES,
) {
    init {
        require(maxEntries > 0) { "maxEntries must be positive, got $maxEntries" }
    }

    private val lock = Any()
    private val map = object : LinkedHashMap<String, V>(
        maxEntries,
        0.75f,
        true,
    ) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, V>?,
        ): Boolean = size > maxEntries
    }

    fun get(key: String): V? = synchronized(lock) { map[key] }

    fun put(key: String, value: V) {
        synchronized(lock) {
            map[key] = value
        }
    }

    fun containsKey(key: String): Boolean = synchronized(lock) { map.containsKey(key) }

    fun size(): Int = synchronized(lock) { map.size }

    fun clear() {
        synchronized(lock) {
            map.clear()
        }
    }
}

internal object BlurredCoverBitmapCache {
    private val cache = BlurredCoverLruCache<Bitmap>(BLURRED_COVER_CACHE_MAX_ENTRIES)

    fun get(key: String): Bitmap? = cache.get(key)

    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }

    fun clear() {
        cache.clear()
    }
}

internal fun buildBlurredCoverCacheKey(
    track: Track,
    allFilesGranted: Boolean = false,
): String = TrackArtworkKeyer.buildKey(
    mediaStoreId = track.mediaStoreId,
    dateModifiedSec = track.dateModifiedSec,
    albumArtUri = track.albumArtUri,
    maxDimensionPx = BLUR_SOURCE_MAX_DIM_PX,
    allFilesGranted = allFilesGranted,
)

/**
 * Pure-Kotlin multi-pass sliding-window box blur on ARGB pixels with edge clamping.
 * Operates in-place on [pixels] in O(passes * width * height) time with zero dependencies.
 */
internal fun blurArgbPixels(
    pixels: IntArray,
    width: Int,
    height: Int,
    radius: Int = BLUR_RADIUS_PX,
    passes: Int = BLUR_BOX_PASSES,
) {
    if (width <= 0 || height <= 0 || radius <= 0 || passes <= 0) return
    if (pixels.size < width * height) return

    val temp = IntArray(width * height)
    val windowSize = radius * 2 + 1

    repeat(passes) {
        // Horizontal pass: pixels -> temp
        for (y in 0 until height) {
            val rowOffset = y * width
            var sumR = 0
            var sumG = 0
            var sumB = 0

            for (dx in -radius..radius) {
                val sampleX = dx.coerceIn(0, width - 1)
                val argb = pixels[rowOffset + sampleX]
                sumR += (argb ushr 16) and 0xFF
                sumG += (argb ushr 8) and 0xFF
                sumB += argb and 0xFF
            }

            for (x in 0 until width) {
                val r = (sumR / windowSize).coerceIn(0, 255)
                val g = (sumG / windowSize).coerceIn(0, 255)
                val b = (sumB / windowSize).coerceIn(0, 255)
                temp[rowOffset + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

                val outX = (x - radius).coerceIn(0, width - 1)
                val inX = (x + radius + 1).coerceIn(0, width - 1)
                val outArgb = pixels[rowOffset + outX]
                val inArgb = pixels[rowOffset + inX]

                sumR += ((inArgb ushr 16) and 0xFF) - ((outArgb ushr 16) and 0xFF)
                sumG += ((inArgb ushr 8) and 0xFF) - ((outArgb ushr 8) and 0xFF)
                sumB += (inArgb and 0xFF) - (outArgb and 0xFF)
            }
        }

        // Vertical pass: temp -> pixels
        for (x in 0 until width) {
            var sumR = 0
            var sumG = 0
            var sumB = 0

            for (dy in -radius..radius) {
                val sampleY = dy.coerceIn(0, height - 1)
                val argb = temp[sampleY * width + x]
                sumR += (argb ushr 16) and 0xFF
                sumG += (argb ushr 8) and 0xFF
                sumB += argb and 0xFF
            }

            for (y in 0 until height) {
                val r = (sumR / windowSize).coerceIn(0, 255)
                val g = (sumG / windowSize).coerceIn(0, 255)
                val b = (sumB / windowSize).coerceIn(0, 255)
                pixels[y * width + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

                val outY = (y - radius).coerceIn(0, height - 1)
                val inY = (y + radius + 1).coerceIn(0, height - 1)
                val outArgb = temp[outY * width + x]
                val inArgb = temp[inY * width + x]

                sumR += ((inArgb ushr 16) and 0xFF) - ((outArgb ushr 16) and 0xFF)
                sumG += ((inArgb ushr 8) and 0xFF) - ((outArgb ushr 8) and 0xFF)
                sumB += (inArgb and 0xFF) - (outArgb and 0xFF)
            }
        }
    }
}

internal fun blurCoverBitmap(
    source: Bitmap,
    maxLongEdgePx: Int = BLUR_SOURCE_MAX_DIM_PX,
    radius: Int = BLUR_RADIUS_PX,
): Bitmap {
    val srcW = source.width.coerceAtLeast(1)
    val srcH = source.height.coerceAtLeast(1)
    val largest = max(srcW, srcH)
    val scaled = if (largest > maxLongEdgePx) {
        val ratio = maxLongEdgePx.toFloat() / largest.toFloat()
        val dstW = (srcW * ratio).roundToInt().coerceAtLeast(1)
        val dstH = (srcH * ratio).roundToInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(source, dstW, dstH, true)
    } else if (source.config != Bitmap.Config.ARGB_8888) {
        source.copy(Bitmap.Config.ARGB_8888, false)
    } else {
        source
    }

    val w = scaled.width
    val h = scaled.height
    val pixels = IntArray(w * h)
    scaled.getPixels(pixels, 0, w, 0, 0, w, h)
    if (scaled !== source) {
        scaled.recycle()
    }

    blurArgbPixels(pixels = pixels, width = w, height = h, radius = radius)
    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).apply {
        prepareToDraw()
    }
}

private data class BlurredBackdropState(
    val coverKey: String?,
    val bitmap: Bitmap?,
)

@Composable
internal fun BlurredCoverBackdrop(
    track: Track?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val motion = VayuThemeTokens.motion
    val allFilesGranted = remember(track?.mediaStoreId) { Environment.isExternalStorageManager() }
    val coverKey = remember(
        track?.mediaStoreId,
        track?.dateModifiedSec,
        track?.albumArtUri,
        track?.contentUri,
        allFilesGranted,
    ) {
        track?.let { buildBlurredCoverCacheKey(it, allFilesGranted = allFilesGranted) }
    }

    val cachedBitmap = remember(coverKey) {
        coverKey?.let { BlurredCoverBitmapCache.get(it) }
    }
    var loadedState by remember {
        mutableStateOf(BlurredBackdropState(coverKey = coverKey, bitmap = cachedBitmap))
    }

    LaunchedEffect(coverKey, track) {
        if (coverKey == null || track == null) {
            loadedState = BlurredBackdropState(coverKey = null, bitmap = null)
            return@LaunchedEffect
        }
        val hit = BlurredCoverBitmapCache.get(coverKey)
        if (hit != null) {
            loadedState = BlurredBackdropState(coverKey = coverKey, bitmap = hit)
            return@LaunchedEffect
        }

        loadedState = BlurredBackdropState(coverKey = coverKey, bitmap = null)

        val request = ImageRequest.Builder(context)
            .data(
                TrackArtworkRequest(
                    mediaStoreId = track.mediaStoreId,
                    dateModifiedSec = track.dateModifiedSec,
                    albumArtUri = track.albumArtUri,
                    contentUri = track.contentUri,
                    format = track.format,
                    relativePath = track.relativePath,
                    displayName = track.displayName,
                    maxDimensionPx = BLUR_SOURCE_MAX_DIM_PX,
                ),
            )
            .size(BLUR_SOURCE_MAX_DIM_PX)
            .allowHardware(false)
            .build()

        val result = SingletonImageLoader.get(context).execute(request)
        val sourceBitmap = (result as? SuccessResult)?.image?.toBitmap()
        if (sourceBitmap == null) {
            loadedState = BlurredBackdropState(coverKey = coverKey, bitmap = null)
            return@LaunchedEffect
        }

        val blurred = withContext(Dispatchers.Default) {
            blurCoverBitmap(sourceBitmap)
        }
        BlurredCoverBitmapCache.put(coverKey, blurred)
        loadedState = BlurredBackdropState(coverKey = coverKey, bitmap = blurred)
    }

    val displayState = if (loadedState.coverKey == coverKey) {
        loadedState
    } else {
        BlurredBackdropState(coverKey = coverKey, bitmap = cachedBitmap)
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = displayState,
            contentKey = { "${it.coverKey}_${it.bitmap != null}" },
            transitionSpec = {
                if (motion.reducedMotion) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                } else {
                    val spec = tween<Float>(
                        durationMillis = BLUR_CROSSFADE_DURATION_MS,
                        easing = EaseOut,
                    )
                    fadeIn(spec) togetherWith fadeOut(spec)
                }
            },
            label = "blurredCoverBackdropCrossfade",
            modifier = Modifier.fillMaxSize(),
        ) { target ->
            val bmp = target.bitmap
            if (bmp == null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(NOW_PLAYING_FALLBACK_BG)
                }
            } else {
                val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds(),
                ) {
                    val canvasW = size.width
                    val canvasH = size.height
                    if (canvasW <= 0f || canvasH <= 0f) return@Canvas
                    val srcW = imageBitmap.width.toFloat().coerceAtLeast(1f)
                    val srcH = imageBitmap.height.toFloat().coerceAtLeast(1f)
                    val scale = max(canvasW / srcW, canvasH / srcH)
                    val dstW = (srcW * scale).roundToInt().coerceAtLeast(1)
                    val dstH = (srcH * scale).roundToInt().coerceAtLeast(1)
                    val dstX = ((canvasW - dstW) * 0.5f).roundToInt()
                    val dstY = ((canvasH - dstH) * 0.5f).roundToInt()
                    drawImage(
                        image = imageBitmap,
                        dstOffset = IntOffset(dstX, dstY),
                        dstSize = IntSize(dstW, dstH),
                        filterQuality = FilterQuality.Medium,
                    )
                }
            }
        }
    }
}
