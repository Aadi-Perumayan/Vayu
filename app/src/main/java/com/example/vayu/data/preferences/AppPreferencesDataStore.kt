package com.example.vayu.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.vayu.core.model.FolderScopeRule
import com.example.vayu.core.model.FolderScopeRuleCodec
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.RepeatMode
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.ThemeMode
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

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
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

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_HAS_SEEN_WELCOME = booleanPreferencesKey("has_seen_welcome")
        val KEY_HAS_PROMPTED_NOTIFICATIONS = booleanPreferencesKey("has_prompted_notifications")
        val KEY_QUEUE_INDEX = intPreferencesKey("queue_current_index")
        val KEY_QUEUE_POSITION_MS = longPreferencesKey("queue_position_ms")
        val KEY_SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val KEY_REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val KEY_REPLAY_GAIN_ENABLED = booleanPreferencesKey("replay_gain_enabled")
        val KEY_REPLAY_GAIN_MODE = stringPreferencesKey("replay_gain_mode")
        val KEY_LIBRARY_SCOPE_MODE = stringPreferencesKey("library_scope_mode")
        val KEY_WHITELIST_FOLDERS = stringPreferencesKey("library_whitelist_folders")
        val KEY_BLACKLIST_FOLDERS = stringPreferencesKey("library_blacklist_folders")
        val KEY_DISABLED_DEFAULT_EXCLUSIONS = stringSetPreferencesKey("disabled_default_exclusions")
        val KEY_HAS_SEEN_SCOPE_EXPLANATION = booleanPreferencesKey("has_seen_scope_explanation")
        val KEY_LYRICS_PROVIDER_ORDER = stringPreferencesKey("lyrics_provider_order")
        val KEY_DISABLED_LYRICS_PROVIDERS = stringSetPreferencesKey("disabled_lyrics_providers")
        val DEFAULT_LYRICS_PROVIDER_ORDER = listOf(
            "embedded",
            "sidecar",
            "lrclib",
            "netease",
            "lyrics_ovh",
        )
    }
}
