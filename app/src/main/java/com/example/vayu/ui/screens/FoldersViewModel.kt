package com.example.vayu.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.FolderHierarchyBuilder
import com.example.vayu.core.model.LibraryFilterBannerState
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.SyncState
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.TrackAndAlbumSorter
import com.example.vayu.core.model.TrackFilterState
import com.example.vayu.core.model.TrackPlayStats
import com.example.vayu.core.model.TrackSortSpec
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

data class FoldersUiState(
    val allTracks: List<Track> = emptyList(),
    val detailSortSpec: TrackSortSpec = TrackSortSpec(),
    val playStats: Map<Long, TrackPlayStats> = emptyMap(),
    val searchQuery: String = "",
    val isSearchExpanded: Boolean = false,
    val syncState: SyncState = SyncState(),
    val bannerState: LibraryFilterBannerState = LibraryFilterBannerState(),
    val activeTrackId: Long? = null,
)

private data class FoldersMetaSnapshot(
    val detailSort: TrackSortSpec,
    val playStats: Map<Long, TrackPlayStats>,
    val searchQuery: String,
    val isSearchExpanded: Boolean,
)

@HiltViewModel
class FoldersViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val isSearchExpanded = MutableStateFlow(false)

    private val metaFlow = combine(
        preferencesRepository.observeTrackSortSpec(SortScreen.FOLDER_DETAIL),
        libraryRepository.observePlayStats(),
        searchQuery,
        isSearchExpanded,
    ) { detailSort, playStats, query, expanded ->
        FoldersMetaSnapshot(
            detailSort = detailSort,
            playStats = playStats,
            searchQuery = query,
            isSearchExpanded = expanded,
        )
    }

    val uiState: StateFlow<FoldersUiState> = combine(
        libraryRepository.tracks,
        metaFlow,
        libraryRepository.syncState,
        preferencesRepository.libraryBannerState,
        playbackController.uiState.map { it.currentTrack?.mediaStoreId }.distinctUntilChanged(),
    ) { tracks, meta, syncState, bannerState, activeTrackId ->
        FoldersUiState(
            allTracks = tracks,
            detailSortSpec = meta.detailSort,
            playStats = meta.playStats,
            searchQuery = meta.searchQuery,
            isSearchExpanded = meta.isSearchExpanded,
            syncState = syncState,
            bannerState = bannerState,
            activeTrackId = activeTrackId,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FoldersUiState(),
    )

    fun folderContents(path: String): FolderHierarchyBuilder.FolderContents {
        val state = uiState.value
        val raw = FolderHierarchyBuilder.buildContents(state.allTracks, path)
        val filteredDirect = TrackAndAlbumSorter.filterTracks(
            tracks = raw.directTracks,
            filter = TrackFilterState(),
            favoriteIds = emptySet(),
            searchQuery = state.searchQuery,
        )
        val sortedDirect = TrackAndAlbumSorter.sortTracks(
            tracks = filteredDirect,
            sortSpec = state.detailSortSpec,
            playStats = state.playStats,
        )
        val filteredRecursive = TrackAndAlbumSorter.filterTracks(
            tracks = raw.allTracksRecursive,
            filter = TrackFilterState(),
            favoriteIds = emptySet(),
            searchQuery = state.searchQuery,
        )
        val sortedRecursive = TrackAndAlbumSorter.sortTracks(
            tracks = filteredRecursive,
            sortSpec = state.detailSortSpec,
            playStats = state.playStats,
        )
        return raw.copy(
            directTracks = sortedDirect,
            allTracksRecursive = sortedRecursive,
        )
    }

    fun setDetailSortSpec(spec: TrackSortSpec) {
        viewModelScope.launch {
            preferencesRepository.setTrackSortSpec(SortScreen.FOLDER_DETAIL, spec)
        }
    }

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

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) {
        playbackController.playTracks(tracks, startIndex)
    }

    fun shuffleTracks(tracks: List<Track>) {
        playbackController.playShuffled(tracks)
    }

    fun playNextTracks(tracks: List<Track>) {
        playbackController.playNextTracks(tracks)
    }

    fun addTracksToQueue(tracks: List<Track>) {
        playbackController.addTracksToQueue(tracks)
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
