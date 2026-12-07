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
import java.util.Locale
import javax.inject.Inject

data class StatisticsUiState(
    val libraryStatistics: LibraryStatistics? = null,
    val listeningStatistics: ListeningStatistics? = null,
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
    private val _uiState = MutableStateFlow(StatisticsUiState())
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    private var cachedTrackRows: List<StatsTrackRow>? = null
    private var cachedHistoryRows: List<StatsPlayHistoryRow>? = null
    private var cachedHistoryDayKey: Long? = null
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
                    if (cachedTrackRows == rows &&
                        _uiState.value.libraryStatistics != null &&
                        cachedHistoryDayKey == todayDayKey
                    ) {
                        return@collect
                    }
                    val currentYear = statsClock.currentYear(nowEpochMs)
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
                        _uiState.update { current ->
                            current.copy(
                                listeningStatistics = current.listeningStatistics?.copy(forgottenGems = gems),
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
                        _uiState.value.listeningStatistics != null
                    ) {
                        return@collect
                    }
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
                    cachedHistoryRows = rows
                    cachedHistoryDayKey = todayDayKey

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
    }

    fun setTabVisible(visible: Boolean) {
        isTabVisible.value = visible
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
