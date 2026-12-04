package com.example.vayu.lyrics.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {

    @Test
    fun parsesMultipleTimestampsPerLineAndSortsChronologically() {
        val raw = """
            [ar:Daft Punk]
            [ti:Get Lucky]
            [00:10.50][01:02.250]We're up all night to get lucky
            [00:05.00]Like the legend of the phoenix
        """.trimIndent()

        val parsed = LrcParser.parse(raw)
        assertEquals(3, parsed.lines.size)
        assertEquals(5_000L, parsed.lines[0].timeMs)
        assertEquals("Like the legend of the phoenix", parsed.lines[0].text)
        assertEquals(10_500L, parsed.lines[1].timeMs)
        assertEquals("We're up all night to get lucky", parsed.lines[1].text)
        assertEquals(62_250L, parsed.lines[2].timeMs)
        assertEquals("We're up all night to get lucky", parsed.lines[2].text)
    }

    @Test
    fun appliesPositiveAndNegativeOffsetTagsWithZeroClamp() {
        val positiveOffset = """
            [offset:+500]
            [00:00.30]Line one
            [00:02.00]Line two
        """.trimIndent()
        val parsedPos = LrcParser.parse(positiveOffset)
        assertEquals(500L, parsedPos.offsetMs)
        assertEquals(0L, parsedPos.lines[0].timeMs)
        assertEquals(1_500L, parsedPos.lines[1].timeMs)

        val negativeOffset = """
            [offset:-750]
            [00:01.00]Delayed line
        """.trimIndent()
        val parsedNeg = LrcParser.parse(negativeOffset)
        assertEquals(-750L, parsedNeg.offsetMs)
        assertEquals(1_750L, parsedNeg.lines[0].timeMs)
    }

    @Test
    fun plainTextReturnsEmptySyncedLinesAndPreservedText() {
        val raw = "First line\nSecond line\n"
        val parsed = LrcParser.parse(raw)
        assertTrue(parsed.lines.isEmpty())
        assertEquals("First line\nSecond line", parsed.plainText)
    }

    @Test
    fun findActiveLineIndexTracksPlaybackPosition() {
        val lines = LrcParser.parse(
            """
            [00:05.00]One
            [00:10.00]Two
            [00:15.00]Three
            """.trimIndent(),
        ).lines

        assertEquals(-1, LrcParser.findActiveLineIndex(lines, 1_000L))
        assertEquals(0, LrcParser.findActiveLineIndex(lines, 5_000L))
        assertEquals(0, LrcParser.findActiveLineIndex(lines, 9_999L))
        assertEquals(1, LrcParser.findActiveLineIndex(lines, 10_000L))
        assertEquals(2, LrcParser.findActiveLineIndex(lines, 30_000L))
    }
}
