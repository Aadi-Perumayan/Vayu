package com.example.vayu.lyrics.embedded

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class EmbeddedLyricsParserTest {

    @Test
    fun parsesFlacVorbisLyricsAndUnsyncedLyrics() {
        val commentPayload = buildVorbisCommentPayload(
            listOf("LYRICS=[00:04.50]Hello FLAC", "UNSYNCEDLYRICS=Fallback plain"),
        )
        val parsed = EmbeddedLyricsStreamParser.parseVorbisCommentPayload(commentPayload)
        assertNotNull(parsed)
        assertEquals("[00:04.50]Hello FLAC", parsed?.syncedLrc)
        assertEquals("Hello FLAC", parsed?.plainText)
    }

    @Test
    fun parsesId3UsltAndSyltFrames() {
        val usltBody = byteArrayOf(0x03) + // UTF-8
            "eng".toByteArray(Charsets.ISO_8859_1) +
            byteArrayOf(0x00) + // empty descriptor
            "Line from USLT".toByteArray(Charsets.UTF_8)
        val id3Uslt = buildId3v23("USLT", usltBody)
        val parsedUslt = EmbeddedLyricsStreamParser.parseId3v2(id3Uslt.inputStream())
        assertNotNull(parsedUslt)
        assertEquals("Line from USLT", parsedUslt?.plainText)
        assertNull(parsedUslt?.syncedLrc)

        val syltBody = ByteArrayOutputStream().apply {
            write(0x03) // UTF-8
            write("eng".toByteArray(Charsets.ISO_8859_1))
            write(0x02) // ms timestamp format
            write(0x01) // lyrics content type
            write(0x00) // empty description
            write("First line".toByteArray(Charsets.UTF_8))
            write(0x00)
            write(ByteBuffer.allocate(4).putInt(12_340).array())
        }.toByteArray()
        val id3Sylt = buildId3v23("SYLT", syltBody)
        val parsedSylt = EmbeddedLyricsStreamParser.parseId3v2(id3Sylt.inputStream())
        assertNotNull(parsedSylt)
        assertEquals("[00:12.34]First line", parsedSylt?.syncedLrc)
    }

    private fun buildVorbisCommentPayload(entries: List<String>): ByteArray {
        val vendor = "VayuTest".toByteArray(Charsets.UTF_8)
        val out = ByteArrayOutputStream()
        out.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(vendor.size).array())
        out.write(vendor)
        out.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(entries.size).array())
        entries.forEach { entry ->
            val bytes = entry.toByteArray(Charsets.UTF_8)
            out.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(bytes.size).array())
            out.write(bytes)
        }
        return out.toByteArray()
    }

    private fun buildId3v23(frameId: String, frameData: ByteArray): ByteArray {
        val frameSize = frameData.size
        val frameHeader = frameId.toByteArray(Charsets.ISO_8859_1) +
            ByteBuffer.allocate(4).putInt(frameSize).array() +
            byteArrayOf(0x00, 0x00)
        val body = frameHeader + frameData
        val tagSizeSyncSafe = byteArrayOf(
            ((body.size shr 21) and 0x7F).toByte(),
            ((body.size shr 14) and 0x7F).toByte(),
            ((body.size shr 7) and 0x7F).toByte(),
            (body.size and 0x7F).toByte(),
        )
        return "ID3".toByteArray(Charsets.ISO_8859_1) +
            byteArrayOf(0x03, 0x00, 0x00) +
            tagSizeSyncSafe +
            body
    }
}
