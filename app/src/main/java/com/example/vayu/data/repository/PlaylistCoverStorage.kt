package com.example.vayu.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.roundToInt

@Singleton
class PlaylistCoverStorage @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val coversDir: File
        get() = File(context.filesDir, COVERS_DIR_NAME)

    suspend fun loadOrientedBitmap(uri: Uri, maxDimensionPx: Int = MAX_PREVIEW_DIM_PX): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@runCatching null

                val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight)
                var sampleSize = 1
                while (maxSide / (sampleSize * 2) >= maxDimensionPx) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@runCatching null

                val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL

                val rotated = applyExifOrientation(rawBitmap, orientation)
                if (rotated !== rawBitmap) {
                    rawBitmap.recycle()
                }
                rotated
            }.getOrNull()
        }

    suspend fun saveCroppedCover(playlistId: Long, croppedSquareBitmap: Bitmap): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = coversDir
                if (!dir.exists()) {
                    dir.mkdirs()
                }

                val targetDim = TARGET_COVER_SIZE_PX
                val scaled = if (croppedSquareBitmap.width != targetDim || croppedSquareBitmap.height != targetDim) {
                    Bitmap.createScaledBitmap(croppedSquareBitmap, targetDim, targetDim, true)
                } else {
                    croppedSquareBitmap
                }

                val file = File(dir, "playlist_${playlistId}_${System.currentTimeMillis()}.jpg")
                FileOutputStream(file).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                }
                if (scaled !== croppedSquareBitmap) {
                    scaled.recycle()
                }
                file.absolutePath
            }.getOrNull()
        }

    suspend fun deleteCoverFile(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext
        runCatching {
            val file = File(path)
            val baseCanonical = coversDir.canonicalFile
            val targetCanonical = file.canonicalFile
            if (targetCanonical.path.startsWith(baseCanonical.path) && targetCanonical.exists()) {
                targetCanonical.delete()
            }
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.preScale(-1f, 1f)
                matrix.postRotate(270f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.preScale(-1f, 1f)
                matrix.postRotate(90f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    companion object {
        private const val COVERS_DIR_NAME = "playlist_covers"
        private const val MAX_PREVIEW_DIM_PX = 1280
        private const val TARGET_COVER_SIZE_PX = 512
        private const val JPEG_QUALITY = 88

        fun cropSquareBitmap(
            source: Bitmap,
            viewportSizePx: Float,
            scale: Float,
            offsetX: Float,
            offsetY: Float,
        ): Bitmap {
            if (viewportSizePx <= 0f) return source
            val w = source.width.toFloat()
            val h = source.height.toFloat()
            // Image is displayed with ContentScale-like cover fit inside viewportSizePx x viewportSizePx
            val baseScale = max(viewportSizePx / w, viewportSizePx / h)
            val effectiveScale = baseScale * scale

            val centerXOnView = viewportSizePx / 2f + offsetX
            val centerYOnView = viewportSizePx / 2f + offsetY

            val cropLeft = ((0f - centerXOnView) / effectiveScale + w / 2f)
                .coerceIn(0f, w - 1f)
            val cropTop = ((0f - centerYOnView) / effectiveScale + h / 2f)
                .coerceIn(0f, h - 1f)
            val cropSize = (viewportSizePx / effectiveScale)
                .coerceAtLeast(1f)

            val maxAvailable = minOf(w - cropLeft, h - cropTop)
            val finalSize = minOf(cropSize, maxAvailable).roundToInt().coerceAtLeast(1)
            val leftInt = cropLeft.roundToInt().coerceIn(0, (source.width - finalSize).coerceAtLeast(0))
            val topInt = cropTop.roundToInt().coerceIn(0, (source.height - finalSize).coerceAtLeast(0))

            return Bitmap.createBitmap(source, leftInt, topInt, finalSize, finalSize)
        }
    }
}
