@file:OptIn(
    kotlinx.coroutines.ExperimentalCoroutinesApi::class,
    kotlinx.coroutines.FlowPreview::class,
)

package com.example.vayu.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.LibraryStatistics
import com.example.vayu.core.model.ListeningStatistics
import com.example.vayu.core.model.StatsClock
import com.example.vayu.core.model.StatsPlayHistoryRow
import com.example.vayu.core.model.StatsTrackRow
import com.example.vayu.core.model.TopRotationMetric
import com.example.vayu.core.model.TopRotationRange
import com.example.vayu.core.model.computeForgottenGemsStats
import com.example.vayu.core.model.computeLibraryStatistics
import com.example.vayu.core.model.computeListeningStatistics
import com.example.vayu.core.model.computeTopRotationStats
import com.example.vayu.core.model.currentLocalDate
import com.example.vayu.core.model.currentYearMonth
import com.example.vayu.core.model.dateAddedMsToYearMonth
import com.example.vayu.core.model.localCalendarDayKey
import com.example.vayu.core.model.normalizeDateAddedSecToMs
import com.example.vayu.data.repository.LibraryRepository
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
import java.util.Locale
import javax.inject.Inject

enum class StatsSubTab {
    LISTENING,
    LIBRARY,
}

data class StatisticsUiState(
    val libraryStatistics: LibraryStatistics? = null,
    val addedThisMonthCount: Int = 0,
    val listeningStatistics: ListeningStatistics? = null,
    val listeningSessions: List<StatsPlayHistoryRow> = emptyList(),
    val currentMonth: YearMonth = YearMonth.now(),
    val todayDate: LocalDate = LocalDate.now(),
    val recordListeningHistory: Boolean = true,
    val topRotationMetric: TopRotationMetric = TopRotationMetric.PLAYS,
    val topRotationRange: TopRotationRange = TopRotationRange.ALL_TIME,
)

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val statsClock: StatsClock,
) : ViewModel() {

    private val isTabVisible = MutableStateFlow(false)
    private val activeSubTab = MutableStateFlow(StatsSubTab.LISTENING)
    private val _uiState = MutableStateFlow(
        statsClock.nowEpochMs().let { now ->
            val offset = statsClock.currentUtcOffsetMinutes(now)
            val today = currentLocalDate(now, offset)
            StatisticsUiState(
                currentMonth = YearMonth.from(today),
                todayDate = today,
            )
        },
    )
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    private var cachedTrackRows: List<StatsTrackRow>? = null
    private var cachedHistoryRows: List<StatsPlayHistoryRow>? = null
    private var cachedHistoryDayKey: Long? = null
    private var libraryJob: Job? = null
    private var listeningJob: Job? = null
    private var topRotationJob: Job? = null

    init {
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
            ) { visible, subTab ->
                visible && subTab == StatsSubTab.LISTENING
            }
                .distinctUntilChanged()
                .flatMapLatest { shouldCollectHistory ->
                    if (shouldCollectHistory) {
                        libraryRepository.observeStatsPlayHistory().debounce(STATS_DEBOUNCE_MS)
                    } else {
                        emptyFlow()
                    }
                }
                .collect { rows ->
                    val nowEpochMs = statsClock.nowEpochMs()
                    val offsetMinutes = statsClock.currentUtcOffsetMinutes(nowEpochMs)
                    val todayDayKey = localCalendarDayKey(nowEpochMs, offsetMinutes)
                    val todayDate = currentLocalDate(nowEpochMs, offsetMinutes)
                    val currentMonth = YearMonth.from(todayDate)
                    val subTab = activeSubTab.value
                    val currentState = _uiState.value
                    val alreadyUpToDate = cachedHistoryRows == rows &&
                        cachedHistoryDayKey == todayDayKey &&
                        when (subTab) {
                            StatsSubTab.LIBRARY -> true
                            StatsSubTab.LISTENING -> currentState.listeningStatistics != null
                        }
                    if (alreadyUpToDate) {
                        return@collect
                    }

                    cachedHistoryRows = rows
                    cachedHistoryDayKey = todayDayKey
                    val locale = Locale.getDefault()
                    val tracksSnapshot = cachedTrackRows

                    when (subTab) {
                        StatsSubTab.LIBRARY -> Unit

                        StatsSubTab.LISTENING -> {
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
                                    currentMonth = currentMonth,
                                    todayDate = todayDate,
                                )
                            }
                        }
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
        val nowEpochMs = statsClock.nowEpochMs()
        val offsetMinutes = statsClock.currentUtcOffsetMinutes(nowEpochMs)
        val todayDayKey = localCalendarDayKey(nowEpochMs, offsetMinutes)
        if (_uiState.value.listeningStatistics != null && cachedHistoryDayKey == todayDayKey) {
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
    }
}
