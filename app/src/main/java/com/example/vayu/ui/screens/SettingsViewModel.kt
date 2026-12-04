package com.example.vayu.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.DefaultExclusionItem
import com.example.vayu.core.model.FolderScopeRule
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LibraryScopeFilter
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.SyncState
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.data.mediastore.NonMusicAudioFilter
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.lyrics.model.LyricsProviderInfo
import com.example.vayu.lyrics.repository.LyricsRepository
import com.example.vayu.lyrics.session.LyricsSessionCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val replayGainEnabled: Boolean = false,
    val replayGainMode: ReplayGainMode = ReplayGainMode.TRACK,
    val trackCount: Int = 0,
    val totalTrackCount: Int = 0,
    val syncState: SyncState = SyncState(),
    val scopeConfig: LibraryScopeConfig = LibraryScopeConfig(),
    val defaultExclusions: List<DefaultExclusionItem> = emptyList(),
    val hasSeenScopeExplanation: Boolean = true,
    val folderStats: Map<String, Int> = emptyMap(),
    val isLoadingFolders: Boolean = false,
    val lyricsProviders: List<LyricsProviderInfo> = emptyList(),
    val lyricsCacheStatusMessage: String? = null,
)

private data class BaseSettingsSnapshot(
    val themeMode: ThemeMode,
    val replayGainEnabled: Boolean,
    val replayGainMode: ReplayGainMode,
    val trackCount: Int,
    val totalTrackCount: Int,
)

private data class ScopeSettingsSnapshot(
    val syncState: SyncState,
    val scopeConfig: LibraryScopeConfig,
    val hasSeenScopeExplanation: Boolean,
    val folderStats: Map<String, Int>,
    val isLoadingFolders: Boolean,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val libraryRepository: LibraryRepository,
    private val lyricsRepository: LyricsRepository,
    private val lyricsSessionCoordinator: LyricsSessionCoordinator,
) : ViewModel() {

    private val folderStats = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val isLoadingFolders = MutableStateFlow(false)
    private val lyricsCacheStatusMessage = MutableStateFlow<String?>(null)

    private val baseFlow = combine(
        preferencesRepository.themeMode,
        preferencesRepository.replayGainEnabled,
        preferencesRepository.replayGainMode,
        libraryRepository.trackCount,
        libraryRepository.totalTrackCount,
    ) { themeMode, replayGainEnabled, replayGainMode, trackCount, totalTrackCount ->
        BaseSettingsSnapshot(
            themeMode = themeMode,
            replayGainEnabled = replayGainEnabled,
            replayGainMode = replayGainMode,
            trackCount = trackCount,
            totalTrackCount = totalTrackCount,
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

    private val lyricsFlow = combine(
        lyricsRepository.providerInfos,
        lyricsCacheStatusMessage,
    ) { providers, cacheMsg ->
        providers to cacheMsg
    }

    val uiState: StateFlow<SettingsUiState> = combine(baseFlow, scopeFlow, lyricsFlow) { base, scope, lyrics ->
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
            replayGainEnabled = base.replayGainEnabled,
            replayGainMode = base.replayGainMode,
            trackCount = base.trackCount,
            totalTrackCount = base.totalTrackCount,
            syncState = scope.syncState,
            scopeConfig = scope.scopeConfig,
            defaultExclusions = exclusions,
            hasSeenScopeExplanation = scope.hasSeenScopeExplanation,
            folderStats = scope.folderStats,
            isLoadingFolders = scope.isLoadingFolders,
            lyricsProviders = lyrics.first,
            lyricsCacheStatusMessage = lyrics.second,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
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

    fun clearLyricsCache() {
        viewModelScope.launch {
            val removed = lyricsRepository.clearCache()
            lyricsSessionCoordinator.onCacheCleared()
            lyricsCacheStatusMessage.value = if (removed > 0) {
                "Cleared $removed cached ${if (removed == 1) "entry" else "entries"}"
            } else {
                "Lyrics cache is empty"
            }
        }
    }
}
