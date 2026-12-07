package com.example.vayu.data.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.vayu.core.model.EqualizerCustomPreset
import com.example.vayu.core.model.EqualizerPresetSelection
import com.example.vayu.core.model.EqualizerPresetType
import com.example.vayu.core.model.EqualizerSettingsState
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class Stage4SettingsPersistenceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createAppPrefs(name: String = "stage4_prefs.preferences_pb"): AppPreferencesDataStore {
        val file = File(tempFolder.root, name)
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { file })
        return AppPreferencesDataStore(dataStore)
    }

    @Test
    fun stage4Preferences_roundTripDefaultsAndUpdates() = runBlocking {
        val prefs = createAppPrefs()

        // Verify defaults
        assertEquals(ThemeMode.SYSTEM, prefs.themeMode.first())
        assertTrue(prefs.dynamicArtworkEnabled.first())
        assertTrue(prefs.resumePlaybackEnabled.first())
        assertFalse(prefs.replayGainEnabled.first())
        assertEquals(ReplayGainMode.TRACK, prefs.replayGainMode.first())
        assertEquals(30, prefs.sleepTimerDefaultMinutes.first())
        assertFalse(prefs.sleepTimerDefaultEndOfTrack.first())
        assertTrue(prefs.sleepTimerFadeEnabled.first())
        assertEquals(30, prefs.sleepTimerFadeDurationSec.first())
        assertFalse(prefs.equalizerSettings.first().enabled)
        assertEquals(NowPlayingBackground.COVER_FILL, prefs.nowPlayingBackground.first())
        assertFalse(prefs.monthlyStatsEnabled.first())

        // Update theme, playback, and timer defaults
        prefs.setThemeMode(ThemeMode.DARK)
        prefs.setDynamicArtworkEnabled(false)
        prefs.setResumePlaybackEnabled(false)
        prefs.setReplayGainEnabled(true)
        prefs.setReplayGainMode(ReplayGainMode.ALBUM)
        prefs.setSleepTimerDefaultMinutes(45)
        prefs.setSleepTimerDefaultEndOfTrack(true)
        prefs.setSleepTimerFadeEnabled(false)
        prefs.setSleepTimerFadeDurationSec(200) // clamped to 120
        prefs.setMonthlyStatsEnabled(true)

        assertEquals(ThemeMode.DARK, prefs.themeMode.first())
        assertFalse(prefs.dynamicArtworkEnabled.first())
        assertFalse(prefs.resumePlaybackEnabled.first())
        assertFalse(prefs.isResumePlaybackEnabled())
        assertTrue(prefs.replayGainEnabled.first())
        assertEquals(ReplayGainMode.ALBUM, prefs.replayGainMode.first())
        assertEquals(45, prefs.sleepTimerDefaultMinutes.first())
        assertTrue(prefs.sleepTimerDefaultEndOfTrack.first())
        assertFalse(prefs.sleepTimerFadeEnabled.first())
        assertEquals(120, prefs.sleepTimerFadeDurationSec.first())
        assertTrue(prefs.monthlyStatsEnabled.first())

        prefs.setSleepTimerFadeDurationSec(1) // clamped to 5
        assertEquals(5, prefs.sleepTimerFadeDurationSec.first())
    }

    @Test
    fun nowPlayingBackground_roundTripsAndFallsBackToCoverFillWhenMissingOrUnknown() = runBlocking {
        val file = File(tempFolder.root, "np_bg_prefs.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { file })
        val prefs = AppPreferencesDataStore(dataStore)

        assertEquals(NowPlayingBackground.COVER_FILL, prefs.nowPlayingBackground.first())

        prefs.setNowPlayingBackground(NowPlayingBackground.GRADIENT_MESH)
        assertEquals(NowPlayingBackground.GRADIENT_MESH, prefs.nowPlayingBackground.first())

        prefs.setNowPlayingBackground(NowPlayingBackground.PLAIN_BLACK)
        assertEquals(NowPlayingBackground.PLAIN_BLACK, prefs.nowPlayingBackground.first())

        dataStore.edit { mutable ->
            mutable[stringPreferencesKey("now_playing_background")] = "SOMETHING_UNKNOWN"
        }
        assertEquals(NowPlayingBackground.COVER_FILL, prefs.nowPlayingBackground.first())
    }

    @Test
    fun equalizerState_roundTripsBandsSelectionAndCustomPresets() = runBlocking {
        val prefs = createAppPrefs("eq_prefs.preferences_pb")
        val customPreset = EqualizerCustomPreset(
            id = "preset-1",
            name = "Acoustic",
            bandLevelsMb = listOf(100, 250, 0, 300, 150),
            bassBoostStrength = 350,
            virtualizerStrength = 180,
        )
        val target = EqualizerSettingsState(
            enabled = true,
            bandLevelsMb = listOf(100, 250, 0, 300, 150),
            presetSelection = EqualizerPresetSelection(
                type = EqualizerPresetType.SAVED_CUSTOM,
                savedCustomId = "preset-1",
            ),
            customPresets = listOf(customPreset),
            bassBoostStrength = 350,
            virtualizerStrength = 180,
        )

        prefs.setEqualizerState(target)
        val restored = prefs.equalizerSettings.first()
        assertEquals(target, restored)

        // Switching to built-in preset preserves custom presets list
        prefs.setEqualizerBandsAndPreset(
            bandLevelsMb = listOf(400, 200, 0, 100, 300),
            selection = EqualizerPresetSelection(
                type = EqualizerPresetType.BUILT_IN,
                builtInIndex = 2,
            ),
        )
        val afterBuiltIn = prefs.equalizerSettings.first()
        assertTrue(afterBuiltIn.enabled)
        assertEquals(EqualizerPresetType.BUILT_IN, afterBuiltIn.presetSelection.type)
        assertEquals(2, afterBuiltIn.presetSelection.builtInIndex)
        assertEquals(listOf(400, 200, 0, 100, 300), afterBuiltIn.bandLevelsMb)
        assertEquals(1, afterBuiltIn.customPresets.size)
        assertEquals("Acoustic", afterBuiltIn.customPresets.first().name)
    }
}
