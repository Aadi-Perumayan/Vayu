package com.example.vayu.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.vayu.core.model.HomeSectionId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutPersistenceTest {

    private class InMemoryPreferencesDataStore : DataStore<Preferences> {
        private val mutex = Mutex()
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            mutex.withLock {
                val updated = transform(state.value)
                state.value = updated
                updated
            }
    }

    @Test
    fun homeLayoutConfig_roundTripsOrderVisibilityAndResetWithResilientMerge() = runBlocking {
        val dataStore = InMemoryPreferencesDataStore()
        val prefs = AppPreferencesDataStore(dataStore)

        val initial = prefs.homeLayoutConfig.first()
        assertEquals(HomeSectionId.DEFAULT_ORDER, initial.order)
        assertTrue(initial.hiddenIds.isEmpty())

        val customOrder = listOf(
            "recently_added",
            "hero",
            "recently_played",
            "quick_actions",
            "on_repeat",
        )
        prefs.setHomeSectionOrder(customOrder)
        prefs.setHomeSectionHidden("on_repeat", true)
        prefs.setHomeSectionHidden("hero", true)

        val updated = prefs.homeLayoutConfig.first()
        assertEquals(customOrder, updated.order)
        assertEquals(setOf("on_repeat"), updated.hiddenIds)

        dataStore.edit { mutable ->
            mutable[stringPreferencesKey("home_section_order")] = "unknown_x,on_repeat,on_repeat,hero"
            mutable[stringSetPreferencesKey("home_hidden_sections")] = setOf("hero", "unknown_y", "quick_actions")
        }
        val merged = prefs.homeLayoutConfig.first()
        assertEquals(
            listOf("on_repeat", "hero", "quick_actions", "recently_added", "recently_played"),
            merged.order,
        )
        assertEquals(setOf("quick_actions"), merged.hiddenIds)

        prefs.resetHomeLayout()
        val reset = prefs.homeLayoutConfig.first()
        assertEquals(HomeSectionId.DEFAULT_ORDER, reset.order)
        assertTrue(reset.hiddenIds.isEmpty())
    }
}
