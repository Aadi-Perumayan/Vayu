package com.example.vayu.lyrics.embedded

import android.content.Context
import android.net.Uri
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.lyrics.model.LyricsPayload
import com.example.vayu.lyrics.model.MatchQuality
import com.example.vayu.lyrics.parser.LrcParser
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EmbeddedLyricsReader @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    fun readLyrics(contentUri: Uri, format: AudioFormat): LyricsPayload? = runCatching {
        context.contentResolver.openInputStream(contentUri)?.use { raw ->
            val buffered = BufferedInputStream(raw, BUFFER_SIZE)
            when (format) {
                AudioFormat.FLAC -> EmbeddedLyricsStreamParser.parseFlac(buffered)
                AudioFormat.OGG, AudioFormat.OPUS -> EmbeddedLyricsStreamParser.parseOgg(buffered)
                AudioFormat.MP3, AudioFormat.WAV, AudioFormat.M4A ->
                    EmbeddedLyricsStreamParser.parseId3v2(buffered)
            }
        }
    }.getOrNull()

    private companion object {
        const val BUFFER_SIZE = 16 * 1024
    }
}

internal object EmbeddedLyricsStreamParser {
    private const val FLAC_BLOCK_VORBIS_COMMENT = 4
    private const val MAX_VORBIS_BYTES = 4 * 1024 * 1024
    private const val MAX_ID3_BYTES = 8 * 1024 * 1024
    private const val MAX_OGG_SCAN_BYTES = 512 * 1024

    fun parseFlac(stream: InputStream): LyricsPayload? {
        val header = ByteArray(4)
        if (!readExact(stream, header)) return null

        // Some FLAC files carry a leading ID3v2 tag before fLaC.
        if (header[0] == 'I'.code.toByte() &&
            header[1] == 'D'.code.toByte() &&
            header[2] == '3'.code.toByte()
        ) {
            val restOfId3Header = ByteArray(6)
            if (!readExact(stream, restOfId3Header)) return null
            val fullHeader = header + restOfId3Header
            val tagSize = decodeSyncSafeInt(fullHeader, 6)
            if (tagSize in 1..MAX_ID3_BYTES) {
                val id3Payload = ByteArray(tagSize)
                if (!readExact(stream, id3Payload)) return null
                parseId3Body(
                    majorVersion = fullHeader[3].toInt() and 0xFF,
                    flags = fullHeader[5].toInt() and 0xFF,
                    rawBody = id3Payload,
                )?.let { return it }
            }
            if (!readExact(stream, header)) return null
        }

        if (header[0] != 'f'.code.toByte() ||
            header[1] != 'L'.code.toByte() ||
            header[2] != 'a'.code.toByte() ||
            header[3] != 'C'.code.toByte()
        ) {
            return null
        }

        val blockHeader = ByteArray(4)
        while (readExact(stream, blockHeader)) {
            val first = blockHeader[0].toInt() and 0xFF
            val isLast = (first and 0x80) != 0
            val blockType = first and 0x7F
            val length = ((blockHeader[1].toInt() and 0xFF) shl 16) or
                ((blockHeader[2].toInt() and 0xFF) shl 8) or
                (blockHeader[3].toInt() and 0xFF)

            if (blockType == FLAC_BLOCK_VORBIS_COMMENT) {
                if (length <= 0 || length > MAX_VORBIS_BYTES) return null
                val payload = ByteArray(length)
                if (!readExact(stream, payload)) return null
                return parseVorbisCommentPayload(payload)
            }

            if (isLast) break
            if (length > 0 && !skipExact(stream, length.toLong())) return null
        }
        return null
    }

    fun parseOgg(stream: InputStream): LyricsPayload? {
        val packetBuffer = ByteArrayOutputStream()
        var totalBytesRead = 0
        val pageHeader = ByteArray(27)

        while (totalBytesRead < MAX_OGG_SCAN_BYTES && readExact(stream, pageHeader)) {
            totalBytesRead += 27
            if (pageHeader[0] != 'O'.code.toByte() ||
                pageHeader[1] != 'g'.code.toByte() ||
                pageHeader[2] != 'g'.code.toByte() ||
                pageHeader[3] != 'S'.code.toByte()
            ) {
                break
            }
            val headerType = pageHeader[5].toInt() and 0xFF
            val isContinued = (headerType and 0x01) != 0
            val segmentCount = pageHeader[26].toInt() and 0xFF
            val segmentTable = ByteArray(segmentCount)
            if (!readExact(stream, segmentTable)) break
            totalBytesRead += segmentCount

            if (!isContinued && packetBuffer.size() > 0) {
                checkOggCommentPacket(packetBuffer.toByteArray())?.let { return it }
                packetBuffer.reset()
            }

            for (segLenByte in segmentTable) {
                val segLen = segLenByte.toInt() and 0xFF
                if (segLen > 0) {
                    val segData = ByteArray(segLen)
                    if (!readExact(stream, segData)) return null
                    totalBytesRead += segLen
                    if (packetBuffer.size() + segData.size <= MAX_VORBIS_BYTES) {
                        packetBuffer.write(segData)
                    }
                }
                if (segLen < 255) {
                    checkOggCommentPacket(packetBuffer.toByteArray())?.let { return it }
                    packetBuffer.reset()
                }
            }
        }
        if (packetBuffer.size() > 0) {
            checkOggCommentPacket(packetBuffer.toByteArray())?.let { return it }
        }
        return null
    }

    private fun checkOggCommentPacket(packet: ByteArray): LyricsPayload? {
        // Vorbis comment header: 0x03 + "vorbis"
        if (packet.size > 7 &&
            packet[0] == 0x03.toByte() &&
            packet[1] == 'v'.code.toByte() &&
            packet[2] == 'o'.code.toByte() &&
            packet[3] == 'r'.code.toByte() &&
            packet[4] == 'b'.code.toByte() &&
            packet[5] == 'i'.code.toByte() &&
            packet[6] == 's'.code.toByte()
        ) {
            return parseVorbisCommentPayload(packet.copyOfRange(7, packet.size))
        }
        // Opus comment header: "OpusTags"
        if (packet.size > 8 &&
            packet[0] == 'O'.code.toByte() &&
            packet[1] == 'p'.code.toByte() &&
            packet[2] == 'u'.code.toByte() &&
            packet[3] == 's'.code.toByte() &&
            packet[4] == 'T'.code.toByte() &&
            packet[5] == 'a'.code.toByte() &&
            packet[6] == 'g'.code.toByte() &&
            packet[7] == 's'.code.toByte()
        ) {
            return parseVorbisCommentPayload(packet.copyOfRange(8, packet.size))
        }
        return null
    }

    fun parseVorbisCommentPayload(payload: ByteArray): LyricsPayload? {
        if (payload.size < 8) return null
        val buffer = ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN)

        val vendorLen = buffer.int
        if (vendorLen < 0 || buffer.remaining() < vendorLen + 4) return null
        buffer.position(buffer.position() + vendorLen)

        val commentCount = buffer.int
        if (commentCount < 0 || commentCount > 2048) return null

        var syncedRaw: String? = null
        var lyricsRaw: String? = null
        var unsyncedRaw: String? = null

        for (i in 0 until commentCount) {
            if (buffer.remaining() < 4) break
            val len = buffer.int
            if (len < 0 || buffer.remaining() < len) break
            val bytes = ByteArray(len)
            buffer.get(bytes)
            val entry = bytes.toString(Charsets.UTF_8)
            val eqIdx = entry.indexOf('=')
            if (eqIdx <= 0) continue

            val key = entry.substring(0, eqIdx).trim().uppercase(Locale.US)
            val value = entry.substring(eqIdx + 1).trim()
            if (value.isEmpty()) continue

            when (key) {
                "SYNCEDLYRICS" -> if (syncedRaw == null) syncedRaw = value
                "LYRICS" -> if (lyricsRaw == null) lyricsRaw = value
                "UNSYNCEDLYRICS", "UNSYNCED LYRICS" -> if (unsyncedRaw == null) unsyncedRaw = value
            }
        }

        val bestSynced = listOfNotNull(syncedRaw, lyricsRaw)
            .firstOrNull { LrcParser.isSyncedLrc(it) }
        val bestPlain = listOfNotNull(lyricsRaw, unsyncedRaw, syncedRaw)
            .firstOrNull { it.isNotBlank() }

        return buildPayloadFromRaw(
            syncedRaw = bestSynced,
            plainRaw = bestPlain,
            sourceLabel = "Embedded tag",
        )
    }

    fun parseId3v2(stream: InputStream): LyricsPayload? {
        val header = ByteArray(10)
        if (!readExact(stream, header)) return null
        if (header[0] != 'I'.code.toByte() ||
            header[1] != 'D'.code.toByte() ||
            header[2] != '3'.code.toByte()
        ) {
            return null
        }

        val majorVersion = header[3].toInt() and 0xFF
        val flags = header[5].toInt() and 0xFF
        val tagSize = decodeSyncSafeInt(header, 6)
        if (tagSize <= 0 || tagSize > MAX_ID3_BYTES) return null

        val body = ByteArray(tagSize)
        if (!readExact(stream, body)) return null
        return parseId3Body(majorVersion, flags, body)
    }

    internal fun parseId3Body(majorVersion: Int, flags: Int, rawBody: ByteArray): LyricsPayload? {
        if (majorVersion !in 2..4) return null
        val unsync = (flags and 0x80) != 0
        val body = if (unsync && majorVersion < 4) removeUnsynchronization(rawBody) else rawBody

        var offset = 0
        // Extended header in v2.3 / v2.4
        if (majorVersion >= 3 && (flags and 0x40) != 0 && body.size >= 4) {
            val extSize = if (majorVersion == 4) {
                decodeSyncSafeInt(body, 0)
            } else {
                decodeInt32(body, 0) + 4
            }
            if (extSize in 1..(body.size - offset)) {
                offset += extSize
            }
        }

        var usltText: String? = null
        var syltLrc: String? = null
        var txxxLyrics: String? = null

        while (offset < body.size) {
            if (body[offset] == 0.toByte()) break

            val frameHeaderSize = if (majorVersion == 2) 6 else 10
            if (offset + frameHeaderSize > body.size) break

            val frameId = if (majorVersion == 2) {
                String(body, offset, 3, Charsets.ISO_8859_1)
            } else {
                String(body, offset, 4, Charsets.ISO_8859_1)
            }

            val frameSize = when (majorVersion) {
                2 -> decodeInt24(body, offset + 3)
                3 -> decodeInt32(body, offset + 4)
                else -> decodeSyncSafeInt(body, offset + 4)
            }
            val frameFlags = if (majorVersion >= 3) {
                ((body[offset + 8].toInt() and 0xFF) shl 8) or (body[offset + 9].toInt() and 0xFF)
            } else {
                0
            }

            offset += frameHeaderSize
            if (frameSize <= 0 || offset + frameSize > body.size) break

            var frameBytes = body.copyOfRange(offset, offset + frameSize)
            offset += frameSize

            if (majorVersion == 4 && (frameFlags and 0x0002) != 0) {
                frameBytes = removeUnsynchronization(frameBytes)
            }
            // Skip compressed or encrypted frames (v2.3/v2.4)
            if (majorVersion == 3 && (frameFlags and 0x00C0) != 0) continue
            if (majorVersion == 4 && (frameFlags and 0x000C) != 0) continue

            when (frameId) {
                "SYLT", "SLT" -> if (syltLrc == null) {
                    syltLrc = parseSyltFrame(frameBytes)
                }
                "USLT", "ULT" -> if (usltText == null) {
                    usltText = parseUsltFrame(frameBytes)
                }
                "TXXX" -> if (txxxLyrics == null) {
                    txxxLyrics = parseTxxxLyricsFrame(frameBytes)
                }
            }
        }

        val usltSynced = usltText?.takeIf { LrcParser.isSyncedLrc(it) }
        val txxxSynced = txxxLyrics?.takeIf { LrcParser.isSyncedLrc(it) }
        val bestSynced = syltLrc ?: usltSynced ?: txxxSynced
        val bestPlain = usltText ?: txxxLyrics

        val sourceLabel = when {
            syltLrc != null -> "Embedded ID3 (SYLT)"
            usltText != null -> "Embedded ID3 (USLT)"
            txxxLyrics != null -> "Embedded ID3 (TXXX)"
            else -> "Embedded tag"
        }

        return buildPayloadFromRaw(
            syncedRaw = bestSynced,
            plainRaw = bestPlain,
            sourceLabel = sourceLabel,
        )
    }

    private fun parseUsltFrame(data: ByteArray): String? {
        if (data.size < 5) return null
        val encoding = data[0].toInt() and 0xFF
        // Bytes 1..3 are ISO-639-2 language code
        val descEnd = findNullTerminator(data, start = 4, encoding = encoding)
        val textStart = if (descEnd >= 0) descEnd + terminatorLength(encoding) else 4
        if (textStart >= data.size) return null
        return decodeId3Text(data, textStart, data.size, encoding)
            .trim()
            .takeIf { it.isNotEmpty() }
    }

    private fun parseTxxxLyricsFrame(data: ByteArray): String? {
        if (data.size < 2) return null
        val encoding = data[0].toInt() and 0xFF
        val descEnd = findNullTerminator(data, start = 1, encoding = encoding)
        if (descEnd < 0) return null
        val desc = decodeId3Text(data, 1, descEnd, encoding).trim().uppercase(Locale.US)
        if (desc != "LYRICS" && desc != "UNSYNCEDLYRICS" && desc != "SYNCEDLYRICS") return null
        val textStart = descEnd + terminatorLength(encoding)
        if (textStart >= data.size) return null
        return decodeId3Text(data, textStart, data.size, encoding)
            .trim()
            .takeIf { it.isNotEmpty() }
    }

    private fun parseSyltFrame(data: ByteArray): String? {
        if (data.size < 7) return null
        val encoding = data[0].toInt() and 0xFF
        // Bytes 1..3: language, byte 4: timestamp format (2 = ms), byte 5: content type
        val timestampFormat = data[4].toInt() and 0xFF
        if (timestampFormat != 2) return null

        val descEnd = findNullTerminator(data, start = 6, encoding = encoding)
        var pos = if (descEnd >= 0) descEnd + terminatorLength(encoding) else 6
        val termLen = terminatorLength(encoding)

        val lrcLines = mutableListOf<String>()
        while (pos < data.size) {
            val textEnd = findNullTerminator(data, start = pos, encoding = encoding)
            if (textEnd < 0 || textEnd + termLen + 4 > data.size) break
            val segment = decodeId3Text(data, pos, textEnd, encoding)
                .replace("\r", "")
                .replace("\n", " ")
                .trim()
            val tsOffset = textEnd + termLen
            val timeMs = ((data[tsOffset].toLong() and 0xFF) shl 24) or
                ((data[tsOffset + 1].toLong() and 0xFF) shl 16) or
                ((data[tsOffset + 2].toLong() and 0xFF) shl 8) or
                (data[tsOffset + 3].toLong() and 0xFF)
            pos = tsOffset + 4

            if (segment.isNotEmpty()) {
                val totalSeconds = timeMs / 1000L
                val minutes = totalSeconds / 60L
                val seconds = totalSeconds % 60L
                val centis = (timeMs % 1000L) / 10L
                lrcLines += String.format(Locale.US, "[%02d:%02d.%02d]%s", minutes, seconds, centis, segment)
            }
        }
        return lrcLines.takeIf { it.isNotEmpty() }?.joinToString("\n")
    }

    private fun buildPayloadFromRaw(
        syncedRaw: String?,
        plainRaw: String?,
        sourceLabel: String,
    ): LyricsPayload? {
        val cleanedSynced = syncedRaw?.trim()?.takeIf { it.isNotEmpty() }
        val cleanedPlain = plainRaw?.trim()?.takeIf { it.isNotEmpty() }

        if (cleanedSynced == null && cleanedPlain == null) return null

        val derivedPlain = if (cleanedSynced != null) {
            LrcParser.parse(cleanedSynced).plainText.ifBlank { cleanedPlain }
        } else {
            cleanedPlain
        }

        return LyricsPayload(
            plainText = derivedPlain,
            syncedLrc = cleanedSynced,
            sourceId = EmbeddedLyricsProvider.PROVIDER_ID,
            sourceLabel = sourceLabel,
            matchQuality = MatchQuality.EXACT,
        )
    }

    private fun decodeId3Text(data: ByteArray, start: Int, end: Int, encoding: Int): String {
        if (start >= end) return ""
        val slice = data.copyOfRange(start, end)
        val charset: Charset = when (encoding) {
            0 -> Charsets.ISO_8859_1
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            3 -> Charsets.UTF_8
            else -> Charsets.UTF_8
        }
        return String(slice, charset).trimEnd('\u0000')
    }

    private fun terminatorLength(encoding: Int): Int =
        if (encoding == 1 || encoding == 2) 2 else 1

    private fun findNullTerminator(data: ByteArray, start: Int, encoding: Int): Int {
        return if (encoding == 1 || encoding == 2) {
            var i = start
            while (i + 1 < data.size) {
                if (data[i] == 0.toByte() && data[i + 1] == 0.toByte()) return i
                i += 2
            }
            -1
        } else {
            var i = start
            while (i < data.size) {
                if (data[i] == 0.toByte()) return i
                i++
            }
            -1
        }
    }

    private fun removeUnsynchronization(bytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(bytes.size)
        var i = 0
        while (i < bytes.size) {
            out.write(bytes[i].toInt())
            if (bytes[i] == 0xFF.toByte() && i + 1 < bytes.size && bytes[i + 1] == 0x00.toByte()) {
                i += 2
            } else {
                i++
            }
        }
        return out.toByteArray()
    }

    private fun decodeSyncSafeInt(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0x7F) shl 21) or
            ((data[offset + 1].toInt() and 0x7F) shl 14) or
            ((data[offset + 2].toInt() and 0x7F) shl 7) or
            (data[offset + 3].toInt() and 0x7F)

    private fun decodeInt32(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 24) or
            ((data[offset + 1].toInt() and 0xFF) shl 16) or
            ((data[offset + 2].toInt() and 0xFF) shl 8) or
            (data[offset + 3].toInt() and 0xFF)

    private fun decodeInt24(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 16) or
            ((data[offset + 1].toInt() and 0xFF) shl 8) or
            (data[offset + 2].toInt() and 0xFF)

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
