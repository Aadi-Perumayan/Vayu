package com.example.vayu.playback

import com.example.vayu.core.model.ReplayGainCalculator
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.ReplayGainParser
import com.example.vayu.core.model.ReplayGainTags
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

class ReplayGainTest {

    @Test
    fun parseGainAndPeak_handlesStandardCommaOddSpacingAndR128() {
        assertEquals(-6.42f, ReplayGainParser.parseGainDb("-6.42 dB")!!, 0.001f)
        assertEquals(2.10f, ReplayGainParser.parseGainDb("+2.10   DB")!!, 0.001f)
        assertEquals(-4.5f, ReplayGainParser.parseGainDb("  -4,50dB  ")!!, 0.001f)
        assertEquals(0f, ReplayGainParser.parseGainDb(" 0 ")!!, 0.001f)

        // Opus R128_TRACK_GAIN (Q7.8 relative to -23 LUFS -> +5.0 dB for -18 LUFS)
        assertEquals(0.0f, ReplayGainParser.parseR128GainDb("-1280")!!, 0.001f)
        assertEquals(-5.0f, ReplayGainParser.parseR128GainDb(" -2560 ")!!, 0.001f)
        assertEquals(6.0f, ReplayGainParser.parseR128GainDb("+256")!!, 0.001f)
        assertNull(ReplayGainParser.parseR128GainDb("not_an_int"))

        assertNull(ReplayGainParser.parseGainDb(null))
        assertNull(ReplayGainParser.parseGainDb(""))
        assertNull(ReplayGainParser.parseGainDb("abc dB"))
        assertNull(ReplayGainParser.parseGainDb("NaN"))
        assertNull(ReplayGainParser.parseGainDb("-120 dB"))

        assertEquals(0.988123f, ReplayGainParser.parsePeak("0.988123")!!, 0.0001f)
        assertEquals(0.95f, ReplayGainParser.parsePeak(",95")!!, 0.001f)
        assertNull(ReplayGainParser.parsePeak("0"))
        assertNull(ReplayGainParser.parsePeak("-0.5"))
        assertNull(ReplayGainParser.parsePeak("invalid"))
    }

    @Test
    fun calculate_negativeGainAppliesLinearAttenuation() {
        val tags = ReplayGainTags(
            trackGainDb = -6.02f,
            trackPeak = 0.95f,
            albumGainDb = -8.0f,
            albumPeak = 0.99f,
        )
        val adj = ReplayGainCalculator.calculate(tags, ReplayGainMode.TRACK, enabled = true)

        assertEquals(0.5f, adj.linearGain, 0.01f)
        assertEquals(-6.02f, adj.effectiveGainDb, 0.05f)
    }

    @Test
    fun calculate_alwaysUsesTrackGainNeverAlbumGain() {
        val withBoth = ReplayGainTags(
            trackGainDb = -3.0f,
            albumGainDb = -9.0f,
        )
        val albumModeAdj = ReplayGainCalculator.calculate(withBoth, ReplayGainMode.ALBUM, enabled = true)
        assertEquals(-3.0f, albumModeAdj.effectiveGainDb, 0.01f)

        val albumOnly = ReplayGainTags(albumGainDb = -9.0f)
        val noTrackAdj = ReplayGainCalculator.calculate(albumOnly, ReplayGainMode.TRACK, enabled = true)
        assertEquals(0.0f, noTrackAdj.effectiveGainDb, 0.001f)
        assertEquals(1.0f, noTrackAdj.linearGain, 0.001f)
    }

    @Test
    fun calculate_missingPeakCapsPositiveGainAtZeroDbAndAllowsNegativeGain() {
        val positiveNoPeak = ReplayGainTags(trackGainDb = 4.5f, trackPeak = null)
        val cappedAdj = ReplayGainCalculator.calculate(positiveNoPeak, ReplayGainMode.TRACK, enabled = true)
        assertEquals(0.0f, cappedAdj.effectiveGainDb, 0.001f)
        assertEquals(1.0f, cappedAdj.linearGain, 0.001f)

        val negativeNoPeak = ReplayGainTags(trackGainDb = -4.5f, trackPeak = null)
        val negAdj = ReplayGainCalculator.calculate(negativeNoPeak, ReplayGainMode.TRACK, enabled = true)
        assertEquals(-4.5f, negAdj.effectiveGainDb, 0.01f)
        assertTrue(negAdj.linearGain < 1.0f)
    }

    @Test
    fun calculate_positiveGainPreventsClippingUsingPeakTag() {
        // +6 dB (~2.0x linear) with peak 0.80 -> max safe linear is 1.25 (~+1.94 dB)
        val tags = ReplayGainTags(
            trackGainDb = 6.0f,
            trackPeak = 0.80f,
        )
        val adj = ReplayGainCalculator.calculate(tags, ReplayGainMode.TRACK, enabled = true)

        assertEquals(1.25f, adj.linearGain, 0.005f)
        assertTrue(adj.linearGain * 0.80f <= 1.0001f)

        // +2 dB with peak 1.12 -> must attenuate to <= 1/1.12 (~0.893) so no clipping
        val hotTags = ReplayGainTags(
            trackGainDb = 2.0f,
            trackPeak = 1.12f,
        )
        val hotAdj = ReplayGainCalculator.calculate(hotTags, ReplayGainMode.TRACK, enabled = true)
        assertEquals(1f / 1.12f, hotAdj.linearGain, 0.005f)
        assertTrue(hotAdj.effectiveGainDb < 0f)
    }

    @Test
    fun calculate_skipsGainWhenOpusHeaderGainAlreadyAppliedOrDisabled() {
        val opusWithHeaderGain = ReplayGainTags(
            trackGainDb = -5.0f,
            trackPeak = 0.9f,
            opusHeaderGainApplied = true,
        )
        val opusAdj = ReplayGainCalculator.calculate(opusWithHeaderGain, ReplayGainMode.TRACK, enabled = true)
        assertEquals(1f, opusAdj.volumeMultiplier, 0.0001f)
        assertEquals(0, opusAdj.loudnessGainMillibels)

        val disabledAdj = ReplayGainCalculator.calculate(
            ReplayGainTags(trackGainDb = -6.0f),
            ReplayGainMode.TRACK,
            enabled = false,
        )
        assertEquals(1f, disabledAdj.volumeMultiplier, 0.0001f)
        assertEquals(0, disabledAdj.loudnessGainMillibels)
    }

    @Test
    fun flacReplayGainParser_readsVorbisComments() {
        val payload = buildVorbisCommentPayload(
            listOf(
                "REPLAYGAIN_TRACK_GAIN=-5.25 dB",
                "REPLAYGAIN_TRACK_PEAK=0.912345",
                "replaygain_album_gain=-7.10 dB",
                "REPLAYGAIN_ALBUM_PEAK=0.980000",
            ),
        )
        val flacStream = ByteArrayOutputStream().apply {
            write("fLaC".toByteArray(Charsets.US_ASCII))
            write(0x84) // VORBIS_COMMENT, last block
            write((payload.size ushr 16) and 0xFF)
            write((payload.size ushr 8) and 0xFF)
            write(payload.size and 0xFF)
            write(payload)
        }.toByteArray()

        val parsed = FlacReplayGainParser.parse(ByteArrayInputStream(flacStream))
        assertNotNull(parsed)
        assertEquals(-5.25f, parsed?.trackGainDb!!, 0.001f)
        assertEquals(0.912345f, parsed.trackPeak!!, 0.0001f)
        assertEquals(-7.10f, parsed.albumGainDb!!, 0.001f)
        assertEquals(0.98f, parsed.albumPeak!!, 0.0001f)
        assertFalse(parsed.opusHeaderGainApplied)
    }

    @Test
    fun oggReplayGainParser_detectsOpusOutputGainAndReadsCommentsWhenZero() {
        val opusHeadZero = ByteArray(19).apply {
            "OpusHead".toByteArray(Charsets.US_ASCII).copyInto(this, 0)
            this[8] = 1 // version
            this[9] = 2 // channels
        }
        val opusTagsPayload = buildVorbisCommentPayload(
            listOf("REPLAYGAIN_TRACK_GAIN=-3.50 dB", "REPLAYGAIN_TRACK_PEAK=0.85"),
        )
        val opusTags = "OpusTags".toByteArray(Charsets.US_ASCII) + opusTagsPayload

        val zeroGainStream = buildOggStream(listOf(opusHeadZero, opusTags))
        val parsedZero = OggReplayGainParser.parse(zeroGainStream)
        assertNotNull(parsedZero)
        assertFalse(parsedZero!!.opusHeaderGainApplied)
        assertEquals(-3.50f, parsedZero.trackGainDb!!, 0.001f)

        val opusHeadWithGain = opusHeadZero.copyOf().apply {
            // -512 (Q7.8 = -2.0 dB) little-endian at bytes 16..17
            this[16] = 0x00
            this[17] = 0xFE.toByte()
        }
        val nonZeroGainStream = buildOggStream(listOf(opusHeadWithGain, opusTags))
        val parsedNonZero = OggReplayGainParser.parse(nonZeroGainStream)
        assertNotNull(parsedNonZero)
        assertTrue(parsedNonZero!!.opusHeaderGainApplied)

        val r128Payload = buildVorbisCommentPayload(listOf("R128_TRACK_GAIN=-2560"))
        val r128Tags = "OpusTags".toByteArray(Charsets.US_ASCII) + r128Payload
        val r128Parsed = OggReplayGainParser.parse(buildOggStream(listOf(opusHeadZero, r128Tags)))
        assertNotNull(r128Parsed)
        assertEquals(-5.0f, r128Parsed!!.trackGainDb!!, 0.001f)
    }

    @Test
    fun mp4ReplayGainParser_readsFreeformTrackGainAndPeak() {
        val gainAtom = buildMp4FreeformAtom("com.apple.iTunes", "REPLAYGAIN_TRACK_GAIN", "-3.25 dB")
        val peakAtom = buildMp4FreeformAtom("com.apple.iTunes", "REPLAYGAIN_TRACK_PEAK", "0.875")
        val ilst = buildMp4Box("ilst", gainAtom + peakAtom)
        val meta = buildMp4Box("meta", ByteArray(4) + ilst)
        val udta = buildMp4Box("udta", meta)
        val moov = buildMp4Box("moov", udta)

        val parsed = Mp4ReplayGainParser.parse(ByteArrayInputStream(moov))
        assertNotNull(parsed)
        assertEquals(-3.25f, parsed!!.trackGainDb!!, 0.001f)
        assertEquals(0.875f, parsed.trackPeak!!, 0.0001f)
    }

    private fun buildMp4Box(type: String, payload: ByteArray): ByteArray {
        val size = 8 + payload.size
        return ByteBuffer.allocate(size)
            .order(ByteOrder.BIG_ENDIAN)
            .putInt(size)
            .put(type.toByteArray(Charsets.ISO_8859_1))
            .put(payload)
            .array()
    }

    private fun buildMp4FreeformAtom(mean: String, name: String, value: String): ByteArray {
        val meanBox = buildMp4Box("mean", ByteArray(4) + mean.toByteArray(Charsets.UTF_8))
        val nameBox = buildMp4Box("name", ByteArray(4) + name.toByteArray(Charsets.UTF_8))
        val dataHeader = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).putInt(1).putInt(0).array()
        val dataBox = buildMp4Box("data", dataHeader + value.toByteArray(Charsets.UTF_8))
        return buildMp4Box("----", meanBox + nameBox + dataBox)
    }

    @Test
    fun id3ReplayGainParser_readsTxxxAcrossEncodingsAndSkipsApic() {
        val apicFrame = buildId3v24Frame("APIC", ByteArray(64) { 0x55 })
        val txxxTrackGain = buildId3v24Frame(
            "TXXX",
            byteArrayOf(0x03) +
                "REPLAYGAIN_TRACK_GAIN".toByteArray(Charsets.UTF_8) +
                byteArrayOf(0x00) +
                "-4.20 dB".toByteArray(Charsets.UTF_8),
        )
        val txxxTrackPeak = buildId3v24Frame(
            "TXXX",
            byteArrayOf(0x00) +
                "REPLAYGAIN_TRACK_PEAK".toByteArray(Charsets.ISO_8859_1) +
                byteArrayOf(0x00) +
                "0.9412".toByteArray(Charsets.ISO_8859_1),
        )
        val txxxAlbumGainUtf16 = buildId3v24Frame(
            "TXXX",
            byteArrayOf(0x01) +
                byteArrayOf(0xFF.toByte(), 0xFE.toByte()) +
                "REPLAYGAIN_ALBUM_GAIN".toByteArray(Charsets.UTF_16LE) +
                byteArrayOf(0x00, 0x00) +
                byteArrayOf(0xFF.toByte(), 0xFE.toByte()) +
                "-6.80 dB".toByteArray(Charsets.UTF_16LE),
        )

        val body = apicFrame + txxxTrackGain + txxxTrackPeak + txxxAlbumGainUtf16
        val id3Stream = ByteArrayOutputStream().apply {
            write("ID3".toByteArray(Charsets.US_ASCII))
            write(4) // v2.4
            write(0)
            write(0) // flags
            write(toSynchsafe(body.size))
            write(body)
        }.toByteArray()

        val parsed = Id3ReplayGainParser.parse(ByteArrayInputStream(id3Stream))
        assertNotNull(parsed)
        assertEquals(-4.20f, parsed?.trackGainDb!!, 0.001f)
        assertEquals(0.9412f, parsed.trackPeak!!, 0.0001f)
        assertEquals(-6.80f, parsed.albumGainDb!!, 0.001f)
    }

    @Test
    fun id3ReplayGainParser_handlesMalformedOrMissingTagsGracefully() {
        assertNull(Id3ReplayGainParser.parse(ByteArrayInputStream(byteArrayOf(1, 2, 3, 4))))
        val truncatedTxxx = buildId3v24Frame("TXXX", byteArrayOf(0x03, 0x41))
        val id3Stream = "ID3".toByteArray() + byteArrayOf(4, 0, 0) + toSynchsafe(truncatedTxxx.size) + truncatedTxxx
        assertNull(Id3ReplayGainParser.parse(ByteArrayInputStream(id3Stream)))
    }

    private fun buildVorbisCommentPayload(comments: List<String>): ByteArray {
        return ByteArrayOutputStream().apply {
            val vendor = "vayu-test".toByteArray(Charsets.UTF_8)
            write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(vendor.size).array())
            write(vendor)
            write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(comments.size).array())
            comments.forEach { comment ->
                val bytes = comment.toByteArray(Charsets.UTF_8)
                write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(bytes.size).array())
                write(bytes)
            }
        }.toByteArray()
    }

    private fun buildOggStream(packets: List<ByteArray>): ByteArrayInputStream {
        val out = ByteArrayOutputStream()
        packets.forEachIndexed { idx, packet ->
            out.write("OggS".toByteArray(Charsets.US_ASCII))
            out.write(0) // version
            out.write(if (idx == 0) 0x02 else 0x00) // BOS on page 0
            out.write(ByteArray(8)) // granule
            out.write(ByteArray(4)) // serial
            out.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(idx).array())
            out.write(ByteArray(4)) // crc
            val fullSegments = packet.size / 255
            val remainder = packet.size % 255
            val numSegments = fullSegments + 1
            out.write(numSegments)
            repeat(fullSegments) { out.write(255) }
            out.write(remainder)
            out.write(packet)
        }
        return ByteArrayInputStream(out.toByteArray())
    }

    private fun buildId3v24Frame(id: String, payload: ByteArray): ByteArray {
        return ByteArrayOutputStream().apply {
            write(id.toByteArray(Charsets.US_ASCII))
            write(toSynchsafe(payload.size))
            write(0)
            write(0)
            write(payload)
        }.toByteArray()
    }

    private fun toSynchsafe(value: Int): ByteArray = byteArrayOf(
        ((value ushr 21) and 0x7F).toByte(),
        ((value ushr 14) and 0x7F).toByte(),
        ((value ushr 7) and 0x7F).toByte(),
        (value and 0x7F).toByte(),
    )
}
