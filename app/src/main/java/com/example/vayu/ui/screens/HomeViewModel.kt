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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val isLibraryLoaded: Boolean = false,
    val trackCount: Int = 0,
    val recentTracks: List<Track> = emptyList(),
    val recentlyAddedTracks: List<Track> = emptyList(),
    val favoriteCount: Int = 0,
    val syncState: SyncState = SyncState(),
    val bannerState: LibraryFilterBannerState = LibraryFilterBannerState(),
    val activeTrackId: Long? = null,
)

private data class HomeTracksSnapshot(
    val trackCount: Int,
    val recentTracks: List<Track>,
    val recentlyAddedTracks: List<Track>,
    val favoriteCount: Int,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    preferencesRepository: PreferencesRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val librarySnapshotFlow = combine(
        libraryRepository.trackCount,
        libraryRepository.observeRecentlyPlayed(limit = 10),
        libraryRepository.observeRecentlyAdded(limit = 12),
        libraryRepository.favoriteCount,
    ) { trackCount, recentTracks, recentlyAddedTracks, favoriteCount ->
        HomeTracksSnapshot(
            trackCount = trackCount,
            recentTracks = recentTracks,
            recentlyAddedTracks = recentlyAddedTracks,
            favoriteCount = favoriteCount,
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        librarySnapshotFlow,
        libraryRepository.syncState,
        preferencesRepository.libraryBannerState,
        playbackController.uiState.map { it.currentTrack?.mediaStoreId }.distinctUntilChanged(),
    ) { snapshot, syncState, bannerState, activeTrackId ->
        HomeUiState(
            isLibraryLoaded = true,
            trackCount = snapshot.trackCount,
            recentTracks = snapshot.recentTracks,
            recentlyAddedTracks = snapshot.recentlyAddedTracks,
            favoriteCount = snapshot.favoriteCount,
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
        viewModelScope.launch {
            val tracks = libraryRepository.tracks.first()
            if (tracks.isNotEmpty()) {
                playbackController.playShuffled(tracks)
            }
        }
    }

    fun playRecentAt(index: Int) {
        val recents = uiState.value.recentTracks
        if (index in recents.indices) {
            playbackController.playTracks(recents, index)
        }
    }

    fun playRecentlyAddedAt(index: Int) {
        val added = uiState.value.recentlyAddedTracks
        if (index in added.indices) {
            playbackController.playTracks(added, index)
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
