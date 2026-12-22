package com.example.vayu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.BedsideBrightness
import com.example.vayu.core.model.BedsideClockFormat
import com.example.vayu.core.model.BedsideDefaults
import com.example.vayu.core.model.CardRoundness
import com.example.vayu.core.model.ColorTheme
import com.example.vayu.core.model.ColourSource
import com.example.vayu.core.model.CoverGradientStrength
import com.example.vayu.core.model.CoverShape
import com.example.vayu.core.model.DockLabelsMode
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.ListDensity
import com.example.vayu.core.model.LyricsStyle
import com.example.vayu.core.model.LyricsTextSize
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.core.model.Playlist
import com.example.vayu.core.model.ProgressBarStyle
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.ui.navigation.TabVisibilityConfig
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.checkPlaylistDuplicates
import com.example.vayu.data.repository.DeviceDeleteResult
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PlaylistRepository
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.data.repository.TrackLibraryDetails
import com.example.vayu.lyrics.session.LyricsSessionCoordinator
import com.example.vayu.playback.EmbeddedArtworkLoader
import com.example.vayu.playback.PlaybackController
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.ui.components.HomeHeroVariantStateHolder
import com.example.vayu.ui.screens.selectRecentlyAddedAlbums
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PendingPlaylistDuplicateState(
    val playlistId: Long,
    val selectedTracks: List<Track>,
    val duplicateCount: Int,
    val existingIds: Set<Long>,
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val playlistRepository: PlaylistRepository,
    val playbackController: PlaybackController,
    val embeddedArtworkLoader: EmbeddedArtworkLoader,
    val lyricsSessionCoordinator: LyricsSessionCoordinator,
    val heroVariantStateHolder: HomeHeroVariantStateHolder,
) : ViewModel() {

    private var syncTriggeredForSession = false

    private val _pendingDuplicate = MutableStateFlow<PendingPlaylistDuplicateState?>(null)
    val pendingDuplicate: StateFlow<PendingPlaylistDuplicateState?> = _pendingDuplicate.asStateFlow()

    private val _pendingDeleteConfirmation = MutableStateFlow<List<Track>?>(null)
    val pendingDeleteConfirmation: StateFlow<List<Track>?> = _pendingDeleteConfirmation.asStateFlow()

    private val _isDeletingTracks = MutableStateFlow(false)
    val isDeletingTracks: StateFlow<Boolean> = _isDeletingTracks.asStateFlow()

    private val _mediaStoreDeleteRequest = MutableSharedFlow<List<Track>>(extraBufferCapacity = 1)
    val mediaStoreDeleteRequest: SharedFlow<List<Track>> = _mediaStoreDeleteRequest.asSharedFlow()

    val themeMode: StateFlow<ThemeMode> = preferencesRepository.themeMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemeMode.SYSTEM,
        )

    val colorTheme: StateFlow<ColorTheme> = preferencesRepository.colorTheme
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ColorTheme.DEFAULT,
        )

    val colourSource: StateFlow<ColourSource> = preferencesRepository.colourSource
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ColourSource.DEFAULT,
        )

    val tintCoversWithTheme: StateFlow<Boolean> = preferencesRepository.tintCoversWithTheme
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    val amoledBlack: StateFlow<Boolean> = preferencesRepository.amoledBlack
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    val surfaceStyle: StateFlow<SurfaceStyle> = preferencesRepository.surfaceStyle
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SurfaceStyle.DEFAULT,
        )

    val listDensity: StateFlow<ListDensity> = preferencesRepository.listDensity
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ListDensity.DEFAULT,
        )

    val cardRoundness: StateFlow<CardRoundness> = preferencesRepository.cardRoundness
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CardRoundness.DEFAULT,
        )

    val coverShape: StateFlow<CoverShape> = preferencesRepository.coverShape
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CoverShape.DEFAULT,
        )

    val showFormatBadge: StateFlow<Boolean> = preferencesRepository.showFormatBadge
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true,
        )

    val dockLabelsMode: StateFlow<DockLabelsMode> = preferencesRepository.dockLabelsMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DockLabelsMode.DEFAULT,
        )

    val progressBarStyle: StateFlow<ProgressBarStyle> = preferencesRepository.progressBarStyle
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProgressBarStyle.DEFAULT,
        )

    val lyricsTextSize: StateFlow<LyricsTextSize> = preferencesRepository.lyricsTextSize
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LyricsTextSize.DEFAULT,
        )

    val tabVisibilityConfig: StateFlow<TabVisibilityConfig> = preferencesRepository.tabVisibilityConfig
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TabVisibilityConfig(),
        )

    val dynamicArtworkEnabled: StateFlow<Boolean> = preferencesRepository.dynamicArtworkEnabled
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true,
        )

    val nowPlayingBackground: StateFlow<NowPlayingBackground> = preferencesRepository.nowPlayingBackground
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = NowPlayingBackground.COVER_FILL,
        )

    val coverGradientEnabled: StateFlow<Boolean> = preferencesRepository.coverGradientEnabled
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true,
        )

    val coverGradientStrength: StateFlow<CoverGradientStrength> = preferencesRepository.coverGradientStrength
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CoverGradientStrength.NORMAL,
        )

    val lastPlayedTrack: StateFlow<Track?> = combine(
        libraryRepository.observeMostRecentPlayHistoryTrack(),
        libraryRepository.observeRecentlyPlayed(limit = 1).map { it.firstOrNull() },
    ) { historyTrack, recentTrack ->
        historyTrack ?: recentTrack
    }
        .distinctUntilChanged { old, new ->
            old?.mediaStoreId == new?.mediaStoreId &&
                old?.albumArtUri == new?.albumArtUri &&
                old?.dateModifiedSec == new?.dateModifiedSec
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    val newestAlbumTrack: StateFlow<Track?> = libraryRepository.tracks
        .map { tracks -> selectRecentlyAddedAlbums(tracks, limit = 1).firstOrNull()?.representativeTrack }
        .distinctUntilChanged { old, new ->
            old?.mediaStoreId == new?.mediaStoreId &&
                old?.albumArtUri == new?.albumArtUri &&
                old?.dateModifiedSec == new?.dateModifiedSec
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    val hasLibraryTracks: StateFlow<Boolean> = libraryRepository.tracks
        .map { it.isNotEmpty() }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    val lyricsStyle: StateFlow<LyricsStyle> = preferencesRepository.lyricsStyle
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LyricsStyle.FANCY,
        )

    val keepScreenOnEnabled: StateFlow<Boolean> = preferencesRepository.keepScreenOnEnabled
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true,
        )

    val bedsideTimerMinutes: StateFlow<Int> = preferencesRepository.bedsideTimerMinutes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BedsideDefaults.DEFAULT_TIMER_MINUTES,
        )

    val bedsideBrightness: StateFlow<BedsideBrightness> = preferencesRepository.bedsideBrightness
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BedsideBrightness.LOW,
        )

    val bedsideClockFormat: StateFlow<BedsideClockFormat> = preferencesRepository.bedsideClockFormat
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BedsideClockFormat.SYSTEM,
        )

    val hasPromptedNotificationPermission: StateFlow<Boolean> =
        preferencesRepository.hasPromptedNotificationPermission
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = true,
            )

    val playlists: StateFlow<List<Playlist>> = playlistRepository.observePlaylists()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val scopeConfig: StateFlow<LibraryScopeConfig> = preferencesRepository.libraryScopeConfig
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LibraryScopeConfig(),
        )

    val favoriteIds: StateFlow<Set<Long>> = libraryRepository.favoriteIds
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet(),
        )

    val playbackState: StateFlow<PlaybackUiState> = playbackController.uiState

    init {
        viewModelScope.launch {
            combine(
                playbackController.uiState
                    .map { it.currentTrack }
                    .distinctUntilChanged { a, b -> a?.mediaStoreId == b?.mediaStoreId },
                lastPlayedTrack,
            ) { currentTrack, fallbackTrack ->
                val targetTrack = currentTrack ?: fallbackTrack
                val resetPrevious = currentTrack == null && heroVariantStateHolder.state.value.trackId == null
                targetTrack to resetPrevious
            }
                .distinctUntilChanged { a, b -> a.first?.mediaStoreId == b.first?.mediaStoreId }
                .collectLatest { (targetTrack, resetPrevious) ->
                    heroVariantStateHolder.onTrackChanged(
                        track = targetTrack,
                        resetPrevious = resetPrevious,
                    )
                }
        }
    }

    fun onAudioPermissionGranted() {
        playbackController.ensureConnected()
        if (!syncTriggeredForSession) {
            syncTriggeredForSession = true
            viewModelScope.launch {
                libraryRepository.syncLibrary()
            }
        }
    }

    fun markNotificationPermissionPrompted() {
        viewModelScope.launch {
            preferencesRepository.setHasPromptedNotificationPermission(true)
        }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            val isNowFavorite = libraryRepository.toggleFavorite(track)
            playbackController.showMessage(
                if (isNowFavorite) "Added to favorites" else "Removed from favorites",
            )
        }
    }

    fun setFavorites(tracks: List<Track>, favorite: Boolean) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            libraryRepository.setFavorites(tracks, favorite)
            val label = if (tracks.size == 1) "1 track" else "${tracks.size} tracks"
            playbackController.showMessage(
                if (favorite) "Added $label to favorites" else "Removed $label from favorites",
            )
        }
    }

    fun addTrackToPlaylist(playlistId: Long, track: Track) {
        addTracksToPlaylist(playlistId, listOf(track))
    }

    fun addTracksToPlaylist(playlistId: Long, tracks: List<Track>) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            val existingIds = playlistRepository.getPlaylistTrackIds(playlistId).toSet()
            val check = checkPlaylistDuplicates(tracks, existingIds)
            if (check.hasDuplicates) {
                _pendingDuplicate.value = PendingPlaylistDuplicateState(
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
        val pending = _pendingDuplicate.value ?: return
        _pendingDuplicate.value = null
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
        val pending = _pendingDuplicate.value ?: return
        _pendingDuplicate.value = null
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

    fun dismissDuplicatePrompt() {
        _pendingDuplicate.value = null
    }

    fun createPlaylistWithTracks(name: String, description: String?, tracks: List<Track>) {
        if (name.isBlank() || tracks.isEmpty()) return
        viewModelScope.launch {
            val id = playlistRepository.createPlaylist(name, description)
            playlistRepository.addTracksToPlaylist(id, tracks)
            playbackController.showMessage("Created playlist \"$name\"")
        }
    }

    fun requestDeleteTracks(tracks: List<Track>) {
        val distinct = tracks.distinctBy { it.mediaStoreId }
        if (distinct.isEmpty()) return
        _pendingDeleteConfirmation.value = distinct
    }

    fun dismissDeleteConfirmation() {
        _pendingDeleteConfirmation.value = null
    }

    fun confirmDeleteTracks() {
        val target = _pendingDeleteConfirmation.value ?: return
        _pendingDeleteConfirmation.value = null

        if (libraryRepository.hasAllFilesAccess()) {
            viewModelScope.launch {
                if (target.size >= 10) _isDeletingTracks.value = true
                try {
                    val result = libraryRepository.deleteTracksDirectly(target)
                    handleDeleteResult(result)
                } finally {
                    _isDeletingTracks.value = false
                }
            }
        } else {
            _mediaStoreDeleteRequest.tryEmit(target)
        }
    }

    fun onMediaStoreDeleteConfirmed(requestedTracks: List<Track>) {
        viewModelScope.launch {
            if (requestedTracks.size >= 10) _isDeletingTracks.value = true
            try {
                val result = libraryRepository.verifyAndCleanupMediaStoreDeletion(requestedTracks)
                handleDeleteResult(result)
            } finally {
                _isDeletingTracks.value = false
            }
        }
    }

    fun onMediaStoreDeleteCancelled() {
        playbackController.showMessage("Deletion cancelled")
    }

    fun observeTrackLibraryDetails(mediaStoreId: Long): kotlinx.coroutines.flow.Flow<TrackLibraryDetails> =
        libraryRepository.observeTrackLibraryDetails(mediaStoreId)

    fun onMediaStoreDeleteUnavailable(message: String) {
        playbackController.showMessage(message)
    }

    private fun handleDeleteResult(result: DeviceDeleteResult) {
        if (result.deletedTracks.isNotEmpty()) {
            playbackController.removeTracksByMediaStoreIds(
                result.deletedTracks.map { it.mediaStoreId }.toSet(),
            )
        }

        val deletedCount = result.deletedTracks.size
        val failedCount = result.failedTracks.size
        val message = when {
            deletedCount > 0 && failedCount == 0 ->
                if (deletedCount == 1) "Deleted 1 file" else "Deleted $deletedCount files"
            deletedCount > 0 && failedCount > 0 ->
                "Deleted $deletedCount file(s); $failedCount could not be deleted"
            failedCount > 0 ->
                if (failedCount == 1) "Could not delete file" else "Could not delete $failedCount files"
            else -> null
        }
        if (message != null) {
            playbackController.showMessage(message)
        }
    }
}
