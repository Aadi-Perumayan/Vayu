package com.example.vayu.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.vayu.core.model.RepeatMode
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
class AppPreferencesDataStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    val themeMode: Flow<ThemeMode> = context.vayuDataStore.data.map { prefs ->
        val raw = prefs[KEY_THEME_MODE]
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    val hasSeenWelcome: Flow<Boolean> = context.vayuDataStore.data.map { prefs ->
        prefs[KEY_HAS_SEEN_WELCOME] ?: false
    }

    val hasPromptedNotificationPermission: Flow<Boolean> = context.vayuDataStore.data.map { prefs ->
        prefs[KEY_HAS_PROMPTED_NOTIFICATIONS] ?: false
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.vayuDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun setHasSeenWelcome(seen: Boolean) {
        context.vayuDataStore.edit { prefs ->
            prefs[KEY_HAS_SEEN_WELCOME] = seen
        }
    }

    suspend fun setHasPromptedNotificationPermission(prompted: Boolean) {
        context.vayuDataStore.edit { prefs ->
            prefs[KEY_HAS_PROMPTED_NOTIFICATIONS] = prompted
        }
    }

    suspend fun getPersistedPlaybackState(): PersistedPlaybackState {
        val prefs = context.vayuDataStore.data.first()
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
        context.vayuDataStore.edit { prefs ->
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
    }
}
