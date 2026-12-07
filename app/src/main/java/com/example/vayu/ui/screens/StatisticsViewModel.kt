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
import com.example.vayu.core.model.computeLibraryStatistics
import com.example.vayu.core.model.computeListeningStatistics
import com.example.vayu.core.model.localCalendarDayKey
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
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
                    if (cachedTrackRows == rows && _uiState.value.libraryStatistics != null) {
                        return@collect
                    }
                    val currentYear = statsClock.currentYear()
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
                    val computed = withContext(Dispatchers.Default) {
                        computeListeningStatistics(
                            sessions = rows,
                            nowEpochMs = nowEpochMs,
                            currentUtcOffsetMinutes = offsetMinutes,
                            locale = locale,
                        )
                    }
                    cachedHistoryRows = rows
                    cachedHistoryDayKey = todayDayKey
                    _uiState.update { it.copy(listeningStatistics = computed) }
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

    private companion object {
        const val STATS_DEBOUNCE_MS = 500L
    }
}
