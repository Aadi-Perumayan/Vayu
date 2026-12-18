package com.example.vayu.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.AlbumSortSpec
import com.example.vayu.core.model.AlbumSummary
import com.example.vayu.core.model.AlphabeticalSort
import com.example.vayu.core.model.FolderHierarchyBuilder
import com.example.vayu.core.model.LibraryFilterBannerState
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.SyncState
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.TrackAndAlbumSorter
import com.example.vayu.core.model.TrackPlayStats
import com.example.vayu.core.model.TrackSortSpec
import com.example.vayu.core.model.albumGroupingKey
import com.example.vayu.core.model.artistGroupingKey
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.playback.PlaybackController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AlbumsUiState(
    val albums: List<AlbumSummary> = emptyList(),
    val allTracks: List<Track> = emptyList(),
    val albumSortSpec: AlbumSortSpec = AlbumSortSpec(),
    val detailSortSpec: TrackSortSpec = TrackSortSpec(),
    val playStats: Map<Long, TrackPlayStats> = emptyMap(),
    val syncState: SyncState = SyncState(),
    val bannerState: LibraryFilterBannerState = LibraryFilterBannerState(),
    val activeTrackId: Long? = null,
)

private data class AlbumsSortSnapshot(
    val albumSort: AlbumSortSpec,
    val detailSort: TrackSortSpec,
    val playStats: Map<Long, TrackPlayStats>,
)

@HiltViewModel
class AlbumsViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val sortAndStatsFlow = combine(
        preferencesRepository.albumsSortSpec,
        preferencesRepository.observeTrackSortSpec(SortScreen.ALBUM_DETAIL),
        libraryRepository.observePlayStats(),
    ) { albumSort, detailSort, playStats ->
        AlbumsSortSnapshot(
            albumSort = albumSort,
            detailSort = detailSort,
            playStats = playStats,
        )
    }

    val uiState: StateFlow<AlbumsUiState> = combine(
        libraryRepository.tracks,
        sortAndStatsFlow,
        libraryRepository.syncState,
        preferencesRepository.libraryBannerState,
        playbackController.uiState.map { it.currentTrack?.mediaStoreId }.distinctUntilChanged(),
    ) { tracks, sortAndStats, syncState, bannerState, activeTrackId ->
        val rawAlbums = FolderHierarchyBuilder.buildAlbums(tracks)
        val sortedAlbums = TrackAndAlbumSorter.sortAlbums(rawAlbums, sortAndStats.albumSort)
        AlbumsUiState(
            albums = sortedAlbums,
            allTracks = tracks,
            albumSortSpec = sortAndStats.albumSort,
            detailSortSpec = sortAndStats.detailSort,
            playStats = sortAndStats.playStats,
            syncState = syncState,
            bannerState = bannerState,
            activeTrackId = activeTrackId,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AlbumsUiState(),
    )

    fun tracksForAlbum(albumKey: String): List<Track> {
        val state = uiState.value
        val filtered = state.allTracks.filter { it.albumGroupingKey() == albumKey }
        return TrackAndAlbumSorter.sortTracks(filtered, state.detailSortSpec, state.playStats)
    }

    fun tracksForArtist(artistName: String): List<Track> {
        val targetKey = artistGroupingKey(artistName, null)
        return uiState.value.allTracks
            .filter {
                artistGroupingKey(it.artist, it.albumArtist) == targetKey ||
                    it.artist.equals(artistName, ignoreCase = true) ||
                    (it.albumArtist?.equals(artistName, ignoreCase = true) == true)
            }
            .sortedWith(
                Comparator { a, b ->
                    val albumCmp = AlphabeticalSort.compareText(a.album, b.album)
                    if (albumCmp != 0) return@Comparator albumCmp
                    val numCmp = (a.trackNumber.takeIf { n -> n > 0 } ?: Int.MAX_VALUE)
                        .compareTo(b.trackNumber.takeIf { n -> n > 0 } ?: Int.MAX_VALUE)
                    if (numCmp != 0) return@Comparator numCmp
                    val titleCmp = AlphabeticalSort.compareText(a.title, b.title)
                    if (titleCmp != 0) return@Comparator titleCmp
                    a.mediaStoreId.compareTo(b.mediaStoreId)
                },
            )
    }

    fun albumsForArtist(artistTracks: List<Track>): List<AlbumSummary> =
        FolderHierarchyBuilder.buildAlbums(artistTracks)

    fun setAlbumSortSpec(spec: AlbumSortSpec) {
        viewModelScope.launch {
            preferencesRepository.setAlbumsSortSpec(spec)
        }
    }

    fun setDetailSortSpec(spec: TrackSortSpec) {
        viewModelScope.launch {
            preferencesRepository.setTrackSortSpec(SortScreen.ALBUM_DETAIL, spec)
        }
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
