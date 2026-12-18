package com.example.vayu.core.backup

import com.example.vayu.data.repository.BackupRestoreRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.EOFException

class BackupRestoreTest {

    @Test
    fun jsonRoundTrip_preservesPlaylistsFavouritesHistoryAndAllSettingTypes() = runBlocking {
        val header = BackupHeader(
            formatVersion = BACKUP_FORMAT_VERSION,
            appVersionName = "1.0",
            createdAtEpochMs = 1765770000123L,
        )
        val playlists = listOf(
            BackupPlaylist(
                name = "Late Night",
                description = "Chill FLAC",
                createdAt = 1000L,
                updatedAt = 2000L,
                tracks = listOf(
                    BackupTrackRef("Music/Artist/01.flac", "Song One", "Artist A", "Album X", 240_000L),
                ),
            ),
        )
        val favourites = listOf(
            BackupTrackRef("Music/Artist/02.mp3", "Song Two", "Artist B", "Album Y", 180_000L),
        )
        val history = listOf(
            BackupHistoryRow(
                startedAt = 1765769000000L,
                utcOffsetMinutes = 330,
                listenedMs = 120_000L,
                durationMs = 240_000L,
                endReason = "COMPLETED",
                counted = true,
                trackAddedAt = 1765000000L,
                genre = "Ambient",
                track = BackupTrackRef("Music/Artist/01.flac", "Song One", "Artist A", "Album X", 240_000L),
            ),
        )
        val settings = listOf(
            BackupPreferenceEntry("bool_key", BackupPreferenceType.BOOLEAN, true),
            BackupPreferenceEntry("int_key", BackupPreferenceType.INT, 42),
            BackupPreferenceEntry("long_key", BackupPreferenceType.LONG, 9_876_543_210_123L),
            BackupPreferenceEntry("float_key", BackupPreferenceType.FLOAT, 1.5f),
            BackupPreferenceEntry("double_key", BackupPreferenceType.DOUBLE, 3.14159),
            BackupPreferenceEntry("str_key", BackupPreferenceType.STRING, "hello \"world\""),
            BackupPreferenceEntry("set_key", BackupPreferenceType.STRING_SET, setOf("alpha", "beta")),
        )

        val savedPositions = listOf(
            BackupSavedPosition(
                positionMs = 1_390_000L,
                savedAt = 1765770000000L,
                track = BackupTrackRef("Music/Artist/03.flac", "Long Song", "Artist C", "Album Z", 1_800_000L),
            ),
        )
        val lyricsOffsets = listOf(
            BackupLyricsOffset(
                offsetMs = 300L,
                track = BackupTrackRef("Music/Artist/01.flac", "Song One", "Artist A", "Album X", 240_000L),
            ),
        )

        val sb = StringBuilder()
        TestStreamingJsonWriter(sb).use { writer ->
            BackupJsonCodec.writeBackup(
                writer = writer,
                header = header,
                playlists = playlists.asSequence(),
                favourites = favourites.asSequence(),
                history = history.asSequence(),
                settings = settings.asSequence(),
                savedPositions = savedPositions.asSequence(),
                lyricsOffsets = lyricsOffsets.asSequence(),
            )
        }

        val json = sb.toString()
        val version = TestStreamingJsonReader(json).use { BackupJsonCodec.readFormatVersion(it) }
        assertEquals(BACKUP_FORMAT_VERSION, version)

        var readHeader: BackupHeader? = null
        val readPlaylists = mutableListOf<BackupPlaylist>()
        val readFavs = mutableListOf<BackupTrackRef>()
        val readHistory = mutableListOf<BackupHistoryRow>()
        val readSettings = mutableListOf<BackupPreferenceEntry>()
        val readSavedPositions = mutableListOf<BackupSavedPosition>()
        val readLyricsOffsets = mutableListOf<BackupLyricsOffset>()

        TestStreamingJsonReader(json).use { reader ->
            BackupJsonCodec.streamRestore(
                reader = reader,
                onHeader = { readHeader = it },
                onPlaylist = { readPlaylists += it },
                onFavourite = { readFavs += it },
                onHistoryRow = { readHistory += it },
                onSetting = { readSettings += it },
                onSavedPosition = { readSavedPositions += it },
                onLyricsOffset = { readLyricsOffsets += it },
            )
        }

        assertEquals(header, readHeader)
        assertEquals(playlists, readPlaylists)
        assertEquals(favourites, readFavs)
        assertEquals(history, readHistory)
        assertEquals(savedPositions, readSavedPositions)
        assertEquals(lyricsOffsets, readLyricsOffsets)
        assertEquals(settings.size, readSettings.size)
        for (i in settings.indices) {
            assertEquals(settings[i].key, readSettings[i].key)
            assertEquals(settings[i].type, readSettings[i].type)
            assertEquals(settings[i].value, readSettings[i].value)
        }
    }

    @Test
    fun malformedOrMissingOptionalSections_areSkippedWithoutCrashing() = runBlocking {
        val json = """
            {
              "formatVersion": 1,
              "appVersionName": "1.0",
              "createdAtEpochMs": 1000,
              "playlists": [],
              "favourites": [],
              "history": [],
              "settings": [],
              "savedPositions": "not_an_array",
              "lyricsOffsets": [123, {"offsetMs": 300}, {"offsetMs": 200, "track": {"filePath": "a.flac", "title": "T", "artist": "A", "album": "Al", "durationMs": 1000}}]
            }
        """.trimIndent()
        val readSaved = mutableListOf<BackupSavedPosition>()
        val readOffsets = mutableListOf<BackupLyricsOffset>()
        TestStreamingJsonReader(json).use { reader ->
            BackupJsonCodec.streamRestore(
                reader = reader,
                onPlaylist = {},
                onFavourite = {},
                onHistoryRow = {},
                onSetting = {},
                onSavedPosition = { readSaved += it },
                onLyricsOffset = { readOffsets += it },
            )
        }
        assertTrue(readSaved.isEmpty())
        assertEquals(1, readOffsets.size)
        assertEquals(200L, readOffsets.first().offsetMs)
    }

    @Test
    fun excludedKeys_areNotExportedOrRestored() = runBlocking {
        val excludedKey = EXCLUDED_BACKUP_PREFERENCE_KEYS.first()
        val settings = listOf(
            BackupPreferenceEntry(excludedKey, BackupPreferenceType.STRING, "secret"),
            BackupPreferenceEntry("theme_mode", BackupPreferenceType.STRING, "DARK"),
        )
        val sb = StringBuilder()
        TestStreamingJsonWriter(sb).use { writer ->
            BackupJsonCodec.writeBackup(
                writer = writer,
                header = BackupHeader(BACKUP_FORMAT_VERSION, "1.0", 1L),
                playlists = emptySequence(),
                favourites = emptySequence(),
                history = emptySequence(),
                settings = settings.asSequence(),
            )
        }
        val json = sb.toString()
        assertTrue(!json.contains(excludedKey))
        assertTrue(json.contains("theme_mode"))

        // Also verify excluded keys injected manually into JSON are ignored on restore
        val crafted = """
            {
              "formatVersion": 1,
              "playlists": [],
              "favourites": [],
              "history": [],
              "settings": [
                {"key": "$excludedKey", "type": "string", "value": "should_ignore"},
                {"key": "theme_mode", "type": "string", "value": "DARK"}
              ]
            }
        """.trimIndent()
        val readSettings = mutableListOf<BackupPreferenceEntry>()
        TestStreamingJsonReader(crafted).use { reader ->
            BackupJsonCodec.streamRestore(
                reader = reader,
                onPlaylist = {},
                onFavourite = {},
                onHistoryRow = {},
                onSetting = { readSettings += it },
            )
        }
        assertEquals(1, readSettings.size)
        assertEquals("theme_mode", readSettings.single().key)
    }

    @Test
    fun formatVersionCheck_rejectsNewerEmptyInvalidAndTruncatedFiles() = runBlocking {
        val newer = """{"formatVersion": 99, "playlists": []}"""
        try {
            TestStreamingJsonReader(newer).use { BackupJsonCodec.readFormatVersion(it) }
            fail("Expected BackupNewerVersionException")
        } catch (e: BackupNewerVersionException) {
            assertEquals(99, e.fileVersion)
        }

        for (bad in listOf("", "   ", "{}", "[]", """{"foo": 1}""", """{"formatVersion": "abc"}""")) {
            try {
                TestStreamingJsonReader(bad).use { BackupJsonCodec.readFormatVersion(it) }
                fail("Expected BackupInvalidFileException for: $bad")
            } catch (_: BackupInvalidFileException) {
                // expected
            }
        }

        val truncated = """{"formatVersion": 1, "playlists": [{"name": "Test", "tracks": ["""
        try {
            TestStreamingJsonReader(truncated).use { reader ->
                BackupJsonCodec.streamRestore(
                    reader = reader,
                    onPlaylist = {},
                    onFavourite = {},
                    onHistoryRow = {},
                    onSetting = {},
                )
            }
            fail("Expected BackupInvalidFileException for truncated JSON")
        } catch (_: BackupInvalidFileException) {
            // expected
        }
    }

    @Test
    fun trackMatching_prefersExactPathThenCaseInsensitiveMetadataWithinTolerance() {
        val trackByPath = MatchableTrack(
            mediaStoreId = 1L,
            filePath = "Music/Album/01.flac",
            title = "Different Title",
            artist = "Different Artist",
            album = "Album",
            durationMs = 200_000L,
            dateAddedSec = 100L,
        )
        val trackByMeta = MatchableTrack(
            mediaStoreId = 2L,
            filePath = "Music/Other/song.mp3",
            title = "Midnight City",
            artist = "M83",
            album = "Hurry Up",
            durationMs = 243_000L,
            dateAddedSec = 100L,
        )
        val matcher = BackupTrackMatcher(listOf(trackByPath, trackByMeta))

        // Exact file path wins even if title/artist differ
        val matched1 = matcher.match(
            BackupTrackRef("Music/Album/01.flac", "Midnight City", "M83", "Hurry Up", 243_000L),
        )
        assertEquals(1L, matched1?.mediaStoreId)

        // Fallback to case-insensitive title + artist within 2 seconds
        val matched2 = matcher.match(
            BackupTrackRef("OldFolder/song.mp3", "  midnight city ", "m83", "Other", 244_900L),
        )
        assertEquals(2L, matched2?.mediaStoreId)

        // Outside 2 second tolerance -> null
        val unmatched = matcher.match(
            BackupTrackRef("OldFolder/song.mp3", "Midnight City", "M83", "Other", 245_500L),
        )
        assertNull(unmatched)
    }

    @Test
    fun mergeDedupe_matchesSameStartedAtAndTrack() {
        val key1 = historyDedupKey(1000L, 5L, "Title", "Artist")
        val key2 = historyDedupKey(1000L, 5L, "title", "artist")
        val key3 = historyDedupKey(1001L, 5L, "Title", "Artist")
        val key4 = historyDedupKey(1000L, 6L, "Title", "Artist")
        assertEquals(key1, key2)
        assertTrue(key1 != key3)
        assertTrue(key1 != key4)
    }

    @Test
    fun playlistPinnedAt_roundTripsWithAndWithoutFieldAndSkipsUnknownKeys() = runBlocking {
        val sb = StringBuilder()
        val playlists = listOf(
            BackupPlaylist(
                name = "Pinned Mix",
                pinnedAt = 1_700_000_123L,
                tracks = emptyList(),
            ),
            BackupPlaylist(
                name = "Unpinned Mix",
                pinnedAt = null,
                tracks = emptyList(),
            ),
        )
        BackupJsonCodec.writeBackup(
            writer = TestStreamingJsonWriter(sb),
            header = BackupHeader(formatVersion = 1, appVersionName = "1.0", createdAtEpochMs = 100L),
            playlists = playlists.asSequence(),
            favourites = emptySequence(),
            history = emptySequence(),
            settings = emptySequence(),
        )
        val json = sb.toString()
        assertTrue(json.contains("\"pinnedAt\":1700000123"))

        val restored = mutableListOf<BackupPlaylist>()
        BackupJsonCodec.streamRestore(
            reader = TestStreamingJsonReader(json),
            onPlaylist = { restored += it },
            onFavourite = {},
            onHistoryRow = {},
            onSetting = {},
        )
        assertEquals(2, restored.size)
        assertEquals(1_700_000_123L, restored[0].pinnedAt)
        assertNull(restored[1].pinnedAt)

        // Old backup without pinnedAt + unknown key still loads
        val legacyJson = """
            {"formatVersion":1,"appVersionName":"0.9","createdAtEpochMs":50,"playlists":[{"name":"Legacy","futureField":42,"tracks":[]}],"favourites":[],"history":[],"settings":[]}
        """.trimIndent()
        val legacyRestored = mutableListOf<BackupPlaylist>()
        BackupJsonCodec.streamRestore(
            reader = TestStreamingJsonReader(legacyJson),
            onPlaylist = { legacyRestored += it },
            onFavourite = {},
            onHistoryRow = {},
            onSetting = {},
        )
        assertEquals(1, legacyRestored.size)
        assertEquals("Legacy", legacyRestored[0].name)
        assertNull(legacyRestored[0].pinnedAt)
    }

    @Test
    fun mergeVsReplace_pinRulesPreserveExistingOnMergeAndApplyFileOnReplace() {
        assertEquals(
            500L,
            BackupRestoreRepository.resolveRestoredPlaylistPinnedAt(
                existingPinnedAt = null,
                backupPinnedAt = 500L,
                mode = BackupRestoreMode.MERGE,
            ),
        )
        assertEquals(
            999L,
            BackupRestoreRepository.resolveRestoredPlaylistPinnedAt(
                existingPinnedAt = 999L,
                backupPinnedAt = 500L,
                mode = BackupRestoreMode.MERGE,
            ),
        )
        assertEquals(
            500L,
            BackupRestoreRepository.resolveRestoredPlaylistPinnedAt(
                existingPinnedAt = 999L,
                backupPinnedAt = 500L,
                mode = BackupRestoreMode.REPLACE,
            ),
        )
        assertNull(
            BackupRestoreRepository.resolveRestoredPlaylistPinnedAt(
                existingPinnedAt = 999L,
                backupPinnedAt = null,
                mode = BackupRestoreMode.REPLACE,
            ),
        )
    }
}

private class TestStreamingJsonWriter(
    private val out: StringBuilder,
) : StreamingJsonWriter {
    private val stack = ArrayDeque<Boolean>() // true = object, false = array
    private val needComma = ArrayDeque<Boolean>()
    private var pendingName = false

    private fun beforeValue() {
        if (pendingName) {
            pendingName = false
            return
        }
        if (needComma.isNotEmpty() && needComma.last()) {
            out.append(',')
        }
        if (needComma.isNotEmpty()) {
            needComma[needComma.lastIndex] = true
        }
    }

    override fun beginObject(): StreamingJsonWriter = apply {
        beforeValue()
        out.append('{')
        stack.addLast(true)
        needComma.addLast(false)
    }

    override fun endObject(): StreamingJsonWriter = apply {
        stack.removeLast()
        needComma.removeLast()
        out.append('}')
    }

    override fun beginArray(): StreamingJsonWriter = apply {
        beforeValue()
        out.append('[')
        stack.addLast(false)
        needComma.addLast(false)
    }

    override fun endArray(): StreamingJsonWriter = apply {
        stack.removeLast()
        needComma.removeLast()
        out.append(']')
    }

    override fun name(name: String): StreamingJsonWriter = apply {
        if (needComma.isNotEmpty() && needComma.last()) {
            out.append(',')
        }
        if (needComma.isNotEmpty()) {
            needComma[needComma.lastIndex] = true
        }
        writeEscapedString(name)
        out.append(':')
        pendingName = true
    }

    override fun value(value: String?): StreamingJsonWriter = apply {
        if (value == null) return nullValue()
        beforeValue()
        writeEscapedString(value)
    }

    override fun value(value: Boolean): StreamingJsonWriter = apply {
        beforeValue()
        out.append(value.toString())
    }

    override fun value(value: Long): StreamingJsonWriter = apply {
        beforeValue()
        out.append(value.toString())
    }

    override fun value(value: Double): StreamingJsonWriter = apply {
        beforeValue()
        out.append(value.toString())
    }

    override fun nullValue(): StreamingJsonWriter = apply {
        beforeValue()
        out.append("null")
    }

    override fun flush() = Unit
    override fun close() = Unit

    private fun writeEscapedString(s: String) {
        out.append('"')
        for (c in s) {
            when (c) {
                '"' -> out.append("\\\"")
                '\\' -> out.append("\\\\")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> out.append(c)
            }
        }
        out.append('"')
    }
}

private class TestStreamingJsonReader(
    private val input: String,
) : StreamingJsonReader {
    private var pos = 0

    private fun skipWs() {
        while (pos < input.length && input[pos].isWhitespace()) pos++
    }

    private fun peekChar(): Char {
        skipWs()
        if (pos >= input.length) throw EOFException("Unexpected end of JSON")
        return input[pos]
    }

    private fun consumeSeparatorIfNeeded() {
        skipWs()
        if (pos < input.length && (input[pos] == ',' || input[pos] == ':')) {
            pos++
        }
    }

    override fun beginObject() {
        if (peekChar() != '{') throw IllegalStateException("Expected {")
        pos++
    }

    override fun endObject() {
        if (peekChar() != '}') throw IllegalStateException("Expected }")
        pos++
    }

    override fun beginArray() {
        if (peekChar() != '[') throw IllegalStateException("Expected [")
        pos++
    }

    override fun endArray() {
        if (peekChar() != ']') throw IllegalStateException("Expected ]")
        pos++
    }

    override fun hasNext(): Boolean {
        skipWs()
        if (pos < input.length && input[pos] == ',') {
            pos++
            skipWs()
        }
        if (pos >= input.length) throw EOFException("Unexpected EOF")
        return input[pos] != '}' && input[pos] != ']'
    }

    override fun peek(): StreamingJsonToken {
        skipWs()
        if (pos >= input.length) return StreamingJsonToken.END_DOCUMENT
        return when (input[pos]) {
            '{' -> StreamingJsonToken.BEGIN_OBJECT
            '}' -> StreamingJsonToken.END_OBJECT
            '[' -> StreamingJsonToken.BEGIN_ARRAY
            ']' -> StreamingJsonToken.END_ARRAY
            '"' -> StreamingJsonToken.STRING
            't', 'f' -> StreamingJsonToken.BOOLEAN
            'n' -> StreamingJsonToken.NULL
            in '0'..'9', '-' -> StreamingJsonToken.NUMBER
            else -> throw IllegalStateException("Unexpected char '${input[pos]}'")
        }
    }

    override fun nextName(): String {
        val name = nextString()
        if (peekChar() != ':') throw IllegalStateException("Expected :")
        pos++
        return name
    }

    override fun nextString(): String {
        if (peekChar() != '"') throw IllegalStateException("Expected string")
        pos++
        val sb = StringBuilder()
        while (pos < input.length) {
            val c = input[pos++]
            when (c) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= input.length) throw EOFException("Unterminated escape")
                    when (val esc = input[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(c)
            }
        }
        throw EOFException("Unterminated string")
    }

    override fun nextBoolean(): Boolean {
        skipWs()
        return if (input.startsWith("true", pos)) {
            pos += 4
            true
        } else if (input.startsWith("false", pos)) {
            pos += 5
            false
        } else {
            throw IllegalStateException("Expected boolean")
        }
    }

    override fun nextNumberAsString(): String {
        skipWs()
        val start = pos
        while (pos < input.length && input[pos] in "0123456789.-+eE") pos++
        if (start == pos) throw IllegalStateException("Expected number")
        return input.substring(start, pos)
    }

    override fun nextLong(): Long = nextNumberAsString().toLong()
    override fun nextInt(): Int = nextNumberAsString().toInt()
    override fun nextDouble(): Double = nextNumberAsString().toDouble()

    override fun nextNull() {
        skipWs()
        if (!input.startsWith("null", pos)) throw IllegalStateException("Expected null")
        pos += 4
    }

    override fun skipValue() {
        when (peek()) {
            StreamingJsonToken.BEGIN_OBJECT -> {
                beginObject()
                while (hasNext()) {
                    nextName()
                    skipValue()
                }
                endObject()
            }
            StreamingJsonToken.BEGIN_ARRAY -> {
                beginArray()
                while (hasNext()) {
                    skipValue()
                }
                endArray()
            }
            StreamingJsonToken.STRING -> nextString()
            StreamingJsonToken.NUMBER -> nextNumberAsString()
            StreamingJsonToken.BOOLEAN -> nextBoolean()
            StreamingJsonToken.NULL -> nextNull()
            else -> throw IllegalStateException("Cannot skip token")
        }
    }

    override fun close() = Unit
}
