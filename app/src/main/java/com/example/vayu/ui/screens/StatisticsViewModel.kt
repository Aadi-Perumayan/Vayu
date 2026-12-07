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
                    val monthlyNeedsUpdate = _uiState.value.monthlyStatsEnabled &&
                        cachedHistoryRows != null &&
                        _uiState.value.monthlyStatistics == null
                    if (cachedTrackRows == rows &&
                        _uiState.value.libraryStatistics != null &&
                        cachedHistoryDayKey == todayDayKey &&
                        !monthlyNeedsUpdate
                    ) {
                        return@collect
                    }
                    val currentYear = statsClock.currentYear(nowEpochMs)
                    val zoneId = statsClock.currentZoneId()
                    val locale = Locale.getDefault()
                    val computed = withContext(Dispatchers.Default) {
                        computeLibraryStatistics(
                            tracks = rows,
                            currentYear = currentYear,
                            locale = locale,
                        )
                    }
                    cachedTrackRows = rows
                    _uiState.update { it.copy(libraryStatistics = computed) }

                    val historySnapshot = cachedHistoryRows
                    if (historySnapshot != null) {
                        val gems = withContext(Dispatchers.Default) {
                            computeForgottenGemsStats(
                                tracks = rows,
                                sessions = historySnapshot,
                                nowEpochMs = nowEpochMs,
                                locale = locale,
                            )
                        }
                        val targetMonth = _uiState.value.selectedMonth
                            ?: currentYearMonth(nowEpochMs, offsetMinutes)
                        val updatedMonthly = if (isTabVisible.value && _uiState.value.monthlyStatsEnabled) {
                            withContext(Dispatchers.Default) {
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
                        } else {
                            null
                        }
                        _uiState.update { current ->
                            current.copy(
                                listeningStatistics = current.listeningStatistics?.copy(forgottenGems = gems),
                                selectedMonth = if (current.monthlyStatsEnabled && updatedMonthly != null) {
                                    updatedMonthly.selectedMonth
                                } else {
                                    current.selectedMonth
                                },
                                monthlyStatistics = if (current.monthlyStatsEnabled) {
                                    updatedMonthly ?: current.monthlyStatistics
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
        }

        viewModelScope.launch {
            isTabVisible
                .flatMapLatest { visible ->
                    if (visible) {
                        libraryRepository.observeStatsPlayHistory().debounce(STATS_DEBOUNCE_MS)
                    } else {
                        emptyFlow()
                    }
                }
                .collect { rows ->
                    val nowEpochMs = statsClock.nowEpochMs()
                    val offsetMinutes = statsClock.currentUtcOffsetMinutes(nowEpochMs)
                    val todayDayKey = localCalendarDayKey(nowEpochMs, offsetMinutes)
                    if (cachedHistoryRows == rows &&
                        cachedHistoryDayKey == todayDayKey &&
                        _uiState.value.listeningStatistics != null &&
                        (!_uiState.value.monthlyStatsEnabled || _uiState.value.monthlyStatistics != null)
                    ) {
                        return@collect
                    }
                    val locale = Locale.getDefault()
                    val zoneId = statsClock.currentZoneId()
                    val tracksSnapshot = cachedTrackRows
                    val metric = _uiState.value.topRotationMetric
                    val range = _uiState.value.topRotationRange
                    val monthlyEnabled = _uiState.value.monthlyStatsEnabled
                    val targetMonth = _uiState.value.selectedMonth
                        ?: currentYearMonth(nowEpochMs, offsetMinutes)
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
                    val computedMonthly = if (monthlyEnabled) {
                        withContext(Dispatchers.Default) {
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
                    } else {
                        null
                    }
                    cachedHistoryRows = rows
                    cachedHistoryDayKey = todayDayKey

                    val latestTracks = cachedTrackRows
                    val latestMetric = _uiState.value.topRotationMetric
                    val latestRange = _uiState.value.topRotationRange
                    val latestMonthlyEnabled = _uiState.value.monthlyStatsEnabled
                    val latestMonth = _uiState.value.selectedMonth
                        ?: currentYearMonth(nowEpochMs, offsetMinutes)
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
                    val reconciledMonthly = when {
                        !latestMonthlyEnabled -> null
                        computedMonthly != null && latestMonth == targetMonth && latestTracks == tracksSnapshot -> computedMonthly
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
                            listeningStatistics = reconciled,
                            selectedMonth = reconciledMonthly?.selectedMonth ?: it.selectedMonth,
                            monthlyStatistics = reconciledMonthly,
                        )
                    }
                }
        }

        viewModelScope.launch {
            isTabVisible
                .flatMapLatest { visible ->
                    if (visible) {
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
                    if (enabled) {
                        recomputeMonthlyFromCache()
                    } else {
                        monthlyJob?.cancel()
                    }
                }
        }
    }

    fun setTabVisible(visible: Boolean) {
        isTabVisible.value = visible
        if (!visible) {
            monthlyJob?.cancel()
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
        if (!isTabVisible.value || !_uiState.value.monthlyStatsEnabled) return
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
