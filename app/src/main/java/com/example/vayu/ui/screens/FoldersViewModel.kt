package com.example.vayu.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.FolderHierarchyBuilder
import com.example.vayu.core.model.SyncState
import com.example.vayu.core.model.Track
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.playback.PlaybackController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FoldersUiState(
    val allTracks: List<Track> = emptyList(),
    val syncState: SyncState = SyncState(),
    val activeTrackId: Long? = null,
)

@HiltViewModel
class FoldersViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    val uiState: StateFlow<FoldersUiState> = combine(
        libraryRepository.tracks,
        libraryRepository.syncState,
        playbackController.uiState,
    ) { tracks, syncState, playback ->
        FoldersUiState(
            allTracks = tracks,
            syncState = syncState,
            activeTrackId = playback.currentTrack?.mediaStoreId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FoldersUiState(),
    )

    fun folderContents(path: String): FolderHierarchyBuilder.FolderContents =
        FolderHierarchyBuilder.buildContents(uiState.value.allTracks, path)

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) {
        playbackController.playTracks(tracks, startIndex)
    }

    fun shuffleTracks(tracks: List<Track>) {
        playbackController.playShuffled(tracks)
    }

    fun scanLibrary() {
        viewModelScope.launch {
            libraryRepository.syncLibrary()
        }
    }
}
