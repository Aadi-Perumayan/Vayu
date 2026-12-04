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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TracksUiState(
    val allTracks: List<Track> = emptyList(),
    val filteredTracks: List<Track> = emptyList(),
    val searchQuery: String = "",
    val isSearchExpanded: Boolean = false,
    val syncState: SyncState = SyncState(),
    val bannerState: LibraryFilterBannerState = LibraryFilterBannerState(),
    val activeTrackId: Long? = null,
)

private data class TracksMetaSnapshot(
    val syncState: SyncState,
    val bannerState: LibraryFilterBannerState,
    val activeTrackId: Long?,
)

@HiltViewModel
class TracksViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    preferencesRepository: PreferencesRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val isSearchExpanded = MutableStateFlow(false)

    private val metaFlow = combine(
        libraryRepository.syncState,
        preferencesRepository.libraryBannerState,
        playbackController.uiState.map { it.currentTrack?.mediaStoreId }.distinctUntilChanged(),
    ) { syncState, bannerState, activeTrackId ->
        TracksMetaSnapshot(
            syncState = syncState,
            bannerState = bannerState,
            activeTrackId = activeTrackId,
        )
    }

    val uiState: StateFlow<TracksUiState> = combine(
        libraryRepository.tracks,
        metaFlow,
        searchQuery,
        isSearchExpanded,
    ) { tracks, meta, query, expanded ->
        val filtered = filterTracksByQuery(tracks, query)
        TracksUiState(
            allTracks = tracks,
            filteredTracks = filtered,
            searchQuery = query,
            isSearchExpanded = expanded,
            syncState = meta.syncState,
            bannerState = meta.bannerState,
            activeTrackId = meta.activeTrackId,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TracksUiState(),
    )

    fun setSearchExpanded(expanded: Boolean) {
        isSearchExpanded.value = expanded
        if (!expanded) {
            searchQuery.value = ""
        }
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun clearSearch() {
        searchQuery.value = ""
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

    fun shuffleAll() {
        val list = uiState.value.filteredTracks.ifEmpty { uiState.value.allTracks }
        if (list.isNotEmpty()) {
            playbackController.playShuffled(list)
        }
    }

    fun playTrackAt(index: Int) {
        val currentTracks = uiState.value.filteredTracks
        if (index in currentTracks.indices) {
            playbackController.playTracks(currentTracks, index)
        }
    }
}

internal fun filterTracksByQuery(tracks: List<Track>, query: String): List<Track> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return tracks
    return tracks.filter { track ->
        track.title.contains(trimmed, ignoreCase = true) ||
            track.artist.contains(trimmed, ignoreCase = true) ||
            track.album.contains(trimmed, ignoreCase = true) ||
            (track.albumArtist?.contains(trimmed, ignoreCase = true) == true) ||
            track.relativePath.contains(trimmed, ignoreCase = true) ||
            (track.genre?.contains(trimmed, ignoreCase = true) == true)
    }
}
