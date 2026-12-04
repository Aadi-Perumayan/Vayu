package com.example.vayu.data.mediastore

import com.example.vayu.core.model.AudioFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class FlacTagReaderTest {

    @Test
    fun parseFlacStream_readsVorbisCommentsAfterStreamInfo() {
        val comments = listOf(
            "TITLE=Nuvole Bianche",
            "ARTIST=Ludovico Einaudi",
            "ALBUM=Una Mattina",
            "ALBUMARTIST=Ludovico Einaudi",
            "GENRE=Contemporary Classical",
            "TRACKNUMBER=04/13",
        )
        val stream = buildFlacBytes(comments)
        val parsed = parseStreamWithoutContext(stream)

        assertNotNull(parsed)
        assertEquals("Nuvole Bianche", parsed?.title)
        assertEquals("Ludovico Einaudi", parsed?.artist)
        assertEquals("Una Mattina", parsed?.album)
        assertEquals("Ludovico Einaudi", parsed?.albumArtist)
        assertEquals("Contemporary Classical", parsed?.genre)
        assertEquals(4, parsed?.trackNumber)
    }

    @Test
    fun parseFlacStream_handlesUtf8AndMultipleArtists() {
        val comments = listOf(
            "title=Café de Flore — Réédition",
            "artist=Artist One",
            "ARTIST=Artist Two",
            "album=Test Album",
            "ALBUM ARTIST=Various Artists",
            "tracknumber=7",
        )
        val stream = buildFlacBytes(comments)
        val parsed = parseStreamWithoutContext(stream)

        assertNotNull(parsed)
        assertEquals("Café de Flore — Réédition", parsed?.title)
        assertEquals("Artist One, Artist Two", parsed?.artist)
        assertEquals("Various Artists", parsed?.albumArtist)
        assertEquals(7, parsed?.trackNumber)
    }

    @Test
    fun parseFlacStream_returnsNullForNonFlacHeader() {
        val stream = ByteArrayInputStream("ID3\u0003\u0000".toByteArray())
        assertNull(parseStreamWithoutContext(stream))
    }

    @Test
    fun audioFormat_fromMediaStore_mapsStage0FormatsOnly() {
        assertEquals(AudioFormat.FLAC, AudioFormat.fromMediaStore("audio/flac", "track.flac"))
        assertEquals(AudioFormat.MP3, AudioFormat.fromMediaStore("audio/mpeg", "track.mp3"))
        assertEquals(AudioFormat.M4A, AudioFormat.fromMediaStore("audio/mp4", "track.m4a"))
        assertEquals(AudioFormat.OGG, AudioFormat.fromMediaStore("audio/ogg", "track.ogg"))
        assertEquals(AudioFormat.OPUS, AudioFormat.fromMediaStore("audio/opus", "track.opus"))
        assertEquals(AudioFormat.WAV, AudioFormat.fromMediaStore("audio/x-wav", "track.wav"))
        assertNull(AudioFormat.fromMediaStore("audio/x-ms-wma", "track.wma"))
    }

    private fun parseStreamWithoutContext(stream: ByteArrayInputStream): ParsedAudioTags? =
        FlacVorbisParser.parse(stream)

    private fun buildFlacBytes(comments: List<String>): ByteArrayInputStream {
        val vorbisPayload = ByteArrayOutputStream().apply {
            val vendor = "reference libFLAC".toByteArray(Charsets.UTF_8)
            writeIntLe(vendor.size)
            write(vendor)
            writeIntLe(comments.size)
            comments.forEach { c ->
                val bytes = c.toByteArray(Charsets.UTF_8)
                writeIntLe(bytes.size)
                write(bytes)
            }
        }.toByteArray()

        val out = ByteArrayOutputStream().apply {
            // "fLaC" magic
            write("fLaC".toByteArray(Charsets.US_ASCII))
            // STREAMINFO block (type 0, not last, 34 bytes)
            write(0x00)
            write(0x00)
            write(0x00)
            write(34)
            write(ByteArray(34))
            // VORBIS_COMMENT block (type 4, last block -> 0x84)
            write(0x84)
            write((vorbisPayload.size ushr 16) and 0xFF)
            write((vorbisPayload.size ushr 8) and 0xFF)
            write(vorbisPayload.size and 0xFF)
            write(vorbisPayload)
        }.toByteArray()

        return ByteArrayInputStream(out)
    }

    private fun ByteArrayOutputStream.writeIntLe(value: Int) {
        val buf = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value)
        write(buf.array())
    }
}
