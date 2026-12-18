package com.example.vayu.core.backup

object BackupJsonCodec {
    private const val KEY_FORMAT_VERSION = "formatVersion"
    private const val KEY_APP_VERSION_NAME = "appVersionName"
    private const val KEY_CREATED_AT_EPOCH_MS = "createdAtEpochMs"
    private const val KEY_PLAYLISTS = "playlists"
    private const val KEY_FAVOURITES = "favourites"
    private const val KEY_HISTORY = "history"
    private const val KEY_SETTINGS = "settings"
    private const val KEY_SAVED_POSITIONS = "savedPositions"
    private const val KEY_LYRICS_OFFSETS = "lyricsOffsets"

    fun writeBackup(
        writer: StreamingJsonWriter,
        header: BackupHeader,
        playlists: Sequence<BackupPlaylist>,
        favourites: Sequence<BackupTrackRef>,
        history: Sequence<BackupHistoryRow>,
        settings: Sequence<BackupPreferenceEntry>,
        savedPositions: Sequence<BackupSavedPosition> = emptySequence(),
        lyricsOffsets: Sequence<BackupLyricsOffset> = emptySequence(),
    ) {
        writer.beginObject()
        writer.name(KEY_FORMAT_VERSION).value(header.formatVersion.toLong())
        writer.name(KEY_APP_VERSION_NAME).value(header.appVersionName)
        writer.name(KEY_CREATED_AT_EPOCH_MS).value(header.createdAtEpochMs)

        writer.name(KEY_PLAYLISTS).beginArray()
        for (playlist in playlists) {
            writePlaylist(writer, playlist)
        }
        writer.endArray()

        writer.name(KEY_FAVOURITES).beginArray()
        for (fav in favourites) {
            writeTrackRef(writer, fav)
        }
        writer.endArray()

        writer.name(KEY_HISTORY).beginArray()
        for (row in history) {
            writeHistoryRow(writer, row)
        }
        writer.endArray()

        writer.name(KEY_SETTINGS).beginArray()
        for (entry in settings) {
            if (entry.key !in EXCLUDED_BACKUP_PREFERENCE_KEYS) {
                writePreferenceEntry(writer, entry)
            }
        }
        writer.endArray()

        writer.name(KEY_SAVED_POSITIONS).beginArray()
        for (saved in savedPositions) {
            writeSavedPosition(writer, saved)
        }
        writer.endArray()

        writer.name(KEY_LYRICS_OFFSETS).beginArray()
        for (offset in lyricsOffsets) {
            writeLyricsOffset(writer, offset)
        }
        writer.endArray()

        writer.endObject()
        writer.flush()
    }

    /**
     * Reads only until [KEY_FORMAT_VERSION] is found (or the root object ends).
     * Throws [BackupNewerVersionException] if formatVersion > [BACKUP_FORMAT_VERSION],
     * or [BackupInvalidFileException] if empty, malformed, or missing formatVersion.
     */
    fun readFormatVersion(reader: StreamingJsonReader): Int {
        try {
            if (reader.peek() != StreamingJsonToken.BEGIN_OBJECT) {
                throw BackupInvalidFileException("Root JSON must be an object")
            }
            reader.beginObject()
            while (reader.hasNext()) {
                val name = reader.nextName()
                if (name == KEY_FORMAT_VERSION) {
                    if (reader.peek() != StreamingJsonToken.NUMBER) {
                        throw BackupInvalidFileException("formatVersion must be a number")
                    }
                    val version = reader.nextInt()
                    if (version <= 0) {
                        throw BackupInvalidFileException("formatVersion must be positive")
                    }
                    if (version > BACKUP_FORMAT_VERSION) {
                        throw BackupNewerVersionException(version)
                    }
                    return version
                } else {
                    reader.skipValue()
                }
            }
            throw BackupInvalidFileException("Missing formatVersion")
        } catch (e: BackupNewerVersionException) {
            throw e
        } catch (e: BackupInvalidFileException) {
            throw e
        } catch (e: Exception) {
            throw BackupInvalidFileException("Malformed backup file", e)
        }
    }

    suspend fun streamRestore(
        reader: StreamingJsonReader,
        onHeader: suspend (BackupHeader) -> Unit = {},
        onPlaylist: suspend (BackupPlaylist) -> Unit,
        onFavourite: suspend (BackupTrackRef) -> Unit,
        onHistoryRow: suspend (BackupHistoryRow) -> Unit,
        onSetting: suspend (BackupPreferenceEntry) -> Unit,
        onSavedPosition: suspend (BackupSavedPosition) -> Unit = {},
        onLyricsOffset: suspend (BackupLyricsOffset) -> Unit = {},
    ) {
        try {
            if (reader.peek() != StreamingJsonToken.BEGIN_OBJECT) {
                throw BackupInvalidFileException("Root JSON must be an object")
            }
            var formatVersion: Int? = null
            var appVersionName = ""
            var createdAtEpochMs = 0L
            var hasPlaylists = false
            var hasFavourites = false
            var hasHistory = false
            var hasSettings = false
            var headerEmitted = false

            suspend fun emitHeaderIfReady() {
                val v = formatVersion ?: return
                if (!headerEmitted) {
                    headerEmitted = true
                    onHeader(
                        BackupHeader(
                            formatVersion = v,
                            appVersionName = appVersionName,
                            createdAtEpochMs = createdAtEpochMs,
                        ),
                    )
                }
            }

            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    KEY_FORMAT_VERSION -> {
                        if (reader.peek() != StreamingJsonToken.NUMBER) {
                            throw BackupInvalidFileException("formatVersion must be a number")
                        }
                        val version = reader.nextInt()
                        if (version <= 0) {
                            throw BackupInvalidFileException("Invalid formatVersion: $version")
                        }
                        if (version > BACKUP_FORMAT_VERSION) {
                            throw BackupNewerVersionException(version)
                        }
                        formatVersion = version
                    }
                    KEY_APP_VERSION_NAME -> {
                        appVersionName = readNullableString(reader).orEmpty()
                    }
                    KEY_CREATED_AT_EPOCH_MS -> {
                        createdAtEpochMs = readLongOrZero(reader)
                    }
                    KEY_PLAYLISTS -> {
                        if (formatVersion == null) {
                            throw BackupInvalidFileException("formatVersion must precede sections")
                        }
                        emitHeaderIfReady()
                        hasPlaylists = true
                        reader.beginArray()
                        while (reader.hasNext()) {
                            onPlaylist(readPlaylist(reader))
                        }
                        reader.endArray()
                    }
                    KEY_FAVOURITES -> {
                        if (formatVersion == null) {
                            throw BackupInvalidFileException("formatVersion must precede sections")
                        }
                        emitHeaderIfReady()
                        hasFavourites = true
                        reader.beginArray()
                        while (reader.hasNext()) {
                            onFavourite(readTrackRef(reader))
                        }
                        reader.endArray()
                    }
                    KEY_HISTORY -> {
                        if (formatVersion == null) {
                            throw BackupInvalidFileException("formatVersion must precede sections")
                        }
                        emitHeaderIfReady()
                        hasHistory = true
                        reader.beginArray()
                        while (reader.hasNext()) {
                            onHistoryRow(readHistoryRow(reader))
                        }
                        reader.endArray()
                    }
                    KEY_SETTINGS -> {
                        if (formatVersion == null) {
                            throw BackupInvalidFileException("formatVersion must precede sections")
                        }
                        emitHeaderIfReady()
                        hasSettings = true
                        reader.beginArray()
                        while (reader.hasNext()) {
                            readPreferenceEntry(reader)?.let { entry ->
                                if (entry.key !in EXCLUDED_BACKUP_PREFERENCE_KEYS) {
                                    onSetting(entry)
                                }
                            }
                        }
                        reader.endArray()
                    }
                    KEY_SAVED_POSITIONS -> {
                        if (formatVersion == null) {
                            throw BackupInvalidFileException("formatVersion must precede sections")
                        }
                        emitHeaderIfReady()
                        if (reader.peek() == StreamingJsonToken.BEGIN_ARRAY) {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                readSavedPositionOrNull(reader)?.let { onSavedPosition(it) }
                            }
                            reader.endArray()
                        } else {
                            reader.skipValue()
                        }
                    }
                    KEY_LYRICS_OFFSETS -> {
                        if (formatVersion == null) {
                            throw BackupInvalidFileException("formatVersion must precede sections")
                        }
                        emitHeaderIfReady()
                        if (reader.peek() == StreamingJsonToken.BEGIN_ARRAY) {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                readLyricsOffsetOrNull(reader)?.let { onLyricsOffset(it) }
                            }
                            reader.endArray()
                        } else {
                            reader.skipValue()
                        }
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            if (formatVersion == null || (!hasPlaylists && !hasFavourites && !hasHistory && !hasSettings)) {
                throw BackupInvalidFileException("Missing required Vayu backup sections")
            }
            emitHeaderIfReady()
        } catch (e: BackupNewerVersionException) {
            throw e
        } catch (e: BackupInvalidFileException) {
            throw e
        } catch (e: Exception) {
            throw BackupInvalidFileException("Malformed or truncated backup file", e)
        }
    }

    private fun writePlaylist(writer: StreamingJsonWriter, playlist: BackupPlaylist) {
        writer.beginObject()
        writer.name("name").value(playlist.name)
        if (playlist.description != null) {
            writer.name("description").value(playlist.description)
        }
        if (playlist.sortOrder != null) {
            writer.name("sortOrder").value(playlist.sortOrder.toLong())
        }
        if (playlist.createdAt != null) {
            writer.name("createdAt").value(playlist.createdAt)
        }
        if (playlist.updatedAt != null) {
            writer.name("updatedAt").value(playlist.updatedAt)
        }
        if (playlist.pinnedAt != null) {
            writer.name("pinnedAt").value(playlist.pinnedAt)
        }
        writer.name("tracks").beginArray()
        for (track in playlist.tracks) {
            writeTrackRef(writer, track)
        }
        writer.endArray()
        writer.endObject()
    }

    private fun readPlaylist(reader: StreamingJsonReader): BackupPlaylist {
        var name: String? = null
        var description: String? = null
        var sortOrder: Int? = null
        var createdAt: Long? = null
        var updatedAt: Long? = null
        var pinnedAt: Long? = null
        val tracks = mutableListOf<BackupTrackRef>()
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "name" -> name = readNullableString(reader)
                "description" -> description = readNullableString(reader)
                "sortOrder" -> sortOrder = readNullableInt(reader)
                "createdAt" -> createdAt = readNullableLong(reader)
                "updatedAt" -> updatedAt = readNullableLong(reader)
                "pinnedAt" -> pinnedAt = readNullableLong(reader)
                "tracks" -> {
                    reader.beginArray()
                    while (reader.hasNext()) {
                        tracks += readTrackRef(reader)
                    }
                    reader.endArray()
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        val resolvedName = name?.takeIf { it.isNotBlank() }
            ?: throw BackupInvalidFileException("Playlist missing name")
        return BackupPlaylist(
            name = resolvedName,
            description = description,
            sortOrder = sortOrder,
            createdAt = createdAt,
            updatedAt = updatedAt,
            pinnedAt = pinnedAt,
            tracks = tracks,
        )
    }

    private fun writeTrackRef(writer: StreamingJsonWriter, track: BackupTrackRef) {
        writer.beginObject()
        writer.name("filePath").value(track.filePath)
        writer.name("title").value(track.title)
        writer.name("artist").value(track.artist)
        writer.name("album").value(track.album)
        writer.name("durationMs").value(track.durationMs)
        writer.endObject()
    }

    private fun readTrackRef(reader: StreamingJsonReader): BackupTrackRef {
        var filePath = ""
        var title = ""
        var artist = ""
        var album = ""
        var durationMs = 0L
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "filePath" -> filePath = readNullableString(reader).orEmpty()
                "title" -> title = readNullableString(reader).orEmpty()
                "artist" -> artist = readNullableString(reader).orEmpty()
                "album" -> album = readNullableString(reader).orEmpty()
                "durationMs" -> durationMs = readLongOrZero(reader)
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return BackupTrackRef(
            filePath = filePath,
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
        )
    }

    private fun writeHistoryRow(writer: StreamingJsonWriter, row: BackupHistoryRow) {
        writer.beginObject()
        writer.name("startedAt").value(row.startedAt)
        writer.name("utcOffsetMinutes").value(row.utcOffsetMinutes.toLong())
        writer.name("listenedMs").value(row.listenedMs)
        writer.name("durationMs").value(row.durationMs)
        writer.name("endReason").value(row.endReason)
        writer.name("counted").value(row.counted)
        if (row.trackAddedAt != null) {
            writer.name("trackAddedAt").value(row.trackAddedAt)
        } else {
            writer.name("trackAddedAt").nullValue()
        }
        if (row.genre != null) {
            writer.name("genre").value(row.genre)
        } else {
            writer.name("genre").nullValue()
        }
        writer.name("track")
        writeTrackRef(writer, row.track)
        writer.endObject()
    }

    private fun readHistoryRow(reader: StreamingJsonReader): BackupHistoryRow {
        var startedAt = 0L
        var utcOffsetMinutes = 0
        var listenedMs = 0L
        var durationMs = 0L
        var endReason = "STOPPED"
        var counted = false
        var trackAddedAt: Long? = null
        var genre: String? = null
        var track = BackupTrackRef("", "", "", "", 0L)
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "startedAt" -> startedAt = readLongOrZero(reader)
                "utcOffsetMinutes" -> utcOffsetMinutes = readNullableInt(reader) ?: 0
                "listenedMs" -> listenedMs = readLongOrZero(reader)
                "durationMs" -> durationMs = readLongOrZero(reader)
                "endReason" -> endReason = readNullableString(reader) ?: "STOPPED"
                "counted" -> counted = if (reader.peek() == StreamingJsonToken.BOOLEAN) reader.nextBoolean() else { reader.skipValue(); false }
                "trackAddedAt" -> trackAddedAt = readNullableLong(reader)
                "genre" -> genre = readNullableString(reader)
                "track" -> track = readTrackRef(reader)
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return BackupHistoryRow(
            startedAt = startedAt,
            utcOffsetMinutes = utcOffsetMinutes,
            listenedMs = listenedMs,
            durationMs = durationMs,
            endReason = endReason,
            counted = counted,
            trackAddedAt = trackAddedAt,
            genre = genre,
            track = track,
        )
    }

    private fun writePreferenceEntry(writer: StreamingJsonWriter, entry: BackupPreferenceEntry) {
        writer.beginObject()
        writer.name("key").value(entry.key)
        writer.name("type").value(entry.type.wireTag)
        writer.name("value")
        when (entry.type) {
            BackupPreferenceType.BOOLEAN -> writer.value(entry.value as Boolean)
            BackupPreferenceType.INT -> writer.value((entry.value as Number).toLong())
            BackupPreferenceType.LONG -> writer.value((entry.value as Number).toLong())
            BackupPreferenceType.FLOAT -> writer.value((entry.value as Number).toDouble())
            BackupPreferenceType.DOUBLE -> writer.value((entry.value as Number).toDouble())
            BackupPreferenceType.STRING -> writer.value(entry.value as String)
            BackupPreferenceType.STRING_SET -> {
                writer.beginArray()
                @Suppress("UNCHECKED_CAST")
                for (item in (entry.value as Set<String>)) {
                    writer.value(item)
                }
                writer.endArray()
            }
        }
        writer.endObject()
    }

    private fun readPreferenceEntry(reader: StreamingJsonReader): BackupPreferenceEntry? {
        var key: String? = null
        var typeTag: String? = null
        var rawBoolean: Boolean? = null
        var rawNumberStr: String? = null
        var rawString: String? = null
        var rawSet: Set<String>? = null
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "key" -> key = readNullableString(reader)
                "type" -> typeTag = readNullableString(reader)
                "value" -> {
                    when (reader.peek()) {
                        StreamingJsonToken.BOOLEAN -> rawBoolean = reader.nextBoolean()
                        StreamingJsonToken.NUMBER -> rawNumberStr = reader.nextNumberAsString()
                        StreamingJsonToken.STRING -> rawString = reader.nextString()
                        StreamingJsonToken.BEGIN_ARRAY -> {
                            val set = linkedSetOf<String>()
                            reader.beginArray()
                            while (reader.hasNext()) {
                                readNullableString(reader)?.let { set += it }
                            }
                            reader.endArray()
                            rawSet = set
                        }
                        else -> reader.skipValue()
                    }
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        val k = key?.takeIf { it.isNotBlank() } ?: return null
        val type = typeTag?.let { BackupPreferenceType.fromWireTag(it) } ?: return null
        val typedValue: Any = when (type) {
            BackupPreferenceType.BOOLEAN -> rawBoolean ?: return null
            BackupPreferenceType.INT -> rawNumberStr?.toIntOrNull() ?: rawNumberStr?.toDoubleOrNull()?.toInt() ?: return null
            BackupPreferenceType.LONG -> rawNumberStr?.toLongOrNull() ?: rawNumberStr?.toDoubleOrNull()?.toLong() ?: return null
            BackupPreferenceType.FLOAT -> rawNumberStr?.toFloatOrNull() ?: return null
            BackupPreferenceType.DOUBLE -> rawNumberStr?.toDoubleOrNull() ?: return null
            BackupPreferenceType.STRING -> rawString ?: return null
            BackupPreferenceType.STRING_SET -> rawSet ?: return null
        }
        return BackupPreferenceEntry(key = k, type = type, value = typedValue)
    }

    private fun writeSavedPosition(writer: StreamingJsonWriter, saved: BackupSavedPosition) {
        writer.beginObject()
        writer.name("positionMs").value(saved.positionMs)
        writer.name("savedAt").value(saved.savedAt)
        writer.name("track")
        writeTrackRef(writer, saved.track)
        writer.endObject()
    }

    private fun readSavedPositionOrNull(reader: StreamingJsonReader): BackupSavedPosition? {
        if (reader.peek() != StreamingJsonToken.BEGIN_OBJECT) {
            reader.skipValue()
            return null
        }
        return runCatching {
            var positionMs: Long? = null
            var savedAt = 0L
            var track: BackupTrackRef? = null
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "positionMs" -> positionMs = readNullableLong(reader)
                    "savedAt" -> savedAt = readLongOrZero(reader)
                    "track" -> track = if (reader.peek() == StreamingJsonToken.BEGIN_OBJECT) {
                        readTrackRef(reader)
                    } else {
                        reader.skipValue()
                        null
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            val pos = positionMs ?: return@runCatching null
            val ref = track ?: return@runCatching null
            BackupSavedPosition(positionMs = pos, savedAt = savedAt, track = ref)
        }.getOrNull()
    }

    private fun writeLyricsOffset(writer: StreamingJsonWriter, offset: BackupLyricsOffset) {
        writer.beginObject()
        writer.name("offsetMs").value(offset.offsetMs)
        writer.name("track")
        writeTrackRef(writer, offset.track)
        writer.endObject()
    }

    private fun readLyricsOffsetOrNull(reader: StreamingJsonReader): BackupLyricsOffset? {
        if (reader.peek() != StreamingJsonToken.BEGIN_OBJECT) {
            reader.skipValue()
            return null
        }
        return runCatching {
            var offsetMs: Long? = null
            var track: BackupTrackRef? = null
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "offsetMs" -> offsetMs = readNullableLong(reader)
                    "track" -> track = if (reader.peek() == StreamingJsonToken.BEGIN_OBJECT) {
                        readTrackRef(reader)
                    } else {
                        reader.skipValue()
                        null
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            val off = offsetMs ?: return@runCatching null
            val ref = track ?: return@runCatching null
            BackupLyricsOffset(offsetMs = off, track = ref)
        }.getOrNull()
    }

    private fun readNullableString(reader: StreamingJsonReader): String? =
        if (reader.peek() == StreamingJsonToken.NULL) {
            reader.nextNull()
            null
        } else if (reader.peek() == StreamingJsonToken.STRING) {
            reader.nextString()
        } else {
            reader.skipValue()
            null
        }

    private fun readNullableInt(reader: StreamingJsonReader): Int? =
        if (reader.peek() == StreamingJsonToken.NULL) {
            reader.nextNull()
            null
        } else if (reader.peek() == StreamingJsonToken.NUMBER) {
            reader.nextInt()
        } else {
            reader.skipValue()
            null
        }

    private fun readNullableLong(reader: StreamingJsonReader): Long? =
        if (reader.peek() == StreamingJsonToken.NULL) {
            reader.nextNull()
            null
        } else if (reader.peek() == StreamingJsonToken.NUMBER) {
            reader.nextLong()
        } else {
            reader.skipValue()
            null
        }

    private fun readLongOrZero(reader: StreamingJsonReader): Long =
        readNullableLong(reader) ?: 0L
}
