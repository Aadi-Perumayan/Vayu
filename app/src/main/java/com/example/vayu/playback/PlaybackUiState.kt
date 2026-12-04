package com.example.vayu.playback

import androidx.compose.runtime.Immutable
import com.example.vayu.core.model.RepeatMode
import com.example.vayu.core.model.TechnicalAudioInfo
import com.example.vayu.core.model.Track

@Immutable
data class QueueEntry(
    val queueUid: Long,
    val track: Track,
)

@Immutable
data class PlaybackUiState(
    val queue: List<QueueEntry> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val currentTrackAudioInfo: TechnicalAudioInfo? = null,
    val quietMessage: String? = null,
) {
    val currentTrack: Track?
        get() = queue.getOrNull(currentIndex)?.track

    val isLoaded: Boolean
        get() = queue.isNotEmpty() && currentTrack != null

    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}
