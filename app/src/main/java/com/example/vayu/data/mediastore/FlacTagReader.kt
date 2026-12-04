package com.example.vayu.data.mediastore

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.vayu.core.model.AudioFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.BufferedInputStream
import java.io.EOFException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton

data class ParsedAudioTags(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val albumArtist: String? = null,
    val genre: String? = null,
    val trackNumber: Int? = null,
)

@Singleton
class FlacTagReader @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    fun readTags(contentUri: Uri, format: AudioFormat): ParsedAudioTags? =
        when (format) {
            AudioFormat.FLAC -> readFlacVorbisComments(contentUri)
                ?: readWithMediaMetadataRetriever(contentUri)
            else -> readWithMediaMetadataRetriever(contentUri)
        }

    internal fun readFlacVorbisComments(contentUri: Uri): ParsedAudioTags? {
        return runCatching {
            context.contentResolver.openInputStream(contentUri)?.use { rawStream ->
                parseFlacStream(BufferedInputStream(rawStream, BUFFER_SIZE))
            }
        }.getOrNull()
    }

    internal fun parseFlacStream(stream: InputStream): ParsedAudioTags? =
        FlacVorbisParser.parse(stream)

    private fun readWithMediaMetadataRetriever(contentUri: Uri): ParsedAudioTags? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, contentUri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim()?.takeIf { it.isNotEmpty() }
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.trim()?.takeIf { it.isNotEmpty() }
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.trim()?.takeIf { it.isNotEmpty() }
            val albumArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)?.trim()?.takeIf { it.isNotEmpty() }
            val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.trim()?.takeIf { it.isNotEmpty() }
            val trackRaw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)?.trim()
            val trackNumber = trackRaw?.let { FlacVorbisParser.parseTrackNumber(it) }

            if (title == null && artist == null && album == null && albumArtist == null && genre == null && trackNumber == null) {
                null
            } else {
                ParsedAudioTags(
                    title = title,
                    artist = artist,
                    album = album,
                    albumArtist = albumArtist,
                    genre = genre,
                    trackNumber = trackNumber,
                )
            }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private companion object {
        const val BUFFER_SIZE = 8 * 1024
    }
}

internal object FlacVorbisParser {
    private const val BLOCK_TYPE_VORBIS_COMMENT = 4
    private const val MAX_VORBIS_COMMENT_BYTES = 4 * 1024 * 1024
    private const val MAX_COMMENT_COUNT = 2048

    fun parse(stream: InputStream): ParsedAudioTags? {
        val magic = ByteArray(4)
        if (!readExact(stream, magic)) return null
        if (magic[0] != 'f'.code.toByte() ||
            magic[1] != 'L'.code.toByte() ||
            magic[2] != 'a' .code.toByte() ||
            magic[3] != 'C'.code.toByte()
        ) {
            return null
        }

        val header = ByteArray(4)
        while (readExact(stream, header)) {
            val first = header[0].toInt() and 0xFF
            val isLast = (first and 0x80) != 0
            val blockType = first and 0x7F
            val length = ((header[1].toInt() and 0xFF) shl 16) or
                ((header[2].toInt() and 0xFF) shl 8) or
                (header[3].toInt() and 0xFF)

            if (blockType == BLOCK_TYPE_VORBIS_COMMENT) {
                if (length <= 0 || length > MAX_VORBIS_COMMENT_BYTES) return null
                val payload = ByteArray(length)
                if (!readExact(stream, payload)) return null
                return parseVorbisCommentPayload(payload)
            }

            if (isLast) break
            if (length > 0 && !skipExact(stream, length.toLong())) {
                return null
            }
        }
        return null
    }

    fun parseVorbisCommentPayload(payload: ByteArray): ParsedAudioTags? {
        if (payload.size < 8) return null
        val buffer = ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN)

        val vendorLen = buffer.int
        if (vendorLen < 0 || buffer.remaining() < vendorLen + 4) return null
        buffer.position(buffer.position() + vendorLen)

        val commentCount = buffer.int
        if (commentCount < 0 || commentCount > MAX_COMMENT_COUNT) return null

        var title: String? = null
        val artists = mutableListOf<String>()
        var album: String? = null
        var albumArtist: String? = null
        var genre: String? = null
        var trackNumber: Int? = null

        for (i in 0 until commentCount) {
            if (buffer.remaining() < 4) break
            val commentLen = buffer.int
            if (commentLen < 0 || buffer.remaining() < commentLen) break

            val rawBytes = ByteArray(commentLen)
            buffer.get(rawBytes)
            val comment = rawBytes.toString(Charsets.UTF_8)
            val eqIdx = comment.indexOf('=')
            if (eqIdx <= 0) continue

            val key = comment.substring(0, eqIdx).trim().uppercase()
            val value = comment.substring(eqIdx + 1).trim()
            if (value.isEmpty()) continue

            when (key) {
                "TITLE" -> if (title == null) title = value
                "ARTIST" -> if (value !in artists) artists += value
                "ALBUM" -> if (album == null) album = value
                "ALBUMARTIST", "ALBUM ARTIST" -> if (albumArtist == null) albumArtist = value
                "GENRE" -> if (genre == null) genre = value
                "TRACKNUMBER" -> if (trackNumber == null) {
                    trackNumber = parseTrackNumber(value)
                }
            }
        }

        val combinedArtist = artists.takeIf { it.isNotEmpty() }?.joinToString(", ")
        return if (
            title == null &&
            combinedArtist == null &&
            album == null &&
            albumArtist == null &&
            genre == null &&
            trackNumber == null
        ) {
            null
        } else {
            ParsedAudioTags(
                title = title,
                artist = combinedArtist,
                album = album,
                albumArtist = albumArtist,
                genre = genre,
                trackNumber = trackNumber,
            )
        }
    }

    fun parseTrackNumber(raw: String): Int? {
        val part = raw.substringBefore('/').trim()
        return part.toIntOrNull()?.takeIf { it > 0 }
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
