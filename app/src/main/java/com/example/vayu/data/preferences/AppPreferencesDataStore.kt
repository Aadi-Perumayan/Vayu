package com.example.vayu.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.vayu.core.backup.BackupPreferenceEntry
import com.example.vayu.core.backup.BackupPreferenceType
import com.example.vayu.core.backup.EXCLUDED_BACKUP_PREFERENCE_KEYS
import androidx.datastore.preferences.preferencesDataStore
import com.example.vayu.core.model.AlbumSortOption
import com.example.vayu.core.model.AlbumSortSpec
import com.example.vayu.core.model.BedsideBrightness
import com.example.vayu.core.model.BedsideClockFormat
import com.example.vayu.core.model.BedsideDefaults
import com.example.vayu.core.model.CardRoundness
import com.example.vayu.core.model.ColorTheme
import com.example.vayu.core.model.ColourSource
import com.example.vayu.core.model.migrateColourSource
import com.example.vayu.core.model.CoverGradientStrength
import com.example.vayu.core.model.CoverShape
import com.example.vayu.core.model.DockLabelsMode
import com.example.vayu.core.model.EqualizerMapper
import com.example.vayu.core.model.EqualizerPresetSelection
import com.example.vayu.core.model.EqualizerPresetType
import com.example.vayu.core.model.EqualizerSettingsState
import com.example.vayu.core.model.FolderScopeRule
import com.example.vayu.core.model.FolderScopeRuleCodec
import com.example.vayu.core.model.HomeLayoutConfig
import com.example.vayu.core.model.HomeSectionId
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.mergeHomeLayout
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.ListDensity
import com.example.vayu.core.model.LyricsStyle
import com.example.vayu.core.model.LyricsTextSize
import com.example.vayu.ui.navigation.TabId
import com.example.vayu.ui.navigation.TabVisibilityConfig
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.core.model.PlaybackSpeedPitch
import com.example.vayu.core.model.ProgressBarStyle
import com.example.vayu.core.model.RepeatMode
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.SleepTimerMath
import com.example.vayu.core.model.SleepTimerState
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.TrackSortOption
import com.example.vayu.core.model.TrackSortSpec
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.vayuDataStore: DataStore<Preferences> by preferencesDataStore(name = "vayu_preferences")

data class PersistedPlaybackState(
    val currentIndex: Int = 0,
    val positionMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
)

@Singleton
class AppPreferencesDataStore internal constructor(
    private val dataStore: DataStore<Preferences>,
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) : this(context.vayuDataStore)

    val themeMode: Flow<ThemeMode> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_THEME_MODE]
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    val colorTheme: Flow<ColorTheme> = dataStore.data.map { prefs ->
        ColorTheme.fromStoredValue(prefs[KEY_COLOR_THEME])
    }

    val colourSource: Flow<ColourSource> = dataStore.data.map { prefs ->
        migrateColourSource(
            storedColourSource = prefs[KEY_COLOUR_SOURCE],
            legacyDynamicArtworkEnabled = prefs[KEY_THEME_ENGINE_DYNAMIC_ARTWORK],
            legacyColorTheme = prefs[KEY_COLOR_THEME],
        )
    }

    val tintCoversWithTheme: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_TINT_COVERS_WITH_THEME] ?: false
    }

    val amoledBlack: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_AMOLED_BLACK] ?: false
    }

    val surfaceStyle: Flow<SurfaceStyle> = dataStore.data.map { prefs ->
        SurfaceStyle.fromStoredValue(prefs[KEY_SURFACE_STYLE])
    }

    val showFormatBadge: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SHOW_FORMAT_BADGE] ?: true
    }

    val listDensity: Flow<ListDensity> = dataStore.data.map { prefs ->
        ListDensity.fromStoredValue(prefs[KEY_LIST_DENSITY])
    }

    val cardRoundness: Flow<CardRoundness> = dataStore.data.map { prefs ->
        CardRoundness.fromStoredValue(prefs[KEY_CARD_ROUNDNESS])
    }

    val coverShape: Flow<CoverShape> = dataStore.data.map { prefs ->
        CoverShape.fromStoredValue(prefs[KEY_COVER_SHAPE])
    }

    val dockLabelsMode: Flow<DockLabelsMode> = dataStore.data.map { prefs ->
        DockLabelsMode.fromStoredValue(prefs[KEY_DOCK_LABELS])
    }

    val progressBarStyle: Flow<ProgressBarStyle> = dataStore.data.map { prefs ->
        ProgressBarStyle.fromStoredValue(prefs[KEY_PROGRESS_BAR_STYLE])
    }

    val lyricsTextSize: Flow<LyricsTextSize> = dataStore.data.map { prefs ->
        LyricsTextSize.fromStoredValue(prefs[KEY_LYRICS_TEXT_SIZE])
    }

    val tabVisibilityConfig: Flow<TabVisibilityConfig> = dataStore.data.map { prefs ->
        TabVisibilityConfig(
            albumsVisible = prefs[KEY_TAB_ALBUMS_VISIBLE] ?: true,
            artistsVisible = prefs[KEY_TAB_ARTISTS_VISIBLE] ?: false,
            statsVisible = prefs[KEY_TAB_STATS_VISIBLE] ?: true,
            playlistsVisible = prefs[KEY_TAB_PLAYLISTS_VISIBLE] ?: true,
        )
    }

    val dynamicArtworkEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_THEME_ENGINE_DYNAMIC_ARTWORK] ?: true
    }

    val nowPlayingBackground: Flow<NowPlayingBackground> = dataStore.data.map { prefs ->
        NowPlayingBackground.fromStoredValue(prefs[KEY_NOW_PLAYING_BACKGROUND])
    }

    val coverGradientEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_COVER_GRADIENT_ENABLED] ?: true
    }

    val coverGradientStrength: Flow<CoverGradientStrength> = dataStore.data.map { prefs ->
        CoverGradientStrength.fromStoredValue(prefs[KEY_COVER_GRADIENT_STRENGTH])
    }

    val lyricsStyle: Flow<LyricsStyle> = dataStore.data.map { prefs ->
        LyricsStyle.fromStoredValue(prefs[KEY_LYRICS_STYLE])
    }

    val keepScreenOnEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_KEEP_SCREEN_ON_ENABLED] ?: true
    }

    val bedsideTimerMinutes: Flow<Int> = dataStore.data.map { prefs ->
        BedsideDefaults.clampTimerMinutes(
            prefs[KEY_BEDSIDE_TIMER_MINUTES] ?: BedsideDefaults.DEFAULT_TIMER_MINUTES,
        )
    }

    val bedsideBrightness: Flow<BedsideBrightness> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_BEDSIDE_BRIGHTNESS]
        BedsideBrightness.entries.firstOrNull { it.name == raw } ?: BedsideBrightness.LOW
    }

    val bedsideClockFormat: Flow<BedsideClockFormat> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_BEDSIDE_CLOCK_FORMAT]
        BedsideClockFormat.entries.firstOrNull { it.name == raw } ?: BedsideClockFormat.SYSTEM
    }

    val resumePlaybackEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_RESUME_PLAYBACK_ENABLED] ?: true
    }

    val autoResumeEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_AUTO_RESUME_ENABLED] ?: false
    }

    val playbackSpeed: Flow<Float> = dataStore.data.map { prefs ->
        PlaybackSpeedPitch.clampSpeed(prefs[KEY_PLAYBACK_SPEED] ?: PlaybackSpeedPitch.DEFAULT_SPEED)
    }

    val playbackPitchSemitones: Flow<Float> = dataStore.data.map { prefs ->
        PlaybackSpeedPitch.clampPitchSemitones(
            prefs[KEY_PLAYBACK_PITCH_SEMITONES] ?: PlaybackSpeedPitch.DEFAULT_PITCH_SEMITONES,
        )
    }

    val skipSilenceEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SKIP_SILENCE_ENABLED] ?: false
    }

    val visualizerEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_VISUALIZER_ENABLED] ?: false
    }

    val recordListeningHistory: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_RECORD_LISTENING_HISTORY] ?: true
    }

    val monthlyStatsEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_MONTHLY_STATS_ENABLED] ?: false
    }

    val recapLastShownPeriod: Flow<String?> = dataStore.data.map { prefs ->
        prefs[KEY_RECAP_LAST_SHOWN_PERIOD]
    }

    val recapNotificationEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_RECAP_NOTIFICATION_ENABLED] ?: false
    }

    val sleepTimerDefaultMinutes: Flow<Int> = dataStore.data.map { prefs ->
        SleepTimerMath.clampTimerMinutes(
            prefs[KEY_SLEEP_TIMER_DEFAULT_MINUTES] ?: SleepTimerState.DEFAULT_TIMER_MINUTES,
        )
    }

    val sleepTimerDefaultEndOfTrack: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SLEEP_TIMER_DEFAULT_END_OF_TRACK] ?: false
    }

    val sleepTimerFadeEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SLEEP_TIMER_FADE_ENABLED] ?: true
    }

    val sleepTimerFadeDurationSec: Flow<Int> = dataStore.data.map { prefs ->
        SleepTimerMath.clampFadeDurationSec(
            prefs[KEY_SLEEP_TIMER_FADE_DURATION_SEC] ?: SleepTimerState.DEFAULT_FADE_DURATION_SEC,
        )
    }

    val equalizerSettings: Flow<EqualizerSettingsState> = dataStore.data.map { prefs ->
        val type = EqualizerPresetType.entries.firstOrNull {
            it.name == prefs[KEY_EQ_PRESET_TYPE]
        } ?: EqualizerPresetType.FLAT
        val builtInIdx = prefs[KEY_EQ_BUILTIN_PRESET_INDEX]?.takeIf { it >= 0 }
        val customId = prefs[KEY_EQ_SAVED_PRESET_ID]?.takeIf { it.isNotBlank() }
        EqualizerSettingsState(
            enabled = prefs[KEY_EQ_ENABLED] ?: false,
            bandLevelsMb = EqualizerMapper.decodeBandLevels(prefs[KEY_EQ_BAND_LEVELS]),
            presetSelection = EqualizerPresetSelection(
                type = type,
                builtInIndex = builtInIdx,
                savedCustomId = customId,
            ),
            customPresets = EqualizerMapper.decodeCustomPresets(prefs[KEY_EQ_CUSTOM_PRESETS]),
            bassBoostStrength = EqualizerMapper.clampStrength(prefs[KEY_EQ_BASS_BOOST_STRENGTH] ?: 0),
            virtualizerStrength = EqualizerMapper.clampStrength(prefs[KEY_EQ_VIRTUALIZER_STRENGTH] ?: 0),
        )
    }

    val introSeen: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_INTRO_SEEN] ?: false
    }

    val hasSeenWelcome: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_HAS_SEEN_WELCOME] ?: false
    }

    val hasPromptedNotificationPermission: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_HAS_PROMPTED_NOTIFICATIONS] ?: false
    }

    val replayGainEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_REPLAY_GAIN_ENABLED] ?: false
    }

    val replayGainMode: Flow<ReplayGainMode> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_REPLAY_GAIN_MODE]
        ReplayGainMode.entries.firstOrNull { it.name == raw } ?: ReplayGainMode.TRACK
    }

    val libraryScopeConfig: Flow<LibraryScopeConfig> = dataStore.data.map { prefs ->
        val mode = LibraryScopeMode.entries.firstOrNull { it.name == prefs[KEY_LIBRARY_SCOPE_MODE] }
            ?: LibraryScopeMode.ALL
        LibraryScopeConfig(
            mode = mode,
            whitelistFolders = FolderScopeRuleCodec.decode(prefs[KEY_WHITELIST_FOLDERS]),
            blacklistFolders = FolderScopeRuleCodec.decode(prefs[KEY_BLACKLIST_FOLDERS]),
            disabledDefaultExclusions = prefs[KEY_DISABLED_DEFAULT_EXCLUSIONS] ?: emptySet(),
        )
    }

    val hasSeenScopeExplanation: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_HAS_SEEN_SCOPE_EXPLANATION] ?: false
    }

    val lyricsProviderOrder: Flow<List<String>> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_LYRICS_PROVIDER_ORDER]
        normalizeProviderOrder(raw?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty())
    }

    val disabledLyricsProviders: Flow<Set<String>> = dataStore.data.map { prefs ->
        prefs[KEY_DISABLED_LYRICS_PROVIDERS] ?: emptySet()
    }

    val homeLayoutConfig: Flow<HomeLayoutConfig> = dataStore.data.map { prefs ->
        val rawOrder = prefs[KEY_HOME_SECTION_ORDER]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()
        val rawHidden = prefs[KEY_HOME_HIDDEN_SECTIONS].orEmpty()
        mergeHomeLayout(storedOrder = rawOrder, storedHiddenIds = rawHidden)
    }

    val albumsSortSpec: Flow<AlbumSortSpec> = dataStore.data.map { prefs ->
        val rawOpt = prefs[KEY_ALBUMS_SORT_OPTION]
        val option = AlbumSortOption.entries.firstOrNull { it.name == rawOpt } ?: AlbumSortOption.TITLE
        val asc = prefs[KEY_ALBUMS_SORT_ASC] ?: option.defaultAscending
        AlbumSortSpec(option = option, ascending = asc)
    }

    fun observeTrackSortSpec(screen: SortScreen): Flow<TrackSortSpec> {
        val defaultSpec = TrackSortOption.defaultForScreen(screen)
        val allowed = TrackSortOption.optionsForScreen(screen).toSet()
        val optKey = sortOptionKey(screen)
        val ascKey = sortAscKey(screen)
        return dataStore.data.map { prefs ->
            val rawOpt = prefs[optKey]
            val parsed = TrackSortOption.entries.firstOrNull { it.name == rawOpt && it in allowed }
                ?: defaultSpec.option
            val asc = prefs[ascKey] ?: parsed.defaultAscending
            TrackSortSpec(option = parsed, ascending = asc)
        }
    }

    suspend fun setTrackSortSpec(screen: SortScreen, spec: TrackSortSpec) {
        val allowed = TrackSortOption.optionsForScreen(screen).toSet()
        val option = if (spec.option in allowed) spec.option else TrackSortOption.defaultForScreen(screen).option
        val optKey = sortOptionKey(screen)
        val ascKey = sortAscKey(screen)
        dataStore.edit { prefs ->
            prefs[optKey] = option.name
            prefs[ascKey] = spec.ascending
        }
    }

    suspend fun setAlbumsSortSpec(spec: AlbumSortSpec) {
        dataStore.edit { prefs ->
            prefs[KEY_ALBUMS_SORT_OPTION] = spec.option.name
            prefs[KEY_ALBUMS_SORT_ASC] = spec.ascending
        }
    }

    private fun sortOptionKey(screen: SortScreen): Preferences.Key<String> = when (screen) {
        SortScreen.TRACKS -> KEY_TRACKS_SORT_OPTION
        SortScreen.ALBUM_DETAIL -> KEY_ALBUM_DETAIL_SORT_OPTION
        SortScreen.FOLDER_DETAIL -> KEY_FOLDER_DETAIL_SORT_OPTION
        SortScreen.PLAYLIST_DETAIL -> KEY_PLAYLIST_DETAIL_SORT_OPTION
        SortScreen.ALBUMS -> KEY_ALBUMS_SORT_OPTION
    }

    private fun sortAscKey(screen: SortScreen): Preferences.Key<Boolean> = when (screen) {
        SortScreen.TRACKS -> KEY_TRACKS_SORT_ASC
        SortScreen.ALBUM_DETAIL -> KEY_ALBUM_DETAIL_SORT_ASC
        SortScreen.FOLDER_DETAIL -> KEY_FOLDER_DETAIL_SORT_ASC
        SortScreen.PLAYLIST_DETAIL -> KEY_PLAYLIST_DETAIL_SORT_ASC
        SortScreen.ALBUMS -> KEY_ALBUMS_SORT_ASC
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun setColorTheme(theme: ColorTheme) {
        dataStore.edit { prefs ->
            prefs[KEY_COLOR_THEME] = theme.storedValue
        }
    }

    suspend fun setColourSource(source: ColourSource) {
        dataStore.edit { prefs ->
            prefs[KEY_COLOUR_SOURCE] = source.storedValue
            prefs[KEY_THEME_ENGINE_DYNAMIC_ARTWORK] = (source == ColourSource.TRACK)
        }
    }

    suspend fun setTintCoversWithTheme(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_TINT_COVERS_WITH_THEME] = enabled
        }
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_AMOLED_BLACK] = enabled
        }
    }

    suspend fun setSurfaceStyle(style: SurfaceStyle) {
        dataStore.edit { prefs ->
            prefs[KEY_SURFACE_STYLE] = style.storedValue
        }
    }

    suspend fun setShowFormatBadge(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SHOW_FORMAT_BADGE] = enabled
        }
    }

    suspend fun setListDensity(density: ListDensity) {
        dataStore.edit { prefs ->
            prefs[KEY_LIST_DENSITY] = density.storedValue
        }
    }

    suspend fun setCardRoundness(roundness: CardRoundness) {
        dataStore.edit { prefs ->
            prefs[KEY_CARD_ROUNDNESS] = roundness.storedValue
        }
    }

    suspend fun setCoverShape(shape: CoverShape) {
        dataStore.edit { prefs ->
            prefs[KEY_COVER_SHAPE] = shape.storedValue
        }
    }

    suspend fun setDockLabelsMode(mode: DockLabelsMode) {
        dataStore.edit { prefs ->
            prefs[KEY_DOCK_LABELS] = mode.storedValue
        }
    }

    suspend fun setProgressBarStyle(style: ProgressBarStyle) {
        dataStore.edit { prefs ->
            prefs[KEY_PROGRESS_BAR_STYLE] = style.storedValue
        }
    }

    suspend fun setLyricsTextSize(size: LyricsTextSize) {
        dataStore.edit { prefs ->
            prefs[KEY_LYRICS_TEXT_SIZE] = size.storedValue
        }
    }

    suspend fun setTabVisible(tabId: TabId, visible: Boolean) {
        val key = when (tabId) {
            TabId.HOME, TabId.TRACKS -> return
            TabId.ALBUMS -> KEY_TAB_ALBUMS_VISIBLE
            TabId.ARTISTS -> KEY_TAB_ARTISTS_VISIBLE
            TabId.STATS -> KEY_TAB_STATS_VISIBLE
            TabId.PLAYLISTS -> KEY_TAB_PLAYLISTS_VISIBLE
        }
        dataStore.edit { prefs ->
            prefs[key] = visible
        }
    }

    suspend fun setDynamicArtworkEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_ENGINE_DYNAMIC_ARTWORK] = enabled
        }
    }

    suspend fun setNowPlayingBackground(background: NowPlayingBackground) {
        dataStore.edit { prefs ->
            prefs[KEY_NOW_PLAYING_BACKGROUND] = background.name
        }
    }

    suspend fun setCoverGradientEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_COVER_GRADIENT_ENABLED] = enabled
        }
    }

    suspend fun setCoverGradientStrength(strength: CoverGradientStrength) {
        dataStore.edit { prefs ->
            prefs[KEY_COVER_GRADIENT_STRENGTH] = strength.name
        }
    }

    suspend fun setLyricsStyle(style: LyricsStyle) {
        dataStore.edit { prefs ->
            prefs[KEY_LYRICS_STYLE] = style.name
        }
    }

    suspend fun setKeepScreenOnEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_KEEP_SCREEN_ON_ENABLED] = enabled
        }
    }

    suspend fun setBedsideTimerMinutes(minutes: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_BEDSIDE_TIMER_MINUTES] = BedsideDefaults.clampTimerMinutes(minutes)
        }
    }

    suspend fun setBedsideBrightness(brightness: BedsideBrightness) {
        dataStore.edit { prefs ->
            prefs[KEY_BEDSIDE_BRIGHTNESS] = brightness.name
        }
    }

    suspend fun setBedsideClockFormat(format: BedsideClockFormat) {
        dataStore.edit { prefs ->
            prefs[KEY_BEDSIDE_CLOCK_FORMAT] = format.name
        }
    }

    suspend fun setResumePlaybackEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_RESUME_PLAYBACK_ENABLED] = enabled
        }
    }

    suspend fun setAutoResumeEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_AUTO_RESUME_ENABLED] = enabled
        }
    }

    suspend fun setRecordListeningHistory(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_RECORD_LISTENING_HISTORY] = enabled
        }
    }

    suspend fun setMonthlyStatsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_MONTHLY_STATS_ENABLED] = enabled
        }
    }

    suspend fun isResumePlaybackEnabled(): Boolean = resumePlaybackEnabled.first()

    suspend fun setSleepTimerDefaultMinutes(minutes: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_SLEEP_TIMER_DEFAULT_MINUTES] = SleepTimerMath.clampTimerMinutes(minutes)
        }
    }

    suspend fun setSleepTimerDefaultEndOfTrack(endOfTrack: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SLEEP_TIMER_DEFAULT_END_OF_TRACK] = endOfTrack
        }
    }

    suspend fun setSleepTimerFadeEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SLEEP_TIMER_FADE_ENABLED] = enabled
        }
    }

    suspend fun setSleepTimerFadeDurationSec(seconds: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_SLEEP_TIMER_FADE_DURATION_SEC] = SleepTimerMath.clampFadeDurationSec(seconds)
        }
    }

    suspend fun setEqualizerEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_EQ_ENABLED] = enabled
        }
    }

    suspend fun setEqualizerBandsAndPreset(
        bandLevelsMb: List<Int>,
        selection: EqualizerPresetSelection,
    ) {
        dataStore.edit { prefs ->
            prefs[KEY_EQ_BAND_LEVELS] = EqualizerMapper.encodeBandLevels(bandLevelsMb)
            prefs[KEY_EQ_PRESET_TYPE] = selection.type.name
            if (selection.builtInIndex != null) {
                prefs[KEY_EQ_BUILTIN_PRESET_INDEX] = selection.builtInIndex
            } else {
                prefs.remove(KEY_EQ_BUILTIN_PRESET_INDEX)
            }
            if (!selection.savedCustomId.isNullOrBlank()) {
                prefs[KEY_EQ_SAVED_PRESET_ID] = selection.savedCustomId
            } else {
                prefs.remove(KEY_EQ_SAVED_PRESET_ID)
            }
        }
    }

    suspend fun setEqualizerCustomPresets(presets: List<com.example.vayu.core.model.EqualizerCustomPreset>) {
        dataStore.edit { prefs ->
            prefs[KEY_EQ_CUSTOM_PRESETS] = EqualizerMapper.encodeCustomPresets(presets)
        }
    }

    suspend fun setEqualizerBassBoostStrength(strength: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_EQ_BASS_BOOST_STRENGTH] = EqualizerMapper.clampStrength(strength)
        }
    }

    suspend fun setEqualizerVirtualizerStrength(strength: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_EQ_VIRTUALIZER_STRENGTH] = EqualizerMapper.clampStrength(strength)
        }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_PLAYBACK_SPEED] = PlaybackSpeedPitch.snapSpeed(speed)
        }
    }

    suspend fun setPlaybackPitchSemitones(semitones: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_PLAYBACK_PITCH_SEMITONES] = PlaybackSpeedPitch.snapPitchSemitones(semitones)
        }
    }

    suspend fun resetPlaybackSpeedAndPitch() {
        dataStore.edit { prefs ->
            prefs[KEY_PLAYBACK_SPEED] = PlaybackSpeedPitch.DEFAULT_SPEED
            prefs[KEY_PLAYBACK_PITCH_SEMITONES] = PlaybackSpeedPitch.DEFAULT_PITCH_SEMITONES
        }
    }

    suspend fun setSkipSilenceEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SKIP_SILENCE_ENABLED] = enabled
        }
    }

    suspend fun setVisualizerEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_VISUALIZER_ENABLED] = enabled
        }
    }

    suspend fun setEqualizerState(state: EqualizerSettingsState) {
        dataStore.edit { prefs ->
            prefs[KEY_EQ_ENABLED] = state.enabled
            prefs[KEY_EQ_BAND_LEVELS] = EqualizerMapper.encodeBandLevels(state.bandLevelsMb)
            prefs[KEY_EQ_PRESET_TYPE] = state.presetSelection.type.name
            if (state.presetSelection.builtInIndex != null) {
                prefs[KEY_EQ_BUILTIN_PRESET_INDEX] = state.presetSelection.builtInIndex
            } else {
                prefs.remove(KEY_EQ_BUILTIN_PRESET_INDEX)
            }
            if (!state.presetSelection.savedCustomId.isNullOrBlank()) {
                prefs[KEY_EQ_SAVED_PRESET_ID] = state.presetSelection.savedCustomId
            } else {
                prefs.remove(KEY_EQ_SAVED_PRESET_ID)
            }
            prefs[KEY_EQ_CUSTOM_PRESETS] = EqualizerMapper.encodeCustomPresets(state.customPresets)
            prefs[KEY_EQ_BASS_BOOST_STRENGTH] = EqualizerMapper.clampStrength(state.bassBoostStrength)
            prefs[KEY_EQ_VIRTUALIZER_STRENGTH] = EqualizerMapper.clampStrength(state.virtualizerStrength)
        }
    }

    suspend fun setIntroSeen(seen: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_INTRO_SEEN] = seen
        }
    }

    suspend fun setHasSeenWelcome(seen: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_HAS_SEEN_WELCOME] = seen
        }
    }

    suspend fun setHasPromptedNotificationPermission(prompted: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_HAS_PROMPTED_NOTIFICATIONS] = prompted
        }
    }

    suspend fun setReplayGainEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_REPLAY_GAIN_ENABLED] = enabled
        }
    }

    suspend fun setReplayGainMode(mode: ReplayGainMode) {
        dataStore.edit { prefs ->
            prefs[KEY_REPLAY_GAIN_MODE] = mode.name
        }
    }

    suspend fun getLibraryScopeConfig(): LibraryScopeConfig = libraryScopeConfig.first()

    suspend fun setLibraryScopeMode(mode: LibraryScopeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_LIBRARY_SCOPE_MODE] = mode.name
        }
    }

    suspend fun setWhitelistFolders(rules: List<FolderScopeRule>) {
        dataStore.edit { prefs ->
            prefs[KEY_WHITELIST_FOLDERS] = FolderScopeRuleCodec.encode(rules)
        }
    }

    suspend fun setBlacklistFolders(rules: List<FolderScopeRule>) {
        dataStore.edit { prefs ->
            prefs[KEY_BLACKLIST_FOLDERS] = FolderScopeRuleCodec.encode(rules)
        }
    }

    suspend fun setDisabledDefaultExclusions(disabled: Set<String>) {
        dataStore.edit { prefs ->
            prefs[KEY_DISABLED_DEFAULT_EXCLUSIONS] = disabled
        }
    }

    suspend fun resetLibraryScopeDefaults() {
        dataStore.edit { prefs ->
            prefs[KEY_LIBRARY_SCOPE_MODE] = LibraryScopeMode.ALL.name
            prefs.remove(KEY_WHITELIST_FOLDERS)
            prefs.remove(KEY_BLACKLIST_FOLDERS)
            prefs.remove(KEY_DISABLED_DEFAULT_EXCLUSIONS)
        }
    }

    suspend fun setHasSeenScopeExplanation(seen: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_HAS_SEEN_SCOPE_EXPLANATION] = seen
        }
    }

    suspend fun setLyricsProviderOrder(order: List<String>) {
        val normalized = normalizeProviderOrder(order)
        dataStore.edit { prefs ->
            prefs[KEY_LYRICS_PROVIDER_ORDER] = normalized.joinToString(",")
        }
    }

    suspend fun setLyricsProviderEnabled(providerId: String, enabled: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_DISABLED_LYRICS_PROVIDERS]?.toMutableSet() ?: mutableSetOf()
            if (enabled) {
                current.remove(providerId)
            } else {
                current.add(providerId)
            }
            prefs[KEY_DISABLED_LYRICS_PROVIDERS] = current
        }
    }

    suspend fun setHomeSectionOrder(order: List<String>) {
        val normalized = mergeHomeLayout(storedOrder = order, storedHiddenIds = emptySet()).order
        dataStore.edit { prefs ->
            prefs[KEY_HOME_SECTION_ORDER] = normalized.joinToString(",")
        }
    }

    suspend fun setHomeSectionHidden(sectionId: String, hidden: Boolean) {
        if (HomeSectionId.fromId(sectionId)?.canHide != true) return
        dataStore.edit { prefs ->
            val current = prefs[KEY_HOME_HIDDEN_SECTIONS]
                ?.filter { HomeSectionId.fromId(it)?.canHide == true }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (hidden) {
                current.add(sectionId)
            } else {
                current.remove(sectionId)
            }
            prefs[KEY_HOME_HIDDEN_SECTIONS] = current
        }
    }

    suspend fun resetHomeLayout() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_HOME_SECTION_ORDER)
            prefs.remove(KEY_HOME_HIDDEN_SECTIONS)
        }
    }

    private fun normalizeProviderOrder(rawOrder: List<String>): List<String> {
        val known = DEFAULT_LYRICS_PROVIDER_ORDER.toSet()
        val seen = LinkedHashSet<String>()
        rawOrder.forEach { id ->
            if (id in known) seen.add(id)
        }
        DEFAULT_LYRICS_PROVIDER_ORDER.forEach { id ->
            seen.add(id)
        }
        return seen.toList()
    }

    suspend fun getPersistedPlaybackState(): PersistedPlaybackState {
        val prefs = dataStore.data.first()
        val repeatRaw = prefs[KEY_REPEAT_MODE]
        return PersistedPlaybackState(
            currentIndex = (prefs[KEY_QUEUE_INDEX] ?: 0).coerceAtLeast(0),
            positionMs = (prefs[KEY_QUEUE_POSITION_MS] ?: 0L).coerceAtLeast(0L),
            shuffleEnabled = prefs[KEY_SHUFFLE_ENABLED] ?: false,
            repeatMode = RepeatMode.entries.firstOrNull { it.name == repeatRaw } ?: RepeatMode.OFF,
        )
    }

    suspend fun savePlaybackState(
        currentIndex: Int,
        positionMs: Long,
        shuffleEnabled: Boolean,
        repeatMode: RepeatMode,
    ) {
        dataStore.edit { prefs ->
            prefs[KEY_QUEUE_INDEX] = currentIndex.coerceAtLeast(0)
            prefs[KEY_QUEUE_POSITION_MS] = positionMs.coerceAtLeast(0L)
            prefs[KEY_SHUFFLE_ENABLED] = shuffleEnabled
            prefs[KEY_REPEAT_MODE] = repeatMode.name
        }
    }

    val queueSourcePlaylistId: Flow<Long?> = dataStore.data.map { prefs ->
        prefs[KEY_QUEUE_SOURCE_PLAYLIST_ID]?.takeIf { it > 0L }
    }

    suspend fun getQueueSourcePlaylistId(): Long? =
        dataStore.data.first()[KEY_QUEUE_SOURCE_PLAYLIST_ID]?.takeIf { it > 0L }

    suspend fun setQueueSourcePlaylistId(playlistId: Long?) {
        dataStore.edit { prefs ->
            if (playlistId != null && playlistId > 0L) {
                prefs[KEY_QUEUE_SOURCE_PLAYLIST_ID] = playlistId
            } else {
                prefs.remove(KEY_QUEUE_SOURCE_PLAYLIST_ID)
            }
        }
    }

    suspend fun getRecapLastShownPeriod(): String? =
        dataStore.data.first()[KEY_RECAP_LAST_SHOWN_PERIOD]

    suspend fun setRecapLastShownPeriod(periodKey: String) {
        dataStore.edit { prefs ->
            prefs[KEY_RECAP_LAST_SHOWN_PERIOD] = periodKey
        }
    }

    suspend fun setRecapNotificationEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_RECAP_NOTIFICATION_ENABLED] = enabled
        }
    }

    suspend fun exportAllPreferences(
        excludedKeys: Set<String> = EXCLUDED_BACKUP_PREFERENCE_KEYS,
    ): List<BackupPreferenceEntry> {
        val prefs = dataStore.data.first()
        val result = ArrayList<BackupPreferenceEntry>()
        for ((key, rawValue) in prefs.asMap()) {
            if (key.name in excludedKeys) continue
            val entry = toBackupPreferenceEntry(key.name, rawValue) ?: continue
            result += entry
        }
        return result.sortedBy { it.key }
    }

    suspend fun applyBackupPreferences(
        entries: List<BackupPreferenceEntry>,
        replace: Boolean,
        excludedKeys: Set<String> = EXCLUDED_BACKUP_PREFERENCE_KEYS,
    ) {
        dataStore.edit { prefs ->
            if (replace) {
                val keysToRemove = prefs.asMap().keys.filter { it.name !in excludedKeys }
                for (key in keysToRemove) {
                    prefs.remove(key)
                }
            }
            for (entry in entries) {
                if (entry.key in excludedKeys) continue
                when (entry.type) {
                    BackupPreferenceType.BOOLEAN -> {
                        val k = booleanPreferencesKey(entry.key)
                        if (replace || !prefs.contains(k)) {
                            (entry.value as? Boolean)?.let { prefs[k] = it }
                        }
                    }
                    BackupPreferenceType.INT -> {
                        val k = intPreferencesKey(entry.key)
                        if (replace || !prefs.contains(k)) {
                            (entry.value as? Number)?.toInt()?.let { prefs[k] = it }
                        }
                    }
                    BackupPreferenceType.LONG -> {
                        val k = longPreferencesKey(entry.key)
                        if (replace || !prefs.contains(k)) {
                            (entry.value as? Number)?.toLong()?.let { prefs[k] = it }
                        }
                    }
                    BackupPreferenceType.FLOAT -> {
                        val k = floatPreferencesKey(entry.key)
                        if (replace || !prefs.contains(k)) {
                            (entry.value as? Number)?.toFloat()?.let { prefs[k] = it }
                        }
                    }
                    BackupPreferenceType.DOUBLE -> {
                        val k = doublePreferencesKey(entry.key)
                        if (replace || !prefs.contains(k)) {
                            (entry.value as? Number)?.toDouble()?.let { prefs[k] = it }
                        }
                    }
                    BackupPreferenceType.STRING -> {
                        val k = stringPreferencesKey(entry.key)
                        if (replace || !prefs.contains(k)) {
                            (entry.value as? String)?.let { prefs[k] = it }
                        }
                    }
                    BackupPreferenceType.STRING_SET -> {
                        val k = stringSetPreferencesKey(entry.key)
                        if (replace || !prefs.contains(k)) {
                            @Suppress("UNCHECKED_CAST")
                            (entry.value as? Set<String>)?.let { prefs[k] = it.toSet() }
                        }
                    }
                }
            }
        }
    }

    private fun toBackupPreferenceEntry(key: String, value: Any): BackupPreferenceEntry? {
        val type = when (value) {
            is Boolean -> BackupPreferenceType.BOOLEAN
            is Int -> BackupPreferenceType.INT
            is Long -> BackupPreferenceType.LONG
            is Float -> BackupPreferenceType.FLOAT
            is Double -> BackupPreferenceType.DOUBLE
            is String -> BackupPreferenceType.STRING
            is Set<*> -> {
                if (value.all { it is String }) BackupPreferenceType.STRING_SET else return null
            }
            else -> return null
        }
        val normalizedValue: Any = if (type == BackupPreferenceType.STRING_SET) {
            @Suppress("UNCHECKED_CAST")
            (value as Set<String>).toSet()
        } else {
            value
        }
        return BackupPreferenceEntry(key = key, type = type, value = normalizedValue)
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_COLOR_THEME = stringPreferencesKey("color_theme")
        val KEY_COLOUR_SOURCE = stringPreferencesKey("colour_source")
        val KEY_TINT_COVERS_WITH_THEME = booleanPreferencesKey("tint_covers_with_theme")
        val KEY_AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val KEY_SURFACE_STYLE = stringPreferencesKey("surface_style")
        val KEY_SHOW_FORMAT_BADGE = booleanPreferencesKey("show_format_badge")
        val KEY_LIST_DENSITY = stringPreferencesKey("list_density")
        val KEY_CARD_ROUNDNESS = stringPreferencesKey("card_roundness")
        val KEY_COVER_SHAPE = stringPreferencesKey("cover_shape")
        val KEY_DOCK_LABELS = stringPreferencesKey("dock_labels")
        val KEY_PROGRESS_BAR_STYLE = stringPreferencesKey("progress_bar_style")
        val KEY_LYRICS_TEXT_SIZE = stringPreferencesKey("lyrics_text_size")
        val KEY_TAB_ALBUMS_VISIBLE = booleanPreferencesKey("tab_albums_visible")
        val KEY_TAB_ARTISTS_VISIBLE = booleanPreferencesKey("tab_artists_visible")
        val KEY_TAB_STATS_VISIBLE = booleanPreferencesKey("tab_stats_visible")
        val KEY_TAB_PLAYLISTS_VISIBLE = booleanPreferencesKey("tab_playlists_visible")
        val KEY_DYNAMIC_ARTWORK_ENABLED = booleanPreferencesKey("dynamic_artwork_enabled")
        val KEY_THEME_ENGINE_DYNAMIC_ARTWORK = booleanPreferencesKey("theme_engine_dynamic_artwork")
        val KEY_NOW_PLAYING_BACKGROUND = stringPreferencesKey("now_playing_background")
        val KEY_COVER_GRADIENT_ENABLED = booleanPreferencesKey("cover_gradient_enabled")
        val KEY_COVER_GRADIENT_STRENGTH = stringPreferencesKey("cover_gradient_strength")
        val KEY_LYRICS_STYLE = stringPreferencesKey("lyrics_style")
        val KEY_KEEP_SCREEN_ON_ENABLED = booleanPreferencesKey("keep_screen_on_enabled")
        val KEY_BEDSIDE_TIMER_MINUTES = intPreferencesKey("bedside_timer_minutes")
        val KEY_BEDSIDE_BRIGHTNESS = stringPreferencesKey("bedside_brightness")
        val KEY_BEDSIDE_CLOCK_FORMAT = stringPreferencesKey("bedside_clock_format")
        val KEY_RESUME_PLAYBACK_ENABLED = booleanPreferencesKey("resume_playback_enabled")
        val KEY_AUTO_RESUME_ENABLED = booleanPreferencesKey("auto_resume_enabled")
        val KEY_RECORD_LISTENING_HISTORY = booleanPreferencesKey("record_listening_history")
        val KEY_MONTHLY_STATS_ENABLED = booleanPreferencesKey("monthly_stats_enabled")
        val KEY_RECAP_LAST_SHOWN_PERIOD = stringPreferencesKey("recap_last_shown_period")
        val KEY_RECAP_NOTIFICATION_ENABLED = booleanPreferencesKey("recap_notification_enabled")
        val KEY_SLEEP_TIMER_DEFAULT_MINUTES = intPreferencesKey("sleep_timer_default_minutes")
        val KEY_SLEEP_TIMER_DEFAULT_END_OF_TRACK = booleanPreferencesKey("sleep_timer_default_end_of_track")
        val KEY_SLEEP_TIMER_FADE_ENABLED = booleanPreferencesKey("sleep_timer_fade_enabled")
        val KEY_SLEEP_TIMER_FADE_DURATION_SEC = intPreferencesKey("sleep_timer_fade_duration_sec")
        val KEY_EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val KEY_EQ_BAND_LEVELS = stringPreferencesKey("eq_band_levels")
        val KEY_EQ_PRESET_TYPE = stringPreferencesKey("eq_preset_type")
        val KEY_EQ_BUILTIN_PRESET_INDEX = intPreferencesKey("eq_builtin_preset_index")
        val KEY_EQ_SAVED_PRESET_ID = stringPreferencesKey("eq_saved_preset_id")
        val KEY_EQ_CUSTOM_PRESETS = stringPreferencesKey("eq_custom_presets")
        val KEY_EQ_BASS_BOOST_STRENGTH = intPreferencesKey("eq_bass_boost_strength")
        val KEY_EQ_VIRTUALIZER_STRENGTH = intPreferencesKey("eq_virtualizer_strength")
        val KEY_INTRO_SEEN = booleanPreferencesKey("intro_seen")
        val KEY_HAS_SEEN_WELCOME = booleanPreferencesKey("has_seen_welcome")
        val KEY_HAS_PROMPTED_NOTIFICATIONS = booleanPreferencesKey("has_prompted_notifications")
        val KEY_QUEUE_INDEX = intPreferencesKey("queue_current_index")
        val KEY_QUEUE_POSITION_MS = longPreferencesKey("queue_position_ms")
        val KEY_QUEUE_SOURCE_PLAYLIST_ID = longPreferencesKey("queue_source_playlist_id")
        val KEY_SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val KEY_REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val KEY_REPLAY_GAIN_ENABLED = booleanPreferencesKey("replay_gain_enabled")
        val KEY_REPLAY_GAIN_MODE = stringPreferencesKey("replay_gain_mode")
        val KEY_PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val KEY_PLAYBACK_PITCH_SEMITONES = floatPreferencesKey("playback_pitch_semitones")
        val KEY_SKIP_SILENCE_ENABLED = booleanPreferencesKey("skip_silence_enabled")
        val KEY_VISUALIZER_ENABLED = booleanPreferencesKey("visualizer_enabled")
        val KEY_LIBRARY_SCOPE_MODE = stringPreferencesKey("library_scope_mode")
        val KEY_WHITELIST_FOLDERS = stringPreferencesKey("library_whitelist_folders")
        val KEY_BLACKLIST_FOLDERS = stringPreferencesKey("library_blacklist_folders")
        val KEY_DISABLED_DEFAULT_EXCLUSIONS = stringSetPreferencesKey("disabled_default_exclusions")
        val KEY_HAS_SEEN_SCOPE_EXPLANATION = booleanPreferencesKey("has_seen_scope_explanation")
        val KEY_LYRICS_PROVIDER_ORDER = stringPreferencesKey("lyrics_provider_order")
        val KEY_DISABLED_LYRICS_PROVIDERS = stringSetPreferencesKey("disabled_lyrics_providers")
        val KEY_HOME_SECTION_ORDER = stringPreferencesKey("home_section_order")
        val KEY_HOME_HIDDEN_SECTIONS = stringSetPreferencesKey("home_hidden_sections")
        val KEY_TRACKS_SORT_OPTION = stringPreferencesKey("sort_tracks_option")
        val KEY_TRACKS_SORT_ASC = booleanPreferencesKey("sort_tracks_asc")
        val KEY_ALBUMS_SORT_OPTION = stringPreferencesKey("sort_albums_option")
        val KEY_ALBUMS_SORT_ASC = booleanPreferencesKey("sort_albums_asc")
        val KEY_ALBUM_DETAIL_SORT_OPTION = stringPreferencesKey("sort_album_detail_option")
        val KEY_ALBUM_DETAIL_SORT_ASC = booleanPreferencesKey("sort_album_detail_asc")
        val KEY_FOLDER_DETAIL_SORT_OPTION = stringPreferencesKey("sort_folder_detail_option")
        val KEY_FOLDER_DETAIL_SORT_ASC = booleanPreferencesKey("sort_folder_detail_asc")
        val KEY_PLAYLIST_DETAIL_SORT_OPTION = stringPreferencesKey("sort_playlist_detail_option")
        val KEY_PLAYLIST_DETAIL_SORT_ASC = booleanPreferencesKey("sort_playlist_detail_asc")
        val DEFAULT_LYRICS_PROVIDER_ORDER = listOf(
            "embedded",
            "sidecar",
            "lrclib",
            "netease",
            "lyrics_ovh",
        )
    }
}
