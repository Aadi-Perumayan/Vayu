package com.example.vayu.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.util.LruCache
import androidx.core.content.ContextCompat
import com.example.vayu.R
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.CoverShape
import com.example.vayu.core.palette.CoverColorSample
import com.example.vayu.core.palette.CoverColorSampler
import com.example.vayu.playback.EmbeddedArtworkLoader
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.roundToInt

data class PreparedWidgetCover(
    val rawCoverPath: String?,
    val maskedCoverPath: String,
    val coverColorArgb: Int?,
    val coverIsNeutral: Boolean,
    val hasCover: Boolean,
)

@Singleton
class WidgetCoverCache @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val embeddedArtworkLoader: EmbeddedArtworkLoader,
) {
    private val cacheDir: File
        get() = File(context.cacheDir, "widget_covers").apply {
            if (!exists()) mkdirs()
        }

    private val progressBarCache = LruCache<ProgressBarCacheKey, Bitmap>(PROGRESS_BAR_CACHE_SIZE)
    private val progressRingCache = LruCache<ProgressRingCacheKey, Bitmap>(PROGRESS_RING_CACHE_SIZE)

    fun getOrCreateProgressRingBitmap(
        sizePx: Int,
        insetPx: Float,
        strokeWidthPx: Float,
        isCircle: Boolean,
        progressPercent: Int,
        trackArgb: Int,
        fillArgb: Int,
    ): Bitmap {
        val safeSize = sizePx.coerceIn(32, MAX_RING_PX)
        val safePercent = progressPercent.coerceIn(0, 100)
        val key = ProgressRingCacheKey(
            sizePx = safeSize,
            insetTenths = (insetPx * 10f).roundToInt(),
            strokeTenths = (strokeWidthPx * 10f).roundToInt(),
            isCircle = isCircle,
            progressPercent = safePercent,
            trackArgb = trackArgb,
            fillArgb = fillArgb,
        )
        progressRingCache.get(key)?.let { return it }

        val bitmap = WidgetShapeMasker.createProgressRingBitmap(
            sizePx = safeSize,
            insetPx = insetPx,
            strokeWidthPx = strokeWidthPx,
            isCircle = isCircle,
            fraction = safePercent / 100f,
            trackArgb = trackArgb,
            fillArgb = fillArgb,
        )
        progressRingCache.put(key, bitmap)
        return bitmap
    }

    fun getOrCreateProgressBarBitmap(
        widthPx: Int,
        heightPx: Int,
        progressPercent: Int,
        trackArgb: Int,
        fillArgb: Int,
    ): Bitmap {
        val safeWidth = widthPx.coerceAtLeast(8)
        val safeHeight = heightPx.coerceAtLeast(2)
        val safePercent = progressPercent.coerceIn(0, 100)
        val key = ProgressBarCacheKey(
            widthPx = safeWidth,
            heightPx = safeHeight,
            progressPercent = safePercent,
            trackArgb = trackArgb,
            fillArgb = fillArgb,
        )
        progressBarCache.get(key)?.let { return it }

        val bitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val radius = safeHeight * 0.5f
        val trackRect = RectF(0f, 0f, safeWidth.toFloat(), safeHeight.toFloat())
        val clipPath = Path().apply {
            addRoundRect(trackRect, radius, radius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        paint.color = trackArgb
        canvas.drawRect(trackRect, paint)

        if (safePercent > 0) {
            val fillWidth = (safeWidth * (safePercent / 100f)).coerceIn(0f, safeWidth.toFloat())
            paint.color = fillArgb
            canvas.drawRoundRect(
                RectF(0f, 0f, fillWidth, safeHeight.toFloat()),
                radius,
                radius,
                paint,
            )
        }
        canvas.restore()
        progressBarCache.put(key, bitmap)
        return bitmap
    }

    suspend fun prepareCover(
        trackId: Long?,
        albumArtUri: Uri?,
        trackContentUri: Uri?,
        format: AudioFormat,
        coverShape: CoverShape,
        cachedTrackId: Long?,
        cachedCoverColorArgb: Int?,
        cachedCoverIsNeutral: Boolean,
        cachedHasCover: Boolean,
    ): PreparedWidgetCover = withContext(Dispatchers.IO) {
        val isCircle = coverShape == CoverShape.CIRCLE
        val shapeTag = if (isCircle) "circle" else "squircle"

        if (trackId == null) {
            pruneAllTrackFiles()
            val logoMasked = ensureMaskedLogo(shapeTag, isCircle)
            return@withContext PreparedWidgetCover(
                rawCoverPath = null,
                maskedCoverPath = logoMasked.absolutePath,
                coverColorArgb = null,
                coverIsNeutral = true,
                hasCover = false,
            )
        }

        val rawFile = File(cacheDir, "cover_$trackId.jpg")
        val maskedFile = File(cacheDir, "masked_v2_${trackId}_$shapeTag.png")
        val trackChanged = cachedTrackId != trackId

        var rawBitmap: Bitmap? = null
        var hasCover = if (!trackChanged) cachedHasCover else false

        if (rawFile.exists()) {
            rawBitmap = decodeFileBounded(rawFile)
            hasCover = rawBitmap != null
        } else if (trackChanged || !rawFile.exists()) {
            val loaded = embeddedArtworkLoader.loadBitmap(
                albumArtUri = albumArtUri,
                trackContentUri = trackContentUri,
                format = format,
                maxDimensionPx = MAX_COVER_PX,
            )
            if (loaded != null) {
                val bounded = scaleDownIfNeeded(loaded, MAX_COVER_PX)
                writeJpeg(bounded, rawFile)
                if (bounded !== loaded) loaded.recycle()
                rawBitmap = bounded
                hasCover = true
            } else {
                hasCover = false
            }
        }

        if (!maskedFile.exists()) {
            val sourceForMask = rawBitmap ?: renderLogoBitmap()
            val masked = WidgetShapeMasker.createMaskedCoverBitmap(
                source = sourceForMask,
                targetSizePx = MAX_COVER_PX,
                isCircle = isCircle,
            )
            writePng(masked, maskedFile)
            masked.recycle()
            if (rawBitmap == null) {
                sourceForMask.recycle()
            }
        }

        val (coverColorArgb, coverIsNeutral) = if (!trackChanged && rawBitmap == null) {
            cachedCoverColorArgb to cachedCoverIsNeutral
        } else if (rawBitmap != null) {
            val sample: CoverColorSample = withContext(Dispatchers.Default) {
                CoverColorSampler.sample(rawBitmap)
            }
            WidgetColorLogic.pickCoverColor(sample) to sample.isNeutral
        } else {
            null to true
        }

        rawBitmap?.recycle()
        pruneOldFiles(keepTrackId = trackId)

        PreparedWidgetCover(
            rawCoverPath = if (hasCover && rawFile.exists()) rawFile.absolutePath else null,
            maskedCoverPath = maskedFile.absolutePath,
            coverColorArgb = coverColorArgb,
            coverIsNeutral = coverIsNeutral,
            hasCover = hasCover,
        )
    }

    fun decodeCachedBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
    }

    suspend fun getOrCreateStripCircleCover(
        trackId: Long?,
        rawCoverPath: String?,
        targetSizePx: Int,
        borderWidthPx: Float,
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (trackId == null || rawCoverPath.isNullOrBlank()) return@withContext null
        val rawFile = File(rawCoverPath)
        if (!rawFile.exists()) return@withContext null
        val safeSize = targetSizePx.coerceIn(32, MAX_COVER_PX)
        val outFile = File(cacheDir, "strip_circle_${trackId}_${safeSize}.png")
        if (outFile.exists()) {
            decodeFileBounded(outFile)?.let { return@withContext it }
        }
        val source = decodeFileBounded(rawFile) ?: return@withContext null
        val rendered = WidgetShapeMasker.createZoomedCircleCoverBitmap(
            source = source,
            targetSizePx = safeSize,
            zoom = 1.3f,
            borderWidthPx = borderWidthPx.coerceAtLeast(1f),
        )
        source.recycle()
        writePng(rendered, outFile)
        rendered
    }

    suspend fun getOrCreateBlurredBackground(
        trackId: Long?,
        rawCoverPath: String?,
        targetWidthPx: Int,
        targetHeightPx: Int,
        cornerRadiusPx: Float,
        amoledBlack: Boolean,
        shapeTag: String,
        forceDarkOverlay: Boolean = false,
        borderWidthPx: Float = 2f,
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (trackId == null || rawCoverPath.isNullOrBlank()) return@withContext null
        val rawFile = File(rawCoverPath)
        if (!rawFile.exists()) return@withContext null

        val safeW = targetWidthPx.coerceAtLeast(64)
        val safeH = targetHeightPx.coerceAtLeast(48)
        val scale = if (safeW > MAX_BG_WIDTH_PX) {
            MAX_BG_WIDTH_PX.toFloat() / safeW.toFloat()
        } else {
            1f
        }
        val outW = (safeW * scale).roundToInt().coerceIn(64, MAX_BG_WIDTH_PX)
        val outH = (safeH * scale).roundToInt().coerceIn(48, MAX_BG_HEIGHT_PX)
        val scaledRadius = (cornerRadiusPx * scale).coerceAtLeast(0f)
        val scaledBorder = (borderWidthPx * scale).coerceAtLeast(1f)
        val amoledTag = if (amoledBlack && !forceDarkOverlay) "amoled" else "std"
        val bgFile = File(
            cacheDir,
            "bg_v2_${trackId}_${outW}x${outH}_${shapeTag}_${amoledTag}_${scaledRadius.roundToInt()}.png",
        )

        if (bgFile.exists()) {
            decodeFileBounded(bgFile)?.let { return@withContext it }
        }

        val source = decodeFileBounded(rawFile) ?: return@withContext null
        val rendered = renderBlurredBackground(
            source = source,
            outW = outW,
            outH = outH,
            cornerRadiusPx = scaledRadius,
            amoledBlack = amoledBlack && !forceDarkOverlay,
            borderWidthPx = scaledBorder,
        )
        source.recycle()
        writePng(rendered, bgFile)
        rendered
    }

    private fun renderBlurredBackground(
        source: Bitmap,
        outW: Int,
        outH: Int,
        cornerRadiusPx: Float,
        amoledBlack: Boolean,
        borderWidthPx: Float,
    ): Bitmap {
        // Blur a small downscaled copy (~56 px) off the main thread, then upscale bilinearly.
        val tinySize = BLUR_SAMPLE_PX
        val tiny = Bitmap.createScaledBitmap(source, tinySize, tinySize, true)
        boxBlurInPlace(tiny, passes = 3, radius = 4)

        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val maskPath = Path().apply {
            addRoundRect(
                RectF(0f, 0f, outW.toFloat(), outH.toFloat()),
                cornerRadiusPx,
                cornerRadiusPx,
                Path.Direction.CW,
            )
        }
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF000000.toInt()
        }
        canvas.drawPath(maskPath, maskPaint)

        // Center-crop source aspect onto outW x outH
        val targetAspect = outW.toFloat() / outH.toFloat()
        val srcRect = if (targetAspect >= 1f) {
            val cropH = (tinySize / targetAspect).roundToInt().coerceIn(1, tinySize)
            val top = (tinySize - cropH) / 2
            Rect(0, top, tinySize, top + cropH)
        } else {
            val cropW = (tinySize * targetAspect).roundToInt().coerceIn(1, tinySize)
            val left = (tinySize - cropW) / 2
            Rect(left, 0, left + cropW, tinySize)
        }
        val dstRect = Rect(0, 0, outW, outH)

        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        canvas.drawBitmap(tiny, srcRect, dstRect, bitmapPaint)
        tiny.recycle()

        val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
            color = if (amoledBlack) AMOLED_OVERLAY_ARGB else STANDARD_OVERLAY_ARGB
        }
        canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), overlayPaint)

        val halfBorder = borderWidthPx / 2f
        val borderPath = Path().apply {
            addRoundRect(
                RectF(halfBorder, halfBorder, outW - halfBorder, outH - halfBorder),
                (cornerRadiusPx - halfBorder).coerceAtLeast(0f),
                (cornerRadiusPx - halfBorder).coerceAtLeast(0f),
                Path.Direction.CW,
            )
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderWidthPx
            color = BG_BORDER_ARGB
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        }
        canvas.drawPath(borderPath, borderPaint)

        return output
    }

    private fun boxBlurInPlace(bitmap: Bitmap, passes: Int, radius: Int) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        val temp = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val div = radius * 2 + 1

        repeat(passes) {
            // Horizontal pass
            for (y in 0 until h) {
                val rowOffset = y * w
                var rSum = 0
                var gSum = 0
                var bSum = 0
                for (dx in -radius..radius) {
                    val c = pixels[rowOffset + dx.coerceIn(0, w - 1)]
                    rSum += (c ushr 16) and 0xFF
                    gSum += (c ushr 8) and 0xFF
                    bSum += c and 0xFF
                }
                for (x in 0 until w) {
                    temp[rowOffset + x] = (0xFF shl 24) or
                        ((rSum / div) shl 16) or
                        ((gSum / div) shl 8) or
                        (bSum / div)
                    val outIdx = (x - radius).coerceIn(0, w - 1)
                    val inIdx = (x + radius + 1).coerceIn(0, w - 1)
                    val cOut = pixels[rowOffset + outIdx]
                    val cIn = pixels[rowOffset + inIdx]
                    rSum += ((cIn ushr 16) and 0xFF) - ((cOut ushr 16) and 0xFF)
                    gSum += ((cIn ushr 8) and 0xFF) - ((cOut ushr 8) and 0xFF)
                    bSum += (cIn and 0xFF) - (cOut and 0xFF)
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                for (dy in -radius..radius) {
                    val c = temp[dy.coerceIn(0, h - 1) * w + x]
                    rSum += (c ushr 16) and 0xFF
                    gSum += (c ushr 8) and 0xFF
                    bSum += c and 0xFF
                }
                for (y in 0 until h) {
                    pixels[y * w + x] = (0xFF shl 24) or
                        ((rSum / div) shl 16) or
                        ((gSum / div) shl 8) or
                        (bSum / div)
                    val outIdx = (y - radius).coerceIn(0, h - 1) * w + x
                    val inIdx = (y + radius + 1).coerceIn(0, h - 1) * w + x
                    val cOut = temp[outIdx]
                    val cIn = temp[inIdx]
                    rSum += ((cIn ushr 16) and 0xFF) - ((cOut ushr 16) and 0xFF)
                    gSum += ((cIn ushr 8) and 0xFF) - ((cOut ushr 8) and 0xFF)
                    bSum += (cIn and 0xFF) - (cOut and 0xFF)
                }
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun ensureMaskedLogo(shapeTag: String, isCircle: Boolean): File {
        val file = File(cacheDir, "masked_logo_$shapeTag.png")
        if (!file.exists()) {
            val logo = renderLogoBitmap()
            val masked = WidgetShapeMasker.createMaskedCoverBitmap(
                source = logo,
                targetSizePx = MAX_COVER_PX,
                isCircle = isCircle,
            )
            writePng(masked, file)
            masked.recycle()
            logo.recycle()
        }
        return file
    }

    private fun renderLogoBitmap(): Bitmap {
        val drawable = ContextCompat.getDrawable(context, R.drawable.ic_logo_tile)
        val bitmap = Bitmap.createBitmap(MAX_COVER_PX, MAX_COVER_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable?.setBounds(0, 0, MAX_COVER_PX, MAX_COVER_PX)
        drawable?.draw(canvas)
        return bitmap
    }

    private fun decodeFileBounded(file: File): Bitmap? = runCatching {
        BitmapFactory.decodeFile(file.absolutePath)
    }.getOrNull()

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val scale = maxDim.toFloat() / largest.toFloat()
        val w = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val h = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    private fun writeJpeg(bitmap: Bitmap, file: File) {
        runCatching {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
        }
    }

    private fun writePng(bitmap: Bitmap, file: File) {
        runCatching {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
    }

    private fun pruneOldFiles(keepTrackId: Long) {
        val prefixRaw = "cover_$keepTrackId."
        val prefixMasked = "masked_v2_${keepTrackId}_"
        val prefixBg = "bg_v2_${keepTrackId}_"
        val prefixStrip = "strip_circle_${keepTrackId}_"
        cacheDir.listFiles()?.forEach { file ->
            val name = file.name
            val keep = name.startsWith(prefixRaw) ||
                name.startsWith(prefixMasked) ||
                name.startsWith(prefixBg) ||
                name.startsWith(prefixStrip) ||
                name.startsWith("masked_logo_")
            if (!keep) {
                file.delete()
            }
        }
    }

    private fun pruneAllTrackFiles() {
        cacheDir.listFiles()?.forEach { file ->
            if (!file.name.startsWith("masked_logo_")) {
                file.delete()
            }
        }
    }

    companion object {
        const val MAX_COVER_PX: Int = 256
        const val MAX_RING_PX: Int = 300
        const val MAX_BG_WIDTH_PX: Int = 640
        const val MAX_BG_HEIGHT_PX: Int = 400
        private const val BLUR_SAMPLE_PX: Int = 56
        private const val STANDARD_OVERLAY_ARGB: Int = 0x9E000000.toInt()
        private const val AMOLED_OVERLAY_ARGB: Int = 0xE3000000.toInt()
        private const val BG_BORDER_ARGB: Int = 0x21FFFFFF
        private const val PROGRESS_BAR_CACHE_SIZE: Int = 64
        private const val PROGRESS_RING_CACHE_SIZE: Int = 32
    }

    private data class ProgressBarCacheKey(
        val widthPx: Int,
        val heightPx: Int,
        val progressPercent: Int,
        val trackArgb: Int,
        val fillArgb: Int,
    )

    private data class ProgressRingCacheKey(
        val sizePx: Int,
        val insetTenths: Int,
        val strokeTenths: Int,
        val isCircle: Boolean,
        val progressPercent: Int,
        val trackArgb: Int,
        val fillArgb: Int,
    )
}
