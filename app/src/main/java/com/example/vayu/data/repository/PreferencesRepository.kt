package com.example.vayu.data.repository

import com.example.vayu.core.model.AlbumSortSpec
import com.example.vayu.core.model.FolderScopeRule
import com.example.vayu.core.model.LibraryFilterBannerState
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.TrackSortSpec
import com.example.vayu.data.preferences.AppPreferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

interface PreferencesRepository {
    val themeMode: Flow<ThemeMode>
    val hasSeenWelcome: Flow<Boolean>
    val hasPromptedNotificationPermission: Flow<Boolean>
    val replayGainEnabled: Flow<Boolean>
    val replayGainMode: Flow<ReplayGainMode>
    val libraryScopeConfig: Flow<LibraryScopeConfig>
    val hasSeenScopeExplanation: Flow<Boolean>
    val libraryBannerState: Flow<LibraryFilterBannerState>
    val lyricsProviderOrder: Flow<List<String>>
    val disabledLyricsProviders: Flow<Set<String>>
    val albumsSortSpec: Flow<AlbumSortSpec>
    fun observeTrackSortSpec(screen: SortScreen): Flow<TrackSortSpec>
    suspend fun setTrackSortSpec(screen: SortScreen, spec: TrackSortSpec)
    suspend fun setAlbumsSortSpec(spec: AlbumSortSpec)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setHasSeenWelcome(seen: Boolean)
    suspend fun setHasPromptedNotificationPermission(prompted: Boolean)
    suspend fun setReplayGainEnabled(enabled: Boolean)
    suspend fun setReplayGainMode(mode: ReplayGainMode)
    suspend fun getLibraryScopeConfig(): LibraryScopeConfig
    suspend fun setLibraryScopeMode(mode: LibraryScopeMode)
    suspend fun setWhitelistFolders(rules: List<FolderScopeRule>)
    suspend fun setBlacklistFolders(rules: List<FolderScopeRule>)
    suspend fun setDisabledDefaultExclusions(disabled: Set<String>)
    suspend fun resetLibraryScopeDefaults()
    suspend fun setHasSeenScopeExplanation(seen: Boolean)
    suspend fun setLyricsProviderOrder(order: List<String>)
    suspend fun setLyricsProviderEnabled(providerId: String, enabled: Boolean)
}

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val dataStore: AppPreferencesDataStore,
) : PreferencesRepository {
    override val themeMode: Flow<ThemeMode> = dataStore.themeMode
    override val hasSeenWelcome: Flow<Boolean> = dataStore.hasSeenWelcome
    override val hasPromptedNotificationPermission: Flow<Boolean> = dataStore.hasPromptedNotificationPermission
    override val replayGainEnabled: Flow<Boolean> = dataStore.replayGainEnabled
    override val replayGainMode: Flow<ReplayGainMode> = dataStore.replayGainMode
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
}
