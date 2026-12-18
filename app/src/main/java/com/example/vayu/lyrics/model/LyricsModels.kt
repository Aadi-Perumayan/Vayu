package com.example.vayu.lyrics.model

import androidx.compose.runtime.Immutable
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.Track

@Immutable
data class LyricsLine(
    val timeMs: Long,
    val text: String,
)

enum class MatchQuality(val label: String) {
    EXACT("Exact match"),
    NORMALIZED("Normalized match"),
    FALLBACK("Fallback match"),
    USER("User provided"),
}

enum class LyricsDisplayStatus {
    IDLE,
    LOADING,
    LOADED,
    INSTRUMENTAL,
    NOT_FOUND,
    OFFLINE,
}

@Immutable
data class LyricsPayload(
    val plainText: String? = null,
    val syncedLrc: String? = null,
    val isInstrumental: Boolean = false,
    val sourceId: String,
    val sourceLabel: String,
    val matchQuality: MatchQuality = MatchQuality.EXACT,
    val isUserProvided: Boolean = false,
) {
    val hasSynced: Boolean
        get() = !syncedLrc.isNullOrBlank()

    val hasPlain: Boolean
        get() = !plainText.isNullOrBlank()

    val hasLyricsText: Boolean
        get() = hasSynced || hasPlain
}

@Immutable
data class LyricsCandidate(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationMs: Long? = null,
    val isSynced: Boolean,
    val isInstrumental: Boolean = false,
    val matchQuality: MatchQuality,
    val sourceId: String,
    val sourceLabel: String,
    val payload: LyricsPayload,
)

data class LyricsQuery(
    val mediaStoreId: Long,
    val contentUri: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val format: AudioFormat,
    val displayName: String,
    val relativePath: String,
) {
    fun hasSearchableOnlineMetadata(): Boolean =
        title.isNotBlank() &&
            artist.isNotBlank() &&
            !artist.equals("Unknown Artist", ignoreCase = true)

    companion object {
        fun fromTrack(track: Track): LyricsQuery = LyricsQuery(
            mediaStoreId = track.mediaStoreId,
            contentUri = track.contentUri,
            title = track.title,
            artist = track.artist,
            album = track.album,
            durationMs = track.durationMs,
            format = track.format,
            displayName = track.displayName,
            relativePath = track.relativePath,
        )
    }
}

@Immutable
data class LyricsProviderInfo(
    val id: String,
    val displayName: String,
    val description: String,
    val isUnofficial: Boolean = false,
    val isEnabled: Boolean = true,
)

@Immutable
data class LyricsUiState(
    val trackId: Long? = null,
    val status: LyricsDisplayStatus = LyricsDisplayStatus.IDLE,
    val syncedLines: List<LyricsLine> = emptyList(),
    val plainLines: List<String> = emptyList(),
    val isSynced: Boolean = false,
    val sourceLabel: String? = null,
    val isUserProvided: Boolean = false,
    val matchQuality: MatchQuality? = null,
    val isLoadingCandidates: Boolean = false,
    val candidates: List<LyricsCandidate> = emptyList(),
    val candidatesError: String? = null,
    val offsetMs: Long = 0L,
)
