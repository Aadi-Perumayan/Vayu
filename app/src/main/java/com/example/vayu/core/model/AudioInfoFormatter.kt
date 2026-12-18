package com.example.vayu.core.model

import java.util.Locale

object AudioInfoFormatter {
    private val VERIFIABLY_LOSSLESS_CODECS = setOf("FLAC", "PCM", "ALAC")
    private val LOSSY_CODECS = setOf("MP3", "AAC", "VORBIS", "OPUS")
    const val HI_RES_MIN_SAMPLE_RATE_HZ = 48_000
    const val STANDARD_BIT_DEPTH = 16

    fun isLosslessFormat(format: AudioFormat): Boolean =
        format == AudioFormat.FLAC || format == AudioFormat.WAV

    /**
     * Pure hi-res check: true only for lossless formats with bitDepth > 16 OR sampleRateHz > 48000.
     * Lossy formats never count as hi-res.
     */
    fun isHiRes(format: AudioFormat, bitDepth: Int?, sampleRateHz: Int?): Boolean {
        if (!isLosslessFormat(format)) return false
        val hasHighBitDepth = (bitDepth ?: 0) > STANDARD_BIT_DEPTH
        val hasHighSampleRate = (sampleRateHz ?: 0) > HI_RES_MIN_SAMPLE_RATE_HZ
        return hasHighBitDepth || hasHighSampleRate
    }

    fun formatTrackRowBadge(format: AudioFormat, bitDepth: Int?): String {
        val isLossless = isLosslessFormat(format)
        return if (isLossless && bitDepth != null && bitDepth > 0) {
            "${format.label} $bitDepth-bit"
        } else {
            format.label
        }
    }

    fun formatBadge(format: AudioFormat, info: TechnicalAudioInfo?): String {
        val codecLabel = info?.codec?.takeIf { it.isNotBlank() } ?: format.label
        val bitDepthStr = info?.bitDepth?.takeIf { it > 0 }?.let { "$it-bit" }
        val sampleRateStr = info?.sampleRateHz?.takeIf { it > 0 }?.let(::formatSampleRate)

        return when {
            bitDepthStr != null && sampleRateStr != null -> "$codecLabel · $bitDepthStr / $sampleRateStr"
            sampleRateStr != null -> "$codecLabel · $sampleRateStr"
            bitDepthStr != null -> "$codecLabel · $bitDepthStr"
            else -> codecLabel
        }
    }

    fun isVerifiablyLossless(info: TechnicalAudioInfo?): Boolean {
        if (info == null) return false
        val codec = info.codec?.trim()?.uppercase(Locale.US) ?: return false
        return codec in VERIFIABLY_LOSSLESS_CODECS &&
            (info.bitDepth ?: 0) > 0 &&
            (info.sampleRateHz ?: 0) > 0
    }

    fun isKnownLossyCodec(codec: String?): Boolean {
        val upper = codec?.trim()?.uppercase(Locale.US) ?: return false
        return upper in LOSSY_CODECS
    }

    fun formatCodecForSheet(format: AudioFormat, info: TechnicalAudioInfo?): String {
        val codec = info?.codec?.takeIf { it.isNotBlank() } ?: return formatFallbackCodec(format)
        return if (isVerifiablyLossless(info)) {
            "$codec (Lossless)"
        } else {
            codec
        }
    }

    fun formatContainer(format: AudioFormat, info: TechnicalAudioInfo?): String {
        return info?.container?.takeIf { it.isNotBlank() } ?: when (format) {
            AudioFormat.FLAC -> "FLAC"
            AudioFormat.MP3 -> "MP3"
            AudioFormat.M4A -> "M4A / MP4"
            AudioFormat.OGG -> "OGG"
            AudioFormat.OPUS -> "OGG / Opus"
            AudioFormat.WAV -> "WAV (RIFF)"
        }
    }

    fun formatBitDepth(bitDepth: Int?, codec: String?): String {
        if (bitDepth != null && bitDepth > 0) return "$bitDepth-bit"
        return if (isKnownLossyCodec(codec)) "Not applicable (lossy)" else "Unknown"
    }

    fun formatSampleRate(sampleRateHz: Int?): String {
        if (sampleRateHz == null || sampleRateHz <= 0) return "Unknown"
        if (sampleRateHz < 1000) return "$sampleRateHz Hz"

        val wholeKhz = sampleRateHz / 1000
        val remainderHz = sampleRateHz % 1000
        return when {
            remainderHz == 0 -> "$wholeKhz kHz"
            remainderHz % 100 == 0 -> "$wholeKhz.${remainderHz / 100} kHz"
            remainderHz % 10 == 0 -> String.format(Locale.US, "%d.%02d kHz", wholeKhz, remainderHz / 10)
            else -> {
                val formatted = String.format(Locale.US, "%.3f", sampleRateHz / 1000.0)
                    .trimEnd('0')
                    .trimEnd('.')
                "$formatted kHz"
            }
        }
    }

    fun formatChannels(channels: Int?): String = when {
        channels == null || channels <= 0 -> "Unknown"
        channels == 1 -> "Mono (1 ch)"
        channels == 2 -> "Stereo (2 ch)"
        else -> "$channels channels"
    }

    fun formatBitrate(bitrateBps: Int?): String {
        if (bitrateBps == null || bitrateBps <= 0) return "Unknown"
        return if (bitrateBps < 1000) {
            "$bitrateBps bps"
        } else {
            "${(bitrateBps + 500) / 1000} kbps"
        }
    }

    private fun formatFallbackCodec(format: AudioFormat): String = when (format) {
        AudioFormat.FLAC -> "FLAC"
        AudioFormat.MP3 -> "MP3"
        AudioFormat.M4A -> "Unknown" // M4A could be AAC or ALAC; never guess
        AudioFormat.OGG -> "Vorbis"
        AudioFormat.OPUS -> "Opus"
        AudioFormat.WAV -> "PCM"
    }
}
