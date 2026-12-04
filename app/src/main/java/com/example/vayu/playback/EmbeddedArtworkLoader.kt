package com.example.vayu.playback

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.vayu.core.model.AudioFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.BufferedInputStream
import java.io.EOFException
import java.io.InputStream
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

@Singleton
class EmbeddedArtworkLoader @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    fun extractArtBytes(contentUri: Uri, format: AudioFormat): ByteArray? {
        if (format == AudioFormat.FLAC) {
            readFlacPictureBlock(contentUri)?.let { return it }
        }
        return readWithMediaMetadataRetriever(contentUri)
    }

    fun loadBitmap(
        albumArtUri: Uri?,
        trackContentUri: Uri?,
        format: AudioFormat,
        maxDimensionPx: Int = DEFAULT_MAX_DIMENSION,
    ): Bitmap? {
        if (albumArtUri != null) {
            val fromAlbumUri = runCatching {
                context.contentResolver.openInputStream(albumArtUri)?.use { stream ->
                    decodeSampledBitmap(stream.readBytes(), maxDimensionPx)
                }
            }.getOrNull()
            if (fromAlbumUri != null) return fromAlbumUri
        }

        if (trackContentUri != null) {
            val bytes = extractArtBytes(trackContentUri, format) ?: return null
            return decodeSampledBitmap(bytes, maxDimensionPx)
        }
        return null
    }

    fun decodeSampledBitmap(data: ByteArray, maxDimensionPx: Int = DEFAULT_MAX_DIMENSION): Bitmap? {
        if (data.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimensionPx)
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(data, 0, data.size, options)
    }

    private fun readFlacPictureBlock(contentUri: Uri): ByteArray? = runCatching {
        context.contentResolver.openInputStream(contentUri)?.use { raw ->
            FlacPictureParser.parse(BufferedInputStream(raw, BUFFER_SIZE))
        }
    }.getOrNull()

    private fun readWithMediaMetadataRetriever(contentUri: Uri): ByteArray? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, contentUri)
            retriever.embeddedPicture
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = max(width, height)
        while (largest / inSampleSize > maxDim) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private companion object {
        const val BUFFER_SIZE = 16 * 1024
        const val DEFAULT_MAX_DIMENSION = 1024
    }
}

internal object FlacPictureParser {
    private const val BLOCK_TYPE_PICTURE = 6
    private const val PICTURE_TYPE_COVER_FRONT = 3
    private const val MAX_PICTURE_BLOCK_BYTES = 12 * 1024 * 1024

    fun parse(stream: InputStream): ByteArray? {
        val magic = ByteArray(4)
        if (!readExact(stream, magic)) return null
        if (magic[0] != 'f'.code.toByte() ||
            magic[1] != 'L'.code.toByte() ||
            magic[2] != 'a'.code.toByte() ||
            magic[3] != 'C'.code.toByte()
        ) {
            return null
        }

        var fallbackPicture: ByteArray? = null
        val header = ByteArray(4)
        while (readExact(stream, header)) {
            val first = header[0].toInt() and 0xFF
            val isLast = (first and 0x80) != 0
            val blockType = first and 0x7F
            val length = ((header[1].toInt() and 0xFF) shl 16) or
                ((header[2].toInt() and 0xFF) shl 8) or
                (header[3].toInt() and 0xFF)

            if (blockType == BLOCK_TYPE_PICTURE && length in 32..MAX_PICTURE_BLOCK_BYTES) {
                val payload = ByteArray(length)
                if (!readExact(stream, payload)) return fallbackPicture
                val decoded = parsePicturePayload(payload)
                if (decoded != null) {
                    if (decoded.first == PICTURE_TYPE_COVER_FRONT) {
                        return decoded.second
                    }
                    if (fallbackPicture == null) {
                        fallbackPicture = decoded.second
                    }
                }
            } else if (length > 0 && !skipExact(stream, length.toLong())) {
                return fallbackPicture
            }

            if (isLast) break
        }
        return fallbackPicture
    }

    private fun parsePicturePayload(payload: ByteArray): Pair<Int, ByteArray>? {
        val buffer = ByteBuffer.wrap(payload)
        if (buffer.remaining() < 32) return null

        val pictureType = buffer.int
        val mimeLen = buffer.int
        if (mimeLen < 0 || buffer.remaining() < mimeLen + 4) return null
        buffer.position(buffer.position() + mimeLen)

        val descLen = buffer.int
        if (descLen < 0 || buffer.remaining() < descLen + 20) return null
        buffer.position(buffer.position() + descLen)

        // width, height, colorDepth, indexedColors (4 ints = 16 bytes)
        buffer.position(buffer.position() + 16)

        val dataLen = buffer.int
        if (dataLen <= 0 || buffer.remaining() < dataLen) return null
        val imageBytes = ByteArray(dataLen)
        buffer.get(imageBytes)
        return pictureType to imageBytes
    }

    private fun readExact(stream: InputStream, target: ByteArray): Boolean {
        var offset = 0
        while (offset < target.size) {
            val read = stream.read(target, offset, target.size - offset)
            if (read == -1) return false
            offset += read
        }
        return true
    }

    private fun skipExact(stream: InputStream, bytesToSkip: Long): Boolean {
        var remaining = bytesToSkip
        while (remaining > 0L) {
            val skipped = stream.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
            } else {
                val single = try {
                    stream.read()
                } catch (_: EOFException) {
                    -1
                }
                if (single == -1) return false
                remaining -= 1L
            }
        }
        return true
    }
}
