@file:OptIn(
    kotlinx.coroutines.ExperimentalCoroutinesApi::class,
    kotlinx.coroutines.FlowPreview::class,
)

package com.example.vayu.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.AlphabetIndexBuilder
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.LibraryFilterBannerState
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.SyncState
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.TrackFilterState
import com.example.vayu.core.model.TrackSortSpec
import com.example.vayu.core.model.TracksAlphabetIndex
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.playback.PlaybackController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TracksUiState(
    val totalVisibleTracks: Int = 0,
    val displayedTracks: List<Track> = emptyList(),
    val alphabetIndex: TracksAlphabetIndex = TracksAlphabetIndex(),
    val sortSpec: TrackSortSpec = TrackSortSpec(),
    val filterState: TrackFilterState = TrackFilterState(),
    val availableGenres: List<String> = emptyList(),
    val availableFolders: List<String> = emptyList(),
    val searchQuery: String = "",
    val isSearchExpanded: Boolean = false,
    val syncState: SyncState = SyncState(),
    val bannerState: LibraryFilterBannerState = LibraryFilterBannerState(),
    val activeTrackId: Long? = null,
)

private data class TracksMetaSnapshot(
    val totalVisibleTracks: Int,
    val syncState: SyncState,
    val bannerState: LibraryFilterBannerState,
    val activeTrackId: Long?,
    val availableGenres: List<String>,
    val availableFolders: List<String>,
)

@HiltViewModel
class TracksViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val isSearchExpanded = MutableStateFlow(false)
    private val filterState = MutableStateFlow(TrackFilterState())
    private val sortSpecFlow = preferencesRepository.observeTrackSortSpec(SortScreen.TRACKS)

    private val debouncedSearchQuery = searchQuery
        .debounce { query -> if (query.isBlank()) 0L else SEARCH_DEBOUNCE_MS }

    private val dbTracksFlow = combine(
        sortSpecFlow,
        filterState,
        debouncedSearchQuery,
    ) { sort, filter, query ->
        Triple(sort, filter, query)
    }.distinctUntilChanged().flatMapLatest { (sort, filter, query) ->
        libraryRepository.observeTracks(sort, filter, query)
    }

    private val metaFlow = combine(
        libraryRepository.trackCount,
        libraryRepository.syncState,
        preferencesRepository.libraryBannerState,
        playbackController.uiState.map { it.currentTrack?.mediaStoreId }.distinctUntilChanged(),
        combine(
            libraryRepository.observeAvailableGenres(),
            libraryRepository.observeAvailableFolders(),
        ) { genres, folders -> genres to folders },
    ) { totalCount, syncState, bannerState, activeTrackId, (genres, folders) ->
        TracksMetaSnapshot(
            totalVisibleTracks = totalCount,
            syncState = syncState,
            bannerState = bannerState,
            activeTrackId = activeTrackId,
            availableGenres = genres,
            availableFolders = folders,
        )
    }

    private val indexedTracksFlow = combine(
        dbTracksFlow,
        sortSpecFlow,
        searchQuery,
    ) { tracks, sortSpec, query ->
        val index = AlphabetIndexBuilder.buildIndex(
            tracks = tracks,
            sortSpec = sortSpec,
            searchQuery = query,
        )
        tracks to index
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<TracksUiState> = combine(
        indexedTracksFlow,
        metaFlow,
        sortSpecFlow,
        filterState,
        combine(searchQuery, isSearchExpanded) { q, exp -> q to exp },
    ) { (tracks, alphabetIndex), meta, sortSpec, filter, (query, expanded) ->
        TracksUiState(
            totalVisibleTracks = meta.totalVisibleTracks,
            displayedTracks = tracks,
            alphabetIndex = alphabetIndex,
            sortSpec = sortSpec,
            filterState = filter,
            availableGenres = meta.availableGenres,
            availableFolders = meta.availableFolders,
            searchQuery = query,
            isSearchExpanded = expanded,
            syncState = meta.syncState,
            bannerState = meta.bannerState,
            activeTrackId = meta.activeTrackId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TracksUiState(),
    )

    fun setSortSpec(spec: TrackSortSpec) {
        viewModelScope.launch {
            preferencesRepository.setTrackSortSpec(SortScreen.TRACKS, spec)
        }
    }

    fun toggleFormatFilter(format: AudioFormat) {
        filterState.update { state ->
            val next = if (format in state.formats) state.formats - format else state.formats + format
            state.copy(formats = next)
        }
    }

    fun toggleGenreFilter(genre: String) {
        filterState.update { state ->
            val existing = state.genres.firstOrNull { it.equals(genre, ignoreCase = true) }
            val next = if (existing != null) state.genres - existing else state.genres + genre
            state.copy(genres = next)
        }
    }

    fun toggleFolderFilter(folderPath: String) {
        filterState.update { state ->
            val existing = state.folders.firstOrNull { it.equals(folderPath, ignoreCase = true) }
            val next = if (existing != null) state.folders - existing else state.folders + folderPath
            state.copy(folders = next)
        }
    }

    fun setFavoritesOnly(enabled: Boolean) {
        filterState.update { it.copy(favoritesOnly = enabled) }
    }

    fun setLosslessOnly(enabled: Boolean) {
        filterState.update { it.copy(losslessOnly = enabled) }
    }

    fun clearAllFilters() {
        filterState.value = TrackFilterState()
    }

    fun clearSearchAndFilters() {
        searchQuery.value = ""
        filterState.value = TrackFilterState()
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
        val list = uiState.value.displayedTracks
        if (list.isNotEmpty()) {
            playbackController.playShuffled(list)
        }
    }

    fun playTrackAt(index: Int) {
        val currentTracks = uiState.value.displayedTracks
        if (index in currentTracks.indices) {
            playbackController.playTracks(currentTracks, index)
        }
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) {
        playbackController.playTracks(tracks, startIndex)
    }

    fun playNextTracks(tracks: List<Track>) {
        playbackController.playNextTracks(tracks)
    }

    fun addTracksToQueue(tracks: List<Track>) {
        playbackController.addTracksToQueue(tracks)
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 150L
    }
}

internal fun filterTracksByQuery(tracks: List<Track>, query: String): List<Track> =
    com.example.vayu.core.model.TrackAndAlbumSorter.filterTracks(
        tracks = tracks,
        filter = TrackFilterState(),
        favoriteIds = emptySet(),
        searchQuery = query,
    )
