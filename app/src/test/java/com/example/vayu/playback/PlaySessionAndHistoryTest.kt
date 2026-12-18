package com.example.vayu.playback

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.example.vayu.data.local.db.PlaybackHistoryDao
import com.example.vayu.data.local.db.PlaybackHistoryEntity
import com.example.vayu.data.local.db.PlaybackHistoryRow
import com.example.vayu.data.local.db.QueueDao
import com.example.vayu.data.local.db.QueueItemEntity
import com.example.vayu.data.local.db.RecentPlayDao
import com.example.vayu.data.local.db.RecentPlayEntity
import com.example.vayu.data.local.db.SavedPositionDao
import com.example.vayu.data.local.db.SavedPositionEntity
import com.example.vayu.data.local.db.TrackEntity
import com.example.vayu.data.local.db.VayuDatabase
import com.example.vayu.data.preferences.AppPreferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaySessionAndHistoryTest {

    @Test
    fun playThresholdPolicy_uses30sOrHalfDurationWhicheverIsShorter() {
        assertEquals(30_000L, PlayThresholdPolicy.thresholdMsForDuration(240_000L))
        assertEquals(30_000L, PlayThresholdPolicy.thresholdMsForDuration(60_000L))
        assertEquals(20_000L, PlayThresholdPolicy.thresholdMsForDuration(40_000L))
        assertEquals(5_000L, PlayThresholdPolicy.thresholdMsForDuration(10_000L))
        assertEquals(30_000L, PlayThresholdPolicy.thresholdMsForDuration(0L))
    }

    @Test
    fun playSessionTracker_accumulatesAcrossPauseResumeAndRecordsOnce() {
        var nowMs = 1_000L
        val tracker = PlaySessionTracker { nowMs }

        // 40s track -> threshold is 20s
        tracker.onTrackChanged(
            mediaStoreId = 42L,
            sessionKey = "42",
            durationMs = 40_000L,
            isPlaying = true,
        )
        assertEquals(20_000L, tracker.remainingDelayMs())

        // Play for 12s, then pause
        nowMs += 12_000L
        assertNull(tracker.onIsPlayingChanged(false))

        // Paused for 60s (should NOT count toward play time)
        nowMs += 60_000L
        assertNull(tracker.remainingDelayMs())

        // Resume; 8s should remain
        tracker.onIsPlayingChanged(true)
        assertEquals(8_000L, tracker.remainingDelayMs())

        // Advance 8s and fire timer -> qualifies once
        nowMs += 8_000L
        assertEquals(42L, tracker.onTimerFired())

        // Subsequent pause or timer fire in same session does NOT double-record
        nowMs += 10_000L
        assertNull(tracker.onTimerFired())
        assertNull(tracker.onIsPlayingChanged(false))
    }

    @Test
    fun playSessionTracker_skipBeforeThresholdDoesNotRecord_andRepeatResetsSession() {
        var nowMs = 0L
        val tracker = PlaySessionTracker { nowMs }

        tracker.onTrackChanged(1L, "1", durationMs = 120_000L, isPlaying = true)
        nowMs += 10_000L
        // Switch track before 30s -> should not record
        assertNull(tracker.onIsPlayingChanged(false))
        tracker.onTrackChanged(2L, "2", durationMs = 20_000L, isPlaying = true)
        assertEquals(10_000L, tracker.remainingDelayMs())

        // Play 10s (50% of 20s) -> records track 2
        nowMs += 10_000L
        assertEquals(2L, tracker.onTimerFired())

        // Repeat restart resets threshold for a second play count
        tracker.onRepeatRestart(durationMs = 20_000L, isPlaying = true)
        assertEquals(10_000L, tracker.remainingDelayMs())
        nowMs += 10_000L
        assertEquals(2L, tracker.onTimerFired())
    }

    @Test
    fun persistenceManager_recordsPlayCountsAndTrimsHistoryTo500Entries() = runBlocking {
        val fakeRecentDao = FakeRecentPlayDao()
        val fakeHistoryDao = FakePlaybackHistoryDao()
        val fakePrefs = AppPreferencesDataStore(InMemoryDataStore())
        val manager = PlaybackPersistenceManager(
            queueDao = FakeQueueDao(),
            recentPlayDao = fakeRecentDao,
            playbackHistoryDao = fakeHistoryDao,
            savedPositionDao = FakeSavedPositionDao(),
            preferencesDataStore = fakePrefs,
        )

        // Record 505 plays (first track played twice, others once)
        for (i in 1..505) {
            val trackId = if (i == 2) 1L else i.toLong()
            manager.recordQualifiedPlay(trackId)
        }

        assertEquals(500, fakeHistoryDao.countSync())
        assertEquals(2, fakeRecentDao.stats[1L]?.playCount)
        assertEquals(1, fakeRecentDao.stats[505L]?.playCount)
        // Oldest 5 entries (ids 1..5) should have been trimmed, newest 500 kept
        val keptIds = fakeHistoryDao.getAllSync().map { it.id }
        assertTrue(505L in keptIds)
        assertTrue(6L in keptIds)
        assertTrue(1L !in keptIds)
        assertTrue(5L !in keptIds)
    }

    @Test
    fun migrationMetadata_matchesVersion6() {
        assertEquals(500, PlaybackHistoryDao.MAX_HISTORY_ENTRIES)
        assertEquals(5, VayuDatabase.MIGRATION_5_6.startVersion)
        assertEquals(6, VayuDatabase.MIGRATION_5_6.endVersion)
    }

    @Test
    fun migrationMetadata_matchesVersion10() {
        assertEquals(9, VayuDatabase.MIGRATION_9_10.startVersion)
        assertEquals(10, VayuDatabase.MIGRATION_9_10.endVersion)
    }

    private class FakeQueueDao : QueueDao {
        override fun observeQueueCount(): Flow<Int> = flowOf(0)
        override suspend fun getQueueItems(): List<QueueItemEntity> = emptyList()
        override suspend fun insertAll(items: List<QueueItemEntity>): List<Long> = emptyList()
        override suspend fun deleteByMediaStoreIds(mediaStoreIds: List<Long>) = Unit
        override suspend fun clearAll() = Unit
    }

    private class FakeRecentPlayDao : RecentPlayDao {
        val stats = linkedMapOf<Long, RecentPlayEntity>()
        override suspend fun upsert(entry: RecentPlayEntity) {
            stats[entry.mediaStoreId] = entry
        }

        override suspend fun recordQualifiedPlay(mediaStoreId: Long, playedAtMs: Long) {
            val prev = stats[mediaStoreId]
            stats[mediaStoreId] = RecentPlayEntity(
                mediaStoreId = mediaStoreId,
                playedAtMs = playedAtMs,
                playCount = (prev?.playCount ?: 0) + 1,
            )
        }

        override fun observeAllPlayStats(): Flow<List<RecentPlayEntity>> = flowOf(stats.values.toList())
        override fun observeRecentTracks(limit: Int): Flow<List<TrackEntity>> = flowOf(emptyList())
        override suspend fun deleteByIds(ids: List<Long>) {
            ids.forEach { stats.remove(it) }
        }

        override suspend fun clearAll() {
            stats.clear()
        }
    }

    private class FakePlaybackHistoryDao : PlaybackHistoryDao {
        private var nextId = 1L
        private val entries = mutableListOf<PlaybackHistoryEntity>()

        override suspend fun insertEntry(entry: PlaybackHistoryEntity): Long {
            val id = nextId++
            entries += entry.copy(id = id)
            return id
        }

        override suspend fun trimToLimit(maxEntries: Int) {
            val keepIds = entries
                .sortedWith(compareByDescending<PlaybackHistoryEntity> { it.playedAtMs }.thenByDescending { it.id })
                .take(maxEntries)
                .map { it.id }
                .toSet()
            entries.removeAll { it.id !in keepIds }
        }

        override fun observeHistory(limit: Int): Flow<List<PlaybackHistoryRow>> = flowOf(emptyList())
        override suspend fun countSync(): Int = entries.size
        override suspend fun getAllSync(): List<PlaybackHistoryEntity> =
            entries.sortedWith(compareByDescending<PlaybackHistoryEntity> { it.playedAtMs }.thenByDescending { it.id })

        override suspend fun deleteByIds(ids: List<Long>) {
            val set = ids.toSet()
            entries.removeAll { it.mediaStoreId in set }
        }

        override suspend fun clearAll() {
            entries.clear()
        }
    }

    private class FakeSavedPositionDao : SavedPositionDao {
        private val map = linkedMapOf<Long, SavedPositionEntity>()
        override suspend fun getByTrackId(trackId: Long): SavedPositionEntity? = map[trackId]
        override suspend fun getAllSync(): List<SavedPositionEntity> = map.values.sortedByDescending { it.savedAt }
        override suspend fun upsert(entity: SavedPositionEntity) { map[entity.trackId] = entity }
        override suspend fun insertAll(entities: List<SavedPositionEntity>) { entities.forEach { map[it.trackId] = it } }
        override suspend fun deleteByTrackId(trackId: Long) { map.remove(trackId) }
        override suspend fun deleteByTrackIds(trackIds: List<Long>) { trackIds.forEach { map.remove(it) } }
        override suspend fun trimOldestBeyond(maxEntries: Int) {
            val keep = map.values.sortedByDescending { it.savedAt }.take(maxEntries).map { it.trackId }.toSet()
            map.keys.retainAll(keep)
        }
        override suspend fun deleteAll() { map.clear() }
    }

    private class InMemoryDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            val next = transform(state.value)
            state.value = next
            return next
        }
    }
}
