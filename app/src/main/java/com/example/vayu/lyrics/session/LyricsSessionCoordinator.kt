package com.example.vayu.lyrics.session

import com.example.vayu.core.model.Track
import com.example.vayu.lyrics.model.LyricsCandidate
import com.example.vayu.lyrics.model.LyricsDisplayStatus
import com.example.vayu.lyrics.model.LyricsPayload
import com.example.vayu.lyrics.model.LyricsQuery
import com.example.vayu.lyrics.model.LyricsUiState
import com.example.vayu.lyrics.parser.LrcParser
import com.example.vayu.lyrics.repository.LyricsRepository
import com.example.vayu.lyrics.repository.LyricsResolutionOutcome
import com.example.vayu.playback.PlaybackController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LyricsSessionCoordinator @Inject constructor(
    playbackController: PlaybackController,
    private val lyricsRepository: LyricsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(LyricsUiState())
    val uiState: StateFlow<LyricsUiState> = _uiState.asStateFlow()

    private var currentTrack: Track? = null
    private var resolvedTrackId: Long? = null
    private var fetchJob: Job? = null
    private var candidatesJob: Job? = null

    init {
        scope.launch {
            playbackController.uiState
                .map { state -> state.currentTrack to state.isPlaying }
                .distinctUntilChanged { old, new ->
                    old.first?.mediaStoreId == new.first?.mediaStoreId && old.second == new.second
                }
                .collect { (track, isPlaying) ->
                    handlePlaybackState(track, isPlaying)
                }
        }
    }

    private fun handlePlaybackState(track: Track?, isPlaying: Boolean) {
        val previousTrackId = currentTrack?.mediaStoreId
        currentTrack = track

        if (track == null) {
            fetchJob?.cancel()
            candidatesJob?.cancel()
            resolvedTrackId = null
            _uiState.value = LyricsUiState(status = LyricsDisplayStatus.IDLE)
            return
        }

        val trackChanged = previousTrackId != track.mediaStoreId
        if (trackChanged) {
            fetchJob?.cancel()
            candidatesJob?.cancel()
            resolvedTrackId = null
            _uiState.value = LyricsUiState(
                trackId = track.mediaStoreId,
                status = if (isPlaying) LyricsDisplayStatus.LOADING else LyricsDisplayStatus.IDLE,
            )
        }

        if (!isPlaying) {
            // Do no background lyrics work when paused or nothing is playing.
            if (resolvedTrackId != track.mediaStoreId) {
                fetchJob?.cancel()
            }
            return
        }

        if (resolvedTrackId != track.mediaStoreId && fetchJob?.isActive != true) {
            startDelayedFetch(track)
        }
    }

    private fun startDelayedFetch(track: Track) {
        fetchJob?.cancel()
        _uiState.update { state ->
            if (state.trackId == track.mediaStoreId) {
                state.copy(status = LyricsDisplayStatus.LOADING)
            } else {
                LyricsUiState(trackId = track.mediaStoreId, status = LyricsDisplayStatus.LOADING)
            }
        }

        fetchJob = scope.launch {
            delay(PLAYBACK_DEBOUNCE_MS)
            if (currentTrack?.mediaStoreId != track.mediaStoreId) return@launch
            val outcome = lyricsRepository.resolveLyrics(
                query = LyricsQuery.fromTrack(track),
                forceRefresh = false,
            )
            if (currentTrack?.mediaStoreId != track.mediaStoreId) return@launch
            resolvedTrackId = track.mediaStoreId
            applyOutcome(track.mediaStoreId, outcome)
        }
    }

    fun retryCurrentTrack() {
        val track = currentTrack ?: return
        fetchJob?.cancel()
        resolvedTrackId = null
        _uiState.update {
            LyricsUiState(
                trackId = track.mediaStoreId,
                status = LyricsDisplayStatus.LOADING,
            )
        }
        fetchJob = scope.launch {
            val outcome = lyricsRepository.resolveLyrics(
                query = LyricsQuery.fromTrack(track),
                forceRefresh = true,
            )
            if (currentTrack?.mediaStoreId != track.mediaStoreId) return@launch
            resolvedTrackId = track.mediaStoreId
            applyOutcome(track.mediaStoreId, outcome)
        }
    }

    fun loadCandidatesForCurrentTrack() {
        val track = currentTrack ?: return
        candidatesJob?.cancel()
        _uiState.update {
            it.copy(
                isLoadingCandidates = true,
                candidates = emptyList(),
                candidatesError = null,
            )
        }
        candidatesJob = scope.launch {
            val results = runCatching {
                lyricsRepository.searchAllCandidates(LyricsQuery.fromTrack(track))
            }
            if (currentTrack?.mediaStoreId != track.mediaStoreId) return@launch
            results.fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            isLoadingCandidates = false,
                            candidates = list,
                            candidatesError = if (list.isEmpty()) "No matching results found" else null,
                        )
                    }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            isLoadingCandidates = false,
                            candidates = emptyList(),
                            candidatesError = "Could not load results right now",
                        )
                    }
                },
            )
        }
    }

    fun clearCandidates() {
        candidatesJob?.cancel()
        _uiState.update {
            it.copy(
                isLoadingCandidates = false,
                candidates = emptyList(),
                candidatesError = null,
            )
        }
    }

    fun selectCandidate(candidate: LyricsCandidate) {
        val track = currentTrack ?: return
        fetchJob?.cancel()
        scope.launch {
            val outcome = lyricsRepository.selectCandidate(
                query = LyricsQuery.fromTrack(track),
                candidate = candidate,
            )
            if (currentTrack?.mediaStoreId != track.mediaStoreId) return@launch
            resolvedTrackId = track.mediaStoreId
            applyOutcome(track.mediaStoreId, outcome)
        }
    }

    fun importLyricsText(rawText: String, fileName: String?) {
        val track = currentTrack ?: return
        fetchJob?.cancel()
        val label = if (!fileName.isNullOrBlank()) "Imported ($fileName)" else "Imported .lrc"
        scope.launch {
            val outcome = lyricsRepository.saveUserLyrics(
                query = LyricsQuery.fromTrack(track),
                rawText = rawText,
                sourceId = "user_import",
                sourceLabel = label,
            )
            if (currentTrack?.mediaStoreId != track.mediaStoreId) return@launch
            resolvedTrackId = track.mediaStoreId
            applyOutcome(track.mediaStoreId, outcome)
        }
    }

    fun savePastedLyrics(rawText: String) {
        val track = currentTrack ?: return
        fetchJob?.cancel()
        scope.launch {
            val outcome = lyricsRepository.saveUserLyrics(
                query = LyricsQuery.fromTrack(track),
                rawText = rawText,
                sourceId = "user_paste",
                sourceLabel = "Pasted by you",
            )
            if (currentTrack?.mediaStoreId != track.mediaStoreId) return@launch
            resolvedTrackId = track.mediaStoreId
            applyOutcome(track.mediaStoreId, outcome)
        }
    }

    fun onCacheCleared() {
        val track = currentTrack ?: return
        if (_uiState.value.isUserProvided) return
        resolvedTrackId = null
        _uiState.value = LyricsUiState(
            trackId = track.mediaStoreId,
            status = LyricsDisplayStatus.IDLE,
        )
    }

    private fun applyOutcome(trackId: Long, outcome: LyricsResolutionOutcome) {
        _uiState.update { prev ->
            when (outcome) {
                is LyricsResolutionOutcome.Loaded -> mapLoadedPayload(trackId, outcome.payload, prev)
                LyricsResolutionOutcome.Instrumental -> LyricsUiState(
                    trackId = trackId,
                    status = LyricsDisplayStatus.INSTRUMENTAL,
                    sourceLabel = "Instrumental",
                )
                LyricsResolutionOutcome.NotFound -> LyricsUiState(
                    trackId = trackId,
                    status = LyricsDisplayStatus.NOT_FOUND,
                )
                LyricsResolutionOutcome.Offline -> LyricsUiState(
                    trackId = trackId,
                    status = LyricsDisplayStatus.OFFLINE,
                )
            }
        }
    }

    private fun mapLoadedPayload(
        trackId: Long,
        payload: LyricsPayload,
        prev: LyricsUiState,
    ): LyricsUiState {
        val parsedLrc = payload.syncedLrc?.let { LrcParser.parse(it) }
        val syncedLines = parsedLrc?.lines.orEmpty()
        val hasSynced = syncedLines.any { it.text.isNotBlank() }
        val plainLines = if (hasSynced) {
            emptyList()
        } else {
            LrcParser.parsePlainLines(payload.plainText ?: parsedLrc?.plainText)
        }
        return prev.copy(
            trackId = trackId,
            status = LyricsDisplayStatus.LOADED,
            syncedLines = syncedLines,
            plainLines = plainLines,
            isSynced = hasSynced,
            sourceLabel = payload.sourceLabel,
            isUserProvided = payload.isUserProvided,
            matchQuality = payload.matchQuality,
        )
    }

    private companion object {
        const val PLAYBACK_DEBOUNCE_MS = 1_750L
    }
}
