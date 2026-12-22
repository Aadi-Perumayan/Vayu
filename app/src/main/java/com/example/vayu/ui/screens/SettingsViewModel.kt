package com.example.vayu.ui.screens

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.SingletonImageLoader
import com.example.vayu.R
import com.example.vayu.core.backup.BackupRestoreMode
import com.example.vayu.core.backup.BackupRestoreSummary
import com.example.vayu.core.model.BedsideBrightness
import com.example.vayu.core.model.BedsideClockFormat
import com.example.vayu.core.model.BedsideDefaults
import com.example.vayu.core.model.CardRoundness
import com.example.vayu.core.model.ColorTheme
import com.example.vayu.core.model.ColourSource
import com.example.vayu.core.model.CoverGradientStrength
import com.example.vayu.core.model.CoverShape
import com.example.vayu.core.model.DefaultExclusionItem
import com.example.vayu.core.model.DockLabelsMode
import com.example.vayu.core.model.EqualizerDeviceCapabilities
import com.example.vayu.core.model.EqualizerSettingsState
import com.example.vayu.core.model.FolderScopeRule
import com.example.vayu.core.model.HomeLayoutConfig
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LibraryScopeFilter
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.ListDensity
import com.example.vayu.core.model.LyricsStyle
import com.example.vayu.core.model.LyricsTextSize
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.core.model.ProgressBarStyle
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.SleepTimerState
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.SyncState
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.ui.navigation.TabId
import com.example.vayu.ui.navigation.TabVisibilityConfig
import com.example.vayu.data.local.db.QueueDao
import com.example.vayu.data.mediastore.NonMusicAudioFilter
import com.example.vayu.data.repository.BackupRestoreRepository
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.data.repository.RestoreValidationResult
import com.example.vayu.lyrics.model.LyricsProviderInfo
import com.example.vayu.lyrics.repository.LyricsRepository
import com.example.vayu.lyrics.session.LyricsSessionCoordinator
import com.example.vayu.playback.ListeningHistoryRecorder
import com.example.vayu.playback.PlaybackAudioToolsBridge
import com.example.vayu.playback.PlaybackController
import com.example.vayu.recap.RecapNotificationScheduler
import com.example.vayu.ui.player.BlurredCoverBitmapCache
import com.example.vayu.ui.theme.ArtworkPaletteCache
import com.example.vayu.ui.theme.ThemePaletteCache
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorTheme: ColorTheme = ColorTheme.DEFAULT,
    val colourSource: ColourSource = ColourSource.DEFAULT,
    val tintCoversWithTheme: Boolean = false,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.DEFAULT,
    val listDensity: ListDensity = ListDensity.DEFAULT,
    val cardRoundness: CardRoundness = CardRoundness.DEFAULT,
    val coverShape: CoverShape = CoverShape.DEFAULT,
    val showFormatBadge: Boolean = true,
    val dockLabelsMode: DockLabelsMode = DockLabelsMode.DEFAULT,
    val progressBarStyle: ProgressBarStyle = ProgressBarStyle.DEFAULT,
    val lyricsTextSize: LyricsTextSize = LyricsTextSize.DEFAULT,
    val dynamicArtworkEnabled: Boolean = true,
    val nowPlayingBackground: NowPlayingBackground = NowPlayingBackground.COVER_FILL,
    val coverGradientEnabled: Boolean = true,
    val coverGradientStrength: CoverGradientStrength = CoverGradientStrength.NORMAL,
    val lyricsStyle: LyricsStyle = LyricsStyle.FANCY,
    val homeLayout: HomeLayoutConfig = HomeLayoutConfig(),
    val resumePlaybackEnabled: Boolean = true,
    val autoResumeEnabled: Boolean = false,
    val replayGainEnabled: Boolean = false,
    val replayGainMode: ReplayGainMode = ReplayGainMode.TRACK,
    val skipSilenceEnabled: Boolean = false,
    val equalizerSettings: EqualizerSettingsState = EqualizerSettingsState(),
    val equalizerCapabilities: EqualizerDeviceCapabilities = EqualizerDeviceCapabilities(),
    val sleepTimerState: SleepTimerState = SleepTimerState(),
    val sleepTimerDefaultMinutes: Int = SleepTimerState.DEFAULT_TIMER_MINUTES,
    val sleepTimerDefaultEndOfTrack: Boolean = false,
    val sleepTimerFadeEnabled: Boolean = true,
    val sleepTimerFadeDurationSec: Int = SleepTimerState.DEFAULT_FADE_DURATION_SEC,
    val keepScreenOnEnabled: Boolean = true,
    val bedsideTimerMinutes: Int = BedsideDefaults.DEFAULT_TIMER_MINUTES,
    val bedsideBrightness: BedsideBrightness = BedsideBrightness.LOW,
    val bedsideClockFormat: BedsideClockFormat = BedsideClockFormat.SYSTEM,
    val persistedQueueCount: Int = 0,
    val trackCount: Int = 0,
    val totalTrackCount: Int = 0,
    val syncState: SyncState = SyncState(),
    val scopeConfig: LibraryScopeConfig = LibraryScopeConfig(),
    val defaultExclusions: List<DefaultExclusionItem> = emptyList(),
    val hasSeenScopeExplanation: Boolean = true,
    val folderStats: Map<String, Int> = emptyMap(),
    val isLoadingFolders: Boolean = false,
    val lyricsProviders: List<LyricsProviderInfo> = emptyList(),
    val artworkCacheBytes: Long = 0L,
    val lyricsCacheBytes: Long = 0L,
    val lyricsCacheEntryCount: Int = 0,
    val artworkCacheStatusMessage: String? = null,
    val lyricsCacheStatusMessage: String? = null,
)

data class BackupUiState(
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val pendingRestoreUri: Uri? = null,
    val showModeDialog: Boolean = false,
    val selectedMode: BackupRestoreMode = BackupRestoreMode.MERGE,
    val showReplaceConfirmDialog: Boolean = false,
)

private data class BaseSettingsSnapshot(
    val themeMode: ThemeMode,
    val colorTheme: ColorTheme,
    val colourSource: ColourSource,
    val tintCoversWithTheme: Boolean,
    val surfaceStyle: SurfaceStyle,
    val dynamicArtworkEnabled: Boolean,
    val resumePlaybackEnabled: Boolean,
    val autoResumeEnabled: Boolean,
    val replayGainEnabled: Boolean,
    val replayGainMode: ReplayGainMode,
    val skipSilenceEnabled: Boolean,
)

private data class LibraryCountsSnapshot(
    val trackCount: Int,
    val totalTrackCount: Int,
    val persistedQueueCount: Int,
)

private data class ScopeSettingsSnapshot(
    val syncState: SyncState,
    val scopeConfig: LibraryScopeConfig,
    val hasSeenScopeExplanation: Boolean,
    val folderStats: Map<String, Int>,
    val isLoadingFolders: Boolean,
)

private data class FocusAndBedsideTuple(
    val keepScreenOnEnabled: Boolean,
    val bedsideTimerMinutes: Int,
    val bedsideBrightness: BedsideBrightness,
    val bedsideClockFormat: BedsideClockFormat,
)

private data class AudioToolsAndFocusSnapshot(
    val equalizerSettings: EqualizerSettingsState,
    val equalizerCapabilities: EqualizerDeviceCapabilities,
    val sleepTimerState: SleepTimerState,
    val sleepTimerDefaultMinutes: Int,
    val sleepTimerDefaultEndOfTrack: Boolean,
    val sleepTimerFadeEnabled: Boolean,
    val sleepTimerFadeDurationSec: Int,
    val keepScreenOnEnabled: Boolean,
    val bedsideTimerMinutes: Int,
    val bedsideBrightness: BedsideBrightness,
    val bedsideClockFormat: BedsideClockFormat,
)

private data class CacheSnapshot(
    val artworkCacheBytes: Long,
    val lyricsCacheBytes: Long,
    val lyricsCacheEntryCount: Int,
    val artworkStatusMessage: String?,
    val lyricsStatusMessage: String?,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val preferencesRepository: PreferencesRepository,
    private val libraryRepository: LibraryRepository,
    private val lyricsRepository: LyricsRepository,
    private val lyricsSessionCoordinator: LyricsSessionCoordinator,
    private val queueDao: QueueDao,
    private val playbackController: PlaybackController,
    private val audioToolsBridge: PlaybackAudioToolsBridge,
    private val listeningHistoryRecorder: ListeningHistoryRecorder,
    private val backupRestoreRepository: BackupRestoreRepository,
    private val recapNotificationScheduler: RecapNotificationScheduler,
) : ViewModel() {

    private val _backupState = MutableStateFlow(BackupUiState())
    val backupState: StateFlow<BackupUiState> = _backupState
    val lastPlaybackError: StateFlow<String?> = audioToolsBridge.lastPlaybackError

    private val folderStats = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val isLoadingFolders = MutableStateFlow(false)
    private val artworkCacheBytes = MutableStateFlow(0L)
    private val lyricsCacheBytes = MutableStateFlow(0L)
    private val lyricsCacheEntryCount = MutableStateFlow(0)
    private val artworkCacheStatusMessage = MutableStateFlow<String?>(null)
    private val lyricsCacheStatusMessage = MutableStateFlow<String?>(null)

    init {
        refreshCacheStats()
    }

    val recordListeningHistory: StateFlow<Boolean> =
        preferencesRepository.recordListeningHistory.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = true,
        )

    val recordedPlaysCount: StateFlow<Int> =
        listeningHistoryRecorder.observeCountedPlayCount().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = 0,
        )

    val amoledBlack: StateFlow<Boolean> =
        preferencesRepository.amoledBlack.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = false,
        )

    val tabVisibilityConfig: StateFlow<TabVisibilityConfig> =
        preferencesRepository.tabVisibilityConfig.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TabVisibilityConfig(),
        )

    val recapNotificationEnabled: StateFlow<Boolean> =
        preferencesRepository.recapNotificationEnabled.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = false,
        )

    fun setRecapNotificationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRecapNotificationEnabled(enabled)
            if (enabled) {
                recapNotificationScheduler.scheduleNext()
            } else {
                recapNotificationScheduler.cancel()
            }
        }
    }

    private val baseFlow = combine(
        combine(
            preferencesRepository.themeMode,
            preferencesRepository.colorTheme,
            preferencesRepository.colourSource,
            preferencesRepository.tintCoversWithTheme,
            preferencesRepository.surfaceStyle,
        ) { themeMode, colorTheme, colourSource, tintCoversWithTheme, surfaceStyle ->
            BaseAppearanceTuple(themeMode, colorTheme, colourSource, tintCoversWithTheme, surfaceStyle)
        },
        preferencesRepository.dynamicArtworkEnabled,
        combine(
            preferencesRepository.resumePlaybackEnabled,
            preferencesRepository.autoResumeEnabled,
        ) { resumePlayback, autoResume -> resumePlayback to autoResume },
        preferencesRepository.replayGainEnabled,
        preferencesRepository.skipSilenceEnabled,
    ) { appearance, dynamicArtwork, resumePair, replayGainEnabled, skipSilence ->
        BaseSettingsSnapshot(
            themeMode = appearance.themeMode,
            colorTheme = appearance.colorTheme,
            colourSource = appearance.colourSource,
            tintCoversWithTheme = appearance.tintCoversWithTheme,
            surfaceStyle = appearance.surfaceStyle,
            dynamicArtworkEnabled = dynamicArtwork,
            resumePlaybackEnabled = resumePair.first,
            autoResumeEnabled = resumePair.second,
            replayGainEnabled = replayGainEnabled,
            replayGainMode = ReplayGainMode.TRACK,
            skipSilenceEnabled = skipSilence,
        )
    }

    private val countsFlow = combine(
        libraryRepository.trackCount,
        libraryRepository.totalTrackCount,
        queueDao.observeQueueCount(),
    ) { trackCount, totalTrackCount, queueCount ->
        LibraryCountsSnapshot(
            trackCount = trackCount,
            totalTrackCount = totalTrackCount,
            persistedQueueCount = queueCount,
        )
    }

    private val scopeFlow = combine(
        libraryRepository.syncState,
        preferencesRepository.libraryScopeConfig,
        preferencesRepository.hasSeenScopeExplanation,
        folderStats,
        isLoadingFolders,
    ) { syncState, scopeConfig, hasSeenExplanation, stats, loadingFolders ->
        ScopeSettingsSnapshot(
            syncState = syncState,
            scopeConfig = scopeConfig,
            hasSeenScopeExplanation = hasSeenExplanation,
            folderStats = stats,
            isLoadingFolders = loadingFolders,
        )
    }

    private val timerConfigFlow = combine(
        preferencesRepository.sleepTimerDefaultMinutes,
        preferencesRepository.sleepTimerDefaultEndOfTrack,
        preferencesRepository.sleepTimerFadeEnabled,
        preferencesRepository.sleepTimerFadeDurationSec,
    ) { defaultMinutes, defaultEndOfTrack, fadeEnabled, fadeDurationSec ->
        TimerConfigTuple(defaultMinutes, defaultEndOfTrack, fadeEnabled, fadeDurationSec)
    }

    private val focusAndBedsideFlow = combine(
        preferencesRepository.keepScreenOnEnabled,
        preferencesRepository.bedsideTimerMinutes,
        preferencesRepository.bedsideBrightness,
        preferencesRepository.bedsideClockFormat,
    ) { keepScreenOnEnabled, bedsideTimerMinutes, bedsideBrightness, bedsideClockFormat ->
        FocusAndBedsideTuple(
            keepScreenOnEnabled = keepScreenOnEnabled,
            bedsideTimerMinutes = bedsideTimerMinutes,
            bedsideBrightness = bedsideBrightness,
            bedsideClockFormat = bedsideClockFormat,
        )
    }

    private val audioToolsFlow = combine(
        preferencesRepository.equalizerSettings,
        audioToolsBridge.equalizerCapabilities,
        audioToolsBridge.sleepTimerState,
        timerConfigFlow,
        focusAndBedsideFlow,
    ) { eqSettings, eqCaps, timerState, timerCfg, focusBedside ->
        AudioToolsAndFocusSnapshot(
            equalizerSettings = eqSettings,
            equalizerCapabilities = eqCaps,
            sleepTimerState = timerState,
            sleepTimerDefaultMinutes = timerCfg.defaultMinutes,
            sleepTimerDefaultEndOfTrack = timerCfg.defaultEndOfTrack,
            sleepTimerFadeEnabled = timerCfg.fadeEnabled,
            sleepTimerFadeDurationSec = timerCfg.fadeDurationSec,
            keepScreenOnEnabled = focusBedside.keepScreenOnEnabled,
            bedsideTimerMinutes = focusBedside.bedsideTimerMinutes,
            bedsideBrightness = focusBedside.bedsideBrightness,
            bedsideClockFormat = focusBedside.bedsideClockFormat,
        )
    }

    private val cacheFlow = combine(
        artworkCacheBytes,
        lyricsCacheBytes,
        lyricsCacheEntryCount,
        artworkCacheStatusMessage,
        lyricsCacheStatusMessage,
    ) { artBytes, lyrBytes, lyrCount, artMsg, lyrMsg ->
        CacheSnapshot(
            artworkCacheBytes = artBytes,
            lyricsCacheBytes = lyrBytes,
            lyricsCacheEntryCount = lyrCount,
            artworkStatusMessage = artMsg,
            lyricsStatusMessage = lyrMsg,
        )
    }

    private val extraAppearanceOptionsFlow = combine(
        combine(
            preferencesRepository.listDensity,
            preferencesRepository.cardRoundness,
            preferencesRepository.coverShape,
        ) { listDensity, cardRoundness, coverShape ->
            Triple(listDensity, cardRoundness, coverShape)
        },
        combine(
            preferencesRepository.dockLabelsMode,
            preferencesRepository.progressBarStyle,
            preferencesRepository.lyricsTextSize,
            preferencesRepository.showFormatBadge,
        ) { dockLabelsMode, progressBarStyle, lyricsTextSize, showFormatBadge ->
            Tuple4(dockLabelsMode, progressBarStyle, lyricsTextSize, showFormatBadge)
        },
    ) { layoutTriple, controlsQuad ->
        AppearanceExtraOptionsTuple(
            listDensity = layoutTriple.first,
            cardRoundness = layoutTriple.second,
            coverShape = layoutTriple.third,
            dockLabelsMode = controlsQuad.first,
            progressBarStyle = controlsQuad.second,
            lyricsTextSize = controlsQuad.third,
            showFormatBadge = controlsQuad.fourth,
        )
    }

    private val topGroupFlow = combine(
        baseFlow,
        countsFlow,
        scopeFlow,
        preferencesRepository.nowPlayingBackground,
        combine(
            preferencesRepository.coverGradientEnabled,
            preferencesRepository.coverGradientStrength,
            preferencesRepository.lyricsStyle,
            preferencesRepository.homeLayoutConfig,
            extraAppearanceOptionsFlow,
        ) { coverGradientEnabled, coverGradientStrength, lyricsStyle, homeLayout, extraOptions ->
            AppearanceExtraTuple(
                coverGradientEnabled = coverGradientEnabled,
                coverGradientStrength = coverGradientStrength,
                lyricsStyle = lyricsStyle,
                homeLayout = homeLayout,
                extraOptions = extraOptions,
            )
        },
    ) { base, counts, scope, nowPlayingBg, extra ->
        TopGroupTuple(
            base = base,
            counts = counts,
            scope = scope,
            nowPlayingBackground = nowPlayingBg,
            coverGradientEnabled = extra.coverGradientEnabled,
            coverGradientStrength = extra.coverGradientStrength,
            lyricsStyle = extra.lyricsStyle,
            homeLayout = extra.homeLayout,
            extraOptions = extra.extraOptions,
        )
    }

    private val bottomGroupFlow = combine(
        audioToolsFlow,
        lyricsRepository.providerInfos,
        cacheFlow,
    ) { audioTools, providers, cache ->
        Triple(audioTools, providers, cache)
    }

    val uiState: StateFlow<SettingsUiState> = combine(topGroupFlow, bottomGroupFlow) { top, bottom ->
        val (base, counts, scope, nowPlayingBg, coverGradientEnabled, coverGradientStrength, lyricsStyle, homeLayout, extraOptions) = top
        val (audioTools, providers, cache) = bottom
        val exclusions = NonMusicAudioFilter.DEFAULT_EXCLUDED_FOLDER_NAMES.map { name ->
            DefaultExclusionItem(
                name = name,
                isEnabled = scope.scopeConfig.disabledDefaultExclusions.none {
                    it.equals(name, ignoreCase = true)
                },
            )
        }
        SettingsUiState(
            themeMode = base.themeMode,
            colorTheme = base.colorTheme,
            colourSource = base.colourSource,
            tintCoversWithTheme = base.tintCoversWithTheme,
            surfaceStyle = base.surfaceStyle,
            listDensity = extraOptions.listDensity,
            cardRoundness = extraOptions.cardRoundness,
            coverShape = extraOptions.coverShape,
            showFormatBadge = extraOptions.showFormatBadge,
            dockLabelsMode = extraOptions.dockLabelsMode,
            progressBarStyle = extraOptions.progressBarStyle,
            lyricsTextSize = extraOptions.lyricsTextSize,
            dynamicArtworkEnabled = base.dynamicArtworkEnabled,
            nowPlayingBackground = nowPlayingBg,
            coverGradientEnabled = coverGradientEnabled,
            coverGradientStrength = coverGradientStrength,
            lyricsStyle = lyricsStyle,
            homeLayout = homeLayout,
            resumePlaybackEnabled = base.resumePlaybackEnabled,
            autoResumeEnabled = base.autoResumeEnabled,
            replayGainEnabled = base.replayGainEnabled,
            replayGainMode = base.replayGainMode,
            skipSilenceEnabled = base.skipSilenceEnabled,
            equalizerSettings = audioTools.equalizerSettings,
            equalizerCapabilities = audioTools.equalizerCapabilities,
            sleepTimerState = audioTools.sleepTimerState,
            sleepTimerDefaultMinutes = audioTools.sleepTimerDefaultMinutes,
            sleepTimerDefaultEndOfTrack = audioTools.sleepTimerDefaultEndOfTrack,
            sleepTimerFadeEnabled = audioTools.sleepTimerFadeEnabled,
            sleepTimerFadeDurationSec = audioTools.sleepTimerFadeDurationSec,
            keepScreenOnEnabled = audioTools.keepScreenOnEnabled,
            bedsideTimerMinutes = audioTools.bedsideTimerMinutes,
            bedsideBrightness = audioTools.bedsideBrightness,
            bedsideClockFormat = audioTools.bedsideClockFormat,
            persistedQueueCount = counts.persistedQueueCount,
            trackCount = counts.trackCount,
            totalTrackCount = counts.totalTrackCount,
            syncState = scope.syncState,
            scopeConfig = scope.scopeConfig,
            defaultExclusions = exclusions,
            hasSeenScopeExplanation = scope.hasSeenScopeExplanation,
            folderStats = scope.folderStats,
            isLoadingFolders = scope.isLoadingFolders,
            lyricsProviders = providers,
            artworkCacheBytes = cache.artworkCacheBytes,
            lyricsCacheBytes = cache.lyricsCacheBytes,
            lyricsCacheEntryCount = cache.lyricsCacheEntryCount,
            artworkCacheStatusMessage = cache.artworkStatusMessage,
            lyricsCacheStatusMessage = cache.lyricsStatusMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun refreshCacheStats() {
        viewModelScope.launch {
            val artSize = withContext(Dispatchers.IO) {
                computeDirectorySizeBytes(File(context.cacheDir, ARTWORK_CACHE_DIR))
            }
            val lyricsStats = lyricsRepository.getCacheStats()
            artworkCacheBytes.value = artSize
            lyricsCacheBytes.value = lyricsStats.sizeBytes
            lyricsCacheEntryCount.value = lyricsStats.entryCount
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setColorTheme(theme: ColorTheme) {
        viewModelScope.launch {
            preferencesRepository.setColorTheme(theme)
        }
    }

    fun setColourSource(source: ColourSource) {
        viewModelScope.launch {
            preferencesRepository.setColourSource(source)
        }
    }

    fun setTintCoversWithTheme(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setTintCoversWithTheme(enabled)
        }
    }

    fun setAmoledBlack(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAmoledBlack(enabled)
        }
    }

    fun setSurfaceStyle(style: SurfaceStyle) {
        viewModelScope.launch {
            preferencesRepository.setSurfaceStyle(style)
        }
    }

    fun setListDensity(density: ListDensity) {
        viewModelScope.launch {
            preferencesRepository.setListDensity(density)
        }
    }

    fun setCardRoundness(roundness: CardRoundness) {
        viewModelScope.launch {
            preferencesRepository.setCardRoundness(roundness)
        }
    }

    fun setCoverShape(shape: CoverShape) {
        viewModelScope.launch {
            preferencesRepository.setCoverShape(shape)
        }
    }

    fun setShowFormatBadge(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setShowFormatBadge(enabled)
        }
    }

    fun setDockLabelsMode(mode: DockLabelsMode) {
        viewModelScope.launch {
            preferencesRepository.setDockLabelsMode(mode)
        }
    }

    fun setProgressBarStyle(style: ProgressBarStyle) {
        viewModelScope.launch {
            preferencesRepository.setProgressBarStyle(style)
        }
    }

    fun setLyricsTextSize(size: LyricsTextSize) {
        viewModelScope.launch {
            preferencesRepository.setLyricsTextSize(size)
        }
    }

    fun setTabVisible(tabId: TabId, visible: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setTabVisible(tabId, visible)
        }
    }

    fun setDynamicArtworkEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDynamicArtworkEnabled(enabled)
        }
    }

    fun setNowPlayingBackground(background: NowPlayingBackground) {
        viewModelScope.launch {
            preferencesRepository.setNowPlayingBackground(background)
        }
    }

    fun setCoverGradientEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setCoverGradientEnabled(enabled)
        }
    }

    fun setCoverGradientStrength(strength: CoverGradientStrength) {
        viewModelScope.launch {
            preferencesRepository.setCoverGradientStrength(strength)
        }
    }

    fun setLyricsStyle(style: LyricsStyle) {
        viewModelScope.launch {
            preferencesRepository.setLyricsStyle(style)
        }
    }

    fun setHomeSectionOrder(order: List<String>) {
        viewModelScope.launch {
            preferencesRepository.setHomeSectionOrder(order)
        }
    }

    fun setHomeSectionVisible(sectionId: String, visible: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setHomeSectionHidden(sectionId, !visible)
        }
    }

    fun resetHomeLayout() {
        viewModelScope.launch {
            preferencesRepository.resetHomeLayout()
        }
    }

    fun setResumePlaybackEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setResumePlaybackEnabled(enabled)
        }
    }

    fun setAutoResumeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoResumeEnabled(enabled)
        }
    }

    fun setRecordListeningHistory(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRecordListeningHistory(enabled)
        }
    }

    fun clearListeningHistory() {
        viewModelScope.launch {
            listeningHistoryRecorder.clearHistory()
        }
    }

    fun setReplayGainEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setReplayGainEnabled(enabled)
        }
    }

    fun setReplayGainMode(mode: ReplayGainMode) {
        viewModelScope.launch {
            preferencesRepository.setReplayGainMode(mode)
        }
    }

    fun setSkipSilenceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSkipSilenceEnabled(enabled)
        }
    }

    fun setSleepTimerDefaultMinutes(minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setSleepTimerDefaultEndOfTrack(false)
            preferencesRepository.setSleepTimerDefaultMinutes(minutes)
        }
    }

    fun setSleepTimerDefaultEndOfTrack() {
        viewModelScope.launch {
            preferencesRepository.setSleepTimerDefaultEndOfTrack(true)
        }
    }

    fun setSleepTimerFadeEnabled(enabled: Boolean) {
        playbackController.setSleepTimerFadeEnabled(enabled)
    }

    fun setSleepTimerFadeDurationSec(seconds: Int) {
        playbackController.setSleepTimerFadeDurationSec(seconds)
    }

    fun setKeepScreenOnEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setKeepScreenOnEnabled(enabled)
        }
    }

    fun setBedsideTimerMinutes(minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setBedsideTimerMinutes(minutes)
        }
    }

    fun setBedsideBrightness(brightness: BedsideBrightness) {
        viewModelScope.launch {
            preferencesRepository.setBedsideBrightness(brightness)
        }
    }

    fun setBedsideClockFormat(format: BedsideClockFormat) {
        viewModelScope.launch {
            preferencesRepository.setBedsideClockFormat(format)
        }
    }

    fun clearSavedQueue() {
        playbackController.clearQueue()
    }

    fun rescanLibrary() {
        viewModelScope.launch {
            libraryRepository.syncLibrary()
        }
    }

    fun rebuildLibrary() {
        viewModelScope.launch {
            libraryRepository.rebuildLibrary()
        }
    }

    fun restoreLibraryDefaults() {
        viewModelScope.launch {
            libraryRepository.restoreLibraryDefaults()
        }
    }

    fun setScopeMode(mode: LibraryScopeMode) {
        viewModelScope.launch {
            libraryRepository.setScopeMode(mode)
        }
    }

    fun loadDeviceFolders() {
        viewModelScope.launch {
            isLoadingFolders.value = true
            try {
                folderStats.value = libraryRepository.queryDeviceFolderStats()
            } finally {
                isLoadingFolders.value = false
            }
        }
    }

    fun applySelectedFolders(mode: LibraryScopeMode, selectedPaths: List<String>) {
        val currentConfig = uiState.value.scopeConfig
        val existingRules = when (mode) {
            LibraryScopeMode.WHITELIST -> currentConfig.whitelistFolders
            LibraryScopeMode.BLACKLIST -> currentConfig.blacklistFolders
            LibraryScopeMode.ALL -> return
        }.associateBy { LibraryScopeFilter.normalizePath(it.path).lowercase() }

        val updatedRules = selectedPaths
            .map { LibraryScopeFilter.normalizePath(it) }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
            .map { path ->
                val prev = existingRules[path.lowercase()]
                FolderScopeRule(
                    path = path,
                    includeSubfolders = prev?.includeSubfolders ?: true,
                )
            }

        viewModelScope.launch {
            when (mode) {
                LibraryScopeMode.WHITELIST -> libraryRepository.setWhitelistFolders(updatedRules)
                LibraryScopeMode.BLACKLIST -> libraryRepository.setBlacklistFolders(updatedRules)
                LibraryScopeMode.ALL -> Unit
            }
        }
    }

    fun toggleFolderIncludeSubfolders(mode: LibraryScopeMode, path: String) {
        val currentConfig = uiState.value.scopeConfig
        val currentRules = when (mode) {
            LibraryScopeMode.WHITELIST -> currentConfig.whitelistFolders
            LibraryScopeMode.BLACKLIST -> currentConfig.blacklistFolders
            LibraryScopeMode.ALL -> return
        }
        val normalized = LibraryScopeFilter.normalizePath(path)
        val updated = currentRules.map { rule ->
            if (LibraryScopeFilter.normalizePath(rule.path).equals(normalized, ignoreCase = true)) {
                rule.copy(includeSubfolders = !rule.includeSubfolders)
            } else {
                rule
            }
        }
        viewModelScope.launch {
            when (mode) {
                LibraryScopeMode.WHITELIST -> libraryRepository.setWhitelistFolders(updated)
                LibraryScopeMode.BLACKLIST -> libraryRepository.setBlacklistFolders(updated)
                LibraryScopeMode.ALL -> Unit
            }
        }
    }

    fun removeFolderRule(mode: LibraryScopeMode, path: String) {
        val currentConfig = uiState.value.scopeConfig
        val currentRules = when (mode) {
            LibraryScopeMode.WHITELIST -> currentConfig.whitelistFolders
            LibraryScopeMode.BLACKLIST -> currentConfig.blacklistFolders
            LibraryScopeMode.ALL -> return
        }
        val normalized = LibraryScopeFilter.normalizePath(path)
        val updated = currentRules.filterNot {
            LibraryScopeFilter.normalizePath(it.path).equals(normalized, ignoreCase = true)
        }
        viewModelScope.launch {
            when (mode) {
                LibraryScopeMode.WHITELIST -> libraryRepository.setWhitelistFolders(updated)
                LibraryScopeMode.BLACKLIST -> libraryRepository.setBlacklistFolders(updated)
                LibraryScopeMode.ALL -> Unit
            }
        }
    }

    fun setDefaultExclusionEnabled(name: String, enabled: Boolean) {
        viewModelScope.launch {
            libraryRepository.setDefaultExclusionEnabled(name, enabled)
        }
    }

    fun dismissScopeExplanation() {
        viewModelScope.launch {
            preferencesRepository.setHasSeenScopeExplanation(true)
        }
    }

    fun setShowFilterBanner(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setHasSeenScopeExplanation(!show)
        }
    }

    fun setLyricsProviderEnabled(providerId: String, enabled: Boolean) {
        viewModelScope.launch {
            lyricsRepository.setProviderEnabled(providerId, enabled)
        }
    }

    fun moveLyricsProvider(providerId: String, delta: Int) {
        viewModelScope.launch {
            lyricsRepository.moveProvider(providerId, delta)
        }
    }

    fun clearArtworkCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    val loader = SingletonImageLoader.get(context)
                    loader.memoryCache?.clear()
                    loader.diskCache?.clear()
                }
                ArtworkPaletteCache.clear()
                ThemePaletteCache.clear()
                BlurredCoverBitmapCache.clear()
                deleteDirectoryContents(File(context.cacheDir, ARTWORK_CACHE_DIR))
            }
            refreshCacheStats()
            artworkCacheStatusMessage.value = "Artwork cache cleared"
        }
    }

    fun clearLyricsCache() {
        viewModelScope.launch {
            val removed = lyricsRepository.clearCache()
            lyricsSessionCoordinator.onCacheCleared()
            refreshCacheStats()
            lyricsCacheStatusMessage.value = if (removed > 0) {
                "Cleared $removed cached ${if (removed == 1) "entry" else "entries"}"
            } else {
                "Lyrics cache is empty"
            }
        }
    }

    private fun computeDirectorySizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        var total = 0L
        dir.walkTopDown().forEach { file ->
            if (file.isFile) {
                total += file.length()
            }
        }
        return total
    }

    private fun deleteDirectoryContents(dir: File) {
        if (!dir.exists() || !dir.isDirectory) return
        dir.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
    }

    fun exportBackup(uri: Uri) {
        if (_backupState.value.isBusy) return
        viewModelScope.launch {
            _backupState.value = BackupUiState(isBusy = true)
            val result = backupRestoreRepository.exportToUri(uri)
            _backupState.value = result.fold(
                onSuccess = {
                    BackupUiState(
                        isBusy = false,
                        statusMessage = context.getString(R.string.backup_export_saved),
                        isError = false,
                    )
                },
                onFailure = { err ->
                    BackupUiState(
                        isBusy = false,
                        statusMessage = err.message ?: context.getString(R.string.backup_error_invalid_file),
                        isError = true,
                    )
                },
            )
        }
    }

    fun onRestoreFilePicked(uri: Uri) {
        if (_backupState.value.isBusy) return
        viewModelScope.launch {
            _backupState.value = BackupUiState(isBusy = true)
            when (val validation = backupRestoreRepository.validateBackupUri(uri)) {
                RestoreValidationResult.Valid -> {
                    _backupState.value = BackupUiState(
                        isBusy = false,
                        pendingRestoreUri = uri,
                        showModeDialog = true,
                        selectedMode = BackupRestoreMode.MERGE,
                    )
                }
                RestoreValidationResult.LibraryEmpty -> {
                    _backupState.value = BackupUiState(
                        isBusy = false,
                        statusMessage = context.getString(R.string.backup_error_empty_library),
                        isError = true,
                    )
                }
                RestoreValidationResult.NewerVersion -> {
                    _backupState.value = BackupUiState(
                        isBusy = false,
                        statusMessage = context.getString(R.string.backup_error_newer_version),
                        isError = true,
                    )
                }
                RestoreValidationResult.InvalidFile -> {
                    _backupState.value = BackupUiState(
                        isBusy = false,
                        statusMessage = context.getString(R.string.backup_error_invalid_file),
                        isError = true,
                    )
                }
                is RestoreValidationResult.Error -> {
                    _backupState.value = BackupUiState(
                        isBusy = false,
                        statusMessage = validation.message,
                        isError = true,
                    )
                }
            }
        }
    }

    fun selectRestoreMode(mode: BackupRestoreMode) {
        _backupState.value = _backupState.value.copy(selectedMode = mode)
    }

    fun proceedWithSelectedRestoreMode() {
        val current = _backupState.value
        val uri = current.pendingRestoreUri ?: return
        if (current.selectedMode == BackupRestoreMode.REPLACE) {
            _backupState.value = current.copy(
                showModeDialog = false,
                showReplaceConfirmDialog = true,
            )
        } else {
            executeRestore(uri, BackupRestoreMode.MERGE)
        }
    }

    fun confirmReplaceRestore() {
        val uri = _backupState.value.pendingRestoreUri ?: return
        executeRestore(uri, BackupRestoreMode.REPLACE)
    }

    fun dismissRestoreDialogs() {
        _backupState.value = _backupState.value.copy(
            pendingRestoreUri = null,
            showModeDialog = false,
            showReplaceConfirmDialog = false,
        )
    }

    fun clearBackupStatus() {
        _backupState.value = _backupState.value.copy(statusMessage = null, isError = false)
    }

    private fun executeRestore(uri: Uri, mode: BackupRestoreMode) {
        viewModelScope.launch {
            _backupState.value = BackupUiState(isBusy = true)
            val result = backupRestoreRepository.restoreFromUri(uri, mode)
            _backupState.value = result.fold(
                onSuccess = { summary: BackupRestoreSummary ->
                    BackupUiState(
                        isBusy = false,
                        statusMessage = context.getString(
                            R.string.backup_restore_summary,
                            summary.playlistsRestored,
                            summary.favouritesRestored,
                            summary.playsRestored,
                            summary.skippedTracks,
                        ),
                        isError = false,
                    )
                },
                onFailure = { err ->
                    BackupUiState(
                        isBusy = false,
                        statusMessage = err.message ?: context.getString(R.string.backup_error_invalid_file),
                        isError = true,
                    )
                },
            )
        }
    }

    private data class TopGroupTuple(
        val base: BaseSettingsSnapshot,
        val counts: LibraryCountsSnapshot,
        val scope: ScopeSettingsSnapshot,
        val nowPlayingBackground: NowPlayingBackground,
        val coverGradientEnabled: Boolean,
        val coverGradientStrength: CoverGradientStrength,
        val lyricsStyle: LyricsStyle,
        val homeLayout: HomeLayoutConfig,
        val extraOptions: AppearanceExtraOptionsTuple,
    )

    private data class BaseAppearanceTuple(
        val themeMode: ThemeMode,
        val colorTheme: ColorTheme,
    val colourSource: ColourSource,
        val tintCoversWithTheme: Boolean,
        val surfaceStyle: SurfaceStyle,
    )

    private data class AppearanceExtraTuple(
        val coverGradientEnabled: Boolean,
        val coverGradientStrength: CoverGradientStrength,
        val lyricsStyle: LyricsStyle,
        val homeLayout: HomeLayoutConfig,
        val extraOptions: AppearanceExtraOptionsTuple,
    )

    private data class AppearanceExtraOptionsTuple(
        val listDensity: ListDensity,
        val cardRoundness: CardRoundness,
        val coverShape: CoverShape,
        val dockLabelsMode: DockLabelsMode,
        val progressBarStyle: ProgressBarStyle,
        val lyricsTextSize: LyricsTextSize,
        val showFormatBadge: Boolean,
    )

    private data class Tuple4<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
    )

    private data class TimerConfigTuple(
        val defaultMinutes: Int,
        val defaultEndOfTrack: Boolean,
        val fadeEnabled: Boolean,
        val fadeDurationSec: Int,
    )

    private companion object {
        const val ARTWORK_CACHE_DIR = "artwork_cache"
    }
}
