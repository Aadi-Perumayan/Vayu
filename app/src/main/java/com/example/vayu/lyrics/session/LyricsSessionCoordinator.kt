package com.example.vayu.lyrics.session

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.example.vayu.core.model.LyricsTimingNudge
import com.example.vayu.core.model.Track
import com.example.vayu.data.local.db.LyricsOffsetDao
import com.example.vayu.data.local.db.LyricsOffsetEntity
import com.example.vayu.lyrics.model.LyricsCandidate
import com.example.vayu.lyrics.model.LyricsDisplayStatus
import com.example.vayu.lyrics.model.LyricsPayload
import com.example.vayu.lyrics.model.LyricsQuery
import com.example.vayu.lyrics.model.LyricsUiState
import com.example.vayu.lyrics.parser.LrcParser
import com.example.vayu.lyrics.repository.LyricsRepository
import com.example.vayu.lyrics.repository.LyricsResolutionOutcome
import com.example.vayu.playback.PlaybackController
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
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
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

internal val LYRICS_AUTO_RETRY_BACKOFF_MS: LongArray = longArrayOf(1_000L, 3_000L, 8_000L)
internal const val LYRICS_MAX_AUTO_RETRIES: Int = 3

internal fun backoffDelayMsForAttempt(retryIndex: Int): Long? =
    LYRICS_AUTO_RETRY_BACKOFF_MS.getOrNull(retryIndex)

internal fun isRetryableTransientOutcome(
    outcome: LyricsResolutionOutcome,
    isNetworkConnected: Boolean,
): Boolean = when (outcome) {
    is LyricsResolutionOutcome.TransientError -> !outcome.incompleteMetadata
    LyricsResolutionOutcome.Offline -> isNetworkConnected
    is LyricsResolutionOutcome.Loaded,
    LyricsResolutionOutcome.Instrumental,
    LyricsResolutionOutcome.NotFound -> false
}

interface NetworkAvailabilityMonitor {
    fun isCurrentlyConnected(): Boolean
    fun registerOneShotAvailableCallback(onAvailable: () -> Unit): () -> Unit
}

@Singleton
class AndroidNetworkAvailabilityMonitor @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : NetworkAvailabilityMonitor {
    override fun isCurrentlyConnected(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    override fun registerOneShotAvailableCallback(onAvailable: () -> Unit): () -> Unit {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return {}
        val fired = AtomicBoolean(false)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val caps = cm.getNetworkCapabilities(network)
                if (caps == null || caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                    if (fired.compareAndSet(false, true)) {
                        runCatching { cm.unregisterNetworkCallback(this) }
                        onAvailable()
                    }
                }
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                if (networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                ) {
                    if (fired.compareAndSet(false, true)) {
                        runCatching { cm.unregisterNetworkCallback(this) }
                        onAvailable()
                    }
                }
            }
        }
        val registered = runCatching {
            cm.registerDefaultNetworkCallback(callback)
        }.isSuccess
        if (!registered) return {}
        return {
            if (fired.compareAndSet(false, true)) {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }
}

@Singleton
class LyricsSessionCoordinator internal constructor(
    playbackStateFlow: StateFlow<com.example.vayu.playback.PlaybackUiState>,
    private val lyricsRepository: LyricsRepository,
    private val networkMonitor: NetworkAvailabilityMonitor,
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val lyricsOffsetDao: LyricsOffsetDao? = null,
) {
    @Inject
    constructor(
        playbackController: PlaybackController,
        lyricsRepository: LyricsRepository,
        networkMonitor: NetworkAvailabilityMonitor,
        lyricsOffsetDao: LyricsOffsetDao,
    ) : this(
        playbackStateFlow = playbackController.uiState,
        lyricsRepository = lyricsRepository,
        networkMonitor = networkMonitor,
        mainDispatcher = Dispatchers.Main.immediate,
        lyricsOffsetDao = lyricsOffsetDao,
    )

    private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)

    private val _uiState = MutableStateFlow(LyricsUiState())
    val uiState: StateFlow<LyricsUiState> = _uiState.asStateFlow()

    private var currentTrack: Track? = null
    private var currentDurationMs: Long = 0L
    private var currentIsPlaying: Boolean = false
    private var resolvedTrackId: Long? = null
    private var resolvedQuerySignature: String? = null
    private var fetchJob: Job? = null
    private var candidatesJob: Job? = null
    private var offsetObserverJob: Job? = null
    private var isLyricsUiActive: Boolean = false
    private var unregisterConnectivityCallback: (() -> Unit)? = null

    init {
        scope.launch {
            playbackStateFlow
                .map { state ->
                    val track = state.currentTrack
                    val effectiveDuration = if (track != null) {
                        state.durationMs.takeIf { it > 0L } ?: track.durationMs
                    } else {
                        0L
                    }
                    PlaybackLyricsSnapshot(
                        track = track,
                        isPlaying = state.isPlaying,
                        effectiveDurationMs = effectiveDuration,
                    )
                }
                .distinctUntilChanged { old, new ->
                    old.track?.mediaStoreId == new.track?.mediaStoreId &&
                        old.track?.title == new.track?.title &&
                        old.track?.artist == new.track?.artist &&
                        old.track?.album == new.track?.album &&
                        old.effectiveDurationMs == new.effectiveDurationMs &&
                        old.isPlaying == new.isPlaying
                }
                .collect { snapshot ->
                    handlePlaybackState(
                        track = snapshot.track,
                        isPlaying = snapshot.isPlaying,
                        effectiveDurationMs = snapshot.effectiveDurationMs,
                    )
                }
        }
    }

    fun setLyricsUiActive(active: Boolean) {
        if (isLyricsUiActive == active) return
        isLyricsUiActive = active
        if (!active) {
            unregisterConnectivityListener()
        } else {
            maybeRegisterOfflineConnectivityListener()
        }
    }

    private fun handlePlaybackState(
        track: Track?,
        isPlaying: Boolean,
        effectiveDurationMs: Long,
    ) {
        val previousTrackId = currentTrack?.mediaStoreId
        currentTrack = track
        currentDurationMs = effectiveDurationMs
        currentIsPlaying = isPlaying

        if (track == null) {
            fetchJob?.cancel()
            candidatesJob?.cancel()
            offsetObserverJob?.cancel()
            unregisterConnectivityListener()
            resolvedTrackId = null
            resolvedQuerySignature = null
            _uiState.value = LyricsUiState(status = LyricsDisplayStatus.IDLE)
            return
        }

        val effectiveTrack = if (effectiveDurationMs > 0L && effectiveDurationMs != track.durationMs) {
            track.copy(durationMs = effectiveDurationMs)
        } else {
            track
        }
        val querySignature = querySignatureOf(effectiveTrack)

        val trackChanged = previousTrackId != track.mediaStoreId
        if (trackChanged) {
            fetchJob?.cancel()
            candidatesJob?.cancel()
            offsetObserverJob?.cancel()
            unregisterConnectivityListener()
            resolvedTrackId = null
            resolvedQuerySignature = null
            _uiState.value = LyricsUiState(
                trackId = track.mediaStoreId,
                status = if (isPlaying) LyricsDisplayStatus.LOADING else LyricsDisplayStatus.IDLE,
            )
            observeOffsetForTrack(track.mediaStoreId)
        } else if (resolvedTrackId == track.mediaStoreId &&
            resolvedQuerySignature != querySignature &&
            _uiState.value.status != LyricsDisplayStatus.LOADED &&
            _uiState.value.status != LyricsDisplayStatus.INSTRUMENTAL &&
            !_uiState.value.isUserProvided
        ) {
            // Metadata (title/artist/album/duration) updated on the same track after an earlier miss.
            resolvedTrackId = null
            resolvedQuerySignature = null
            unregisterConnectivityListener()
        }

        if (!isPlaying) {
            // Do no background lyrics work when paused or nothing is playing.
            if (resolvedTrackId != track.mediaStoreId) {
                fetchJob?.cancel()
                unregisterConnectivityListener()
                if (_uiState.value.trackId == track.mediaStoreId &&
                    _uiState.value.status == LyricsDisplayStatus.LOADING
                ) {
                    _uiState.update { it.copy(status = LyricsDisplayStatus.IDLE) }
                }
            }
            return
        }

        if (resolvedTrackId != track.mediaStoreId && fetchJob?.isActive != true) {
            startDelayedFetch(effectiveTrack, querySignature)
        }
    }

    private fun startDelayedFetch(
        track: Track,
        querySignature: String,
    ) {
        fetchJob?.cancel()
        unregisterConnectivityListener()
        _uiState.update { state ->
            if (state.trackId == track.mediaStoreId) {
                state.copy(status = LyricsDisplayStatus.LOADING)
            } else {
                LyricsUiState(trackId = track.mediaStoreId, status = LyricsDisplayStatus.LOADING)
            }
        }

        fetchJob = scope.launch {
            delay(PLAYBACK_DEBOUNCE_MS)
            if (currentTrack?.mediaStoreId != track.mediaStoreId || !currentIsPlaying) return@launch
            executeResolveWithBackoff(
                track = track,
                querySignature = querySignature,
                initialForceRefresh = false,
            )
        }
    }

    fun retryCurrentTrack() {
        val rawTrack = currentTrack ?: return
        val track = if (currentDurationMs > 0L && currentDurationMs != rawTrack.durationMs) {
            rawTrack.copy(durationMs = currentDurationMs)
        } else {
            rawTrack
        }
        val querySignature = querySignatureOf(track)
        fetchJob?.cancel()
        unregisterConnectivityListener()
        resolvedTrackId = null
        resolvedQuerySignature = null
        _uiState.update {
            LyricsUiState(
                trackId = track.mediaStoreId,
                status = LyricsDisplayStatus.LOADING,
            )
        }
        fetchJob = scope.launch {
            executeResolveWithBackoff(
                track = track,
                querySignature = querySignature,
                initialForceRefresh = true,
            )
        }
    }

    private suspend fun executeResolveWithBackoff(
        track: Track,
        querySignature: String,
        initialForceRefresh: Boolean,
    ) {
        val query = LyricsQuery.fromTrack(track)
        var forceRefresh = initialForceRefresh
        var lastOutcome: LyricsResolutionOutcome? = null

        for (attempt in 0..LYRICS_MAX_AUTO_RETRIES) {
            if (currentTrack?.mediaStoreId != track.mediaStoreId) return
            val outcome = try {
                lyricsRepository.resolveLyrics(
                    query = query,
                    forceRefresh = forceRefresh,
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                LyricsResolutionOutcome.TransientError(message = t.message)
            }
            if (currentTrack?.mediaStoreId != track.mediaStoreId) return
            lastOutcome = outcome

            val connected = networkMonitor.isCurrentlyConnected()
            val shouldRetry = attempt < LYRICS_MAX_AUTO_RETRIES &&
                isRetryableTransientOutcome(outcome = outcome, isNetworkConnected = connected)

            if (!shouldRetry) {
                finalizeOutcome(
                    trackId = track.mediaStoreId,
                    querySignature = querySignature,
                    outcome = outcome,
                )
                return
            }

            val delayMs = backoffDelayMsForAttempt(attempt) ?: break
            // Keep showing loading dots while auto-retrying.
            delay(delayMs)
            forceRefresh = true
        }

        val finalOutcome = lastOutcome ?: LyricsResolutionOutcome.NotFound
        finalizeOutcome(
            trackId = track.mediaStoreId,
            querySignature = querySignature,
            outcome = finalOutcome,
        )
    }

    private fun finalizeOutcome(
        trackId: Long,
        querySignature: String,
        outcome: LyricsResolutionOutcome,
    ) {
        if (currentTrack?.mediaStoreId != trackId) return
        resolvedTrackId = trackId
        resolvedQuerySignature = querySignature
        applyOutcome(trackId, outcome)
        if (_uiState.value.status == LyricsDisplayStatus.OFFLINE) {
            maybeRegisterOfflineConnectivityListener()
        } else {
            unregisterConnectivityListener()
        }
    }

    private fun maybeRegisterOfflineConnectivityListener() {
        if (!isLyricsUiActive) return
        if (_uiState.value.status != LyricsDisplayStatus.OFFLINE) return
        val track = currentTrack ?: return
        if (unregisterConnectivityCallback != null) return

        val expectedTrackId = track.mediaStoreId
        unregisterConnectivityCallback = networkMonitor.registerOneShotAvailableCallback {
            scope.launch {
                unregisterConnectivityListener()
                if (currentTrack?.mediaStoreId == expectedTrackId &&
                    _uiState.value.status == LyricsDisplayStatus.OFFLINE
                ) {
                    retryCurrentTrack()
                }
            }
        }
    }

    private fun unregisterConnectivityListener() {
        val unregister = unregisterConnectivityCallback ?: return
        unregisterConnectivityCallback = null
        unregister()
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
        unregisterConnectivityListener()
        scope.launch {
            val outcome = lyricsRepository.selectCandidate(
                query = LyricsQuery.fromTrack(track),
                candidate = candidate,
            )
            if (currentTrack?.mediaStoreId != track.mediaStoreId) return@launch
            resolvedTrackId = track.mediaStoreId
            resolvedQuerySignature = querySignatureOf(track)
            applyOutcome(track.mediaStoreId, outcome)
        }
    }

    fun importLyricsText(rawText: String, fileName: String?) {
        val track = currentTrack ?: return
        fetchJob?.cancel()
        unregisterConnectivityListener()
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
            resolvedQuerySignature = querySignatureOf(track)
            applyOutcome(track.mediaStoreId, outcome)
        }
    }

    fun savePastedLyrics(rawText: String) {
        val track = currentTrack ?: return
        fetchJob?.cancel()
        unregisterConnectivityListener()
        scope.launch {
            val outcome = lyricsRepository.saveUserLyrics(
                query = LyricsQuery.fromTrack(track),
                rawText = rawText,
                sourceId = "user_paste",
                sourceLabel = "Pasted by you",
            )
            if (currentTrack?.mediaStoreId != track.mediaStoreId) return@launch
            resolvedTrackId = track.mediaStoreId
            resolvedQuerySignature = querySignatureOf(track)
            applyOutcome(track.mediaStoreId, outcome)
        }
    }

    fun onCacheCleared() {
        val track = currentTrack ?: return
        if (_uiState.value.isUserProvided) return
        unregisterConnectivityListener()
        resolvedTrackId = null
        resolvedQuerySignature = null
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
                LyricsResolutionOutcome.NotFound,
                is LyricsResolutionOutcome.TransientError -> LyricsUiState(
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

    fun stepTimingOffset(deltaSteps: Int) {
        val track = currentTrack ?: return
        val newOffset = LyricsTimingNudge.stepOffsetMs(_uiState.value.offsetMs, deltaSteps)
        applyAndPersistTimingOffset(track, newOffset)
    }

    fun resetTimingOffset() {
        val track = currentTrack ?: return
        applyAndPersistTimingOffset(track, 0L)
    }

    private fun applyAndPersistTimingOffset(track: Track, offsetMs: Long) {
        val clamped = LyricsTimingNudge.clampOffsetMs(offsetMs)
        _uiState.update { state ->
            if (state.trackId == track.mediaStoreId) state.copy(offsetMs = clamped) else state
        }
        val dao = lyricsOffsetDao ?: return
        val duration = currentDurationMs.takeIf { it > 0L } ?: track.durationMs
        scope.launch(Dispatchers.IO) {
            if (clamped == 0L) {
                dao.deleteByTrackId(track.mediaStoreId)
            } else {
                dao.upsert(
                    LyricsOffsetEntity(
                        trackId = track.mediaStoreId,
                        offsetMs = clamped,
                        title = track.title,
                        artist = track.artist,
                        durationMs = duration,
                    ),
                )
            }
        }
    }

    private fun observeOffsetForTrack(trackId: Long) {
        val dao = lyricsOffsetDao ?: return
        offsetObserverJob?.cancel()
        offsetObserverJob = scope.launch {
            dao.observeOffsetMs(trackId).collect { offset ->
                val clamped = LyricsTimingNudge.clampOffsetMs(offset ?: 0L)
                _uiState.update { state ->
                    if (state.trackId == trackId) state.copy(offsetMs = clamped) else state
                }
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

    private fun querySignatureOf(track: Track): String =
        "${track.mediaStoreId}|${track.title}|${track.artist}|${track.album}|${track.durationMs}"

    private data class PlaybackLyricsSnapshot(
        val track: Track?,
        val isPlaying: Boolean,
        val effectiveDurationMs: Long,
    )

    private companion object {
        const val PLAYBACK_DEBOUNCE_MS = 1_750L
    }
}
