package com.example.vayu.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LibraryScopeFilter
import com.example.vayu.core.model.Playlist
import com.example.vayu.core.model.PlaylistTrackEntry
import com.example.vayu.core.model.checkPlaylistDuplicates
import com.example.vayu.core.model.computePlaylistInfoState
import com.example.vayu.core.model.sortPlaylistsWithPinnedFirst
import com.example.vayu.core.model.SmartPlaylist
import com.example.vayu.core.model.SmartPlaylistCalculator
import com.example.vayu.core.model.SmartPlaylistType
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.TrackPlayStats
import com.example.vayu.core.model.TrackSortOption
import com.example.vayu.core.model.TrackSortSpec
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PlaylistCoverUpdate
import com.example.vayu.data.repository.PlaylistDetails
import com.example.vayu.data.repository.PlaylistRepository
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.playback.EmbeddedArtworkLoader
import com.example.vayu.playback.PlaybackController
import com.example.vayu.ui.theme.ThemePaletteCache
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MultiDuplicateState(
    val playlistId: Long,
    val selectedTracks: List<Track>,
    val duplicateCount: Int,
    val existingIds: Set<Long>,
)

@Immutable
data class SmartListsPillState(
    val visibleCount: Int = 0,
    val isExpanded: Boolean = false,
) {
    val isVisible: Boolean
        get() = visibleCount > 0
}

fun resolveSmartListsPillState(
    smartPlaylists: List<SmartPlaylist>,
    isExpanded: Boolean,
): SmartListsPillState = SmartListsPillState(
    visibleCount = smartPlaylists.size,
    isExpanded = isExpanded && smartPlaylists.isNotEmpty(),
)

@Immutable
data class PlaylistsTabUiState(
    val playlists: List<Playlist> = emptyList(),
    val smartPlaylists: List<SmartPlaylist> = emptyList(),
    val isSmartListsExpanded: Boolean = false,
    val isScanning: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicArtworkEnabled: Boolean = true,
    val activePlaylistId: Long? = null,
    val isPlaying: Boolean = false,
)

data class PlaylistsUiState(
    val playlists: List<Playlist> = emptyList(),
    val allTracks: List<Track> = emptyList(),
    val scopeConfig: LibraryScopeConfig = LibraryScopeConfig(),
    val detailSortSpec: TrackSortSpec = TrackSortOption.defaultForScreen(SortScreen.PLAYLIST_DETAIL),
    val playStats: Map<Long, TrackPlayStats> = emptyMap(),
    val activeTrackId: Long? = null,
    val pendingMultiDuplicate: MultiDuplicateState? = null,
)

@HiltViewModel
class PlaylistsViewModel @Inject constructor(
    private val playlistRepository: PlaylistRepository,
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val playbackController: PlaybackController,
    private val embeddedArtworkLoader: EmbeddedArtworkLoader,
) : ViewModel() {

    private val _pendingMultiDuplicate = MutableStateFlow<MultiDuplicateState?>(null)
    private val _isSmartListsExpanded = MutableStateFlow(false)

    private val smartPlaylistsFlow: Flow<List<SmartPlaylist>> = combine(
        libraryRepository.tracks.distinctUntilChanged(),
        libraryRepository.observeFavoriteTracks().distinctUntilChanged(),
        libraryRepository.observeHistorySmartListRows().distinctUntilChanged(),
        preferencesRepository.libraryScopeConfig.distinctUntilChanged(),
    ) { tracks, favoriteTracks, historyRows, scopeConfig ->
        SmartPlaylistCalculator.buildAllWithHistory(
            tracks = tracks,
            favoriteTracks = favoriteTracks,
            historyRows = historyRows,
            scopeConfig = scopeConfig,
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()

    val recordListeningHistory: StateFlow<Boolean> =
        preferencesRepository.recordListeningHistory.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true,
        )

    val tabUiState: StateFlow<PlaylistsTabUiState> = combine(
        playlistRepository.observePlaylists().distinctUntilChanged(),
        smartPlaylistsFlow,
        _isSmartListsExpanded,
        combine(
            libraryRepository.syncState.map { it.isScanning }.distinctUntilChanged(),
            preferencesRepository.themeMode.distinctUntilChanged(),
            preferencesRepository.dynamicArtworkEnabled.distinctUntilChanged(),
        ) { isScanning, themeMode, dynamicArtworkEnabled ->
            Triple(isScanning, themeMode, dynamicArtworkEnabled)
        },
        combine(
            playbackController.sourcePlaylistId,
            playbackController.uiState.map { it.isPlaying }.distinctUntilChanged(),
        ) { activePlaylistId, isPlaying ->
            activePlaylistId to isPlaying
        },
    ) { playlists, smartPlaylists, isSmartListsExpanded, (isScanning, themeMode, dynamicArtworkEnabled), (activePlaylistId, isPlaying) ->
        PlaylistsTabUiState(
            playlists = sortPlaylistsWithPinnedFirst(playlists),
            smartPlaylists = smartPlaylists,
            isSmartListsExpanded = isSmartListsExpanded,
            isScanning = isScanning,
            themeMode = themeMode,
            dynamicArtworkEnabled = dynamicArtworkEnabled,
            activePlaylistId = activePlaylistId,
            isPlaying = isPlaying,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlaylistsTabUiState(),
    )

    fun toggleSmartListsExpanded() {
        _isSmartListsExpanded.update { !it }
    }

    private val baseFlow = combine(
        playlistRepository.observePlaylists(),
        libraryRepository.tracks,
        preferencesRepository.libraryScopeConfig,
        preferencesRepository.observeTrackSortSpec(SortScreen.PLAYLIST_DETAIL),
        libraryRepository.observePlayStats(),
    ) { playlists, allTracks, scopeConfig, detailSort, playStats ->
        PlaylistsUiState(
            playlists = playlists,
            allTracks = allTracks,
            scopeConfig = scopeConfig,
            detailSortSpec = detailSort,
            playStats = playStats,
        )
    }

    val uiState: StateFlow<PlaylistsUiState> = combine(
        baseFlow,
        playbackController.uiState.map { it.currentTrack?.mediaStoreId }.distinctUntilChanged(),
        _pendingMultiDuplicate,
    ) { base, activeTrackId, pendingDuplicate ->
        base.copy(
            activeTrackId = activeTrackId,
            pendingMultiDuplicate = pendingDuplicate,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlaylistsUiState(),
    )

    suspend fun resolveTrackCoverPalette(
        track: Track,
        appearance: CoverAppearance,
    ): CoverPalette? = ThemePaletteCache.resolveForTrack(
        track = track,
        appearance = appearance,
        embeddedArtworkLoader = embeddedArtworkLoader,
        maxDimensionPx = PLAYLIST_COVER_SAMPLE_DIM_PX,
    )

    suspend fun resolveCustomCoverPalette(
        coverPath: String,
        updatedAtMs: Long,
        appearance: CoverAppearance,
    ): CoverPalette? = ThemePaletteCache.resolveForCustomCover(
        coverPath = coverPath,
        updatedAtMs = updatedAtMs,
        appearance = appearance,
        maxDimensionPx = PLAYLIST_COVER_SAMPLE_DIM_PX,
    )

    fun setDetailSortSpec(spec: TrackSortSpec) {
        viewModelScope.launch {
            preferencesRepository.setTrackSortSpec(SortScreen.PLAYLIST_DETAIL, spec)
        }
    }

    fun observePlaylistDetails(playlistId: Long): Flow<PlaylistDetails?> =
        combine(
            playlistRepository.observePlaylistDetails(playlistId),
            libraryRepository.tracks,
        ) { details, libraryTracks ->
            details?.let { d ->
                val byId = libraryTracks.associateBy { it.mediaStoreId }
                val enrichedEntries = d.entries.map { entry ->
                    val live = byId[entry.track.mediaStoreId]
                    if (live != null) entry.copy(track = live) else entry
                }
                d.copy(
                    entries = enrichedEntries,
                    infoState = computePlaylistInfoState(enrichedEntries.map { it.track }),
                )
            }
        }.flowOn(Dispatchers.Default).distinctUntilChanged()

    fun observeSmartPlaylistDetails(type: SmartPlaylistType): Flow<PlaylistDetails?> =
        smartPlaylistsFlow.map { smartList ->
            val smart = smartList.firstOrNull { it.type == type }
            val syntheticId = -(type.ordinal + 1L)
            val tracks = smart?.tracks.orEmpty()
            PlaylistDetails(
                playlist = Playlist(
                    id = syntheticId,
                    name = type.title,
                    description = null,
                    customCoverPath = null,
                    trackCount = tracks.size,
                    totalDurationMs = tracks.sumOf { it.durationMs.coerceAtLeast(0L) },
                    coverTrack = tracks.firstOrNull(),
                    coverTracks = listOfNotNull(tracks.firstOrNull()),
                    createdAtMs = 0L,
                    updatedAtMs = 0L,
                ),
                entries = tracks.mapIndexed { index, track ->
                    PlaylistTrackEntry(
                        entryId = track.mediaStoreId,
                        playlistId = syntheticId,
                        positionOrder = index,
                        track = track,
                    )
                },
                infoState = computePlaylistInfoState(tracks),
            )
        }.flowOn(Dispatchers.Default).distinctUntilChanged()

    fun createPlaylist(name: String, description: String?) {
        if (name.isBlank()) return
        viewModelScope.launch {
            playlistRepository.createPlaylist(name, description)
        }
    }

    fun updatePlaylist(
        playlistId: Long,
        name: String,
        description: String?,
        coverUpdate: PlaylistCoverUpdate,
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            playlistRepository.updatePlaylist(playlistId, name, description, coverUpdate)
        }
    }

    suspend fun loadOrientedCoverBitmap(uri: Uri): Bitmap? =
        playlistRepository.loadOrientedCoverBitmap(uri)

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlistId)
        }
    }

    fun addTracksToPlaylist(playlistId: Long, tracks: List<Track>) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            val existingIds = playlistRepository.getPlaylistTrackIds(playlistId).toSet()
            val check = checkPlaylistDuplicates(tracks, existingIds)
            if (check.hasDuplicates) {
                _pendingMultiDuplicate.value = MultiDuplicateState(
                    playlistId = playlistId,
                    selectedTracks = tracks,
                    duplicateCount = check.duplicateCount,
                    existingIds = existingIds,
                )
            } else {
                playlistRepository.addTracksToPlaylist(playlistId, tracks)
                playbackController.showMessage(
                    if (tracks.size == 1) "Added to playlist" else "Added ${tracks.size} tracks to playlist",
                )
            }
        }
    }

    fun confirmAddAllDuplicates() {
        val pending = _pendingMultiDuplicate.value ?: return
        _pendingMultiDuplicate.value = null
        viewModelScope.launch {
            playlistRepository.addTracksToPlaylist(pending.playlistId, pending.selectedTracks)
            playbackController.showMessage(
                if (pending.selectedTracks.size == 1) {
                    "Added to playlist"
                } else {
                    "Added ${pending.selectedTracks.size} tracks to playlist"
                },
            )
        }
    }

    fun confirmSkipDuplicates() {
        val pending = _pendingMultiDuplicate.value ?: return
        _pendingMultiDuplicate.value = null
        val nonDuplicates = checkPlaylistDuplicates(pending.selectedTracks, pending.existingIds).newTracks
        if (nonDuplicates.isNotEmpty()) {
            viewModelScope.launch {
                playlistRepository.addTracksToPlaylist(pending.playlistId, nonDuplicates)
                playbackController.showMessage(
                    if (nonDuplicates.size == 1) {
                        "Added 1 new track to playlist"
                    } else {
                        "Added ${nonDuplicates.size} new tracks to playlist"
                    },
                )
            }
        } else {
            playbackController.showMessage("Nothing new to add")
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

    fun removeTrackWithUndo(playlistId: Long, entry: PlaylistTrackEntry) {
        viewModelScope.launch {
            playlistRepository.removeTrack(playlistId, entry.entryId)
            playbackController.showMessage(
                message = "Removed from playlist",
                actionLabel = "Undo",
                onAction = {
                    viewModelScope.launch {
                        playlistRepository.restoreTrackAtPosition(
                            playlistId = playlistId,
                            track = entry.track,
                            positionOrder = entry.positionOrder,
                        )
                    }
                },
            )
        }
    }

    fun togglePinPlaylist(playlist: Playlist) {
        viewModelScope.launch {
            val nextPinned = playlist.pinnedAt == null
            playlistRepository.setPlaylistPinned(playlist.id, nextPinned)
            playbackController.showMessage(if (nextPinned) "Pinned" else "Unpinned")
        }
    }

    fun removeTracks(playlistId: Long, entryIds: Set<Long>) {
        if (entryIds.isEmpty()) return
        viewModelScope.launch {
            playlistRepository.removeTracks(playlistId, entryIds)
        }
    }

    fun removeTracksWithUndo(playlistId: Long, entries: List<PlaylistTrackEntry>) {
        if (entries.isEmpty()) return
        val entryIds = entries.map { it.entryId }.toSet()
        viewModelScope.launch {
            playlistRepository.removeTracks(playlistId, entryIds)
            playbackController.showMessage(
                message = "Removed from playlist",
                actionLabel = "Undo",
                onAction = {
                    viewModelScope.launch {
                        playlistRepository.restoreTracksAtPositions(playlistId, entries)
                    }
                },
            )
        }
    }

    fun playNextTracks(tracks: List<Track>) {
        val scope = uiState.value.scopeConfig
        val available = tracks.filter {
            LibraryScopeFilter.isTrackVisible(it.relativePath, it.displayName, scope)
        }
        if (available.isNotEmpty()) {
            playbackController.playNextTracks(available)
        } else {
            playbackController.showMessage("No available tracks")
        }
    }

    fun addTracksToQueue(tracks: List<Track>) {
        val scope = uiState.value.scopeConfig
        val available = tracks.filter {
            LibraryScopeFilter.isTrackVisible(it.relativePath, it.displayName, scope)
        }
        if (available.isNotEmpty()) {
            playbackController.addTracksToQueue(available)
        } else {
            playbackController.showMessage("No available tracks")
        }
    }

    fun playTracks(
        tracks: List<Track>,
        startIndex: Int = 0,
        shuffleEnabled: Boolean? = null,
        sourcePlaylistId: Long? = null,
    ) {
        val scope = uiState.value.scopeConfig
        val available = tracks.filter {
            LibraryScopeFilter.isTrackVisible(it.relativePath, it.displayName, scope)
        }
        if (available.isEmpty()) {
            playbackController.showMessage("No available tracks to play")
            return
        }
        val targetTrack = tracks.getOrNull(startIndex)
        val mappedIndex = if (targetTrack != null) {
            available.indexOfFirst { it.mediaStoreId == targetTrack.mediaStoreId }.coerceAtLeast(0)
        } else {
            0
        }
        playbackController.playTracks(
            available,
            mappedIndex,
            shuffleEnabled = shuffleEnabled,
            sourcePlaylistId = sourcePlaylistId,
        )
    }

    fun playPlaylist(playlistId: Long) {
        viewModelScope.launch {
            val details = playlistRepository.observePlaylistDetails(playlistId).firstOrNull()
                ?: return@launch
            val tracks = details.entries.map { it.track }
            if (tracks.isEmpty()) return@launch
            playTracks(tracks, startIndex = 0, shuffleEnabled = false, sourcePlaylistId = playlistId)
        }
    }

    fun shufflePlaylist(playlistId: Long) {
        viewModelScope.launch {
            val details = playlistRepository.observePlaylistDetails(playlistId).firstOrNull()
                ?: return@launch
            val tracks = details.entries.map { it.track }
            if (tracks.isEmpty()) return@launch
            shuffleTracks(tracks, sourcePlaylistId = playlistId)
        }
    }

    fun playSmartPlaylist(smartPlaylist: SmartPlaylist) {
        if (smartPlaylist.tracks.isEmpty()) return
        playTracks(smartPlaylist.tracks, startIndex = 0, shuffleEnabled = false, sourcePlaylistId = null)
    }

    fun shuffleSmartPlaylist(smartPlaylist: SmartPlaylist) {
        if (smartPlaylist.tracks.isEmpty()) return
        shuffleTracks(smartPlaylist.tracks, sourcePlaylistId = null)
    }

    fun shuffleTracks(
        tracks: List<Track>,
        sourcePlaylistId: Long? = null,
    ) {
        val scope = uiState.value.scopeConfig
        val available = tracks.filter {
            LibraryScopeFilter.isTrackVisible(it.relativePath, it.displayName, scope)
        }
        if (available.isEmpty()) {
            playbackController.showMessage("No available tracks to play")
            return
        }
        playbackController.playShuffled(available, sourcePlaylistId = sourcePlaylistId)
    }

    fun notifyUnavailableTrack() {
        playbackController.showMessage("Track unavailable · folder hidden")
    }

    private companion object {
        const val PLAYLIST_COVER_SAMPLE_DIM_PX = 64
    }
}
