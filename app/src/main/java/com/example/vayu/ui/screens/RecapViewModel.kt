package com.example.vayu.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.RecapPeriod
import com.example.vayu.core.model.RecapStatistics
import com.example.vayu.core.model.StatsClock
import com.example.vayu.core.model.computeRecapStatistics
import com.example.vayu.core.model.currentLocalDate
import com.example.vayu.core.model.hasEnoughRecapPlays
import com.example.vayu.core.model.millisUntilNextLocalMonthStart
import com.example.vayu.core.model.resolveLatestRecapPeriod
import com.example.vayu.core.model.resolvePendingRecapPeriod
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.YearMonth
import java.util.Locale
import javax.inject.Inject

data class RecapOverlayUiState(
    val activeRecap: RecapStatistics? = null,
    val bannerPeriod: RecapPeriod? = null,
    val isLatestRecapAvailable: Boolean = false,
)

@HiltViewModel
class RecapViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val statsClock: StatsClock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecapOverlayUiState())
    val uiState: StateFlow<RecapOverlayUiState> = _uiState.asStateFlow()

    private var deferredAutoPeriod: RecapPeriod? = null
    private var deferredBannerPeriod: RecapPeriod? = null

    fun currentMillisUntilNextMonthStart(): Long =
        millisUntilNextLocalMonthStart(
            nowEpochMs = statsClock.nowEpochMs(),
            zoneId = statsClock.currentZoneId(),
        )

    fun refreshLatestRecapAvailability() {
        viewModelScope.launch {
            val now = statsClock.nowEpochMs()
            val offset = statsClock.currentUtcOffsetMinutes(now)
            val target = resolveLatestRecapPeriod(now, offset)
            val sessions = libraryRepository.observeStatsPlayHistory().first()
            val available = withContext(Dispatchers.Default) {
                hasEnoughRecapPlays(target, sessions)
            }
            _uiState.update { it.copy(isLatestRecapAvailable = available) }
        }
    }

    fun checkPendingRecapOnStart(isBlockedByImmersiveMode: Boolean) {
        viewModelScope.launch {
            val now = statsClock.nowEpochMs()
            val offset = statsClock.currentUtcOffsetMinutes(now)
            val lastShown = preferencesRepository.getRecapLastShownPeriod()
            val sessions = libraryRepository.observeStatsPlayHistory().first()
            val pending = withContext(Dispatchers.Default) {
                resolvePendingRecapPeriod(now, offset, lastShown, sessions)
            }
            _uiState.update {
                it.copy(
                    isLatestRecapAvailable = withContext(Dispatchers.Default) {
                        hasEnoughRecapPlays(resolveLatestRecapPeriod(now, offset), sessions)
                    },
                )
            }
            if (pending == null) return@launch
            if (isBlockedByImmersiveMode) {
                deferredAutoPeriod = pending
                return@launch
            }
            openPeriodInternal(period = pending, isPreview = false, markShown = true)
        }
    }

    fun onMonthRolloverInForeground(isBlockedByImmersiveMode: Boolean) {
        viewModelScope.launch {
            val now = statsClock.nowEpochMs()
            val offset = statsClock.currentUtcOffsetMinutes(now)
            val lastShown = preferencesRepository.getRecapLastShownPeriod()
            val sessions = libraryRepository.observeStatsPlayHistory().first()
            val pending = withContext(Dispatchers.Default) {
                resolvePendingRecapPeriod(now, offset, lastShown, sessions)
            } ?: return@launch
            _uiState.update { it.copy(isLatestRecapAvailable = true) }
            if (isBlockedByImmersiveMode) {
                deferredBannerPeriod = pending
                return@launch
            }
            _uiState.update { it.copy(bannerPeriod = pending) }
        }
    }

    fun onImmersiveModeExited() {
        val auto = deferredAutoPeriod
        if (auto != null) {
            deferredAutoPeriod = null
            deferredBannerPeriod = null
            viewModelScope.launch {
                openPeriodInternal(period = auto, isPreview = false, markShown = true)
            }
            return
        }
        val banner = deferredBannerPeriod
        if (banner != null) {
            deferredBannerPeriod = null
            _uiState.update { it.copy(bannerPeriod = banner) }
        }
    }

    fun openBannerRecap() {
        val period = _uiState.value.bannerPeriod ?: return
        _uiState.update { it.copy(bannerPeriod = null) }
        viewModelScope.launch {
            openPeriodInternal(period = period, isPreview = false, markShown = true)
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerPeriod = null) }
    }

    fun openLatestRecap(markShown: Boolean = false) {
        viewModelScope.launch {
            val now = statsClock.nowEpochMs()
            val offset = statsClock.currentUtcOffsetMinutes(now)
            val target = resolveLatestRecapPeriod(now, offset)
            openPeriodInternal(period = target, isPreview = false, markShown = markShown)
        }
    }

    fun openPreviewRecap(isYearly: Boolean, onNoData: () -> Unit) {
        viewModelScope.launch {
            val now = statsClock.nowEpochMs()
            val offset = statsClock.currentUtcOffsetMinutes(now)
            val today = currentLocalDate(now, offset)
            val period = if (isYearly) {
                RecapPeriod.Year(today.year)
            } else {
                RecapPeriod.Month(YearMonth.from(today))
            }
            val opened = openPeriodInternal(period = period, isPreview = true, markShown = false)
            if (!opened) {
                onNoData()
            }
        }
    }

    fun closeRecap() {
        _uiState.update { it.copy(activeRecap = null) }
    }

    private suspend fun openPeriodInternal(
        period: RecapPeriod,
        isPreview: Boolean,
        markShown: Boolean,
    ): Boolean {
        val now = statsClock.nowEpochMs()
        val offset = statsClock.currentUtcOffsetMinutes(now)
        val zoneId = statsClock.currentZoneId()
        val locale = Locale.getDefault()
        val sessions = libraryRepository.observeStatsPlayHistory().first()
        val tracks = libraryRepository.observeStatsTracks().first()
        val computed = withContext(Dispatchers.Default) {
            computeRecapStatistics(
                period = period,
                sessions = sessions,
                tracks = tracks,
                nowEpochMs = now,
                currentUtcOffsetMinutes = offset,
                zoneId = zoneId,
                locale = locale,
                isPreview = isPreview,
            )
        } ?: return false

        if (markShown && !isPreview) {
            preferencesRepository.setRecapLastShownPeriod(period.storageKey)
        }
        _uiState.update { it.copy(activeRecap = computed, bannerPeriod = null) }
        return true
    }
}
