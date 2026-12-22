@file:OptIn(
    kotlinx.coroutines.ExperimentalCoroutinesApi::class,
    kotlinx.coroutines.FlowPreview::class,
)

package com.example.vayu.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.LibraryStatistics
import com.example.vayu.core.model.ListeningStatistics
import com.example.vayu.core.model.PlaylistStatsRow
import com.example.vayu.core.model.StatsClock
import com.example.vayu.core.model.StatsPlayHistoryRow
import com.example.vayu.core.model.StatsTrackRow
import com.example.vayu.core.model.TopRotationMetric
import com.example.vayu.core.model.TopRotationRange
import com.example.vayu.core.model.buildSongPostcard
import com.example.vayu.core.model.canGoNextMonth
import com.example.vayu.core.model.canGoPrevMonth
import com.example.vayu.core.model.computeForgottenGemsStats
import com.example.vayu.core.model.computeLibraryStatistics
import com.example.vayu.core.model.computeListeningStatistics
import com.example.vayu.core.model.computeTopRotationStats
import com.example.vayu.core.model.currentLocalDate
import com.example.vayu.core.model.dateAddedMsToYearMonth
import com.example.vayu.core.model.epochMsToYearMonth
import com.example.vayu.core.model.localCalendarDayKey
import com.example.vayu.core.model.monthBoundsEpochMs
import com.example.vayu.core.model.normalizeDateAddedSecToMs
import com.example.vayu.core.model.parseSavedYearMonth
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PlaylistRepository
import com.example.vayu.data.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject

enum class StatsSubTab {
    LISTENING,
    LIBRARY,
}

data class StatisticsUiState(
    val libraryStatistics: LibraryStatistics? = null,
    val playlistStatsRows: List<PlaylistStatsRow> = emptyList(),
    val addedThisMonthCount: Int = 0,
    val listeningStatistics: ListeningStatistics? = null,
    val listeningSessions: List<StatsPlayHistoryRow> = emptyList(),
    val selectedMonth: YearMonth? = null,
    val earliestMonth: YearMonth? = null,
    val currentMonth: YearMonth = YearMonth.now(),
    val todayDate: LocalDate = LocalDate.now(),
    val recordListeningHistory: Boolean = true,
    val topRotationMetric: TopRotationMetric = TopRotationMetric.PLAYS,
    val topRotationRange: TopRotationRange = TopRotationRange.ALL_TIME,
    val activePostcard: SongPostcardSheetState? = null,
)

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val playlistRepository: PlaylistRepository,
    private val preferencesRepository: PreferencesRepository,
    private val statsClock: StatsClock,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val isTabVisible = MutableStateFlow(false)
    private val activeSubTab = MutableStateFlow(StatsSubTab.LISTENING)
    private val selectedMonthFlow = MutableStateFlow(
        parseSavedYearMonth(savedStateHandle[KEY_SELECTED_MONTH]),
    )
    private val _uiState = MutableStateFlow(
        statsClock.nowEpochMs().let { now ->
            val offset = statsClock.currentUtcOffsetMinutes(now)
            val today = currentLocalDate(now, offset)
            StatisticsUiState(
                selectedMonth = selectedMonthFlow.value,
                currentMonth = YearMonth.from(today),
                todayDate = today,
            )
        },
    )
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    private var cachedTrackRows: List<StatsTrackRow>? = null
    private var cachedHistoryRows: List<StatsPlayHistoryRow>? = null
    private var cachedHistoryDayKey: Long? = null
    private var cachedHistoryMonth: YearMonth? = null
    private var libraryJob: Job? = null
    private var listeningJob: Job? = null
    private var topRotationJob: Job? = null
    private var postcardJob: Job? = null

    init {
        viewModelScope.launch {
            isTabVisible
                .flatMapLatest { visible ->
                    if (visible) {
                        libraryRepository.observeEarliestPlayTimestamp()
                    } else {
                        emptyFlow()
                    }
                }
                .collect { earliestMs ->
                    val zoneId = ZoneId.systemDefault()
                    val earliestYm = earliestMs?.let { epochMsToYearMonth(it, zoneId) }
                    _uiState.update { it.copy(earliestMonth = earliestYm) }
                }
        }

        viewModelScope.launch {
            combine(
                isTabVisible,
                activeSubTab,
                selectedMonthFlow,
            ) { visible, subTab, selectedMonth ->
                Pair(visible && subTab == StatsSubTab.LIBRARY, selectedMonth)
            }
                .distinctUntilChanged()
                .flatMapLatest { (shouldCollect, selectedMonth) ->
                    if (!shouldCollect) {
                        emptyFlow()
                    } else if (selectedMonth == null) {
                        playlistRepository.observePerPlaylistStats(startMs = null, endMs = null)
                    } else {
                        val (startMs, endMs) = monthBoundsEpochMs(selectedMonth, ZoneId.systemDefault())
                        playlistRepository.observePerPlaylistStats(startMs = startMs, endMs = endMs)
                    }
                }
                .collect { playlistRows ->
                    _uiState.update { it.copy(playlistStatsRows = playlistRows) }
                }
        }

        viewModelScope.launch {
            isTabVisible
                .flatMapLatest { visible ->
                    if (visible) {
                        libraryRepository.observeStatsTracks().debounce(STATS_DEBOUNCE_MS)
                    } else {
                        emptyFlow()
                    }
                }
                .collect { rows ->
                    val nowEpochMs = statsClock.nowEpochMs()
                    val offsetMinutes = statsClock.currentUtcOffsetMinutes(nowEpochMs)
                    val todayDayKey = localCalendarDayKey(nowEpochMs, offsetMinutes)
                    val subTab = activeSubTab.value
                    val currentState = _uiState.value
                    val alreadyUpToDate = cachedTrackRows == rows &&
                        cachedHistoryDayKey == todayDayKey &&
                        when (subTab) {
                            StatsSubTab.LIBRARY -> currentState.libraryStatistics != null
                            StatsSubTab.LISTENING -> currentState.listeningStatistics != null
                        }
                    if (alreadyUpToDate) {
                        return@collect
                    }

                    cachedTrackRows = rows
                    val currentYear = statsClock.currentYear(nowEpochMs)
                    val zoneId = statsClock.currentZoneId()
                    val todayDate = currentLocalDate(nowEpochMs, offsetMinutes)
                    val currentMonth = YearMonth.from(todayDate)
                    val locale = Locale.getDefault()

                    when (subTab) {
                        StatsSubTab.LIBRARY -> {
                            val (computed, addedCount) = withContext(Dispatchers.Default) {
                                val lib = computeLibraryStatistics(
                                    tracks = rows,
                                    currentYear = currentYear,
                                    locale = locale,
                                )
                                val added = rows.count { track ->
                                    dateAddedMsToYearMonth(
                                        normalizeDateAddedSecToMs(track.dateAddedSec),
                                        zoneId,
                                    ) == currentMonth
                                }
                                lib to added
                            }
                            _uiState.update {
                                it.copy(
                                    libraryStatistics = computed,
                                    addedThisMonthCount = addedCount,
                                    currentMonth = currentMonth,
                                    todayDate = todayDate,
                                )
                            }
                        }

                        StatsSubTab.LISTENING -> {
                            val historySnapshot = cachedHistoryRows ?: return@collect
                            val gems = withContext(Dispatchers.Default) {
                                computeForgottenGemsStats(
                                    tracks = rows,
                                    sessions = historySnapshot,
                                    nowEpochMs = nowEpochMs,
                                    locale = locale,
                                )
                            }
                            _uiState.update { current ->
                                current.copy(
                                    listeningStatistics = current.listeningStatistics?.copy(forgottenGems = gems),
                                )
                            }
                        }
                    }
                }
        }

        viewModelScope.launch {
            combine(
                isTabVisible,
                activeSubTab,
                selectedMonthFlow,
            ) { visible, subTab, selectedMonth ->
                Triple(visible && subTab == StatsSubTab.LISTENING, selectedMonth, Unit)
            }
                .distinctUntilChanged { a, b -> a.first == b.first && a.second == b.second }
                .flatMapLatest { (shouldCollectHistory, selectedMonth, _) ->
                    if (!shouldCollectHistory) {
                        emptyFlow()
                    } else if (selectedMonth == null) {
                        libraryRepository.observeStatsPlayHistory()
                    } else {
                        val (startMs, endMs) = monthBoundsEpochMs(selectedMonth, ZoneId.systemDefault())
                        libraryRepository.observeStatsPlayHistoryInRange(startMs = startMs, endMs = endMs)
                    }
                }
                .collect { rows ->
                    val selectedMonth = selectedMonthFlow.value
                    val nowEpochMs = statsClock.nowEpochMs()
                    val offsetMinutes = statsClock.currentUtcOffsetMinutes(nowEpochMs)
                    val todayDayKey = localCalendarDayKey(nowEpochMs, offsetMinutes)
                    val todayDate = currentLocalDate(nowEpochMs, offsetMinutes)
                    val currentMonth = YearMonth.from(todayDate)
                    val currentState = _uiState.value
                    val alreadyUpToDate = cachedHistoryRows == rows &&
                        cachedHistoryDayKey == todayDayKey &&
                        cachedHistoryMonth == selectedMonth &&
                        currentState.listeningStatistics != null
                    if (alreadyUpToDate) {
                        return@collect
                    }

                    cachedHistoryRows = rows
                    cachedHistoryDayKey = todayDayKey
                    cachedHistoryMonth = selectedMonth
                    val locale = Locale.getDefault()
                    val tracksSnapshot = cachedTrackRows

                    val metric = _uiState.value.topRotationMetric
                    val range = _uiState.value.topRotationRange
                    val computed = withContext(Dispatchers.Default) {
                        computeListeningStatistics(
                            sessions = rows,
                            nowEpochMs = nowEpochMs,
                            currentUtcOffsetMinutes = offsetMinutes,
                            tracks = tracksSnapshot,
                            topRotationMetric = metric,
                            topRotationRange = range,
                            locale = locale,
                        )
                    }
                    val latestTracks = cachedTrackRows
                    val latestMetric = _uiState.value.topRotationMetric
                    val latestRange = _uiState.value.topRotationRange
                    val reconciled = if (
                        (computed.forgottenGems == null && latestTracks != null) ||
                        latestMetric != metric ||
                        latestRange != range
                    ) {
                        withContext(Dispatchers.Default) {
                            computed.copy(
                                forgottenGems = computed.forgottenGems ?: latestTracks?.let {
                                    computeForgottenGemsStats(
                                        tracks = it,
                                        sessions = rows,
                                        nowEpochMs = nowEpochMs,
                                        locale = locale,
                                    )
                                },
                                topRotation = if (latestMetric != metric || latestRange != range) {
                                    computeTopRotationStats(
                                        sessions = rows,
                                        metric = latestMetric,
                                        range = latestRange,
                                        nowEpochMs = nowEpochMs,
                                        locale = locale,
                                    )
                                } else {
                                    computed.topRotation
                                },
                            )
                        }
                    } else {
                        computed
                    }
                    _uiState.update {
                        it.copy(
                            listeningStatistics = reconciled,
                            listeningSessions = rows,
                            selectedMonth = selectedMonth,
                            currentMonth = currentMonth,
                            todayDate = todayDate,
                        )
                    }
                }
        }

        viewModelScope.launch {
            combine(isTabVisible, activeSubTab) { visible, subTab ->
                visible && subTab == StatsSubTab.LISTENING
            }
                .distinctUntilChanged()
                .flatMapLatest { shouldCollectPref ->
                    if (shouldCollectPref) {
                        preferencesRepository.recordListeningHistory.distinctUntilChanged()
                    } else {
                        emptyFlow()
                    }
                }
                .collect { enabled ->
                    _uiState.update { it.copy(recordListeningHistory = enabled) }
                }
        }
    }

    fun setTabVisible(visible: Boolean) {
        isTabVisible.value = visible
        if (!visible) {
            libraryJob?.cancel()
            listeningJob?.cancel()
            topRotationJob?.cancel()
        }
    }

    fun setSelectedSubTab(subTab: StatsSubTab) {
        if (activeSubTab.value == subTab) return
        activeSubTab.value = subTab
        when (subTab) {
            StatsSubTab.LIBRARY -> {
                listeningJob?.cancel()
                topRotationJob?.cancel()
                recomputeLibraryFromCacheIfNeeded()
            }

            StatsSubTab.LISTENING -> {
                libraryJob?.cancel()
                recomputeListeningFromCacheIfNeeded()
            }
        }
    }

    fun selectPreviousMonth() {
        val state = _uiState.value
        val currentSelection = selectedMonthFlow.value
        if (!canGoPrevMonth(currentSelection, state.earliestMonth)) return
        setSelectedMonth(currentSelection!!.minusMonths(1))
    }

    fun selectNextMonth() {
        val state = _uiState.value
        val currentSelection = selectedMonthFlow.value
        if (!canGoNextMonth(currentSelection, state.currentMonth)) return
        setSelectedMonth(currentSelection!!.plusMonths(1))
    }

    fun toggleAllTime() {
        val currentSelection = selectedMonthFlow.value
        val next = if (currentSelection == null) {
            _uiState.value.currentMonth
        } else {
            null
        }
        setSelectedMonth(next)
    }

    private fun setSelectedMonth(month: YearMonth?) {
        if (selectedMonthFlow.value == month) return
        listeningJob?.cancel()
        topRotationJob?.cancel()
        savedStateHandle[KEY_SELECTED_MONTH] = month?.toString()
        selectedMonthFlow.value = month
        _uiState.update { it.copy(selectedMonth = month) }
    }

    private fun recomputeLibraryFromCacheIfNeeded() {
        if (!isTabVisible.value || activeSubTab.value != StatsSubTab.LIBRARY) return
        if (_uiState.value.libraryStatistics != null) return
        val rows = cachedTrackRows ?: return
        val nowEpochMs = statsClock.nowEpochMs()
        val offsetMinutes = statsClock.currentUtcOffsetMinutes(nowEpochMs)
        val todayDate = currentLocalDate(nowEpochMs, offsetMinutes)
        val currentMonth = YearMonth.from(todayDate)
        val zoneId = statsClock.currentZoneId()
        val currentYear = statsClock.currentYear(nowEpochMs)
        val locale = Locale.getDefault()
        libraryJob?.cancel()
        libraryJob = viewModelScope.launch {
            val (computed, addedCount) = withContext(Dispatchers.Default) {
                val lib = computeLibraryStatistics(
                    tracks = rows,
                    currentYear = currentYear,
                    locale = locale,
                )
                val added = rows.count { track ->
                    dateAddedMsToYearMonth(
                        normalizeDateAddedSecToMs(track.dateAddedSec),
                        zoneId,
                    ) == currentMonth
                }
                lib to added
            }
            _uiState.update {
                it.copy(
                    libraryStatistics = computed,
                    addedThisMonthCount = addedCount,
                    currentMonth = currentMonth,
                    todayDate = todayDate,
                )
            }
        }
    }

    private fun recomputeListeningFromCacheIfNeeded() {
        if (!isTabVisible.value || activeSubTab.value != StatsSubTab.LISTENING) return
        val historySnapshot = cachedHistoryRows ?: return
        val selectedMonth = selectedMonthFlow.value
        val nowEpochMs = statsClock.nowEpochMs()
        val offsetMinutes = statsClock.currentUtcOffsetMinutes(nowEpochMs)
        val todayDayKey = localCalendarDayKey(nowEpochMs, offsetMinutes)
        if (_uiState.value.listeningStatistics != null &&
            cachedHistoryDayKey == todayDayKey &&
            cachedHistoryMonth == selectedMonth
        ) {
            return
        }
        val todayDate = currentLocalDate(nowEpochMs, offsetMinutes)
        val currentMonth = YearMonth.from(todayDate)
        val tracksSnapshot = cachedTrackRows
        val metric = _uiState.value.topRotationMetric
        val range = _uiState.value.topRotationRange
        val locale = Locale.getDefault()
        listeningJob?.cancel()
        listeningJob = viewModelScope.launch {
            val computed = withContext(Dispatchers.Default) {
                computeListeningStatistics(
                    sessions = historySnapshot,
                    nowEpochMs = nowEpochMs,
                    currentUtcOffsetMinutes = offsetMinutes,
                    tracks = tracksSnapshot,
                    topRotationMetric = metric,
                    topRotationRange = range,
                    locale = locale,
                )
            }
            _uiState.update {
                it.copy(
                    listeningStatistics = computed,
                    listeningSessions = historySnapshot,
                    selectedMonth = selectedMonth,
                    currentMonth = currentMonth,
                    todayDate = todayDate,
                )
            }
        }
    }

    fun setTopRotationMetric(metric: TopRotationMetric) {
        if (_uiState.value.topRotationMetric == metric) return
        _uiState.update { it.copy(topRotationMetric = metric) }
        recomputeTopRotationFromCache()
    }

    fun setTopRotationRange(range: TopRotationRange) {
        if (_uiState.value.topRotationRange == range) return
        _uiState.update { it.copy(topRotationRange = range) }
        recomputeTopRotationFromCache()
    }

    fun openSongPostcard(
        trackId: Long,
        title: String,
        artist: String,
    ) {
        if (trackId <= 0L) return
        postcardJob?.cancel()
        _uiState.update {
            it.copy(
                activePostcard = SongPostcardSheetState(
                    trackId = trackId,
                    title = title,
                    artist = artist,
                    isLoading = true,
                ),
            )
        }
        postcardJob = viewModelScope.launch {
            val zoneId = statsClock.currentZoneId()
            val (track, stats) = withContext(Dispatchers.Default) {
                val loadedTrack = libraryRepository.getTrackById(trackId)
                val history = libraryRepository.getPostcardHistory()
                val computed = buildSongPostcard(
                    history = history,
                    targetTrackId = trackId,
                    zoneId = zoneId,
                )
                loadedTrack to computed
            }
            _uiState.update { current ->
                val active = current.activePostcard
                if (active == null || active.trackId != trackId) {
                    current
                } else {
                    current.copy(
                        activePostcard = active.copy(
                            track = track,
                            isLoading = false,
                            stats = stats,
                        ),
                    )
                }
            }
        }
    }

    fun dismissSongPostcard() {
        postcardJob?.cancel()
        postcardJob = null
        _uiState.update { it.copy(activePostcard = null) }
    }

    fun setPostcardSharing(isSharing: Boolean) {
        _uiState.update { current ->
            val active = current.activePostcard ?: return@update current
            current.copy(activePostcard = active.copy(isSharing = isSharing))
        }
    }

    private fun recomputeTopRotationFromCache() {
        val historySnapshot = cachedHistoryRows ?: return
        val metric = _uiState.value.topRotationMetric
        val range = _uiState.value.topRotationRange
        val nowEpochMs = statsClock.nowEpochMs()
        val locale = Locale.getDefault()
        topRotationJob?.cancel()
        topRotationJob = viewModelScope.launch {
            val updatedRotation = withContext(Dispatchers.Default) {
                computeTopRotationStats(
                    sessions = historySnapshot,
                    metric = metric,
                    range = range,
                    nowEpochMs = nowEpochMs,
                    locale = locale,
                )
            }
            _uiState.update { current ->
                current.copy(
                    listeningStatistics = current.listeningStatistics?.copy(topRotation = updatedRotation),
                )
            }
        }
    }

    private companion object {
        const val STATS_DEBOUNCE_MS = 500L
        const val KEY_SELECTED_MONTH = "stats_selected_month"
    }
}
