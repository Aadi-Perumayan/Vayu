package com.example.vayu.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.AlphabetIndexBuilder
import com.example.vayu.core.model.ArtistSummary
import com.example.vayu.core.model.LibraryFilterBannerState
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.SyncState
import com.example.vayu.core.model.TracksAlphabetIndex
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ArtistsUiState(
    val artists: List<ArtistSummary> = emptyList(),
    val alphabetIndex: TracksAlphabetIndex = TracksAlphabetIndex(),
    val syncState: SyncState = SyncState(),
    val bannerState: LibraryFilterBannerState = LibraryFilterBannerState(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ArtistsViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val hasBeenVisible = MutableStateFlow(false)

    private val artistsFlow = hasBeenVisible.flatMapLatest { visible ->
        if (visible) libraryRepository.observeArtistSummaries() else emptyFlow()
    }

    val uiState: StateFlow<ArtistsUiState> = combine(
        artistsFlow,
        libraryRepository.syncState,
        preferencesRepository.libraryBannerState,
    ) { artists, syncState, bannerState ->
        ArtistsUiState(
            artists = artists,
            alphabetIndex = AlphabetIndexBuilder.buildIndexForNames(artists.map { it.name }),
            syncState = syncState,
            bannerState = bannerState,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ArtistsUiState(),
    )

    fun setTabVisible(visible: Boolean) {
        if (visible && !hasBeenVisible.value) {
            hasBeenVisible.value = true
        }
    }

    fun scanLibrary() {
        viewModelScope.launch {
            libraryRepository.syncLibrary()
        }
    }

    fun showAllMusic() {
        viewModelScope.launch {
            preferencesRepository.setLibraryScopeMode(LibraryScopeMode.ALL)
        }
    }
}
