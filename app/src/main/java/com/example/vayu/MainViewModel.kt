package com.example.vayu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.Playlist
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.Track
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PlaylistRepository
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.lyrics.session.LyricsSessionCoordinator
import com.example.vayu.playback.EmbeddedArtworkLoader
import com.example.vayu.playback.PlaybackController
import com.example.vayu.playback.PlaybackUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SingleDuplicateState(
    val playlistId: Long,
    val track: Track,
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val playlistRepository: PlaylistRepository,
    val playbackController: PlaybackController,
    val embeddedArtworkLoader: EmbeddedArtworkLoader,
    val lyricsSessionCoordinator: LyricsSessionCoordinator,
) : ViewModel() {

    private var syncTriggeredForSession = false

    private val _pendingDuplicate = MutableStateFlow<SingleDuplicateState?>(null)
    val pendingDuplicate: StateFlow<SingleDuplicateState?> = _pendingDuplicate.asStateFlow()

    val themeMode: StateFlow<ThemeMode> = preferencesRepository.themeMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemeMode.SYSTEM,
        )

    val hasPromptedNotificationPermission: StateFlow<Boolean> =
        preferencesRepository.hasPromptedNotificationPermission
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = true,
            )

    val playlists: StateFlow<List<Playlist>> = playlistRepository.observePlaylists()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val scopeConfig: StateFlow<LibraryScopeConfig> = preferencesRepository.libraryScopeConfig
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LibraryScopeConfig(),
        )

    val playbackState: StateFlow<PlaybackUiState> = playbackController.uiState

    fun onAudioPermissionGranted() {
        playbackController.ensureConnected()
        if (!syncTriggeredForSession) {
            syncTriggeredForSession = true
            viewModelScope.launch {
                libraryRepository.syncLibrary()
            }
        }
    }

    fun markNotificationPermissionPrompted() {
        viewModelScope.launch {
            preferencesRepository.setHasPromptedNotificationPermission(true)
        }
    }

    fun addTrackToPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            val existingIds = playlistRepository.getPlaylistTrackIds(playlistId)
            if (track.mediaStoreId in existingIds) {
                _pendingDuplicate.value = SingleDuplicateState(playlistId, track)
            } else {
                playlistRepository.addTracksToPlaylist(playlistId, listOf(track))
            }
        }
    }

    fun confirmAddDuplicate() {
        val pending = _pendingDuplicate.value ?: return
        _pendingDuplicate.value = null
        viewModelScope.launch {
            playlistRepository.addTracksToPlaylist(pending.playlistId, listOf(pending.track))
        }
    }

    fun dismissDuplicatePrompt() {
        _pendingDuplicate.value = null
    }

    fun createPlaylistWithTrack(name: String, description: String?, track: Track) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = playlistRepository.createPlaylist(name, description)
            playlistRepository.addTracksToPlaylist(id, listOf(track))
        }
    }
}
