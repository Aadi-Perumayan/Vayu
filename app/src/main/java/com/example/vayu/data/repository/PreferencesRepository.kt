package com.example.vayu.data.repository

import com.example.vayu.core.backup.BackupPreferenceEntry
import com.example.vayu.core.model.AlbumSortSpec
import com.example.vayu.core.model.BedsideBrightness
import com.example.vayu.core.model.BedsideClockFormat
import com.example.vayu.core.model.ColorTheme
import com.example.vayu.core.model.ColourSource
import com.example.vayu.core.model.CoverGradientStrength
import com.example.vayu.core.model.EqualizerCustomPreset
import com.example.vayu.core.model.EqualizerPresetSelection
import com.example.vayu.core.model.EqualizerSettingsState
import com.example.vayu.core.model.FolderScopeRule
import com.example.vayu.core.model.HomeLayoutConfig
import com.example.vayu.core.model.LibraryFilterBannerState
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.LyricsStyle
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.CardRoundness
import com.example.vayu.core.model.CoverShape
import com.example.vayu.core.model.DockLabelsMode
import com.example.vayu.core.model.ListDensity
import com.example.vayu.core.model.LyricsTextSize
import com.example.vayu.core.model.ProgressBarStyle
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.TrackSortSpec
import com.example.vayu.data.preferences.AppPreferencesDataStore
import com.example.vayu.ui.navigation.TabId
import com.example.vayu.ui.navigation.TabVisibilityConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

interface PreferencesRepository {
    val themeMode: Flow<ThemeMode>
    val colorTheme: Flow<ColorTheme>
        get() = kotlinx.coroutines.flow.flowOf(ColorTheme.DEFAULT)
    val colourSource: Flow<ColourSource>
        get() = kotlinx.coroutines.flow.flowOf(ColourSource.DEFAULT)
    val tintCoversWithTheme: Flow<Boolean>
        get() = kotlinx.coroutines.flow.flowOf(false)
    val amoledBlack: Flow<Boolean>
    val surfaceStyle: Flow<SurfaceStyle>
        get() = kotlinx.coroutines.flow.flowOf(SurfaceStyle.DEFAULT)
    val showFormatBadge: Flow<Boolean>
        get() = kotlinx.coroutines.flow.flowOf(true)
    val listDensity: Flow<ListDensity>
        get() = kotlinx.coroutines.flow.flowOf(ListDensity.DEFAULT)
    val cardRoundness: Flow<CardRoundness>
        get() = kotlinx.coroutines.flow.flowOf(CardRoundness.DEFAULT)
    val coverShape: Flow<CoverShape>
        get() = kotlinx.coroutines.flow.flowOf(CoverShape.DEFAULT)
    val dockLabelsMode: Flow<DockLabelsMode>
        get() = kotlinx.coroutines.flow.flowOf(DockLabelsMode.DEFAULT)
    val progressBarStyle: Flow<ProgressBarStyle>
        get() = kotlinx.coroutines.flow.flowOf(ProgressBarStyle.DEFAULT)
    val lyricsTextSize: Flow<LyricsTextSize>
        get() = kotlinx.coroutines.flow.flowOf(LyricsTextSize.DEFAULT)
    val tabVisibilityConfig: Flow<TabVisibilityConfig>
        get() = kotlinx.coroutines.flow.flowOf(TabVisibilityConfig())
    val dynamicArtworkEnabled: Flow<Boolean>
    val nowPlayingBackground: Flow<NowPlayingBackground>
    val coverGradientEnabled: Flow<Boolean>
    val coverGradientStrength: Flow<CoverGradientStrength>
    val lyricsStyle: Flow<LyricsStyle>
    val keepScreenOnEnabled: Flow<Boolean>
    val bedsideTimerMinutes: Flow<Int>
    val bedsideBrightness: Flow<BedsideBrightness>
    val bedsideClockFormat: Flow<BedsideClockFormat>
    val resumePlaybackEnabled: Flow<Boolean>
    val autoResumeEnabled: Flow<Boolean>
    val recordListeningHistory: Flow<Boolean>
    val monthlyStatsEnabled: Flow<Boolean>
    val recapNotificationEnabled: Flow<Boolean> get() = kotlinx.coroutines.flow.flowOf(false)
    val sleepTimerDefaultMinutes: Flow<Int>
    val sleepTimerDefaultEndOfTrack: Flow<Boolean>
    val sleepTimerFadeEnabled: Flow<Boolean>
    val sleepTimerFadeDurationSec: Flow<Int>
    val equalizerSettings: Flow<EqualizerSettingsState>
    val introSeen: Flow<Boolean> get() = kotlinx.coroutines.flow.flowOf(false)
    val hasSeenWelcome: Flow<Boolean>
    val hasPromptedNotificationPermission: Flow<Boolean>
    val replayGainEnabled: Flow<Boolean>
    val replayGainMode: Flow<ReplayGainMode>
    val playbackSpeed: Flow<Float> get() = kotlinx.coroutines.flow.flowOf(1.0f)
    val playbackPitchSemitones: Flow<Float> get() = kotlinx.coroutines.flow.flowOf(0.0f)
    val skipSilenceEnabled: Flow<Boolean> get() = kotlinx.coroutines.flow.flowOf(false)
    val visualizerEnabled: Flow<Boolean> get() = kotlinx.coroutines.flow.flowOf(false)
    val libraryScopeConfig: Flow<LibraryScopeConfig>
    val hasSeenScopeExplanation: Flow<Boolean>
    val libraryBannerState: Flow<LibraryFilterBannerState>
    val lyricsProviderOrder: Flow<List<String>>
    val disabledLyricsProviders: Flow<Set<String>>
    val homeLayoutConfig: Flow<HomeLayoutConfig>
    val albumsSortSpec: Flow<AlbumSortSpec>
    fun observeTrackSortSpec(screen: SortScreen): Flow<TrackSortSpec>
    suspend fun setTrackSortSpec(screen: SortScreen, spec: TrackSortSpec)
    suspend fun setAlbumsSortSpec(spec: AlbumSortSpec)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setColorTheme(theme: ColorTheme) {}
    suspend fun setColourSource(source: ColourSource) {}
    suspend fun setTintCoversWithTheme(enabled: Boolean) {}
    suspend fun setAmoledBlack(enabled: Boolean)
    suspend fun setSurfaceStyle(style: SurfaceStyle) {}
    suspend fun setShowFormatBadge(enabled: Boolean) {}
    suspend fun setListDensity(density: ListDensity) {}
    suspend fun setCardRoundness(roundness: CardRoundness) {}
    suspend fun setCoverShape(shape: CoverShape) {}
    suspend fun setDockLabelsMode(mode: DockLabelsMode) {}
    suspend fun setProgressBarStyle(style: ProgressBarStyle) {}
    suspend fun setLyricsTextSize(size: LyricsTextSize) {}
    suspend fun setTabVisible(tabId: TabId, visible: Boolean) {}
    suspend fun setDynamicArtworkEnabled(enabled: Boolean)
    suspend fun setNowPlayingBackground(background: NowPlayingBackground)
    suspend fun setCoverGradientEnabled(enabled: Boolean)
    suspend fun setCoverGradientStrength(strength: CoverGradientStrength)
    suspend fun setLyricsStyle(style: LyricsStyle)
    suspend fun setKeepScreenOnEnabled(enabled: Boolean)
    suspend fun setBedsideTimerMinutes(minutes: Int)
    suspend fun setBedsideBrightness(brightness: BedsideBrightness)
    suspend fun setBedsideClockFormat(format: BedsideClockFormat)
    suspend fun setResumePlaybackEnabled(enabled: Boolean)
    suspend fun setAutoResumeEnabled(enabled: Boolean)
    suspend fun setRecordListeningHistory(enabled: Boolean)
    suspend fun setMonthlyStatsEnabled(enabled: Boolean)
    suspend fun isResumePlaybackEnabled(): Boolean
    suspend fun setSleepTimerDefaultMinutes(minutes: Int)
    suspend fun setSleepTimerDefaultEndOfTrack(endOfTrack: Boolean)
    suspend fun setSleepTimerFadeEnabled(enabled: Boolean)
    suspend fun setSleepTimerFadeDurationSec(seconds: Int)
    suspend fun setEqualizerEnabled(enabled: Boolean)
    suspend fun setEqualizerBandsAndPreset(bandLevelsMb: List<Int>, selection: EqualizerPresetSelection)
    suspend fun setEqualizerCustomPresets(presets: List<EqualizerCustomPreset>)
    suspend fun setEqualizerBassBoostStrength(strength: Int)
    suspend fun setEqualizerVirtualizerStrength(strength: Int)
    suspend fun setEqualizerState(state: EqualizerSettingsState)
    suspend fun setIntroSeen(seen: Boolean) {}
    suspend fun setHasSeenWelcome(seen: Boolean)
    suspend fun setHasPromptedNotificationPermission(prompted: Boolean)
    suspend fun setReplayGainEnabled(enabled: Boolean)
    suspend fun setReplayGainMode(mode: ReplayGainMode)
    suspend fun setPlaybackSpeed(speed: Float) {}
    suspend fun setPlaybackPitchSemitones(semitones: Float) {}
    suspend fun resetPlaybackSpeedAndPitch() {}
    suspend fun setSkipSilenceEnabled(enabled: Boolean) {}
    suspend fun setVisualizerEnabled(enabled: Boolean) {}
    suspend fun getLibraryScopeConfig(): LibraryScopeConfig
    suspend fun setLibraryScopeMode(mode: LibraryScopeMode)
    suspend fun setWhitelistFolders(rules: List<FolderScopeRule>)
    suspend fun setBlacklistFolders(rules: List<FolderScopeRule>)
    suspend fun setDisabledDefaultExclusions(disabled: Set<String>)
    suspend fun resetLibraryScopeDefaults()
    suspend fun setHasSeenScopeExplanation(seen: Boolean)
    suspend fun setLyricsProviderOrder(order: List<String>)
    suspend fun setLyricsProviderEnabled(providerId: String, enabled: Boolean)
    suspend fun setHomeSectionOrder(order: List<String>)
    suspend fun setHomeSectionHidden(sectionId: String, hidden: Boolean)
    suspend fun resetHomeLayout()
    suspend fun exportAllPreferences(): List<BackupPreferenceEntry> = emptyList()
    suspend fun applyBackupPreferences(entries: List<BackupPreferenceEntry>, replace: Boolean) = Unit
    suspend fun getRecapLastShownPeriod(): String? = null
    suspend fun setRecapLastShownPeriod(periodKey: String) = Unit
    suspend fun setRecapNotificationEnabled(enabled: Boolean) = Unit
}

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val dataStore: AppPreferencesDataStore,
) : PreferencesRepository {
    override val themeMode: Flow<ThemeMode> = dataStore.themeMode
    override val colorTheme: Flow<ColorTheme> = dataStore.colorTheme
    override val colourSource: Flow<ColourSource> = dataStore.colourSource
    override val tintCoversWithTheme: Flow<Boolean> = dataStore.tintCoversWithTheme
    override val amoledBlack: Flow<Boolean> = dataStore.amoledBlack
    override val surfaceStyle: Flow<SurfaceStyle> = dataStore.surfaceStyle
    override val showFormatBadge: Flow<Boolean> = dataStore.showFormatBadge
    override val listDensity: Flow<ListDensity> = dataStore.listDensity
    override val cardRoundness: Flow<CardRoundness> = dataStore.cardRoundness
    override val coverShape: Flow<CoverShape> = dataStore.coverShape
    override val dockLabelsMode: Flow<DockLabelsMode> = dataStore.dockLabelsMode
    override val progressBarStyle: Flow<ProgressBarStyle> = dataStore.progressBarStyle
    override val lyricsTextSize: Flow<LyricsTextSize> = dataStore.lyricsTextSize
    override val tabVisibilityConfig: Flow<TabVisibilityConfig> = dataStore.tabVisibilityConfig
    override val dynamicArtworkEnabled: Flow<Boolean> = dataStore.dynamicArtworkEnabled
    override val nowPlayingBackground: Flow<NowPlayingBackground> = dataStore.nowPlayingBackground
    override val coverGradientEnabled: Flow<Boolean> = dataStore.coverGradientEnabled
    override val coverGradientStrength: Flow<CoverGradientStrength> = dataStore.coverGradientStrength
    override val lyricsStyle: Flow<LyricsStyle> = dataStore.lyricsStyle
    override val keepScreenOnEnabled: Flow<Boolean> = dataStore.keepScreenOnEnabled
    override val bedsideTimerMinutes: Flow<Int> = dataStore.bedsideTimerMinutes
    override val bedsideBrightness: Flow<BedsideBrightness> = dataStore.bedsideBrightness
    override val bedsideClockFormat: Flow<BedsideClockFormat> = dataStore.bedsideClockFormat
    override val resumePlaybackEnabled: Flow<Boolean> = dataStore.resumePlaybackEnabled
    override val autoResumeEnabled: Flow<Boolean> = dataStore.autoResumeEnabled
    override val recordListeningHistory: Flow<Boolean> = dataStore.recordListeningHistory
    override val monthlyStatsEnabled: Flow<Boolean> = dataStore.monthlyStatsEnabled
    override val recapNotificationEnabled: Flow<Boolean> = dataStore.recapNotificationEnabled
    override val sleepTimerDefaultMinutes: Flow<Int> = dataStore.sleepTimerDefaultMinutes
    override val sleepTimerDefaultEndOfTrack: Flow<Boolean> = dataStore.sleepTimerDefaultEndOfTrack
    override val sleepTimerFadeEnabled: Flow<Boolean> = dataStore.sleepTimerFadeEnabled
    override val sleepTimerFadeDurationSec: Flow<Int> = dataStore.sleepTimerFadeDurationSec
    override val equalizerSettings: Flow<EqualizerSettingsState> = dataStore.equalizerSettings
    override val introSeen: Flow<Boolean> = dataStore.introSeen
    override val hasSeenWelcome: Flow<Boolean> = dataStore.hasSeenWelcome
    override val hasPromptedNotificationPermission: Flow<Boolean> = dataStore.hasPromptedNotificationPermission
    override val replayGainEnabled: Flow<Boolean> = dataStore.replayGainEnabled
    override val replayGainMode: Flow<ReplayGainMode> = dataStore.replayGainMode
    override val playbackSpeed: Flow<Float> = dataStore.playbackSpeed
    override val playbackPitchSemitones: Flow<Float> = dataStore.playbackPitchSemitones
    override val skipSilenceEnabled: Flow<Boolean> = dataStore.skipSilenceEnabled
    override val visualizerEnabled: Flow<Boolean> = dataStore.visualizerEnabled
    override val libraryScopeConfig: Flow<LibraryScopeConfig> = dataStore.libraryScopeConfig
    override val hasSeenScopeExplanation: Flow<Boolean> = dataStore.hasSeenScopeExplanation
    override val libraryBannerState: Flow<LibraryFilterBannerState> = combine(
        dataStore.libraryScopeConfig,
        dataStore.hasSeenScopeExplanation,
    ) { scopeConfig, isDismissed ->
        LibraryFilterBannerState(
            scopeConfig = scopeConfig,
            isDismissed = isDismissed,
        )
    }
    override val lyricsProviderOrder: Flow<List<String>> = dataStore.lyricsProviderOrder
    override val disabledLyricsProviders: Flow<Set<String>> = dataStore.disabledLyricsProviders
    override val homeLayoutConfig: Flow<HomeLayoutConfig> = dataStore.homeLayoutConfig
    override val albumsSortSpec: Flow<AlbumSortSpec> = dataStore.albumsSortSpec

    override fun observeTrackSortSpec(screen: SortScreen): Flow<TrackSortSpec> =
        dataStore.observeTrackSortSpec(screen)

    override suspend fun setTrackSortSpec(screen: SortScreen, spec: TrackSortSpec) {
        dataStore.setTrackSortSpec(screen, spec)
    }

    override suspend fun setAlbumsSortSpec(spec: AlbumSortSpec) {
        dataStore.setAlbumsSortSpec(spec)
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.setThemeMode(mode)
    }

    override suspend fun setColorTheme(theme: ColorTheme) {
        dataStore.setColorTheme(theme)
    }

    override suspend fun setColourSource(source: ColourSource) {
        dataStore.setColourSource(source)
    }

    override suspend fun setTintCoversWithTheme(enabled: Boolean) {
        dataStore.setTintCoversWithTheme(enabled)
    }

    override suspend fun setAmoledBlack(enabled: Boolean) {
        dataStore.setAmoledBlack(enabled)
    }

    override suspend fun setSurfaceStyle(style: SurfaceStyle) {
        dataStore.setSurfaceStyle(style)
    }

    override suspend fun setShowFormatBadge(enabled: Boolean) {
        dataStore.setShowFormatBadge(enabled)
    }

    override suspend fun setListDensity(density: ListDensity) {
        dataStore.setListDensity(density)
    }

    override suspend fun setCardRoundness(roundness: CardRoundness) {
        dataStore.setCardRoundness(roundness)
    }

    override suspend fun setCoverShape(shape: CoverShape) {
        dataStore.setCoverShape(shape)
    }

    override suspend fun setDockLabelsMode(mode: DockLabelsMode) {
        dataStore.setDockLabelsMode(mode)
    }

    override suspend fun setProgressBarStyle(style: ProgressBarStyle) {
        dataStore.setProgressBarStyle(style)
    }

    override suspend fun setLyricsTextSize(size: LyricsTextSize) {
        dataStore.setLyricsTextSize(size)
    }

    override suspend fun setTabVisible(tabId: TabId, visible: Boolean) {
        dataStore.setTabVisible(tabId, visible)
    }

    override suspend fun setDynamicArtworkEnabled(enabled: Boolean) {
        dataStore.setDynamicArtworkEnabled(enabled)
    }

    override suspend fun setNowPlayingBackground(background: NowPlayingBackground) {
        dataStore.setNowPlayingBackground(background)
    }

    override suspend fun setCoverGradientEnabled(enabled: Boolean) {
        dataStore.setCoverGradientEnabled(enabled)
    }

    override suspend fun setCoverGradientStrength(strength: CoverGradientStrength) {
        dataStore.setCoverGradientStrength(strength)
    }

    override suspend fun setLyricsStyle(style: LyricsStyle) {
        dataStore.setLyricsStyle(style)
    }

    override suspend fun setKeepScreenOnEnabled(enabled: Boolean) {
        dataStore.setKeepScreenOnEnabled(enabled)
    }

    override suspend fun setBedsideTimerMinutes(minutes: Int) {
        dataStore.setBedsideTimerMinutes(minutes)
    }

    override suspend fun setBedsideBrightness(brightness: BedsideBrightness) {
        dataStore.setBedsideBrightness(brightness)
    }

    override suspend fun setBedsideClockFormat(format: BedsideClockFormat) {
        dataStore.setBedsideClockFormat(format)
    }

    override suspend fun setResumePlaybackEnabled(enabled: Boolean) {
        dataStore.setResumePlaybackEnabled(enabled)
    }

    override suspend fun setAutoResumeEnabled(enabled: Boolean) {
        dataStore.setAutoResumeEnabled(enabled)
    }

    override suspend fun setRecordListeningHistory(enabled: Boolean) {
        dataStore.setRecordListeningHistory(enabled)
    }

    override suspend fun setMonthlyStatsEnabled(enabled: Boolean) {
        dataStore.setMonthlyStatsEnabled(enabled)
    }

    override suspend fun isResumePlaybackEnabled(): Boolean =
        dataStore.isResumePlaybackEnabled()

    override suspend fun setSleepTimerDefaultMinutes(minutes: Int) {
        dataStore.setSleepTimerDefaultMinutes(minutes)
    }

    override suspend fun setSleepTimerDefaultEndOfTrack(endOfTrack: Boolean) {
        dataStore.setSleepTimerDefaultEndOfTrack(endOfTrack)
    }

    override suspend fun setSleepTimerFadeEnabled(enabled: Boolean) {
        dataStore.setSleepTimerFadeEnabled(enabled)
    }

    override suspend fun setSleepTimerFadeDurationSec(seconds: Int) {
        dataStore.setSleepTimerFadeDurationSec(seconds)
    }

    override suspend fun setEqualizerEnabled(enabled: Boolean) {
        dataStore.setEqualizerEnabled(enabled)
    }

    override suspend fun setEqualizerBandsAndPreset(
        bandLevelsMb: List<Int>,
        selection: EqualizerPresetSelection,
    ) {
        dataStore.setEqualizerBandsAndPreset(bandLevelsMb, selection)
    }

    override suspend fun setEqualizerCustomPresets(presets: List<EqualizerCustomPreset>) {
        dataStore.setEqualizerCustomPresets(presets)
    }

    override suspend fun setEqualizerBassBoostStrength(strength: Int) {
        dataStore.setEqualizerBassBoostStrength(strength)
    }

    override suspend fun setEqualizerVirtualizerStrength(strength: Int) {
        dataStore.setEqualizerVirtualizerStrength(strength)
    }

    override suspend fun setEqualizerState(state: EqualizerSettingsState) {
        dataStore.setEqualizerState(state)
    }

    override suspend fun setIntroSeen(seen: Boolean) {
        dataStore.setIntroSeen(seen)
    }

    override suspend fun setHasSeenWelcome(seen: Boolean) {
        dataStore.setHasSeenWelcome(seen)
    }

    override suspend fun setHasPromptedNotificationPermission(prompted: Boolean) {
        dataStore.setHasPromptedNotificationPermission(prompted)
    }

    override suspend fun setReplayGainEnabled(enabled: Boolean) {
        dataStore.setReplayGainEnabled(enabled)
    }

    override suspend fun setReplayGainMode(mode: ReplayGainMode) {
        dataStore.setReplayGainMode(mode)
    }

    override suspend fun setPlaybackSpeed(speed: Float) {
        dataStore.setPlaybackSpeed(speed)
    }

    override suspend fun setPlaybackPitchSemitones(semitones: Float) {
        dataStore.setPlaybackPitchSemitones(semitones)
    }

    override suspend fun resetPlaybackSpeedAndPitch() {
        dataStore.resetPlaybackSpeedAndPitch()
    }

    override suspend fun setSkipSilenceEnabled(enabled: Boolean) {
        dataStore.setSkipSilenceEnabled(enabled)
    }

    override suspend fun setVisualizerEnabled(enabled: Boolean) {
        dataStore.setVisualizerEnabled(enabled)
    }

    override suspend fun getLibraryScopeConfig(): LibraryScopeConfig =
        dataStore.getLibraryScopeConfig()

    override suspend fun setLibraryScopeMode(mode: LibraryScopeMode) {
        dataStore.setLibraryScopeMode(mode)
    }

    override suspend fun setWhitelistFolders(rules: List<FolderScopeRule>) {
        dataStore.setWhitelistFolders(rules)
    }

    override suspend fun setBlacklistFolders(rules: List<FolderScopeRule>) {
        dataStore.setBlacklistFolders(rules)
    }

    override suspend fun setDisabledDefaultExclusions(disabled: Set<String>) {
        dataStore.setDisabledDefaultExclusions(disabled)
    }

    override suspend fun resetLibraryScopeDefaults() {
        dataStore.resetLibraryScopeDefaults()
    }

    override suspend fun setHasSeenScopeExplanation(seen: Boolean) {
        dataStore.setHasSeenScopeExplanation(seen)
    }

    override suspend fun setLyricsProviderOrder(order: List<String>) {
        dataStore.setLyricsProviderOrder(order)
    }

    override suspend fun setLyricsProviderEnabled(providerId: String, enabled: Boolean) {
        dataStore.setLyricsProviderEnabled(providerId, enabled)
    }

    override suspend fun setHomeSectionOrder(order: List<String>) {
        dataStore.setHomeSectionOrder(order)
    }

    override suspend fun setHomeSectionHidden(sectionId: String, hidden: Boolean) {
        dataStore.setHomeSectionHidden(sectionId, hidden)
    }

    override suspend fun resetHomeLayout() {
        dataStore.resetHomeLayout()
    }

    override suspend fun exportAllPreferences(): List<BackupPreferenceEntry> =
        dataStore.exportAllPreferences()

    override suspend fun applyBackupPreferences(entries: List<BackupPreferenceEntry>, replace: Boolean) {
        dataStore.applyBackupPreferences(entries, replace)
    }

    override suspend fun getRecapLastShownPeriod(): String? =
        dataStore.getRecapLastShownPeriod()

    override suspend fun setRecapLastShownPeriod(periodKey: String) {
        dataStore.setRecapLastShownPeriod(periodKey)
    }

    override suspend fun setRecapNotificationEnabled(enabled: Boolean) {
        dataStore.setRecapNotificationEnabled(enabled)
    }
}
