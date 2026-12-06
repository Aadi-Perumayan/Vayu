@file:OptIn(
    kotlinx.coroutines.ExperimentalCoroutinesApi::class,
    kotlinx.coroutines.FlowPreview::class,
)

package com.example.vayu.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.LibraryStatistics
import com.example.vayu.core.model.StatsTrackRow
import com.example.vayu.core.model.computeLibraryStatistics
import com.example.vayu.data.repository.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

sealed interface StatisticsUiState {
    data object Loading : StatisticsUiState
    data class Ready(val statistics: LibraryStatistics) : StatisticsUiState
}

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    private val isTabVisible = MutableStateFlow(false)
    private val _uiState = MutableStateFlow<StatisticsUiState>(StatisticsUiState.Loading)
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    private var cachedRows: List<StatsTrackRow>? = null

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
                    if (cachedRows == rows && _uiState.value is StatisticsUiState.Ready) {
                        return@collect
                    }
                    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                    val locale = Locale.getDefault()
                    val computed = withContext(Dispatchers.Default) {
                        computeLibraryStatistics(
                            tracks = rows,
                            currentYear = currentYear,
                            locale = locale,
                        )
                    }
                    cachedRows = rows
                    _uiState.value = StatisticsUiState.Ready(computed)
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
