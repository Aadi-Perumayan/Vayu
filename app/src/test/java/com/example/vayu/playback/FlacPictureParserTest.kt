package com.example.vayu.playback

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

class FlacPictureParserTest {

    @Test
    fun parse_extractsFrontCoverPictureBlock() {
        val frontBytes = byteArrayOf(0x01, 0x02, 0x03, 0x04)
        val otherBytes = byteArrayOf(0x09, 0x08)

        val stream = buildFlacWithPictures(
            listOf(
                0 to otherBytes,
                3 to frontBytes,
            ),
        )

        val extracted = FlacPictureParser.parse(stream)
        assertArrayEquals(frontBytes, extracted)
    }

    @Test
    fun parse_returnsNullWhenNoPictureBlockPresent() {
        val stream = buildFlacWithPictures(emptyList())
        assertNull(FlacPictureParser.parse(stream))
    }

    private fun buildFlacWithPictures(pictures: List<Pair<Int, ByteArray>>): ByteArrayInputStream {
        val out = ByteArrayOutputStream().apply {
            write("fLaC".toByteArray(Charsets.US_ASCII))
            // STREAMINFO block (type 0)
            val streamInfoHeader = if (pictures.isEmpty()) 0x80 else 0x00
            write(streamInfoHeader)
            write(0x00)
            write(0x00)
            write(34)
            write(ByteArray(34))

            pictures.forEachIndexed { idx, (pictureType, imageData) ->
                val payload = buildPicturePayload(pictureType, imageData)
                val isLast = idx == pictures.lastIndex
                write(if (isLast) 0x86 else 0x06)
                write((payload.size ushr 16) and 0xFF)
                write((payload.size ushr 8) and 0xFF)
                write(payload.size and 0xFF)
                write(payload)
            }
        }.toByteArray()

        return ByteArrayInputStream(out)
    }

    private fun buildPicturePayload(pictureType: Int, imageData: ByteArray): ByteArray {
        val mime = "image/jpeg".toByteArray(Charsets.US_ASCII)
        return ByteArrayOutputStream().apply {
            writeIntBe(pictureType)
            writeIntBe(mime.size)
            write(mime)
            writeIntBe(0) // description length
            writeIntBe(100) // width
            writeIntBe(100) // height
            writeIntBe(24) // colorDepth
            writeIntBe(0) // indexedColors
            writeIntBe(imageData.size)
            write(imageData)
        }.toByteArray()
    }

    private fun ByteArrayOutputStream.writeIntBe(value: Int) {
        write(ByteBuffer.allocate(4).putInt(value).array())
    }
}
