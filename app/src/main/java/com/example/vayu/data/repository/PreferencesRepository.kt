package com.example.vayu.data.repository

import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.data.preferences.AppPreferencesDataStore
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface PreferencesRepository {
    val themeMode: Flow<ThemeMode>
    val hasSeenWelcome: Flow<Boolean>
    val hasPromptedNotificationPermission: Flow<Boolean>
    val replayGainEnabled: Flow<Boolean>
    val replayGainMode: Flow<ReplayGainMode>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setHasSeenWelcome(seen: Boolean)
    suspend fun setHasPromptedNotificationPermission(prompted: Boolean)
    suspend fun setReplayGainEnabled(enabled: Boolean)
    suspend fun setReplayGainMode(mode: ReplayGainMode)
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
}
