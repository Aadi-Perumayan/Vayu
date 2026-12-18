package com.example.vayu.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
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
        val maskedFile = File(cacheDir, "masked_${trackId}_$shapeTag.png")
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
        val drawable = ContextCompat.getDrawable(context, R.drawable.ic_widget_logo)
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
        val prefixMasked = "masked_${keepTrackId}_"
        cacheDir.listFiles()?.forEach { file ->
            val name = file.name
            val keep = name.startsWith(prefixRaw) ||
                name.startsWith(prefixMasked) ||
                name.startsWith("masked_logo_")
            if (!keep) {
                file.delete()
            }
        }
    }

    companion object {
        const val MAX_COVER_PX: Int = 256
    }
}
