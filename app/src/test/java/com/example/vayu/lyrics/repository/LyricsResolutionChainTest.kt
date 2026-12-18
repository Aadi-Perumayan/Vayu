package com.example.vayu.lyrics.repository

import com.example.vayu.core.model.AlbumSortSpec
import com.example.vayu.core.model.BedsideBrightness
import com.example.vayu.core.model.BedsideClockFormat
import com.example.vayu.core.model.BedsideDefaults
import com.example.vayu.core.model.CoverGradientStrength
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.EqualizerCustomPreset
import com.example.vayu.core.model.EqualizerPresetSelection
import com.example.vayu.core.model.EqualizerSettingsState
import com.example.vayu.core.model.FolderScopeRule
import com.example.vayu.core.model.HomeLayoutConfig
import com.example.vayu.core.model.LibraryFilterBannerState
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.LyricsStyle
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.TrackSortOption
import com.example.vayu.core.model.TrackSortSpec
import com.example.vayu.data.local.db.LyricsCacheTextProjection
import com.example.vayu.data.local.db.LyricsContentEntity
import com.example.vayu.data.local.db.LyricsDao
import com.example.vayu.data.local.db.TrackLyricsEntity
import com.example.vayu.data.local.db.TrackLyricsJoined
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.lyrics.model.LyricsCandidate
import com.example.vayu.lyrics.model.LyricsPayload
import com.example.vayu.lyrics.model.LyricsQuery
import com.example.vayu.lyrics.model.MatchQuality
import com.example.vayu.lyrics.provider.LyricsProvider
import com.example.vayu.lyrics.provider.ProviderFetchResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsResolutionChainTest {

    private fun sampleQuery(id: Long = 101L) = LyricsQuery(
        mediaStoreId = id,
        contentUri = "content://media/external/audio/media/$id",
        title = "Get Lucky",
        artist = "Daft Punk",
        album = "Random Access Memories",
        durationMs = 369_000L,
        format = AudioFormat.FLAC,
        displayName = "Get Lucky.flac",
        relativePath = "Music/Daft Punk/",
    )

    @Test
    fun resolutionStopsAtFirstGoodResultInConfiguredOrder() = runBlocking {
        val dao = FakeLyricsDao()
        val prefs = FakePreferencesRepository(
            order = listOf("embedded", "sidecar", "lrclib", "netease", "lyrics_ovh"),
        )
        val embedded = FakeProvider("embedded", isNetworkBacked = false, result = ProviderFetchResult.NotFound)
        val sidecar = FakeProvider("sidecar", isNetworkBacked = false, result = ProviderFetchResult.NotFound)
        val lrclib = FakeProvider(
            "lrclib",
            result = ProviderFetchResult.Found(
                LyricsPayload(
                    syncedLrc = "[00:01.00]Line 1",
                    plainText = "Line 1",
                    sourceId = "lrclib",
                    sourceLabel = "LRCLIB",
                ),
            ),
        )
        val netease = FakeProvider(
            "netease",
            result = ProviderFetchResult.Found(
                LyricsPayload(
                    syncedLrc = "[00:02.00]Should not be called",
                    sourceId = "netease",
                    sourceLabel = "NetEase",
                ),
            ),
        )
        val ovh = FakeProvider("lyrics_ovh", supportsSynced = false, result = ProviderFetchResult.NotFound)

        val repo = LyricsRepositoryImpl(
            lyricsDao = dao,
            preferencesRepository = prefs,
            providers = listOf(embedded, sidecar, lrclib, netease, ovh),
            clockMs = { 1_000L },
        )

        val outcome = repo.resolveLyrics(sampleQuery())
        assertTrue(outcome is LyricsResolutionOutcome.Loaded)
        assertEquals("LRCLIB", (outcome as LyricsResolutionOutcome.Loaded).payload.sourceLabel)
        assertEquals(1, embedded.fetchCalls)
        assertEquals(1, sidecar.fetchCalls)
        assertEquals(1, lrclib.fetchCalls)
        assertEquals(0, netease.fetchCalls)
        assertEquals(0, ovh.fetchCalls)

        // Second lookup hits Room cache with zero provider calls
        val cachedOutcome = repo.resolveLyrics(sampleQuery())
        assertTrue(cachedOutcome is LyricsResolutionOutcome.Loaded)
        assertEquals(1, lrclib.fetchCalls)
    }

    @Test
    fun upgradesOnlinePlainLyricsToSyncedFromLaterProviderWithoutMerging() = runBlocking {
        val dao = FakeLyricsDao()
        val prefs = FakePreferencesRepository(order = listOf("lrclib", "netease", "lyrics_ovh"))
        val lrclib = FakeProvider(
            "lrclib",
            supportsSynced = true,
            result = ProviderFetchResult.Found(
                LyricsPayload(
                    plainText = "Plain from LRCLIB",
                    syncedLrc = null,
                    sourceId = "lrclib",
                    sourceLabel = "LRCLIB",
                ),
            ),
        )
        val netease = FakeProvider(
            "netease",
            supportsSynced = true,
            result = ProviderFetchResult.Found(
                LyricsPayload(
                    plainText = "Synced from NetEase",
                    syncedLrc = "[00:05.00]Synced from NetEase",
                    sourceId = "netease",
                    sourceLabel = "NetEase Cloud Music",
                ),
            ),
        )
        val ovh = FakeProvider("lyrics_ovh", supportsSynced = false, result = ProviderFetchResult.NotFound)

        val repo = LyricsRepositoryImpl(
            lyricsDao = dao,
            preferencesRepository = prefs,
            providers = listOf(lrclib, netease, ovh),
            clockMs = { 5_000L },
        )

        val outcome = repo.resolveLyrics(sampleQuery()) as LyricsResolutionOutcome.Loaded
        assertEquals("NetEase Cloud Music", outcome.payload.sourceLabel)
        assertEquals("[00:05.00]Synced from NetEase", outcome.payload.syncedLrc)
        assertEquals(0, ovh.fetchCalls)
    }

    @Test
    fun negativeCacheSkipsNetworkUntilTtlExpiresOrManualRetry() = runBlocking {
        var now = 10_000L
        val dao = FakeLyricsDao()
        val prefs = FakePreferencesRepository(order = listOf("lrclib"))
        val lrclib = FakeProvider("lrclib", result = ProviderFetchResult.NotFound)

        val repo = LyricsRepositoryImpl(
            lyricsDao = dao,
            preferencesRepository = prefs,
            providers = listOf(lrclib),
            clockMs = { now },
        )

        assertEquals(LyricsResolutionOutcome.NotFound, repo.resolveLyrics(sampleQuery()))
        assertEquals(1, lrclib.fetchCalls)

        // Within negative cache TTL -> no provider call
        now += 60_000L
        assertEquals(LyricsResolutionOutcome.NotFound, repo.resolveLyrics(sampleQuery()))
        assertEquals(1, lrclib.fetchCalls)

        // Manual retry bypasses negative cache
        assertEquals(LyricsResolutionOutcome.NotFound, repo.resolveLyrics(sampleQuery(), forceRefresh = true))
        assertEquals(2, lrclib.fetchCalls)

        // Past TTL -> automatically retries
        now += LyricsRepositoryImpl.NEGATIVE_CACHE_TTL_MS + 1L
        assertEquals(LyricsResolutionOutcome.NotFound, repo.resolveLyrics(sampleQuery()))
        assertEquals(3, lrclib.fetchCalls)
    }

    @Test
    fun offlineErrorDoesNotNegativeCacheAndReturnsOffline() = runBlocking {
        val dao = FakeLyricsDao()
        val prefs = FakePreferencesRepository(order = listOf("lrclib"))
        val lrclib = FakeProvider(
            "lrclib",
            result = ProviderFetchResult.Error(isNetworkUnavailable = true, message = "Offline"),
        )

        val repo = LyricsRepositoryImpl(
            lyricsDao = dao,
            preferencesRepository = prefs,
            providers = listOf(lrclib),
            clockMs = { 1_000L },
        )

        assertEquals(LyricsResolutionOutcome.Offline, repo.resolveLyrics(sampleQuery()))
        assertEquals(1, lrclib.fetchCalls)

        // Next call still attempts network because offline was not negative-cached
        lrclib.result = ProviderFetchResult.Found(
            LyricsPayload(plainText = "Back online", sourceId = "lrclib", sourceLabel = "LRCLIB"),
        )
        val recovered = repo.resolveLyrics(sampleQuery())
        assertTrue(recovered is LyricsResolutionOutcome.Loaded)
        assertEquals(2, lrclib.fetchCalls)
    }

    @Test
    fun identicalLyricsStoredOnceAndUserLyricsNeverOverwritten() = runBlocking {
        val dao = FakeLyricsDao()
        val prefs = FakePreferencesRepository(order = listOf("lrclib"))
        val sharedPayload = LyricsPayload(
            syncedLrc = "[00:01.00]Identical chorus",
            plainText = "Identical chorus",
            sourceId = "lrclib",
            sourceLabel = "LRCLIB",
        )
        val lrclib = FakeProvider("lrclib", result = ProviderFetchResult.Found(sharedPayload))

        val repo = LyricsRepositoryImpl(
            lyricsDao = dao,
            preferencesRepository = prefs,
            providers = listOf(lrclib),
            clockMs = { 2_000L },
        )

        repo.resolveLyrics(sampleQuery(1L))
        repo.resolveLyrics(sampleQuery(2L))
        assertEquals(1, dao.contents.size)

        // Save user-provided lyrics for track 1 and verify forceRefresh does not overwrite it
        repo.saveUserLyrics(sampleQuery(1L), "My custom lyrics", "user_paste", "Pasted by you")
        val forced = repo.resolveLyrics(sampleQuery(1L), forceRefresh = true) as LyricsResolutionOutcome.Loaded
        assertEquals("Pasted by you", forced.payload.sourceLabel)
        assertEquals("My custom lyrics", forced.payload.plainText)
        assertEquals(MatchQuality.USER, forced.payload.matchQuality)
    }

    @Test
    fun transientHttp5xxErrorDoesNotNegativeCacheAndRecoversOnNextAttempt() = runBlocking {
        val dao = FakeLyricsDao()
        val prefs = FakePreferencesRepository(order = listOf("lrclib"))
        val lrclib = FakeProvider(
            "lrclib",
            result = ProviderFetchResult.Error(
                isNetworkUnavailable = false,
                isTransient = true,
                message = "HTTP 502",
            ),
        )

        val repo = LyricsRepositoryImpl(
            lyricsDao = dao,
            preferencesRepository = prefs,
            providers = listOf(lrclib),
            clockMs = { 10_000L },
        )

        val first = repo.resolveLyrics(sampleQuery(7L))
        assertTrue(first is LyricsResolutionOutcome.TransientError)
        assertEquals(null, dao.tracks[7L])

        // Next automatic lookup (without forceRefresh) still hits the network because nothing was cached
        lrclib.result = ProviderFetchResult.Found(
            LyricsPayload(plainText = "Recovered lyrics", sourceId = "lrclib", sourceLabel = "LRCLIB"),
        )
        val second = repo.resolveLyrics(sampleQuery(7L), forceRefresh = false)
        assertTrue(second is LyricsResolutionOutcome.Loaded)
        assertEquals(2, lrclib.fetchCalls)
    }

    @Test
    fun incompleteMetadataDoesNotNegativeCacheInRoom() = runBlocking {
        val dao = FakeLyricsDao()
        val prefs = FakePreferencesRepository(order = listOf("embedded", "lrclib"))
        val embedded = FakeProvider("embedded", isNetworkBacked = false, result = ProviderFetchResult.NotFound)
        val lrclib = FakeProvider(
            "lrclib",
            result = ProviderFetchResult.Found(
                LyricsPayload(plainText = "Should not be queried yet", sourceId = "lrclib", sourceLabel = "LRCLIB"),
            ),
        )

        val repo = LyricsRepositoryImpl(
            lyricsDao = dao,
            preferencesRepository = prefs,
            providers = listOf(embedded, lrclib),
            clockMs = { 20_000L },
        )

        val incomplete = sampleQuery(8L).copy(title = "", artist = "Unknown Artist")
        val first = repo.resolveLyrics(incomplete)
        assertTrue(first is LyricsResolutionOutcome.TransientError)
        assertTrue((first as LyricsResolutionOutcome.TransientError).incompleteMetadata)
        assertEquals(0, lrclib.fetchCalls)
        assertEquals(null, dao.tracks[8L])

        // Once metadata fills in, automatic lookup runs without needing forceRefresh
        val second = repo.resolveLyrics(sampleQuery(8L))
        assertTrue(second is LyricsResolutionOutcome.Loaded)
        assertEquals(1, lrclib.fetchCalls)
    }

    @Test
    fun classifyLyricsFailure_distinguishesTransientOfflineIncompleteAndDefiniteNotFound() {
        assertEquals(
            LyricsFailureClassification.OFFLINE,
            classifyLyricsFailure(
                hasSearchableMetadata = true,
                sawNetworkUnavailable = true,
                sawTransientFailure = true,
            ),
        )
        assertEquals(
            LyricsFailureClassification.TRANSIENT_ERROR,
            classifyLyricsFailure(
                hasSearchableMetadata = true,
                sawNetworkUnavailable = false,
                sawTransientFailure = true,
            ),
        )
        assertEquals(
            LyricsFailureClassification.INCOMPLETE_METADATA,
            classifyLyricsFailure(
                hasSearchableMetadata = false,
                sawNetworkUnavailable = false,
                sawTransientFailure = false,
            ),
        )
        assertEquals(
            LyricsFailureClassification.DEFINITE_NOT_FOUND,
            classifyLyricsFailure(
                hasSearchableMetadata = true,
                sawNetworkUnavailable = false,
                sawTransientFailure = false,
            ),
        )
    }

    private class FakeProvider(
        override val id: String,
        override val supportsSynced: Boolean = true,
        override val isNetworkBacked: Boolean = true,
        var result: ProviderFetchResult,
    ) : LyricsProvider {
        override val displayName: String = id
        override val description: String = id
        var fetchCalls: Int = 0

        override suspend fun fetchLyrics(query: LyricsQuery): ProviderFetchResult {
            fetchCalls++
            return result
        }

        override suspend fun searchCandidates(query: LyricsQuery): List<LyricsCandidate> = emptyList()
    }

    private class FakeLyricsDao : LyricsDao {
        val contents = linkedMapOf<Long, LyricsContentEntity>()
        val tracks = linkedMapOf<Long, TrackLyricsEntity>()
        private var nextContentId = 1L

        override suspend fun getTrackLyrics(mediaStoreId: Long): TrackLyricsJoined? {
            val t = tracks[mediaStoreId] ?: return null
            val c = t.contentId?.let { contents[it] }
            return TrackLyricsJoined(
                mediaStoreId = t.mediaStoreId,
                status = t.status,
                lastCheckedAtMs = t.lastCheckedAtMs,
                matchQuality = t.matchQuality,
                contentId = c?.contentId,
                plainText = c?.plainText,
                syncedLrc = c?.syncedLrc,
                isInstrumental = c?.isInstrumental,
                sourceId = c?.sourceId,
                sourceLabel = c?.sourceLabel,
                isUserProvided = c?.isUserProvided,
                createdAtMs = c?.createdAtMs,
            )
        }

        override suspend fun findContentByHash(contentHash: String): LyricsContentEntity? =
            contents.values.firstOrNull { it.contentHash == contentHash }

        override suspend fun insertContent(entity: LyricsContentEntity): Long {
            if (findContentByHash(entity.contentHash) != null) return -1L
            val id = nextContentId++
            contents[id] = entity.copy(contentId = id)
            return id
        }

        override suspend fun upsertTrackLyrics(entity: TrackLyricsEntity) {
            tracks[entity.mediaStoreId] = entity
        }

        override suspend fun deleteAutoCachedTrackLinks(): Int {
            val toRemove = tracks.values.filter { link ->
                val c = link.contentId?.let { contents[it] }
                c == null || !c.isUserProvided
            }.map { it.mediaStoreId }
            toRemove.forEach { tracks.remove(it) }
            return toRemove.size
        }

        override suspend fun deleteTrackLyricsByIds(mediaStoreIds: List<Long>) {
            mediaStoreIds.forEach { tracks.remove(it) }
        }

        override suspend fun deleteOrphanedContent(): Int {
            val referenced = tracks.values.mapNotNull { it.contentId }.toSet()
            val orphaned = contents.keys.filter { it !in referenced }
            orphaned.forEach { contents.remove(it) }
            return orphaned.size
        }

        override suspend fun countAutoCachedEntries(): Int =
            tracks.values.count { link ->
                val c = link.contentId?.let { contents[it] }
                c == null || !c.isUserProvided
            }

        override suspend fun getAutoCachedContentTexts(): List<LyricsCacheTextProjection> =
            contents.values.filter { !it.isUserProvided }.map {
                LyricsCacheTextProjection(plainText = it.plainText, syncedLrc = it.syncedLrc)
            }
    }

    private class FakePreferencesRepository(
        order: List<String>,
        disabled: Set<String> = emptySet(),
    ) : PreferencesRepository {
        override val themeMode: Flow<ThemeMode> = MutableStateFlow(ThemeMode.SYSTEM)
        override val amoledBlack: Flow<Boolean> = MutableStateFlow(false)
        override val dynamicArtworkEnabled: Flow<Boolean> = MutableStateFlow(true)
        override val nowPlayingBackground: Flow<NowPlayingBackground> = MutableStateFlow(NowPlayingBackground.COVER_FILL)
        override val coverGradientEnabled: Flow<Boolean> = MutableStateFlow(true)
        override val coverGradientStrength: Flow<CoverGradientStrength> = MutableStateFlow(CoverGradientStrength.NORMAL)
        override val lyricsStyle: Flow<LyricsStyle> = MutableStateFlow(LyricsStyle.FANCY)
        override val keepScreenOnEnabled: Flow<Boolean> = MutableStateFlow(true)
        override val bedsideTimerMinutes: Flow<Int> = MutableStateFlow(BedsideDefaults.DEFAULT_TIMER_MINUTES)
        override val bedsideBrightness: Flow<BedsideBrightness> = MutableStateFlow(BedsideBrightness.LOW)
        override val bedsideClockFormat: Flow<BedsideClockFormat> = MutableStateFlow(BedsideClockFormat.SYSTEM)
        override val resumePlaybackEnabled: Flow<Boolean> = MutableStateFlow(true)
        override val autoResumeEnabled: Flow<Boolean> = MutableStateFlow(false)
        override val recordListeningHistory: Flow<Boolean> = MutableStateFlow(true)
        override val monthlyStatsEnabled: Flow<Boolean> = MutableStateFlow(false)
        override val sleepTimerDefaultMinutes: Flow<Int> = MutableStateFlow(30)
        override val sleepTimerDefaultEndOfTrack: Flow<Boolean> = MutableStateFlow(false)
        override val sleepTimerFadeEnabled: Flow<Boolean> = MutableStateFlow(true)
        override val sleepTimerFadeDurationSec: Flow<Int> = MutableStateFlow(30)
        override val equalizerSettings: Flow<EqualizerSettingsState> = MutableStateFlow(EqualizerSettingsState())
        override val hasSeenWelcome: Flow<Boolean> = MutableStateFlow(true)
        override val hasPromptedNotificationPermission: Flow<Boolean> = MutableStateFlow(true)
        override val replayGainEnabled: Flow<Boolean> = MutableStateFlow(false)
        override val replayGainMode: Flow<ReplayGainMode> = MutableStateFlow(ReplayGainMode.TRACK)
        override val libraryScopeConfig: Flow<LibraryScopeConfig> = MutableStateFlow(LibraryScopeConfig())
        override val hasSeenScopeExplanation: Flow<Boolean> = MutableStateFlow(true)
        override val libraryBannerState: Flow<LibraryFilterBannerState> = MutableStateFlow(LibraryFilterBannerState())

        private val _order = MutableStateFlow(order)
        private val _disabled = MutableStateFlow(disabled)
        override val lyricsProviderOrder: Flow<List<String>> = _order
        override val disabledLyricsProviders: Flow<Set<String>> = _disabled
        override val homeLayoutConfig: Flow<HomeLayoutConfig> = MutableStateFlow(HomeLayoutConfig())
        override val albumsSortSpec: Flow<AlbumSortSpec> = MutableStateFlow(AlbumSortSpec())

        override fun observeTrackSortSpec(screen: SortScreen): Flow<TrackSortSpec> =
            MutableStateFlow(TrackSortOption.defaultForScreen(screen))

        override suspend fun setTrackSortSpec(screen: SortScreen, spec: TrackSortSpec) = Unit
        override suspend fun setAlbumsSortSpec(spec: AlbumSortSpec) = Unit

        override suspend fun setThemeMode(mode: ThemeMode) = Unit
        override suspend fun setAmoledBlack(enabled: Boolean) = Unit
        override suspend fun setDynamicArtworkEnabled(enabled: Boolean) = Unit
        override suspend fun setNowPlayingBackground(background: NowPlayingBackground) = Unit
        override suspend fun setCoverGradientEnabled(enabled: Boolean) = Unit
        override suspend fun setCoverGradientStrength(strength: CoverGradientStrength) = Unit
        override suspend fun setLyricsStyle(style: LyricsStyle) = Unit
        override suspend fun setKeepScreenOnEnabled(enabled: Boolean) = Unit
        override suspend fun setBedsideTimerMinutes(minutes: Int) = Unit
        override suspend fun setBedsideBrightness(brightness: BedsideBrightness) = Unit
        override suspend fun setBedsideClockFormat(format: BedsideClockFormat) = Unit
        override suspend fun setResumePlaybackEnabled(enabled: Boolean) = Unit
        override suspend fun setRecordListeningHistory(enabled: Boolean) = Unit
        override suspend fun setMonthlyStatsEnabled(enabled: Boolean) = Unit
        override suspend fun isResumePlaybackEnabled(): Boolean = true
        override suspend fun setSleepTimerDefaultMinutes(minutes: Int) = Unit
        override suspend fun setSleepTimerDefaultEndOfTrack(endOfTrack: Boolean) = Unit
        override suspend fun setSleepTimerFadeEnabled(enabled: Boolean) = Unit
        override suspend fun setSleepTimerFadeDurationSec(seconds: Int) = Unit
        override suspend fun setEqualizerEnabled(enabled: Boolean) = Unit
        override suspend fun setEqualizerBandsAndPreset(bandLevelsMb: List<Int>, selection: EqualizerPresetSelection) = Unit
        override suspend fun setEqualizerCustomPresets(presets: List<EqualizerCustomPreset>) = Unit
        override suspend fun setEqualizerBassBoostStrength(strength: Int) = Unit
        override suspend fun setEqualizerVirtualizerStrength(strength: Int) = Unit
        override suspend fun setEqualizerState(state: EqualizerSettingsState) = Unit
        override suspend fun setHasSeenWelcome(seen: Boolean) = Unit
        override suspend fun setHasPromptedNotificationPermission(prompted: Boolean) = Unit
        override suspend fun setReplayGainEnabled(enabled: Boolean) = Unit
        override suspend fun setReplayGainMode(mode: ReplayGainMode) = Unit
        override suspend fun getLibraryScopeConfig(): LibraryScopeConfig = LibraryScopeConfig()
        override suspend fun setLibraryScopeMode(mode: LibraryScopeMode) = Unit
        override suspend fun setWhitelistFolders(rules: List<FolderScopeRule>) = Unit
        override suspend fun setBlacklistFolders(rules: List<FolderScopeRule>) = Unit
        override suspend fun setDisabledDefaultExclusions(disabled: Set<String>) = Unit
        override suspend fun resetLibraryScopeDefaults() = Unit
        override suspend fun setHasSeenScopeExplanation(seen: Boolean) = Unit
        override suspend fun setLyricsProviderOrder(order: List<String>) {
            _order.value = order
        }

        override suspend fun setLyricsProviderEnabled(providerId: String, enabled: Boolean) {
            val next = _disabled.value.toMutableSet()
            if (enabled) next.remove(providerId) else next.add(providerId)
            _disabled.value = next
        }

        override suspend fun setHomeSectionOrder(order: List<String>) = Unit
        override suspend fun setHomeSectionHidden(sectionId: String, hidden: Boolean) = Unit
        override suspend fun resetHomeLayout() = Unit
        override suspend fun setAutoResumeEnabled(enabled: Boolean) = Unit
    }
}
