package com.example.vayu.playback

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.media3.common.Player
import com.example.vayu.core.model.RepeatMode
import com.example.vayu.data.preferences.AppPreferencesDataStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class RepeatModeAndPersistenceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun repeatMode_mapsToAndFromMedia3Constants() {
        assertEquals(Player.REPEAT_MODE_OFF, RepeatMode.OFF.toMedia3RepeatMode())
        assertEquals(Player.REPEAT_MODE_ALL, RepeatMode.ALL.toMedia3RepeatMode())
        assertEquals(Player.REPEAT_MODE_ONE, RepeatMode.ONE.toMedia3RepeatMode())

        assertEquals(RepeatMode.OFF, Player.REPEAT_MODE_OFF.toDomainRepeatMode())
        assertEquals(RepeatMode.ALL, Player.REPEAT_MODE_ALL.toDomainRepeatMode())
        assertEquals(RepeatMode.ONE, Player.REPEAT_MODE_ONE.toDomainRepeatMode())
        assertEquals(RepeatMode.OFF, 999.toDomainRepeatMode())

        RepeatMode.entries.forEach { mode ->
            assertEquals(mode, mode.toMedia3RepeatMode().toDomainRepeatMode())
        }
    }

    @Test
    fun persistedPlaybackState_roundTripsRepeatAndShuffle() = runBlocking {
        val prefsFile = File(tempFolder.root, "vayu_test.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { prefsFile })
        val appPrefs = AppPreferencesDataStore(dataStore)

        val initial = appPrefs.getPersistedPlaybackState()
        assertEquals(RepeatMode.OFF, initial.repeatMode)
        assertFalse(initial.shuffleEnabled)

        appPrefs.savePlaybackState(
            currentIndex = 3,
            positionMs = 42_500L,
            shuffleEnabled = true,
            repeatMode = RepeatMode.ALL,
        )
        val restoredAll = appPrefs.getPersistedPlaybackState()
        assertEquals(3, restoredAll.currentIndex)
        assertEquals(42_500L, restoredAll.positionMs)
        assertTrue(restoredAll.shuffleEnabled)
        assertEquals(RepeatMode.ALL, restoredAll.repeatMode)

        appPrefs.savePlaybackState(
            currentIndex = 0,
            positionMs = 0L,
            shuffleEnabled = false,
            repeatMode = RepeatMode.ONE,
        )
        val restoredOne = appPrefs.getPersistedPlaybackState()
        assertEquals(0, restoredOne.currentIndex)
        assertEquals(0L, restoredOne.positionMs)
        assertFalse(restoredOne.shuffleEnabled)
        assertEquals(RepeatMode.ONE, restoredOne.repeatMode)
    }
}
