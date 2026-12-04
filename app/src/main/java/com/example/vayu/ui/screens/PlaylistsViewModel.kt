package com.example.vayu.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.Playlist
import com.example.vayu.core.model.Track
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PlaylistDetails
import com.example.vayu.data.repository.PlaylistRepository
import com.example.vayu.playback.PlaybackController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MultiDuplicateState(
    val playlistId: Long,
    val selectedTracks: List<Track>,
    val duplicateCount: Int,
    val existingIds: Set<Long>,
)

data class PlaylistsUiState(
    val playlists: List<Playlist> = emptyList(),
    val allTracks: List<Track> = emptyList(),
    val activeTrackId: Long? = null,
    val pendingMultiDuplicate: MultiDuplicateState? = null,
)

@HiltViewModel
class PlaylistsViewModel @Inject constructor(
    private val playlistRepository: PlaylistRepository,
    libraryRepository: LibraryRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val _pendingMultiDuplicate = MutableStateFlow<MultiDuplicateState?>(null)

    val uiState: StateFlow<PlaylistsUiState> = combine(
        playlistRepository.observePlaylists(),
        libraryRepository.tracks,
        playbackController.uiState,
        _pendingMultiDuplicate,
    ) { playlists, allTracks, playback, pendingDuplicate ->
        PlaylistsUiState(
            playlists = playlists,
            allTracks = allTracks,
            activeTrackId = playback.currentTrack?.mediaStoreId,
            pendingMultiDuplicate = pendingDuplicate,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlaylistsUiState(),
    )

    fun observePlaylistDetails(playlistId: Long): Flow<PlaylistDetails?> =
        playlistRepository.observePlaylistDetails(playlistId)

    fun createPlaylist(name: String, description: String?) {
        if (name.isBlank()) return
        viewModelScope.launch {
            playlistRepository.createPlaylist(name, description)
        }
    }

    fun renamePlaylist(playlistId: Long, name: String, description: String?) {
        if (name.isBlank()) return
        viewModelScope.launch {
            playlistRepository.renamePlaylist(playlistId, name, description)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlistId)
        }
    }

    fun addTracksToPlaylist(playlistId: Long, tracks: List<Track>) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            val existingIds = playlistRepository.getPlaylistTrackIds(playlistId).toSet()
            val duplicates = tracks.filter { it.mediaStoreId in existingIds }
            if (duplicates.isNotEmpty()) {
                _pendingMultiDuplicate.value = MultiDuplicateState(
                    playlistId = playlistId,
                    selectedTracks = tracks,
                    duplicateCount = duplicates.size,
                    existingIds = existingIds,
                )
            } else {
                playlistRepository.addTracksToPlaylist(playlistId, tracks)
            }
        }
    }

    fun confirmAddAllDuplicates() {
        val pending = _pendingMultiDuplicate.value ?: return
        _pendingMultiDuplicate.value = null
        viewModelScope.launch {
            playlistRepository.addTracksToPlaylist(pending.playlistId, pending.selectedTracks)
        }
    }

    fun confirmSkipDuplicates() {
        val pending = _pendingMultiDuplicate.value ?: return
        _pendingMultiDuplicate.value = null
        val nonDuplicates = pending.selectedTracks.filter { it.mediaStoreId !in pending.existingIds }
        if (nonDuplicates.isNotEmpty()) {
            viewModelScope.launch {
                playlistRepository.addTracksToPlaylist(pending.playlistId, nonDuplicates)
            }
        }
    }

    fun dismissMultiDuplicatePrompt() {
        _pendingMultiDuplicate.value = null
    }

    fun moveTrack(playlistId: Long, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            playlistRepository.moveTrack(playlistId, fromIndex, toIndex)
        }
    }

    fun removeTrack(playlistId: Long, entryId: Long) {
        viewModelScope.launch {
            playlistRepository.removeTrack(playlistId, entryId)
        }
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) {
        playbackController.playTracks(tracks, startIndex)
    }

    fun shuffleTracks(tracks: List<Track>) {
        playbackController.playShuffled(tracks)
    }
}
