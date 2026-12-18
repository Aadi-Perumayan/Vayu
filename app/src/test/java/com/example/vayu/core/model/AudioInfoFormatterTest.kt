package com.example.vayu.core.model

import com.example.vayu.playback.FlacStreamInfoParser
import com.example.vayu.playback.WavHeaderParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class AudioInfoFormatterTest {

    @Test
    fun formatBadge_formatsKnownLosslessBitDepthAndSampleRate() {
        val info = TechnicalAudioInfo(
            codec = "FLAC",
            container = "FLAC",
            bitDepth = 24,
            sampleRateHz = 96_000,
            channels = 2,
        )
        assertEquals("FLAC · 24-bit / 96 kHz", AudioInfoFormatter.formatBadge(AudioFormat.FLAC, info))
    }

    @Test
    fun formatBadge_formatsFractionalAndUnusualSampleRates() {
        val cdInfo = TechnicalAudioInfo(codec = "FLAC", bitDepth = 16, sampleRateHz = 44_100)
        val rate88 = TechnicalAudioInfo(codec = "FLAC", bitDepth = 24, sampleRateHz = 88_200)
        val rate176 = TechnicalAudioInfo(codec = "FLAC", bitDepth = 24, sampleRateHz = 176_400)
        val rate192 = TechnicalAudioInfo(codec = "FLAC", bitDepth = 24, sampleRateHz = 192_000)
        val rate22 = TechnicalAudioInfo(codec = "MP3", bitDepth = null, sampleRateHz = 22_050)

        assertEquals("FLAC · 16-bit / 44.1 kHz", AudioInfoFormatter.formatBadge(AudioFormat.FLAC, cdInfo))
        assertEquals("FLAC · 24-bit / 88.2 kHz", AudioInfoFormatter.formatBadge(AudioFormat.FLAC, rate88))
        assertEquals("FLAC · 24-bit / 176.4 kHz", AudioInfoFormatter.formatBadge(AudioFormat.FLAC, rate176))
        assertEquals("FLAC · 24-bit / 192 kHz", AudioInfoFormatter.formatBadge(AudioFormat.FLAC, rate192))
        assertEquals("MP3 · 22.05 kHz", AudioInfoFormatter.formatBadge(AudioFormat.MP3, rate22))
    }

    @Test
    fun formatBadge_omitsUnknownValuesWithoutGuessing() {
        assertEquals("FLAC", AudioInfoFormatter.formatBadge(AudioFormat.FLAC, null))
        assertEquals("M4A", AudioInfoFormatter.formatBadge(AudioFormat.M4A, TechnicalAudioInfo()))
        assertEquals(
            "Opus · 48 kHz",
            AudioInfoFormatter.formatBadge(
                AudioFormat.OPUS,
                TechnicalAudioInfo(codec = "Opus", bitDepth = null, sampleRateHz = 48_000),
            ),
        )
        assertEquals(
            "PCM · 16-bit",
            AudioInfoFormatter.formatBadge(
                AudioFormat.WAV,
                TechnicalAudioInfo(codec = "PCM", bitDepth = 16, sampleRateHz = null),
            ),
        )
    }

    @Test
    fun isVerifiablyLossless_requiresKnownLosslessCodecAndValues() {
        assertTrue(
            AudioInfoFormatter.isVerifiablyLossless(
                TechnicalAudioInfo(codec = "FLAC", bitDepth = 16, sampleRateHz = 44_100),
            ),
        )
        assertTrue(
            AudioInfoFormatter.isVerifiablyLossless(
                TechnicalAudioInfo(codec = "ALAC", bitDepth = 24, sampleRateHz = 96_000),
            ),
        )
        assertTrue(
            AudioInfoFormatter.isVerifiablyLossless(
                TechnicalAudioInfo(codec = "PCM", bitDepth = 16, sampleRateHz = 44_100),
            ),
        )
        assertFalse(
            AudioInfoFormatter.isVerifiablyLossless(
                TechnicalAudioInfo(codec = "FLAC", bitDepth = null, sampleRateHz = 44_100),
            ),
        )
        assertFalse(
            AudioInfoFormatter.isVerifiablyLossless(
                TechnicalAudioInfo(codec = "MP3", bitDepth = 16, sampleRateHz = 44_100),
            ),
        )
        assertFalse(AudioInfoFormatter.isVerifiablyLossless(null))
    }

    @Test
    fun formatSheetFields_handlesMonoMissingAndLossyFallbacks() {
        assertEquals("Mono (1 ch)", AudioInfoFormatter.formatChannels(1))
        assertEquals("Stereo (2 ch)", AudioInfoFormatter.formatChannels(2))
        assertEquals("6 channels", AudioInfoFormatter.formatChannels(6))
        assertEquals("Unknown", AudioInfoFormatter.formatChannels(null))
        assertEquals("Unknown", AudioInfoFormatter.formatChannels(0))

        assertEquals("Not applicable (lossy)", AudioInfoFormatter.formatBitDepth(null, "MP3"))
        assertEquals("Unknown", AudioInfoFormatter.formatBitDepth(null, "FLAC"))
        assertEquals("24-bit", AudioInfoFormatter.formatBitDepth(24, "FLAC"))

        assertEquals("320 kbps", AudioInfoFormatter.formatBitrate(320_000))
        assertEquals("Unknown", AudioInfoFormatter.formatBitrate(null))
        assertEquals("Unknown", AudioInfoFormatter.formatSampleRate(null))
        assertEquals("Unknown", AudioInfoFormatter.formatCodecForSheet(AudioFormat.M4A, null))
    }

    @Test
    fun flacStreamInfoParser_readsSampleRateChannelsAndBitDepth() {
        val stream = buildFlacStreamInfo(sampleRate = 96_000, channels = 2, bitDepth = 24)
        val parsed = FlacStreamInfoParser.parse(stream)

        assertNotNull(parsed)
        assertEquals("FLAC", parsed?.codec)
        assertEquals(96_000, parsed?.sampleRateHz)
        assertEquals(2, parsed?.channels)
        assertEquals(24, parsed?.bitDepth)
    }

    @Test
    fun flacStreamInfoParser_readsMono88200Hz16Bit() {
        val stream = buildFlacStreamInfo(sampleRate = 88_200, channels = 1, bitDepth = 16)
        val parsed = FlacStreamInfoParser.parse(stream)

        assertNotNull(parsed)
        assertEquals(88_200, parsed?.sampleRateHz)
        assertEquals(1, parsed?.channels)
        assertEquals(16, parsed?.bitDepth)
    }

    @Test
    fun wavHeaderParser_readsPcmFormatChunk() {
        val stream = buildWavHeader(sampleRate = 192_000, channels = 2, bitDepth = 24)
        val parsed = WavHeaderParser.parse(stream)

        assertNotNull(parsed)
        assertEquals("PCM", parsed?.codec)
        assertEquals(192_000, parsed?.sampleRateHz)
        assertEquals(2, parsed?.channels)
        assertEquals(24, parsed?.bitDepth)
        assertEquals(192_000 * 2 * 3 * 8, parsed?.bitrateBps)
    }

    @Test
    fun isHiRes_matchesLosslessBitDepthAndSampleRateRules() {
        assertFalse(AudioInfoFormatter.isHiRes(AudioFormat.FLAC, null, null))
        assertFalse(AudioInfoFormatter.isHiRes(AudioFormat.WAV, null, null))
        assertFalse(AudioInfoFormatter.isHiRes(AudioFormat.FLAC, 16, 44_100))
        assertFalse(AudioInfoFormatter.isHiRes(AudioFormat.WAV, 16, 48_000))
        assertTrue(AudioInfoFormatter.isHiRes(AudioFormat.FLAC, 24, 48_000))
        assertTrue(AudioInfoFormatter.isHiRes(AudioFormat.FLAC, 16, 96_000))
        assertTrue(AudioInfoFormatter.isHiRes(AudioFormat.WAV, 24, null))
        assertTrue(AudioInfoFormatter.isHiRes(AudioFormat.FLAC, null, 88_200))
        assertFalse(AudioInfoFormatter.isHiRes(AudioFormat.MP3, 24, 96_000))
        assertFalse(AudioInfoFormatter.isHiRes(AudioFormat.MP3, 16, 44_100))
        assertFalse(AudioInfoFormatter.isHiRes(AudioFormat.M4A, 24, 96_000))
        assertFalse(AudioInfoFormatter.isHiRes(AudioFormat.OGG, 24, 96_000))
        assertFalse(AudioInfoFormatter.isHiRes(AudioFormat.OPUS, 24, 96_000))
    }

    @Test
    fun headerParsers_returnNullOnTruncatedOrInvalidInput() {
        assertNull(FlacStreamInfoParser.parse(ByteArrayInputStream(byteArrayOf(1, 2, 3))))
        assertNull(WavHeaderParser.parse(ByteArrayInputStream("NOTAWAV".toByteArray())))
    }

    private fun buildFlacStreamInfo(sampleRate: Int, channels: Int, bitDepth: Int): ByteArrayInputStream {
        val payload = ByteArray(34)
        val chMinus1 = channels - 1
        val bpsMinus1 = bitDepth - 1
        payload[10] = ((sampleRate ushr 12) and 0xFF).toByte()
        payload[11] = ((sampleRate ushr 4) and 0xFF).toByte()
        payload[12] = (((sampleRate and 0x0F) shl 4) or ((chMinus1 and 0x07) shl 1) or ((bpsMinus1 ushr 4) and 0x01)).toByte()
        payload[13] = ((bpsMinus1 and 0x0F) shl 4).toByte()

        val out = ByteArrayOutputStream().apply {
            write("fLaC".toByteArray(Charsets.US_ASCII))
            write(0x80) // STREAMINFO, last block
            write(0x00)
            write(0x00)
            write(34)
            write(payload)
        }.toByteArray()
        return ByteArrayInputStream(out)
    }

    private fun buildWavHeader(sampleRate: Int, channels: Int, bitDepth: Int): ByteArrayInputStream {
        val blockAlign = channels * (bitDepth / 8)
        val byteRate = sampleRate * blockAlign
        val fmt = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(1) // PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitDepth.toShort())
        }.array()

        val out = ByteArrayOutputStream().apply {
            write("RIFF".toByteArray(Charsets.US_ASCII))
            write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(36).array())
            write("WAVE".toByteArray(Charsets.US_ASCII))
            write("fmt ".toByteArray(Charsets.US_ASCII))
            write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(16).array())
            write(fmt)
        }.toByteArray()
        return ByteArrayInputStream(out)
    }
}
