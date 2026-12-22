package com.example.vayu.core.backup

const val BACKUP_FORMAT_VERSION: Int = 1

/**
 * Preference keys excluded from backup export and restore:
 * - Onboarding and first-run flags (`intro_seen`, `has_seen_welcome`, `has_prompted_notifications`,
 *   `has_seen_scope_explanation`) so a restored device still respects local permissions/prompts.
 * - Transient playback position (`queue_current_index`, `queue_position_ms`) which refers to a
 *   device-local queue state.
 * - Recap shown markers (`recap_last_shown_period`) so recap state stays local to each install.
 * - Any future keys holding a content URI or persisted URI permission should also be added here.
 */
val EXCLUDED_BACKUP_PREFERENCE_KEYS: Set<String> = setOf(
    "intro_seen",
    "has_seen_welcome",
    "has_prompted_notifications",
    "has_seen_scope_explanation",
    "queue_current_index",
    "queue_position_ms",
    "queue_source_playlist_id",
    "recap_last_shown_period",
)

data class BackupTrackRef(
    val filePath: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
)

data class BackupPlaylist(
    val name: String,
    val description: String? = null,
    val sortOrder: Int? = null,
    val createdAt: Long? = null,
    val updatedAt: Long? = null,
    val pinnedAt: Long? = null,
    val tracks: List<BackupTrackRef>,
)

data class BackupHistoryRow(
    val startedAt: Long,
    val utcOffsetMinutes: Int,
    val listenedMs: Long,
    val durationMs: Long,
    val endReason: String,
    val counted: Boolean,
    val trackAddedAt: Long?,
    val genre: String?,
    val track: BackupTrackRef,
)

data class BackupSavedPosition(
    val positionMs: Long,
    val savedAt: Long,
    val track: BackupTrackRef,
)

data class BackupLyricsOffset(
    val offsetMs: Long,
    val track: BackupTrackRef,
)

enum class BackupPreferenceType(val wireTag: String) {
    BOOLEAN("boolean"),
    INT("int"),
    LONG("long"),
    FLOAT("float"),
    DOUBLE("double"),
    STRING("string"),
    STRING_SET("stringSet");

    companion object {
        fun fromWireTag(tag: String): BackupPreferenceType? =
            entries.firstOrNull { it.wireTag == tag }
    }
}

data class BackupPreferenceEntry(
    val key: String,
    val type: BackupPreferenceType,
    val value: Any,
)

data class BackupHeader(
    val formatVersion: Int = BACKUP_FORMAT_VERSION,
    val appVersionName: String,
    val createdAtEpochMs: Long,
)

enum class BackupRestoreMode {
    MERGE,
    REPLACE,
}

data class BackupRestoreSummary(
    val playlistsRestored: Int,
    val favouritesRestored: Int,
    val playsRestored: Int,
    val skippedTracks: Int,
)

class BackupNewerVersionException(val fileVersion: Int) :
    Exception("Backup format version $fileVersion is newer than supported $BACKUP_FORMAT_VERSION")

class BackupInvalidFileException(message: String, cause: Throwable? = null) :
    Exception(message, cause)
