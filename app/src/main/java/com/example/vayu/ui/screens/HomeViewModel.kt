package com.example.vayu.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.LibraryFilterBannerState
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.SyncState
import com.example.vayu.core.model.Track
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.playback.PlaybackController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val allTracks: List<Track> = emptyList(),
    val recentTracks: List<Track> = emptyList(),
    val syncState: SyncState = SyncState(),
    val bannerState: LibraryFilterBannerState = LibraryFilterBannerState(),
    val activeTrackId: Long? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    preferencesRepository: PreferencesRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        libraryRepository.tracks,
        libraryRepository.observeRecentlyPlayed(limit = 10),
        libraryRepository.syncState,
        preferencesRepository.libraryBannerState,
        playbackController.uiState.map { it.currentTrack?.mediaStoreId }.distinctUntilChanged(),
    ) { allTracks, recentTracks, syncState, bannerState, activeTrackId ->
        HomeUiState(
            allTracks = allTracks,
            recentTracks = recentTracks,
            syncState = syncState,
            bannerState = bannerState,
            activeTrackId = activeTrackId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun shuffleAll() {
        val tracks = uiState.value.allTracks
        if (tracks.isNotEmpty()) {
            playbackController.playShuffled(tracks)
        }
    }

    fun playRecentAt(index: Int) {
        val recents = uiState.value.recentTracks
        if (index in recents.indices) {
            playbackController.playTracks(recents, index)
        }
    }

    fun scanLibrary() {
        viewModelScope.launch {
            libraryRepository.syncLibrary()
        }
    }

    fun showAllMusic() {
        viewModelScope.launch {
            libraryRepository.setScopeMode(LibraryScopeMode.ALL)
        }
    }
}
