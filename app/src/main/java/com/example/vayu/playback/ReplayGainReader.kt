package com.example.vayu.playback

import android.content.Context
import android.net.Uri
import android.util.LruCache
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.ReplayGainParser
import com.example.vayu.core.model.ReplayGainTags
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReplayGainReader @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val cache = LruCache<String, ReplayGainTags>(64)

    suspend fun readForUri(uri: Uri, format: AudioFormat): ReplayGainTags = withContext(Dispatchers.IO) {
        val key = "${format.name}_$uri"
        cache.get(key)?.let { return@withContext it }

        val parsed = runCatching {
            context.contentResolver.openInputStream(uri)?.use { raw ->
                val stream = BufferedInputStream(raw, 8 * 1024)
                when (format) {
                    AudioFormat.FLAC -> FlacReplayGainParser.parse(stream)
                    AudioFormat.OGG, AudioFormat.OPUS -> OggReplayGainParser.parse(stream)
                    AudioFormat.MP3 -> Id3ReplayGainParser.parse(stream)
                    AudioFormat.WAV -> WavId3ReplayGainParser.parse(stream)
                    AudioFormat.M4A -> null
                }
            }
        }.getOrNull() ?: ReplayGainTags()

        cache.put(key, parsed)
        parsed
    }
}

internal object VorbisReplayGainParser {
    private const val MAX_COMMENT_COUNT = 2048

    fun parsePayload(payload: ByteArray): ReplayGainTags? {
        if (payload.size < 8) return null
        val buffer = ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN)

        val vendorLen = buffer.int
        if (vendorLen < 0 || buffer.remaining() < vendorLen + 4) return null
        buffer.position(buffer.position() + vendorLen)

        val commentCount = buffer.int
        if (commentCount < 0 || commentCount > MAX_COMMENT_COUNT) return null

        var trackGain: Float? = null
        var trackPeak: Float? = null
        var albumGain: Float? = null
        var albumPeak: Float? = null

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
                "REPLAYGAIN_TRACK_GAIN" -> if (trackGain == null) trackGain = ReplayGainParser.parseGainDb(value)
                "REPLAYGAIN_TRACK_PEAK" -> if (trackPeak == null) trackPeak = ReplayGainParser.parsePeak(value)
                "REPLAYGAIN_ALBUM_GAIN" -> if (albumGain == null) albumGain = ReplayGainParser.parseGainDb(value)
                "REPLAYGAIN_ALBUM_PEAK" -> if (albumPeak == null) albumPeak = ReplayGainParser.parsePeak(value)
            }
        }

        return if (trackGain == null && trackPeak == null && albumGain == null && albumPeak == null) {
            null
        } else {
            ReplayGainTags(
                trackGainDb = trackGain,
                trackPeak = trackPeak,
                albumGainDb = albumGain,
                albumPeak = albumPeak,
            )
        }
    }
}

internal object FlacReplayGainParser {
    private const val BLOCK_TYPE_VORBIS_COMMENT = 4
    private const val MAX_BLOCK_BYTES = 4 * 1024 * 1024

    fun parse(stream: InputStream): ReplayGainTags? {
        val magic = ByteArray(4)
        if (!readExact(stream, magic)) return null
        if (magic[0] != 'f'.code.toByte() ||
            magic[1] != 'L'.code.toByte() ||
            magic[2] != 'a'.code.toByte() ||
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
                if (length <= 0 || length > MAX_BLOCK_BYTES) return null
                val payload = ByteArray(length)
                if (!readExact(stream, payload)) return null
                return VorbisReplayGainParser.parsePayload(payload)
            }

            if (isLast) break
            if (length > 0 && !skipExact(stream, length.toLong())) return null
        }
        return null
    }
}

internal object OggReplayGainParser {
    private const val MAX_PACKETS = 4
    private const val MAX_PACKET_BYTES = 512 * 1024
    private const val MAX_PAGES = 64

    fun parse(stream: InputStream): ReplayGainTags? {
        val packetBuffer = ByteArrayOutputStream()
        var packetIndex = 0
        var opusHeaderGainApplied = false

        for (page in 0 until MAX_PAGES) {
            val header = ByteArray(27)
            if (!readExact(stream, header)) break
            if (header[0] != 'O'.code.toByte() ||
                header[1] != 'g'.code.toByte() ||
                header[2] != 'g'.code.toByte() ||
                header[3] != 'S'.code.toByte()
            ) {
                break
            }

            val numSegments = header[26].toInt() and 0xFF
            val segmentTable = ByteArray(numSegments)
            if (numSegments > 0 && !readExact(stream, segmentTable)) break

            for (segLenUnsigned in segmentTable) {
                val segLen = segLenUnsigned.toInt() and 0xFF
                if (segLen > 0) {
                    if (packetBuffer.size() + segLen > MAX_PACKET_BYTES) {
                        return if (opusHeaderGainApplied) ReplayGainTags(opusHeaderGainApplied = true) else null
                    }
                    val chunk = ByteArray(segLen)
                    if (!readExact(stream, chunk)) return null
                    packetBuffer.write(chunk)
                }

                if (segLen < 255) {
                    val packet = packetBuffer.toByteArray()
                    packetBuffer.reset()

                    if (packetIndex == 0 && isOpusHeadWithOutputGain(packet)) {
                        opusHeaderGainApplied = true
                    } else if (packetIndex == 1) {
                        val tags = parseCommentPacket(packet)
                        return when {
                            opusHeaderGainApplied && tags != null -> tags.copy(opusHeaderGainApplied = true)
                            opusHeaderGainApplied -> ReplayGainTags(opusHeaderGainApplied = true)
                            else -> tags
                        }
                    }

                    packetIndex++
                    if (packetIndex >= MAX_PACKETS) {
                        return if (opusHeaderGainApplied) ReplayGainTags(opusHeaderGainApplied = true) else null
                    }
                }
            }
        }

        return if (opusHeaderGainApplied) ReplayGainTags(opusHeaderGainApplied = true) else null
    }

    internal fun isOpusHeadWithOutputGain(packet: ByteArray): Boolean {
        if (packet.size < 19) return false
        if (!matchesAscii(packet, 0, "OpusHead")) return false
        val outputGain = ((packet[16].toInt() and 0xFF) or ((packet[17].toInt() and 0xFF) shl 8)).toShort()
        return outputGain != 0.toShort()
    }

    private fun parseCommentPacket(packet: ByteArray): ReplayGainTags? {
        return when {
            packet.size > 8 && matchesAscii(packet, 0, "OpusTags") -> {
                VorbisReplayGainParser.parsePayload(packet.copyOfRange(8, packet.size))
            }

            packet.size > 7 && packet[0] == 0x03.toByte() && matchesAscii(packet, 1, "vorbis") -> {
                VorbisReplayGainParser.parsePayload(packet.copyOfRange(7, packet.size))
            }

            else -> null
        }
    }

    private fun matchesAscii(bytes: ByteArray, offset: Int, text: String): Boolean {
        if (offset + text.length > bytes.size) return false
        for (i in text.indices) {
            if (bytes[offset + i] != text[i].code.toByte()) return false
        }
        return true
    }
}

internal object Id3ReplayGainParser {
    private const val MAX_TAG_BYTES = 4 * 1024 * 1024
    private const val MAX_FRAME_BYTES = 256 * 1024

    fun parse(stream: InputStream): ReplayGainTags? {
        val header = ByteArray(10)
        if (!readExact(stream, header)) return null
        if (header[0] != 'I'.code.toByte() ||
            header[1] != 'D'.code.toByte() ||
            header[2] != '3'.code.toByte()
        ) {
            return null
        }

        val majorVersion = header[3].toInt() and 0xFF
        if (majorVersion !in 2..4) return null
        val flags = header[5].toInt() and 0xFF
        val unsyncAll = (flags and 0x80) != 0
        val hasExtendedHeader = majorVersion >= 3 && (flags and 0x40) != 0

        val tagSize = readSynchsafeInt(header, 6)
        if (tagSize <= 0) return null
        val boundedTagSize = tagSize.coerceAtMost(MAX_TAG_BYTES)

        var bytesRead = 0
        if (hasExtendedHeader && boundedTagSize >= 4) {
            val extHeader = ByteArray(4)
            if (!readExact(stream, extHeader)) return null
            bytesRead += 4
            val extSize = if (majorVersion == 4) {
                (readSynchsafeInt(extHeader, 0) - 4).coerceAtLeast(0)
            } else {
                ByteBuffer.wrap(extHeader).order(ByteOrder.BIG_ENDIAN).int.coerceAtLeast(0)
            }
            if (extSize > 0 && bytesRead + extSize <= boundedTagSize) {
                if (!skipExact(stream, extSize.toLong())) return null
                bytesRead += extSize
            }
        }

        var trackGain: Float? = null
        var trackPeak: Float? = null
        var albumGain: Float? = null
        var albumPeak: Float? = null

        val frameHeaderSize = if (majorVersion == 2) 6 else 10
        val frameHeader = ByteArray(frameHeaderSize)

        while (bytesRead + frameHeaderSize <= boundedTagSize) {
            if (!readExact(stream, frameHeader)) break
            bytesRead += frameHeaderSize

            // Padding reached
            if (frameHeader[0] == 0.toByte()) break

            val frameId = if (majorVersion == 2) {
                String(frameHeader, 0, 3, Charsets.US_ASCII)
            } else {
                String(frameHeader, 0, 4, Charsets.US_ASCII)
            }

            val frameSize = when (majorVersion) {
                2 -> ((frameHeader[3].toInt() and 0xFF) shl 16) or
                    ((frameHeader[4].toInt() and 0xFF) shl 8) or
                    (frameHeader[5].toInt() and 0xFF)

                4 -> readSynchsafeInt(frameHeader, 4)
                else -> ByteBuffer.wrap(frameHeader, 4, 4).order(ByteOrder.BIG_ENDIAN).int
            }

            if (frameSize <= 0 || bytesRead + frameSize > boundedTagSize) break

            val isTxxx = (majorVersion == 2 && frameId == "TXX") ||
                (majorVersion >= 3 && frameId == "TXXX")

            if (!isTxxx || frameSize > MAX_FRAME_BYTES) {
                if (!skipExact(stream, frameSize.toLong())) break
                bytesRead += frameSize
                continue
            }

            val frameFlagsLow = if (majorVersion >= 3) frameHeader[9].toInt() and 0xFF else 0
            val frameUnsync = unsyncAll || (majorVersion == 4 && (frameFlagsLow and 0x02) != 0)
            val hasDataLengthIndicator = majorVersion == 4 && (frameFlagsLow and 0x01) != 0

            val rawPayload = ByteArray(frameSize)
            if (!readExact(stream, rawPayload)) break
            bytesRead += frameSize

            val offset = if (hasDataLengthIndicator && rawPayload.size >= 4) 4 else 0
            val sliced = if (offset > 0) rawPayload.copyOfRange(offset, rawPayload.size) else rawPayload
            val payload = if (frameUnsync) deunsynchronize(sliced) else sliced

            val (desc, value) = decodeTxxxFrame(payload) ?: continue
            when (desc.trim().uppercase()) {
                "REPLAYGAIN_TRACK_GAIN" -> if (trackGain == null) trackGain = ReplayGainParser.parseGainDb(value)
                "REPLAYGAIN_TRACK_PEAK" -> if (trackPeak == null) trackPeak = ReplayGainParser.parsePeak(value)
                "REPLAYGAIN_ALBUM_GAIN" -> if (albumGain == null) albumGain = ReplayGainParser.parseGainDb(value)
                "REPLAYGAIN_ALBUM_PEAK" -> if (albumPeak == null) albumPeak = ReplayGainParser.parsePeak(value)
            }
        }

        return if (trackGain == null && trackPeak == null && albumGain == null && albumPeak == null) {
            null
        } else {
            ReplayGainTags(
                trackGainDb = trackGain,
                trackPeak = trackPeak,
                albumGainDb = albumGain,
                albumPeak = albumPeak,
            )
        }
    }

    internal fun decodeTxxxFrame(payload: ByteArray): Pair<String, String>? {
        if (payload.size < 2) return null
        val encodingByte = payload[0].toInt() and 0xFF
        val data = payload.copyOfRange(1, payload.size)

        return when (encodingByte) {
            0 -> splitSingleByteNull(data, Charsets.ISO_8859_1)
            3 -> splitSingleByteNull(data, Charsets.UTF_8)
            1 -> splitUtf16WithBom(data)
            2 -> splitDoubleByteNull(data, Charsets.UTF_16BE)
            else -> null
        }
    }

    private fun splitUtf16WithBom(data: ByteArray): Pair<String, String>? {
        var nullIndex = -1
        var i = 0
        while (i + 1 < data.size) {
            if (data[i] == 0.toByte() && data[i + 1] == 0.toByte()) {
                nullIndex = i
                break
            }
            i += 2
        }
        if (nullIndex < 0) return null

        val descCharset = detectUtf16BomCharset(data, 0, nullIndex) ?: Charsets.UTF_16LE
        val desc = decodeUtf16Trimmed(data, 0, nullIndex, descCharset)

        val valueStart = nullIndex + 2
        if (valueStart >= data.size) return desc to ""

        var valueEnd = data.size
        var j = valueStart
        while (j + 1 < data.size) {
            if (data[j] == 0.toByte() && data[j + 1] == 0.toByte()) {
                valueEnd = j
                break
            }
            j += 2
        }
        val valueCharset = detectUtf16BomCharset(data, valueStart, valueEnd - valueStart) ?: descCharset
        val value = decodeUtf16Trimmed(data, valueStart, valueEnd - valueStart, valueCharset)
        return desc to value
    }

    private fun detectUtf16BomCharset(bytes: ByteArray, offset: Int, length: Int): Charset? {
        if (length < 2) return null
        val b0 = bytes[offset].toInt() and 0xFF
        val b1 = bytes[offset + 1].toInt() and 0xFF
        return when {
            b0 == 0xFE && b1 == 0xFF -> Charsets.UTF_16BE
            b0 == 0xFF && b1 == 0xFE -> Charsets.UTF_16LE
            else -> null
        }
    }

    private fun decodeUtf16Trimmed(bytes: ByteArray, offset: Int, length: Int, charset: Charset): String {
        if (length <= 0) return ""
        val hasBom = detectUtf16BomCharset(bytes, offset, length) != null
        val start = if (hasBom) offset + 2 else offset
        val len = if (hasBom) (length - 2).coerceAtLeast(0) else length
        return if (len <= 0) "" else String(bytes, start, len, charset)
    }

    private fun splitSingleByteNull(data: ByteArray, charset: Charset): Pair<String, String>? {
        val nullIndex = data.indexOf(0.toByte())
        if (nullIndex < 0) return null
        val desc = String(data, 0, nullIndex, charset)
        val valueBytes = data.copyOfRange(nullIndex + 1, data.size)
        val valueEnd = valueBytes.indexOf(0.toByte()).let { if (it >= 0) it else valueBytes.size }
        val value = String(valueBytes, 0, valueEnd, charset)
        return desc to value
    }

    private fun splitDoubleByteNull(data: ByteArray, charset: Charset): Pair<String, String>? {
        var nullIndex = -1
        var i = 0
        while (i + 1 < data.size) {
            if (data[i] == 0.toByte() && data[i + 1] == 0.toByte()) {
                nullIndex = i
                break
            }
            i += 2
        }
        if (nullIndex < 0) return null
        val desc = String(data, 0, nullIndex, charset)
        val valueStart = nullIndex + 2
        if (valueStart >= data.size) return desc to ""

        var valueEnd = data.size
        var j = valueStart
        while (j + 1 < data.size) {
            if (data[j] == 0.toByte() && data[j + 1] == 0.toByte()) {
                valueEnd = j
                break
            }
            j += 2
        }
        val value = String(data, valueStart, valueEnd - valueStart, charset)
        return desc to value
    }

    private fun readSynchsafeInt(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)
    }

    private fun deunsynchronize(data: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(data.size)
        var i = 0
        while (i < data.size) {
            out.write(data[i].toInt())
            if (data[i] == 0xFF.toByte() && i + 1 < data.size && data[i + 1] == 0x00.toByte()) {
                i += 2
            } else {
                i += 1
            }
        }
        return out.toByteArray()
    }
}

internal object WavId3ReplayGainParser {
    private const val MAX_CHUNKS = 64

    fun parse(stream: InputStream): ReplayGainTags? {
        val riffHeader = ByteArray(12)
        if (!readExact(stream, riffHeader)) return null
        if (riffHeader[0] != 'R'.code.toByte() ||
            riffHeader[1] != 'I'.code.toByte() ||
            riffHeader[2] != 'F'.code.toByte() ||
            riffHeader[3] != 'F'.code.toByte() ||
            riffHeader[8] != 'W'.code.toByte() ||
            riffHeader[9] != 'A'.code.toByte() ||
            riffHeader[10] != 'V'.code.toByte() ||
            riffHeader[11] != 'E'.code.toByte()
        ) {
            return null
        }

        val chunkHeader = ByteArray(8)
        for (i in 0 until MAX_CHUNKS) {
            if (!readExact(stream, chunkHeader)) break
            val id = String(chunkHeader, 0, 4, Charsets.US_ASCII)
            val size = ByteBuffer.wrap(chunkHeader, 4, 4)
                .order(ByteOrder.LITTLE_ENDIAN)
                .int
                .toLong() and 0xFFFFFFFFL

            if (id.equals("id3 ", ignoreCase = true)) {
                return Id3ReplayGainParser.parse(stream)
            }

            val paddedSize = size + (size and 1L)
            if (paddedSize > 0L && !skipExact(stream, paddedSize)) break
        }
        return null
    }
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
