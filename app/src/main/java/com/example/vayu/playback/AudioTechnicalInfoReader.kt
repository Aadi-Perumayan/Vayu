package com.example.vayu.playback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat as AndroidAudioFormat
import android.media.AudioManager
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.util.UnstableApi
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.TechnicalAudioInfo
import com.example.vayu.core.model.Track
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton

data class PlayerTrackFormatHint(
    val mediaId: String? = null,
    val sampleMimeType: String? = null,
    val codecs: String? = null,
    val sampleRateHz: Int? = null,
    val channelCount: Int? = null,
    val bitrateBps: Int? = null,
    val pcmEncoding: Int? = null,
)

data class ScannedAudioInfo(
    val sampleRateHz: Int? = null,
    val bitDepth: Int? = null,
    val bitrateBps: Int? = null,
)

@Singleton
class AudioTechnicalInfoReader @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val cache = LruCache<String, TechnicalAudioInfo>(64)

    /**
     * Lightweight audio info scan for library backfill:
     * 1. MediaMetadataRetriever first (sample rate, bits per sample, bitrate).
     * 2. For FLAC, fall back to the 42-byte STREAMINFO block if bit depth or sample rate is missing.
     * 3. For WAV, fall back to the fmt chunk if fields are missing.
     * 4. Lossy formats (MP3, M4A/AAC, OGG, OPUS) always leave bitDepth null.
     */
    fun scanAudioInfo(contentUri: String, format: AudioFormat): ScannedAudioInfo {
        val uri = runCatching { Uri.parse(contentUri) }.getOrNull() ?: return ScannedAudioInfo()
        val retrieverInfo = readWithMediaMetadataRetriever(uri)
        var sampleRateHz = retrieverInfo?.sampleRateHz
        var bitDepth = retrieverInfo?.bitDepth
        var bitrateBps = retrieverInfo?.bitrateBps

        when (format) {
            AudioFormat.FLAC -> {
                if (bitDepth == null || sampleRateHz == null) {
                    val flacInfo = readFlacStreamInfo(uri)
                    if (bitDepth == null) bitDepth = flacInfo?.bitDepth
                    if (sampleRateHz == null) sampleRateHz = flacInfo?.sampleRateHz
                }
            }
            AudioFormat.WAV -> {
                if (bitDepth == null || sampleRateHz == null || bitrateBps == null) {
                    val wavInfo = readWavHeaderInfo(uri)
                    if (bitDepth == null) bitDepth = wavInfo?.bitDepth
                    if (sampleRateHz == null) sampleRateHz = wavInfo?.sampleRateHz
                    if (bitrateBps == null) bitrateBps = wavInfo?.bitrateBps
                }
            }
            AudioFormat.MP3, AudioFormat.M4A, AudioFormat.OGG, AudioFormat.OPUS -> {
                bitDepth = null
            }
        }

        return ScannedAudioInfo(
            sampleRateHz = sampleRateHz,
            bitDepth = bitDepth,
            bitrateBps = bitrateBps,
        )
    }

    suspend fun readForTrack(
        track: Track,
        playerHint: PlayerTrackFormatHint? = null,
        includeOutputRoute: Boolean = false,
    ): TechnicalAudioInfo = withContext(Dispatchers.IO) {
        val cacheKey = "${track.mediaStoreId}_${track.dateModifiedSec}_${track.contentUri}"
        val cached = cache.get(cacheKey)
        val baseInfo = cached ?: extractTechnicalInfo(track, playerHint).also { info ->
            cache.put(cacheKey, info)
        }

        val merged = mergeWithPlayerHint(baseInfo, playerHint, track.format)
        if (merged != cached && cached != null) {
            cache.put(cacheKey, merged)
        }

        if (includeOutputRoute) {
            merged.copy(outputRouteLabel = readOutputRouteLabel())
        } else {
            merged
        }
    }

    fun readOutputRouteLabel(): String? = runCatching {
        val audioManager = context.getSystemService(AudioManager::class.java) ?: return null
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val devices = audioManager.getAudioDevicesForAttributes(attrs)
        val primary = devices.firstOrNull()
            ?: audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull()
            ?: return null
        when (primary.type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
            AudioDeviceInfo.TYPE_BLE_BROADCAST,
            -> "Bluetooth"

            AudioDeviceInfo.TYPE_USB_DEVICE,
            AudioDeviceInfo.TYPE_USB_ACCESSORY,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_LINE_DIGITAL,
            AudioDeviceInfo.TYPE_LINE_ANALOG,
            AudioDeviceInfo.TYPE_AUX_LINE,
            -> "Wired / USB"

            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE,
            -> "Phone speaker"

            AudioDeviceInfo.TYPE_HDMI,
            AudioDeviceInfo.TYPE_HDMI_ARC,
            AudioDeviceInfo.TYPE_HDMI_EARC,
            -> "HDMI"

            else -> null
        }
    }.getOrNull()

    private fun extractTechnicalInfo(
        track: Track,
        playerHint: PlayerTrackFormatHint?,
    ): TechnicalAudioInfo {
        val uri = runCatching { Uri.parse(track.contentUri) }.getOrNull()
        val headerInfo = if (uri != null) {
            when (track.format) {
                AudioFormat.FLAC -> readFlacStreamInfo(uri)
                AudioFormat.WAV -> readWavHeaderInfo(uri)
                else -> null
            }
        } else {
            null
        }

        val extractorInfo = if (uri != null) readWithMediaExtractor(uri) else null
        val retrieverInfo = if (uri != null && needsRetrieverFallback(headerInfo, extractorInfo)) {
            readWithMediaMetadataRetriever(uri)
        } else {
            null
        }

        val rawMime = extractorInfo?.mimeType
            ?: playerHint?.sampleMimeType
            ?: retrieverInfo?.mimeType
            ?: track.mimeType.takeIf { it.isNotBlank() }

        val codec = resolveCodecName(
            format = track.format,
            mimeType = rawMime,
            codecs = playerHint?.codecs,
            wavCodecOverride = headerInfo?.codec,
        )
        val container = resolveContainerName(track.format, rawMime)

        val bitDepth = headerInfo?.bitDepth
            ?: extractorInfo?.bitDepth
            ?: pcmEncodingToBitDepth(playerHint?.pcmEncoding)
            ?: retrieverInfo?.bitDepth

        val sampleRateHz = headerInfo?.sampleRateHz
            ?: extractorInfo?.sampleRateHz
            ?: playerHint?.sampleRateHz?.takeIf { it > 0 }
            ?: retrieverInfo?.sampleRateHz

        val channels = headerInfo?.channels
            ?: extractorInfo?.channels
            ?: playerHint?.channelCount?.takeIf { it > 0 }

        val bitrateBps = headerInfo?.bitrateBps
            ?: extractorInfo?.bitrateBps
            ?: playerHint?.bitrateBps?.takeIf { it > 0 }
            ?: retrieverInfo?.bitrateBps

        return TechnicalAudioInfo(
            codec = codec,
            container = container,
            bitDepth = bitDepth,
            sampleRateHz = sampleRateHz,
            channels = channels,
            bitrateBps = bitrateBps,
        )
    }

    private fun mergeWithPlayerHint(
        base: TechnicalAudioInfo,
        hint: PlayerTrackFormatHint?,
        format: AudioFormat,
    ): TechnicalAudioInfo {
        if (hint == null) return base
        val hintCodec = resolveCodecName(format, hint.sampleMimeType, hint.codecs, null)
        return base.copy(
            codec = base.codec ?: hintCodec,
            bitDepth = base.bitDepth ?: pcmEncodingToBitDepth(hint.pcmEncoding),
            sampleRateHz = base.sampleRateHz ?: hint.sampleRateHz?.takeIf { it > 0 },
            channels = base.channels ?: hint.channelCount?.takeIf { it > 0 },
            bitrateBps = base.bitrateBps ?: hint.bitrateBps?.takeIf { it > 0 },
        )
    }

    private fun needsRetrieverFallback(
        header: HeaderAudioInfo?,
        extractor: ExtractorAudioInfo?,
    ): Boolean {
        if (extractor == null) return true
        return extractor.sampleRateHz == null ||
            extractor.bitrateBps == null ||
            (header?.bitDepth == null && extractor.bitDepth == null)
    }

    private fun readFlacStreamInfo(uri: Uri): HeaderAudioInfo? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            FlacStreamInfoParser.parse(BufferedInputStream(stream, 4096))
        }
    }.getOrNull()

    private fun readWavHeaderInfo(uri: Uri): HeaderAudioInfo? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            WavHeaderParser.parse(BufferedInputStream(stream, 4096))
        }
    }.getOrNull()

    private fun readWithMediaExtractor(uri: Uri): ExtractorAudioInfo? {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (!mime.startsWith("audio/")) continue

                val sampleRate = format.getIntOrNull(MediaFormat.KEY_SAMPLE_RATE)?.takeIf { it > 0 }
                val channels = format.getIntOrNull(MediaFormat.KEY_CHANNEL_COUNT)?.takeIf { it > 0 }
                val bitrate = format.getIntOrNull(MediaFormat.KEY_BIT_RATE)?.takeIf { it > 0 }
                val pcmEncoding = format.getIntOrNull(MediaFormat.KEY_PCM_ENCODING)
                val bitDepth = audioFormatEncodingToBitDepth(pcmEncoding)

                return ExtractorAudioInfo(
                    mimeType = mime,
                    sampleRateHz = sampleRate,
                    channels = channels,
                    bitrateBps = bitrate,
                    bitDepth = bitDepth,
                )
            }
            null
        } catch (_: Exception) {
            null
        } finally {
            runCatching { extractor.release() }
        }
    }

    private fun readWithMediaMetadataRetriever(uri: Uri): RetrieverAudioInfo? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val mime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                ?.trim()?.takeIf { it.isNotEmpty() }
            val sampleRate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                ?.trim()?.toIntOrNull()?.takeIf { it > 0 }
            val bitsPerSample = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITS_PER_SAMPLE)
                ?.trim()?.toIntOrNull()?.takeIf { it > 0 }
            val bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.trim()?.toIntOrNull()?.takeIf { it > 0 }

            RetrieverAudioInfo(
                mimeType = mime,
                sampleRateHz = sampleRate,
                bitDepth = bitsPerSample,
                bitrateBps = bitrate,
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun resolveCodecName(
        format: AudioFormat,
        mimeType: String?,
        codecs: String?,
        wavCodecOverride: String?,
    ): String? {
        if (!wavCodecOverride.isNullOrBlank()) return wavCodecOverride
        val mime = mimeType?.lowercase().orEmpty()
        val codecStr = codecs?.lowercase().orEmpty()

        return when {
            mime == "audio/flac" || mime == "audio/x-flac" || codecStr.contains("flac") -> "FLAC"
            mime == "audio/alac" || codecStr.contains("alac") -> "ALAC"
            mime == "audio/opus" || codecStr.contains("opus") -> "Opus"
            mime == "audio/vorbis" || codecStr.contains("vorbis") -> "Vorbis"
            mime == "audio/mpeg" || mime == "audio/mp3" -> "MP3"
            mime == "audio/mp4a-latm" || mime == "audio/aac" || codecStr.contains("mp4a") -> "AAC"
            mime == "audio/raw" -> "PCM"
            else -> when (format) {
                AudioFormat.FLAC -> "FLAC"
                AudioFormat.MP3 -> "MP3"
                AudioFormat.OPUS -> "Opus"
                AudioFormat.OGG -> "Vorbis"
                AudioFormat.WAV -> "PCM"
                AudioFormat.M4A -> null // Cannot verify AAC vs ALAC without container/extractor mime
            }
        }
    }

    private fun resolveContainerName(format: AudioFormat, mimeType: String?): String = when (format) {
        AudioFormat.FLAC -> "FLAC"
        AudioFormat.MP3 -> "MP3"
        AudioFormat.M4A -> "M4A / MP4"
        AudioFormat.OGG -> if (mimeType?.contains("opus") == true) "OGG / Opus" else "OGG"
        AudioFormat.OPUS -> "OGG / Opus"
        AudioFormat.WAV -> "WAV (RIFF)"
    }

    private fun audioFormatEncodingToBitDepth(encoding: Int?): Int? = when (encoding) {
        AndroidAudioFormat.ENCODING_PCM_8BIT -> 8
        AndroidAudioFormat.ENCODING_PCM_16BIT -> 16
        AndroidAudioFormat.ENCODING_PCM_24BIT_PACKED -> 24
        AndroidAudioFormat.ENCODING_PCM_32BIT -> 32
        AndroidAudioFormat.ENCODING_PCM_FLOAT -> 32
        else -> null
    }

    @OptIn(UnstableApi::class)
    private fun pcmEncodingToBitDepth(encoding: Int?): Int? = when (encoding) {
        C.ENCODING_PCM_8BIT -> 8
        C.ENCODING_PCM_16BIT -> 16
        C.ENCODING_PCM_24BIT, C.ENCODING_PCM_24BIT_BIG_ENDIAN -> 24
        C.ENCODING_PCM_32BIT, C.ENCODING_PCM_32BIT_BIG_ENDIAN -> 32
        C.ENCODING_PCM_FLOAT -> 32
        else -> null
    }

    private fun MediaFormat.getIntOrNull(key: String): Int? =
        if (containsKey(key)) runCatching { getInteger(key) }.getOrNull() else null

    private data class ExtractorAudioInfo(
        val mimeType: String?,
        val sampleRateHz: Int?,
        val channels: Int?,
        val bitrateBps: Int?,
        val bitDepth: Int?,
    )

    private data class RetrieverAudioInfo(
        val mimeType: String?,
        val sampleRateHz: Int?,
        val bitDepth: Int?,
        val bitrateBps: Int?,
    )
}

internal data class HeaderAudioInfo(
    val codec: String? = null,
    val sampleRateHz: Int? = null,
    val channels: Int? = null,
    val bitDepth: Int? = null,
    val bitrateBps: Int? = null,
)

internal object FlacStreamInfoParser {
    private const val BLOCK_TYPE_STREAMINFO = 0
    private const val STREAMINFO_SIZE = 34

    fun parse(stream: InputStream): HeaderAudioInfo? {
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
        if (!readExact(stream, header)) return null
        val blockType = header[0].toInt() and 0x7F
        val length = ((header[1].toInt() and 0xFF) shl 16) or
            ((header[2].toInt() and 0xFF) shl 8) or
            (header[3].toInt() and 0xFF)

        if (blockType != BLOCK_TYPE_STREAMINFO || length < STREAMINFO_SIZE) {
            return null
        }

        val payload = ByteArray(STREAMINFO_SIZE)
        if (!readExact(stream, payload)) return null

        val b10 = payload[10].toInt() and 0xFF
        val b11 = payload[11].toInt() and 0xFF
        val b12 = payload[12].toInt() and 0xFF
        val b13 = payload[13].toInt() and 0xFF

        val sampleRate = (b10 shl 12) or (b11 shl 4) or (b12 ushr 4)
        val channels = ((b12 and 0x0E) ushr 1) + 1
        val bitsPerSample = (((b12 and 0x01) shl 4) or ((b13 and 0xF0) ushr 4)) + 1

        return HeaderAudioInfo(
            codec = "FLAC",
            sampleRateHz = sampleRate.takeIf { it > 0 },
            channels = channels.takeIf { it in 1..8 },
            bitDepth = bitsPerSample.takeIf { it in 4..32 },
        )
    }
}

internal object WavHeaderParser {
    private const val MAX_CHUNKS = 64

    fun parse(stream: InputStream): HeaderAudioInfo? {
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

            if (id == "fmt " && size >= 16L) {
                val readSize = size.coerceAtMost(40L).toInt()
                val fmt = ByteArray(readSize)
                if (!readExact(stream, fmt)) return null
                val buf = ByteBuffer.wrap(fmt).order(ByteOrder.LITTLE_ENDIAN)
                val audioFormat = buf.short.toInt() and 0xFFFF
                val channels = buf.short.toInt() and 0xFFFF
                val sampleRate = buf.int
                val byteRate = buf.int
                buf.short // blockAlign
                val bitsPerSample = buf.short.toInt() and 0xFFFF

                val isExtensible = audioFormat == 0xFFFE && readSize >= 40
                val effectiveBitDepth = if (isExtensible) {
                    val validBits = ByteBuffer.wrap(fmt, 18, 2)
                        .order(ByteOrder.LITTLE_ENDIAN)
                        .short.toInt() and 0xFFFF
                    if (validBits in 4..32) validBits else bitsPerSample
                } else {
                    bitsPerSample
                }

                val isPcm = audioFormat == 1 || audioFormat == 3 || isExtensible
                val bitrateBps = if (byteRate > 0 && byteRate <= Int.MAX_VALUE / 8) {
                    byteRate * 8
                } else {
                    null
                }

                return HeaderAudioInfo(
                    codec = if (isPcm) "PCM" else null,
                    sampleRateHz = sampleRate.takeIf { it > 0 },
                    channels = channels.takeIf { it > 0 },
                    bitDepth = effectiveBitDepth.takeIf { isPcm && it in 4..64 },
                    bitrateBps = bitrateBps,
                )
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
            if (stream.read() == -1) return false
            remaining -= 1L
        }
    }
    return true
}
