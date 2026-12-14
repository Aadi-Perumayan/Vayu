@file:OptIn(
    kotlinx.coroutines.ExperimentalCoroutinesApi::class,
    kotlinx.coroutines.FlowPreview::class,
)

package com.example.vayu.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.LibraryStatistics
import com.example.vayu.core.model.ListeningStatistics
import com.example.vayu.core.model.MonthlyStatistics
import com.example.vayu.core.model.StatsClock
import com.example.vayu.core.model.StatsPlayHistoryRow
import com.example.vayu.core.model.StatsTrackRow
import com.example.vayu.core.model.TopRotationMetric
import com.example.vayu.core.model.TopRotationRange
import com.example.vayu.core.model.computeForgottenGemsStats
import com.example.vayu.core.model.computeLibraryStatistics
import com.example.vayu.core.model.computeListeningStatistics
import com.example.vayu.core.model.computeMonthlyStatistics
import com.example.vayu.core.model.computeTopRotationStats
import com.example.vayu.core.model.currentYearMonth
import com.example.vayu.core.model.localCalendarDayKey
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
import java.time.YearMonth
import java.util.Locale
import javax.inject.Inject

enum class StatsSubTab {
    LIBRARY,
    LISTENING,
    MONTHLY,
}

data class StatisticsUiState(
    val libraryStatistics: LibraryStatistics? = null,
    val listeningStatistics: ListeningStatistics? = null,
    val recordListeningHistory: Boolean = true,
    val topRotationMetric: TopRotationMetric = TopRotationMetric.PLAYS,
    val topRotationRange: TopRotationRange = TopRotationRange.ALL_TIME,
    val monthlyStatsEnabled: Boolean = false,
    val selectedMonth: YearMonth? = null,
    val monthlyStatistics: MonthlyStatistics? = null,
)

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val statsClock: StatsClock,
) : ViewModel() {

    private val isTabVisible = MutableStateFlow(false)
    private val activeSubTab = MutableStateFlow(StatsSubTab.LIBRARY)
    private val _uiState = MutableStateFlow(
        StatisticsUiState(
            selectedMonth = statsClock.nowEpochMs().let { now ->
                currentYearMonth(now, statsClock.currentUtcOffsetMinutes(now))
            },
        ),
    )
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    private var cachedTrackRows: List<StatsTrackRow>? = null
    private var cachedHistoryRows: List<StatsPlayHistoryRow>? = null
    private var cachedHistoryDayKey: Long? = null
    private var libraryJob: Job? = null
    private var listeningJob: Job? = null
    private var topRotationJob: Job? = null
    private var monthlyJob: Job? = null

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
                            StatsSubTab.MONTHLY -> !currentState.monthlyStatsEnabled ||
                                currentState.monthlyStatistics != null
                        }
                    if (alreadyUpToDate) {
                        return@collect
                    }

                    cachedTrackRows = rows
                    val currentYear = statsClock.currentYear(nowEpochMs)
                    val zoneId = statsClock.currentZoneId()
                    val locale = Locale.getDefault()

                    when (subTab) {
                        StatsSubTab.LIBRARY -> {
                            val computed = withContext(Dispatchers.Default) {
                                computeLibraryStatistics(
                                    tracks = rows,
                                    currentYear = currentYear,
                                    locale = locale,
                                )
                            }
                            _uiState.update { it.copy(libraryStatistics = computed) }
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

                        StatsSubTab.MONTHLY -> {
                            val historySnapshot = cachedHistoryRows ?: return@collect
                            if (!isTabVisible.value || !_uiState.value.monthlyStatsEnabled) return@collect
                            val targetMonth = _uiState.value.selectedMonth
                                ?: currentYearMonth(nowEpochMs, offsetMinutes)
                            val updatedMonthly = withContext(Dispatchers.Default) {
                                computeMonthlyStatistics(
                                    sessions = historySnapshot,
                                    selectedMonth = targetMonth,
                                    nowEpochMs = nowEpochMs,
                                    currentUtcOffsetMinutes = offsetMinutes,
                                    locale = locale,
                                    tracks = rows,
                                    zoneId = zoneId,
                                )
                            }
                            _uiState.update { current ->
                                if (!current.monthlyStatsEnabled) {
                                    current.copy(monthlyStatistics = null)
                                } else {
                                    current.copy(
                                        selectedMonth = updatedMonthly.selectedMonth,
                                        monthlyStatistics = updatedMonthly,
                                    )
                                }
                            }
                        }
                    }
                }
        }

        viewModelScope.launch {
            combine(
                isTabVisible,
                activeSubTab,
                preferencesRepository.monthlyStatsEnabled.distinctUntilChanged(),
            ) { visible, subTab, monthlyEnabled ->
                visible && (
                    subTab == StatsSubTab.LISTENING ||
                        (subTab == StatsSubTab.MONTHLY && monthlyEnabled)
                    )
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
                    val subTab = activeSubTab.value
                    val currentState = _uiState.value
                    val alreadyUpToDate = cachedHistoryRows == rows &&
                        cachedHistoryDayKey == todayDayKey &&
                        when (subTab) {
                            StatsSubTab.LIBRARY -> true
                            StatsSubTab.LISTENING -> currentState.listeningStatistics != null
                            StatsSubTab.MONTHLY -> !currentState.monthlyStatsEnabled ||
                                currentState.monthlyStatistics != null
                        }
                    if (alreadyUpToDate) {
                        return@collect
                    }

                    cachedHistoryRows = rows
                    cachedHistoryDayKey = todayDayKey
                    val locale = Locale.getDefault()
                    val zoneId = statsClock.currentZoneId()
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
                            _uiState.update { it.copy(listeningStatistics = reconciled) }
                        }

                        StatsSubTab.MONTHLY -> {
                            if (!_uiState.value.monthlyStatsEnabled) return@collect
                            val targetMonth = _uiState.value.selectedMonth
                                ?: currentYearMonth(nowEpochMs, offsetMinutes)
                            val computedMonthly = withContext(Dispatchers.Default) {
                                computeMonthlyStatistics(
                                    sessions = rows,
                                    selectedMonth = targetMonth,
                                    nowEpochMs = nowEpochMs,
                                    currentUtcOffsetMinutes = offsetMinutes,
                                    locale = locale,
                                    tracks = tracksSnapshot.orEmpty(),
                                    zoneId = zoneId,
                                )
                            }
                            val latestTracks = cachedTrackRows
                            val latestMonth = _uiState.value.selectedMonth
                                ?: currentYearMonth(nowEpochMs, offsetMinutes)
                            val reconciledMonthly = when {
                                !_uiState.value.monthlyStatsEnabled -> null
                                latestMonth == targetMonth && latestTracks == tracksSnapshot -> computedMonthly
                                else -> withContext(Dispatchers.Default) {
                                    computeMonthlyStatistics(
                                        sessions = rows,
                                        selectedMonth = latestMonth,
                                        nowEpochMs = nowEpochMs,
                                        currentUtcOffsetMinutes = offsetMinutes,
                                        locale = locale,
                                        tracks = latestTracks.orEmpty(),
                                        zoneId = zoneId,
                                    )
                                }
                            }
                            _uiState.update {
                                it.copy(
                                    selectedMonth = reconciledMonthly?.selectedMonth ?: it.selectedMonth,
                                    monthlyStatistics = reconciledMonthly,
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

        viewModelScope.launch {
            isTabVisible
                .flatMapLatest { visible ->
                    if (visible) {
                        preferencesRepository.monthlyStatsEnabled.distinctUntilChanged()
                    } else {
                        emptyFlow()
                    }
                }
                .collect { enabled ->
                    _uiState.update { current ->
                        current.copy(
                            monthlyStatsEnabled = enabled,
                            monthlyStatistics = if (enabled) current.monthlyStatistics else null,
                        )
                    }
                    if (enabled && activeSubTab.value == StatsSubTab.MONTHLY) {
                        recomputeMonthlyFromCache()
                    } else if (!enabled) {
                        monthlyJob?.cancel()
                    }
                }
        }
    }

    fun setTabVisible(visible: Boolean) {
        isTabVisible.value = visible
        if (!visible) {
            libraryJob?.cancel()
            listeningJob?.cancel()
            topRotationJob?.cancel()
            monthlyJob?.cancel()
        }
    }

    fun setSelectedSubTab(subTab: StatsSubTab) {
        if (activeSubTab.value == subTab) return
        activeSubTab.value = subTab
        when (subTab) {
            StatsSubTab.LIBRARY -> {
                listeningJob?.cancel()
                topRotationJob?.cancel()
                monthlyJob?.cancel()
                recomputeLibraryFromCacheIfNeeded()
            }

            StatsSubTab.LISTENING -> {
                libraryJob?.cancel()
                monthlyJob?.cancel()
                recomputeListeningFromCacheIfNeeded()
            }

            StatsSubTab.MONTHLY -> {
                libraryJob?.cancel()
                listeningJob?.cancel()
                topRotationJob?.cancel()
                if (_uiState.value.monthlyStatsEnabled && _uiState.value.monthlyStatistics == null) {
                    recomputeMonthlyFromCache()
                }
            }
        }
    }

    private fun recomputeLibraryFromCacheIfNeeded() {
        if (!isTabVisible.value || activeSubTab.value != StatsSubTab.LIBRARY) return
        if (_uiState.value.libraryStatistics != null) return
        val rows = cachedTrackRows ?: return
        val nowEpochMs = statsClock.nowEpochMs()
        val currentYear = statsClock.currentYear(nowEpochMs)
        val locale = Locale.getDefault()
        libraryJob?.cancel()
        libraryJob = viewModelScope.launch {
            val computed = withContext(Dispatchers.Default) {
                computeLibraryStatistics(
                    tracks = rows,
                    currentYear = currentYear,
                    locale = locale,
                )
            }
            _uiState.update { it.copy(libraryStatistics = computed) }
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
            _uiState.update { it.copy(listeningStatistics = computed) }
        }
    }

    fun selectPreviousMonth() {
        stepSelectedMonth(-1L)
    }

    fun selectNextMonth() {
        stepSelectedMonth(1L)
    }

    private fun stepSelectedMonth(deltaMonths: Long) {
        val current = _uiState.value
        if (!current.monthlyStatsEnabled) return
        val monthly = current.monthlyStatistics ?: return
        val baseMonth = current.selectedMonth ?: monthly.selectedMonth
        val nextMonth = baseMonth.plusMonths(deltaMonths)
            .coerceIn(monthly.earliestMonth, monthly.latestMonth)
        if (nextMonth == baseMonth) return
        _uiState.update { it.copy(selectedMonth = nextMonth) }
        recomputeMonthlyFromCache()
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

    private fun recomputeMonthlyFromCache() {
        if (!isTabVisible.value || activeSubTab.value != StatsSubTab.MONTHLY || !_uiState.value.monthlyStatsEnabled) return
        val historySnapshot = cachedHistoryRows ?: return
        val tracksSnapshot = cachedTrackRows.orEmpty()
        val nowEpochMs = statsClock.nowEpochMs()
        val offsetMinutes = statsClock.currentUtcOffsetMinutes(nowEpochMs)
        val zoneId = statsClock.currentZoneId()
        val targetMonth = _uiState.value.selectedMonth
            ?: currentYearMonth(nowEpochMs, offsetMinutes)
        val locale = Locale.getDefault()
        monthlyJob?.cancel()
        monthlyJob = viewModelScope.launch {
            val computed = withContext(Dispatchers.Default) {
                computeMonthlyStatistics(
                    sessions = historySnapshot,
                    selectedMonth = targetMonth,
                    nowEpochMs = nowEpochMs,
                    currentUtcOffsetMinutes = offsetMinutes,
                    locale = locale,
                    tracks = tracksSnapshot,
                    zoneId = zoneId,
                )
            }
            _uiState.update { current ->
                if (!current.monthlyStatsEnabled) {
                    current.copy(monthlyStatistics = null)
                } else {
                    current.copy(
                        selectedMonth = computed.selectedMonth,
                        monthlyStatistics = computed,
                    )
                }
            }
        }
    }

    private companion object {
        const val STATS_DEBOUNCE_MS = 500L
    }
}
