package com.example.vayu.playback

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.example.vayu.data.local.db.VayuDatabase
import com.example.vayu.data.preferences.AppPreferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListeningHistoryTrackerTest {

    @Test
    fun isCountedPlay_checksStandardShortAndUnknownDurationBoundaries() {
        // Standard track (>= 60s): 30,000 ms threshold
        assertFalse(ListeningHistoryPolicy.isCountedPlay(listenedMs = 29_999L, durationMs = 180_000L))
        assertTrue(ListeningHistoryPolicy.isCountedPlay(listenedMs = 30_000L, durationMs = 180_000L))
        assertFalse(ListeningHistoryPolicy.isCountedPlay(listenedMs = 29_999L, durationMs = 60_000L))
        assertTrue(ListeningHistoryPolicy.isCountedPlay(listenedMs = 30_000L, durationMs = 60_000L))

        // Short track (< 60s): half duration threshold
        assertFalse(ListeningHistoryPolicy.isCountedPlay(listenedMs = 19_999L, durationMs = 40_000L))
        assertTrue(ListeningHistoryPolicy.isCountedPlay(listenedMs = 20_000L, durationMs = 40_000L))
        assertFalse(ListeningHistoryPolicy.isCountedPlay(listenedMs = 29_998L, durationMs = 59_999L))
        assertTrue(ListeningHistoryPolicy.isCountedPlay(listenedMs = 29_999L, durationMs = 59_999L))

        // Unknown duration (0 or negative): 30,000 ms threshold
        assertFalse(ListeningHistoryPolicy.isCountedPlay(listenedMs = 29_999L, durationMs = 0L))
        assertTrue(ListeningHistoryPolicy.isCountedPlay(listenedMs = 30_000L, durationMs = 0L))
        assertFalse(ListeningHistoryPolicy.isCountedPlay(listenedMs = 29_999L, durationMs = -1L))
        assertTrue(ListeningHistoryPolicy.isCountedPlay(listenedMs = 30_000L, durationMs = -1L))
    }

    @Test
    fun classifyEnd_checksNaturalAnd9999Vs10000Boundaries() {
        assertEquals(SessionEndReason.FINISHED, ListeningHistoryPolicy.classifyEnd(naturalEnd = true, listenedMs = 0L))
        assertEquals(SessionEndReason.FINISHED, ListeningHistoryPolicy.classifyEnd(naturalEnd = true, listenedMs = 5_000L))
        assertEquals(SessionEndReason.SKIPPED, ListeningHistoryPolicy.classifyEnd(naturalEnd = false, listenedMs = 9_999L))
        assertEquals(SessionEndReason.STOPPED, ListeningHistoryPolicy.classifyEnd(naturalEnd = false, listenedMs = 10_000L))
    }

    @Test
    fun tracker_excludesPausedTimeFromListenedMs() {
        val harness = TrackerHarness()
        val track = sampleTrack(id = 1L, durationMs = 120_000L)

        harness.tracker.onItemTransition(track, naturalEnd = false, isPlaying = true)
        harness.advance(12_000L)
        harness.tracker.onIsPlayingChanged(false)

        // Paused for 60s -> must NOT add to listenedMs
        harness.advance(60_000L)

        harness.tracker.onIsPlayingChanged(true)
        harness.advance(18_000L)
        harness.tracker.onEndedNaturally()

        assertEquals(1, harness.sink.rows.size)
        val row = harness.sink.rows.values.single()
        assertEquals(30_000L, row.listenedMs)
        assertEquals(SessionEndReason.FINISHED, row.endReason)
        assertTrue(row.counted)
        harness.close()
    }

    @Test
    fun tracker_finishedNaturallySetsFinishedAndCounted() {
        val harness = TrackerHarness()
        val track = sampleTrack(id = 2L, durationMs = 40_000L)

        harness.tracker.onItemTransition(track, naturalEnd = false, isPlaying = true)
        harness.advance(25_000L)
        harness.tracker.onEndedNaturally()

        val row = harness.sink.rows.values.single()
        assertEquals(25_000L, row.listenedMs)
        assertEquals(SessionEndReason.FINISHED, row.endReason)
        assertTrue(row.counted)
        assertEquals(330, row.utcOffsetMinutes)
        harness.close()
    }

    @Test
    fun tracker_distinguishesSkippedAt9900MsFromStoppedAt10000Ms() {
        val harness = TrackerHarness()
        val track1 = sampleTrack(id = 10L, durationMs = 180_000L)
        val track2 = sampleTrack(id = 11L, durationMs = 180_000L)

        harness.tracker.onItemTransition(track1, naturalEnd = false, isPlaying = true)
        harness.advance(9_900L)
        harness.tracker.onItemTransition(track2, naturalEnd = false, isPlaying = true)
        harness.advance(10_000L)
        harness.tracker.onStoppedOrDestroyed()

        assertEquals(2, harness.sink.rows.size)
        val rows = harness.sink.rows.values.toList()
        assertEquals(SessionEndReason.SKIPPED, rows[0].endReason)
        assertEquals(9_900L, rows[0].listenedMs)
        assertFalse(rows[0].counted)

        assertEquals(SessionEndReason.STOPPED, rows[1].endReason)
        assertEquals(10_000L, rows[1].listenedMs)
        assertFalse(rows[1].counted)
        harness.close()
    }

    @Test
    fun tracker_repeatLoopCreatesSeparateSession() {
        val harness = TrackerHarness()
        val track = sampleTrack(id = 3L, durationMs = 35_000L)

        harness.tracker.onItemTransition(track, naturalEnd = false, isPlaying = true)
        harness.advance(35_000L)
        // Repeat-one transition: previous ended naturally, same track starts anew
        harness.tracker.onItemTransition(track, naturalEnd = true, isPlaying = true)
        harness.advance(20_000L)
        harness.tracker.onEndedNaturally()

        assertEquals(2, harness.sink.rows.size)
        val rows = harness.sink.rows.values.toList()
        assertEquals(35_000L, rows[0].listenedMs)
        assertEquals(SessionEndReason.FINISHED, rows[0].endReason)
        assertTrue(rows[0].counted)

        assertEquals(20_000L, rows[1].listenedMs)
        assertEquals(SessionEndReason.FINISHED, rows[1].endReason)
        assertTrue(rows[1].counted)
        harness.close()
    }

    @Test
    fun tracker_discardsSessionsUnder1000Ms() {
        val harness = TrackerHarness()
        val track1 = sampleTrack(id = 4L, durationMs = 180_000L)
        val track2 = sampleTrack(id = 5L, durationMs = 180_000L)

        harness.tracker.onItemTransition(track1, naturalEnd = false, isPlaying = true)
        harness.advance(999L)
        harness.tracker.onItemTransition(track2, naturalEnd = false, isPlaying = true)
        assertTrue(harness.sink.rows.isEmpty())

        harness.advance(1_000L)
        harness.tracker.onStoppedOrDestroyed()
        assertEquals(1, harness.sink.rows.size)
        assertEquals(1_000L, harness.sink.rows.values.single().listenedMs)
        harness.close()
    }

    @Test
    fun tracker_pauseCheckpointThenResumeThenFinishUpdatesSingleRow() {
        val harness = TrackerHarness()
        val track = sampleTrack(id = 6L, durationMs = 120_000L)

        harness.tracker.onItemTransition(track, naturalEnd = false, isPlaying = true)
        harness.advance(12_000L)
        harness.tracker.onIsPlayingChanged(false)

        assertEquals(1, harness.sink.rows.size)
        val checkpointRow = harness.sink.rows.values.single()
        assertEquals(SessionEndReason.STOPPED, checkpointRow.endReason)
        assertFalse(checkpointRow.counted)
        assertEquals(12_000L, checkpointRow.listenedMs)

        harness.advance(30_000L)
        harness.tracker.onIsPlayingChanged(true)
        harness.advance(20_000L)
        harness.tracker.onEndedNaturally()

        assertEquals(1, harness.sink.rows.size)
        val finalRow = harness.sink.rows.values.single()
        assertEquals(checkpointRow.id, finalRow.id)
        assertEquals(32_000L, finalRow.listenedMs)
        assertEquals(SessionEndReason.FINISHED, finalRow.endReason)
        assertTrue(finalRow.counted)
        assertEquals(2, harness.sink.upsertCallCount)
        harness.close()
    }

    @Test
    fun tracker_settingOffRecordsNothing() {
        val harness = TrackerHarness(initialRecordingEnabled = false)
        val track = sampleTrack(id = 7L, durationMs = 120_000L)

        harness.tracker.onItemTransition(track, naturalEnd = false, isPlaying = true)
        harness.advance(45_000L)
        harness.tracker.onIsPlayingChanged(false)
        harness.tracker.onEndedNaturally()

        assertTrue(harness.sink.rows.isEmpty())
        harness.close()
    }

    @Test
    fun tracker_settingToggledMidSongDropsOrStartsFresh() {
        val harness = TrackerHarness(initialRecordingEnabled = true)
        val track = sampleTrack(id = 8L, durationMs = 120_000L)

        // Playing 15s, then turned OFF -> active session dropped without writing
        harness.tracker.onItemTransition(track, naturalEnd = false, isPlaying = true)
        harness.advance(15_000L)
        harness.tracker.onRecordingEnabledChanged(enabled = false, currentTrack = track, isPlaying = true)
        harness.advance(25_000L)
        harness.tracker.onIsPlayingChanged(false)
        assertTrue(harness.sink.rows.isEmpty())

        // Resume playing while still OFF -> nothing recorded
        harness.tracker.onIsPlayingChanged(true)
        harness.advance(10_000L)

        // Toggle ON mid-song while playing -> fresh session starts from this moment
        harness.tracker.onRecordingEnabledChanged(enabled = true, currentTrack = track, isPlaying = true)
        harness.advance(31_000L)
        harness.tracker.onEndedNaturally()

        assertEquals(1, harness.sink.rows.size)
        val row = harness.sink.rows.values.single()
        assertEquals(31_000L, row.listenedMs)
        assertEquals(SessionEndReason.FINISHED, row.endReason)
        assertTrue(row.counted)
        harness.close()
    }

    @Test
    fun tracker_appliesPlaybackSpeedMultiplierAcrossChanges() {
        val harness = TrackerHarness()
        val track = sampleTrack(id = 9L, durationMs = 120_000L)

        harness.tracker.onItemTransition(track, naturalEnd = false, isPlaying = true)
        harness.advance(10_000L) // 10s @ 1.0x = 10,000 ms
        harness.tracker.onPlaybackSpeedChanged(1.5f)
        harness.advance(10_000L) // 10s @ 1.5x = 15,000 ms
        harness.tracker.onPlaybackSpeedChanged(2.0f)
        harness.advance(5_000L) // 5s @ 2.0x = 10,000 ms
        harness.tracker.onEndedNaturally()

        val row = harness.sink.rows.values.single()
        assertEquals(35_000L, row.listenedMs)
        assertTrue(row.counted)
        harness.close()
    }

    @Test
    fun tracker_clearDiscardsActiveSessionSoNothingReappears() {
        val harness = TrackerHarness()
        val track = sampleTrack(id = 12L, durationMs = 120_000L)

        // Play 15s and pause (checkpoint row created)
        harness.tracker.onItemTransition(track, naturalEnd = false, isPlaying = true)
        harness.advance(15_000L)
        harness.tracker.onIsPlayingChanged(false)
        assertEquals(1, harness.sink.rows.size)

        // Clear history while active session exists
        harness.tracker.onHistoryCleared()
        assertTrue(harness.sink.rows.isEmpty())

        // Song ends later -> cleared session must NOT reappear
        harness.tracker.onEndedNaturally()
        assertTrue(harness.sink.rows.isEmpty())
        harness.close()
    }

    @Test
    fun migration6To7_metadataMatchesDatabaseVersion() {
        assertEquals(6, VayuDatabase.MIGRATION_6_7.startVersion)
        assertEquals(7, VayuDatabase.MIGRATION_6_7.endVersion)
    }

    @Test
    fun recordListeningHistoryPreference_defaultsTrueAndRoundTrips() = runBlocking {
        val mutex = Mutex()
        val state = MutableStateFlow(emptyPreferences())
        val dataStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = state
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
                mutex.withLock {
                    val updated = transform(state.value)
                    state.value = updated
                    updated
                }
        }
        val prefs = AppPreferencesDataStore(dataStore)
        assertTrue(prefs.recordListeningHistory.first())

        prefs.setRecordListeningHistory(false)
        assertFalse(prefs.recordListeningHistory.first())

        prefs.setRecordListeningHistory(true)
        assertTrue(prefs.recordListeningHistory.first())
    }

    private fun sampleTrack(id: Long, durationMs: Long) = ListeningTrackSnapshot(
        trackId = id,
        title = "Track $id",
        artist = "Artist $id",
        album = "Album $id",
        genre = "Jazz",
        durationMs = durationMs,
    )

    private class TrackerHarness(
        initialRecordingEnabled: Boolean = true,
    ) {
        var elapsedMs = 1_000L
        var epochMs = 1_700_000_000_000L
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val sink = FakeListeningHistorySink()
        val clock = object : ListeningHistoryClock {
            override fun elapsedRealtimeMs(): Long = elapsedMs
            override fun currentTimeMillis(): Long = epochMs
            override fun utcOffsetMinutes(epochMs: Long): Int = 330
        }
        val tracker = ListeningHistoryTracker(
            clock = clock,
            sink = sink,
            scope = scope,
            initialRecordingEnabled = initialRecordingEnabled,
        )

        fun advance(ms: Long) {
            elapsedMs += ms
            epochMs += ms
        }

        fun close() {
            scope.cancel()
        }
    }

    private class FakeListeningHistorySink : ListeningHistorySink {
        private var nextId = 1L
        val rows = linkedMapOf<Long, ListeningSessionRecord>()
        var upsertCallCount = 0

        override suspend fun upsertSession(record: ListeningSessionRecord): Long {
            upsertCallCount++
            val resolvedId = if (record.id > 0L) record.id else nextId++
            rows[resolvedId] = record.copy(id = resolvedId)
            return resolvedId
        }

        override suspend fun deleteAll() {
            rows.clear()
        }
    }
}
