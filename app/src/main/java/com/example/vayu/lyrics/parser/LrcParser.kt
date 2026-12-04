package com.example.vayu.lyrics.parser

import com.example.vayu.lyrics.model.LyricsLine

data class ParsedLrc(
    val lines: List<LyricsLine>,
    val plainText: String,
    val offsetMs: Long = 0L,
)

object LrcParser {
    private val TIMESTAMP_REGEX = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val OFFSET_TAG_REGEX = Regex("""^\[\s*offset\s*:\s*([+-]?\d+)\s*]$""", RegexOption.IGNORE_CASE)
    private val METADATA_TAG_REGEX = Regex("""^\[[a-zA-Z]{1,10}\s*:.*]$""")

    /**
     * Parses LRC-formatted text.
     * Supports multiple timestamps per line and [offset:+/-ms] tags.
     * Following common LRC player convention, positive [offset:N] advances lyrics earlier by N ms
     * (effectiveTime = rawTime - offsetMs, clamped >= 0).
     */
    fun parse(rawText: String): ParsedLrc {
        if (rawText.isBlank()) {
            return ParsedLrc(lines = emptyList(), plainText = "")
        }

        val normalizedInput = rawText.replace("\r\n", "\n").replace('\r', '\n')
        val rawLines = normalizedInput.split('\n')

        var offsetMs = 0L
        val rawTimedEntries = mutableListOf<LyricsLine>()

        for (line in rawLines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            val offsetMatch = OFFSET_TAG_REGEX.matchEntire(trimmed)
            if (offsetMatch != null) {
                offsetMs = offsetMatch.groupValues[1].toLongOrNull() ?: 0L
                continue
            }

            val timestampMatches = TIMESTAMP_REGEX.findAll(trimmed).toList()
            if (timestampMatches.isEmpty()) {
                if (METADATA_TAG_REGEX.matches(trimmed)) {
                    continue
                }
                continue
            }

            val lyricText = TIMESTAMP_REGEX.replace(trimmed, "").trim()
            for (match in timestampMatches) {
                val timeMs = parseTimestampMs(
                    minutesPart = match.groupValues[1],
                    secondsPart = match.groupValues[2],
                    fractionPart = match.groupValues[3],
                ) ?: continue
                rawTimedEntries += LyricsLine(
                    timeMs = timeMs,
                    text = lyricText,
                )
            }
        }

        if (rawTimedEntries.isEmpty()) {
            val plain = stripLrcTagsToPlain(normalizedInput)
            return ParsedLrc(lines = emptyList(), plainText = plain, offsetMs = offsetMs)
        }

        val adjustedLines = rawTimedEntries
            .map { entry ->
                entry.copy(timeMs = (entry.timeMs - offsetMs).coerceAtLeast(0L))
            }
            .sortedBy { it.timeMs }

        val meaningfulLines = adjustedLines.filter { it.text.isNotBlank() }
        val plainText = meaningfulLines.joinToString("\n") { it.text }

        return ParsedLrc(
            lines = adjustedLines,
            plainText = plainText,
            offsetMs = offsetMs,
        )
    }

    fun isSyncedLrc(rawText: String?): Boolean {
        if (rawText.isNullOrBlank()) return false
        return parse(rawText).lines.any { it.text.isNotBlank() }
    }

    fun parsePlainLines(rawText: String?): List<String> {
        if (rawText.isNullOrBlank()) return emptyList()
        return rawText
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .split('\n')
            .map { it.trimEnd() }
            .dropWhile { it.isBlank() }
            .dropLastWhile { it.isBlank() }
    }

    fun findActiveLineIndex(lines: List<LyricsLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var low = 0
        var high = lines.lastIndex
        var result = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timeMs <= positionMs) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return result
    }

    private fun parseTimestampMs(
        minutesPart: String,
        secondsPart: String,
        fractionPart: String,
    ): Long? {
        val minutes = minutesPart.toLongOrNull() ?: return null
        val seconds = secondsPart.toLongOrNull() ?: return null
        if (seconds >= 60L) return null
        val fractionMs = when (fractionPart.length) {
            0 -> 0L
            1 -> (fractionPart.toLongOrNull() ?: 0L) * 100L
            2 -> (fractionPart.toLongOrNull() ?: 0L) * 10L
            else -> fractionPart.take(3).toLongOrNull() ?: 0L
        }
        return (minutes * 60_000L) + (seconds * 1_000L) + fractionMs
    }

    private fun stripLrcTagsToPlain(input: String): String =
        input.split('\n')
            .asSequence()
            .map { it.trim() }
            .filterNot { METADATA_TAG_REGEX.matches(it) }
            .map { TIMESTAMP_REGEX.replace(it, "").trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
}
