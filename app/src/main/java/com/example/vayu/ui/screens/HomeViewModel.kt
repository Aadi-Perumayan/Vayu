package com.example.vayu.ui.screens

import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.model.AlbumSortOption
import com.example.vayu.core.model.AlbumSortSpec
import com.example.vayu.core.model.AlbumSummary
import com.example.vayu.core.model.FolderHierarchyBuilder
import com.example.vayu.core.model.HomeLayoutConfig
import com.example.vayu.core.model.LibraryFilterBannerState
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.SmartPlaylistCalculator
import com.example.vayu.core.model.SmartPlaylistType
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.SyncState
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.TrackAndAlbumSorter
import com.example.vayu.core.model.TrackFilterState
import com.example.vayu.core.model.TrackPlayStats
import com.example.vayu.core.model.TrackSortOption
import com.example.vayu.core.model.TrackSortSpec
import com.example.vayu.core.model.albumGroupingKey
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.playback.PlaybackController
import com.example.vayu.ui.components.HERO_BATCH_INTERVAL_MS
import com.example.vayu.ui.components.HERO_HIGHLIGHT_INTERVAL_MS
import com.example.vayu.ui.components.HERO_SLOT_ORDER
import com.example.vayu.ui.components.HeroSlot
import com.example.vayu.ui.components.HeroVariant
import com.example.vayu.ui.components.HomeHeroSelection
import com.example.vayu.ui.components.HomeHeroSessionSeed
import com.example.vayu.ui.components.HomeHeroVariantStateHolder
import com.example.vayu.ui.components.nextHighlightedHeroSlot
import com.example.vayu.ui.components.pickRandomHeroTrack
import com.example.vayu.ui.components.replaceHeroSlot
import com.example.vayu.ui.components.selectHomeHeroVStage
import com.example.vayu.ui.components.shouldPickNewHeroBatch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.random.Random

internal const val HOME_RECENTLY_ADDED_ALBUMS_LIMIT = 10
internal const val HOME_RECENTLY_ADDED_TRACKS_LIMIT = 12
internal const val HOME_ON_REPEAT_TRACKS_LIMIT = 3

enum class HomeHeroEyebrow {
    CONTINUE_LISTENING,
    JUST_ADDED,
}

@Immutable
sealed interface HomeHeroSubject {
    val key: String
    val title: String
    val artist: String
    val eyebrow: HomeHeroEyebrow
    val artworkTrack: Track?

    data class TrackSubject(
        val track: Track,
    ) : HomeHeroSubject {
        override val key: String = "track_${track.mediaStoreId}"
        override val title: String = track.title
        override val artist: String = track.artist
        override val eyebrow: HomeHeroEyebrow = HomeHeroEyebrow.CONTINUE_LISTENING
        override val artworkTrack: Track = track
    }

    data class NewestAlbumSubject(
        val album: AlbumSummary,
        val albumTracks: List<Track>,
    ) : HomeHeroSubject {
        override val key: String = "album_${album.albumKey}"
        override val title: String = album.title
        override val artist: String = album.artist
        override val eyebrow: HomeHeroEyebrow = HomeHeroEyebrow.JUST_ADDED
        override val artworkTrack: Track = album.representativeTrack
    }
}

internal sealed interface HomeHeroAction {
    data object OpenNowPlaying : HomeHeroAction
    data class ResumeLoadedTrack(val track: Track) : HomeHeroAction
    data class StartPlayedTrack(val track: Track) : HomeHeroAction
    data class StartAlbum(val albumTracks: List<Track>) : HomeHeroAction
    data object None : HomeHeroAction
}

internal fun selectRecentlyAddedTracks(
    tracks: List<Track>,
    limit: Int = HOME_RECENTLY_ADDED_TRACKS_LIMIT,
): List<Track> {
    if (tracks.isEmpty() || limit <= 0) return emptyList()
    return tracks.sortedWith(
        Comparator { a, b ->
            val dateCmp = b.dateAddedSec.compareTo(a.dateAddedSec)
            if (dateCmp != 0) dateCmp else b.mediaStoreId.compareTo(a.mediaStoreId)
        },
    ).take(limit)
}

internal fun selectRecentlyAddedAlbums(
    tracks: List<Track>,
    limit: Int = HOME_RECENTLY_ADDED_ALBUMS_LIMIT,
): List<AlbumSummary> {
    if (tracks.isEmpty() || limit <= 0) return emptyList()
    val albums = FolderHierarchyBuilder.buildAlbums(tracks)
    return TrackAndAlbumSorter.sortAlbums(
        albums = albums,
        sortSpec = AlbumSortSpec(option = AlbumSortOption.RECENTLY_ADDED, ascending = false),
    ).take(limit)
}

internal fun selectMostPlayedTracks(
    tracks: List<Track>,
    playStats: Map<Long, TrackPlayStats>,
    scopeConfig: LibraryScopeConfig? = null,
): List<Track> = SmartPlaylistCalculator.buildAll(
    tracks = tracks,
    favoriteTracks = emptyList(),
    playStats = playStats,
    scopeConfig = scopeConfig,
).firstOrNull { it.type == SmartPlaylistType.MOST_PLAYED }?.tracks.orEmpty()

internal fun selectOnRepeatTracks(
    mostPlayedTracks: List<Track>,
    limit: Int = HOME_ON_REPEAT_TRACKS_LIMIT,
): List<Track> = if (limit <= 0) emptyList() else mostPlayedTracks.take(limit)

internal fun selectHomeHeroSubject(
    currentTrack: Track?,
    recentTracks: List<Track>,
    newestAlbums: List<AlbumSummary>,
    allTracks: List<Track>,
    albumDetailSortSpec: TrackSortSpec = TrackSortOption.defaultForScreen(SortScreen.ALBUM_DETAIL),
    playStats: Map<Long, TrackPlayStats> = emptyMap(),
    lastHistoryTrack: Track? = null,
): HomeHeroSubject? {
    if (allTracks.isEmpty()) return null
    if (currentTrack != null) {
        return HomeHeroSubject.TrackSubject(track = currentTrack)
    }
    val historyFallback = lastHistoryTrack?.takeIf { history ->
        allTracks.any { it.mediaStoreId == history.mediaStoreId }
    }
    val mostRecent = historyFallback ?: recentTracks.firstOrNull()
    if (mostRecent != null) {
        return HomeHeroSubject.TrackSubject(track = mostRecent)
    }
    val newestAlbum = newestAlbums.firstOrNull() ?: return null
    val albumTracks = TrackAndAlbumSorter.sortTracks(
        tracks = allTracks.filter { it.albumGroupingKey() == newestAlbum.albumKey },
        sortSpec = albumDetailSortSpec,
        playStats = playStats,
    )
    return HomeHeroSubject.NewestAlbumSubject(
        album = newestAlbum,
        albumTracks = albumTracks.ifEmpty { listOf(newestAlbum.representativeTrack) },
    )
}

internal fun resolveHomeHeroAction(
    heroSubject: HomeHeroSubject?,
    loadedTrackId: Long?,
    isPlaying: Boolean,
): HomeHeroAction = when (heroSubject) {
    null -> HomeHeroAction.None
    is HomeHeroSubject.TrackSubject -> {
        if (loadedTrackId == heroSubject.track.mediaStoreId) {
            if (isPlaying) {
                HomeHeroAction.OpenNowPlaying
            } else {
                HomeHeroAction.ResumeLoadedTrack(heroSubject.track)
            }
        } else {
            HomeHeroAction.StartPlayedTrack(heroSubject.track)
        }
    }
    is HomeHeroSubject.NewestAlbumSubject -> {
        if (heroSubject.albumTracks.isEmpty()) {
            HomeHeroAction.None
        } else {
            HomeHeroAction.StartAlbum(heroSubject.albumTracks)
        }
    }
}

internal fun isHeroSubjectPlaying(
    heroSubject: HomeHeroSubject?,
    loadedTrackId: Long?,
    isPlaying: Boolean,
): Boolean =
    heroSubject is HomeHeroSubject.TrackSubject &&
        loadedTrackId == heroSubject.track.mediaStoreId &&
        isPlaying

@Immutable
data class HomeUiState(
    val isLibraryLoaded: Boolean = false,
    val trackCount: Int = 0,
    val heroSubject: HomeHeroSubject? = null,
    val heroSelection: HomeHeroSelection = HomeHeroSelection(),
    val currentOrLastPlayedTrack: Track? = null,
    val heroVariant: HeroVariant = HeroVariant.COLLAGE,
    val isPlaying: Boolean = false,
    val recentTracks: List<Track> = emptyList(),
    val recentlyAddedTracks: List<Track> = emptyList(),
    val mostPlayedTracks: List<Track> = emptyList(),
    val onRepeatTracks: List<Track> = emptyList(),
    val favoriteCount: Int = 0,
    val syncState: SyncState = SyncState(),
    val bannerState: LibraryFilterBannerState = LibraryFilterBannerState(),
    val activeTrackId: Long? = null,
    val homeLayout: HomeLayoutConfig = HomeLayoutConfig(),
)

private data class HomeLibrarySnapshot(
    val allTracks: List<Track>,
    val recentTracks: List<Track>,
    val lastHistoryTrack: Track?,
    val playStats: Map<Long, TrackPlayStats>,
    val favoriteCount: Int,
    val scopeConfig: LibraryScopeConfig,
    val albumDetailSortSpec: TrackSortSpec,
)

private data class HomePlaybackSnapshot(
    val currentTrack: Track?,
    val isPlaying: Boolean,
    val queueTracks: List<Track>,
    val currentIndex: Int,
)

private data class HomeHeroRuntimeState(
    val selection: HomeHeroSelection = HomeHeroSelection(),
    val lastBatchElapsedMs: Long? = null,
    val lastHighlightElapsedMs: Long = 0L,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val playbackController: PlaybackController,
    private val heroVariantStateHolder: HomeHeroVariantStateHolder,
) : ViewModel() {

    private val heroLock = Any()
    private val heroRandom = Random(HomeHeroSessionSeed.value)
    private val heroRuntimeState = MutableStateFlow(HomeHeroRuntimeState())
    private val tickerWake = Channel<Unit>(Channel.CONFLATED)

    @Volatile
    private var latestAllTracks: List<Track> = emptyList()

    @Volatile
    private var latestExcludedTrackId: Long? = null

    private val librarySnapshotFlow = combine(
        libraryRepository.tracks,
        combine(
            libraryRepository.observeRecentlyPlayed(limit = 10),
            libraryRepository.observeMostRecentPlayHistoryTrack(),
        ) { recent, lastHistory -> recent to lastHistory },
        libraryRepository.observePlayStats(),
        libraryRepository.favoriteCount,
        combine(
            preferencesRepository.libraryScopeConfig,
            preferencesRepository.observeTrackSortSpec(SortScreen.ALBUM_DETAIL),
        ) { scopeConfig, albumSortSpec -> scopeConfig to albumSortSpec },
    ) { allTracks, (recentTracks, lastHistoryTrack), playStats, favoriteCount, (scopeConfig, albumSortSpec) ->
        HomeLibrarySnapshot(
            allTracks = allTracks,
            recentTracks = recentTracks,
            lastHistoryTrack = lastHistoryTrack,
            playStats = playStats,
            favoriteCount = favoriteCount,
            scopeConfig = scopeConfig,
            albumDetailSortSpec = albumSortSpec,
        )
    }

    private val playbackHeroFlow = playbackController.uiState
        .map { state ->
            HomePlaybackSnapshot(
                currentTrack = state.currentTrack,
                isPlaying = state.isPlaying,
                queueTracks = state.queue.map { it.track },
                currentIndex = state.currentIndex,
            )
        }
        .distinctUntilChanged { old, new ->
            old.currentTrack?.mediaStoreId == new.currentTrack?.mediaStoreId &&
                old.currentTrack?.contentUri == new.currentTrack?.contentUri &&
                old.isPlaying == new.isPlaying &&
                old.currentIndex == new.currentIndex &&
                old.queueTracks.size == new.queueTracks.size &&
                old.queueTracks.drop((old.currentIndex + 1).coerceAtLeast(0)).take(4).map { it.mediaStoreId } ==
                new.queueTracks.drop((new.currentIndex + 1).coerceAtLeast(0)).take(4).map { it.mediaStoreId }
        }

    private val baseDataFlow = combine(
        librarySnapshotFlow,
        libraryRepository.syncState,
        preferencesRepository.libraryBannerState,
        playbackHeroFlow,
        preferencesRepository.homeLayoutConfig,
    ) { snapshot, syncState, bannerState, playback, homeLayout ->
        val newestAlbumsForHero = selectRecentlyAddedAlbums(snapshot.allTracks, limit = 1)
        val sortedByAddedTracks = selectRecentlyAddedTracks(snapshot.allTracks, limit = snapshot.allTracks.size)
        val recentlyAddedTracks = sortedByAddedTracks.take(HOME_RECENTLY_ADDED_TRACKS_LIMIT)
        val mostPlayedTracks = selectMostPlayedTracks(
            tracks = snapshot.allTracks,
            playStats = snapshot.playStats,
            scopeConfig = snapshot.scopeConfig,
        )
        val onRepeatTracks = selectOnRepeatTracks(mostPlayedTracks)
        val heroSubject = selectHomeHeroSubject(
            currentTrack = playback.currentTrack,
            recentTracks = snapshot.recentTracks,
            newestAlbums = newestAlbumsForHero,
            allTracks = snapshot.allTracks,
            albumDetailSortSpec = snapshot.albumDetailSortSpec,
            playStats = snapshot.playStats,
            lastHistoryTrack = snapshot.lastHistoryTrack,
        )
        val lastPlayedTrack = snapshot.lastHistoryTrack?.takeIf { history ->
            snapshot.allTracks.any { it.mediaStoreId == history.mediaStoreId }
        } ?: snapshot.recentTracks.firstOrNull { recent ->
            snapshot.allTracks.any { it.mediaStoreId == recent.mediaStoreId }
        }
        val currentOrLastPlayedTrack = playback.currentTrack?.takeIf { current ->
            snapshot.allTracks.any { it.mediaStoreId == current.mediaStoreId }
        } ?: lastPlayedTrack
        val excludedTrackId = currentOrLastPlayedTrack?.mediaStoreId
        latestAllTracks = snapshot.allTracks
        latestExcludedTrackId = excludedTrackId

        val heroSelection = reconcileHeroSelection(
            allTracks = snapshot.allTracks,
            excludedTrackId = excludedTrackId,
            nowElapsedMs = SystemClock.elapsedRealtime(),
        )
        HomeUiState(
            isLibraryLoaded = true,
            trackCount = snapshot.allTracks.size,
            heroSubject = heroSubject,
            heroSelection = heroSelection,
            currentOrLastPlayedTrack = currentOrLastPlayedTrack,
            isPlaying = playback.isPlaying,
            recentTracks = snapshot.recentTracks,
            recentlyAddedTracks = recentlyAddedTracks,
            mostPlayedTracks = mostPlayedTracks,
            onRepeatTracks = onRepeatTracks,
            favoriteCount = snapshot.favoriteCount,
            syncState = syncState,
            bannerState = bannerState,
            activeTrackId = playback.currentTrack?.mediaStoreId,
            homeLayout = homeLayout,
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        baseDataFlow,
        heroRuntimeState,
    ) { baseState, heroRuntime ->
        if (heroRuntime.selection == baseState.heroSelection) {
            baseState
        } else {
            baseState.copy(heroSelection = heroRuntime.selection)
        }
    }.mapLatest { baseState ->
        val subject = baseState.heroSubject
        if (subject is HomeHeroSubject.TrackSubject) {
            val resetPrevious = baseState.activeTrackId == null && heroVariantStateHolder.state.value.trackId == null
            val resolved = heroVariantStateHolder.onTrackChanged(
                track = subject.track,
                resetPrevious = resetPrevious,
            )
            baseState.copy(heroVariant = resolved.variant)
        } else {
            heroVariantStateHolder.onTrackChanged(track = null)
            baseState.copy(heroVariant = HeroVariant.COLLAGE)
        }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    private fun reconcileHeroSelection(
        allTracks: List<Track>,
        excludedTrackId: Long?,
        nowElapsedMs: Long,
    ): HomeHeroSelection {
        var shouldWakeTicker = false
        val resolved = synchronized(heroLock) {
            val current = heroRuntimeState.value
            if (allTracks.isEmpty()) {
                val empty = HomeHeroRuntimeState()
                if (current != empty) {
                    heroRuntimeState.value = empty
                }
                return@synchronized empty.selection
            }

            val tracksById = LinkedHashMap<Long, Track>(allTracks.size)
            for (track in allTracks) {
                tracksById.putIfAbsent(track.mediaStoreId, track)
            }

            val hasEligible = allTracks.any { it.mediaStoreId != excludedTrackId }
            val next = if (current.selection.isEmpty) {
                if (hasEligible) {
                    shouldWakeTicker = true
                    HomeHeroRuntimeState(
                        selection = selectHomeHeroVStage(
                            allTracks = allTracks,
                            excludedTrackId = excludedTrackId,
                            seed = heroRandom.nextLong(),
                        ),
                        lastBatchElapsedMs = nowElapsedMs,
                        lastHighlightElapsedMs = nowElapsedMs,
                    )
                } else {
                    current
                }
            } else if (current.selection.slots.values.any { it.mediaStoreId !in tracksById }) {
                shouldWakeTicker = true
                HomeHeroRuntimeState(
                    selection = selectHomeHeroVStage(
                        allTracks = allTracks,
                        excludedTrackId = excludedTrackId,
                        seed = heroRandom.nextLong(),
                    ),
                    lastBatchElapsedMs = nowElapsedMs,
                    lastHighlightElapsedMs = nowElapsedMs,
                )
            } else {
                val refreshedSlots = LinkedHashMap<HeroSlot, Track>(current.selection.slots.size)
                for ((slot, track) in current.selection.slots) {
                    refreshedSlots[slot] = tracksById[track.mediaStoreId] ?: track
                }
                val refreshedSelection = current.selection.copy(slots = refreshedSlots)
                val collidingSlot = if (excludedTrackId != null) {
                    refreshedSelection.slots.entries.firstOrNull { it.value.mediaStoreId == excludedTrackId }?.key
                } else {
                    null
                }
                if (collidingSlot != null) {
                    val replaced = replaceHeroSlot(
                        current = refreshedSelection,
                        slotToReplace = collidingSlot,
                        allTracks = allTracks,
                        excludedTrackId = excludedTrackId,
                        random = heroRandom,
                    )
                    current.copy(selection = replaced)
                } else {
                    current.copy(selection = refreshedSelection)
                }
            }

            if (next != current) {
                heroRuntimeState.value = next
            }
            next.selection
        }
        if (shouldWakeTicker) {
            tickerWake.trySend(Unit)
        }
        return resolved
    }

    /**
     * Single-coroutine ticker for the 90s batch rotation and 30s highlight rotation.
     * Caller must invoke inside `repeatOnLifecycle(STARTED)` and only while Home is the visible tab.
     */
    suspend fun runHeroTicker(reducedMotion: Boolean) {
        val enterNow = SystemClock.elapsedRealtime()
        synchronized(heroLock) {
            val current = heroRuntimeState.value
            val allTracks = latestAllTracks
            val excludedId = latestExcludedTrackId
            if (allTracks.isNotEmpty() && shouldPickNewHeroBatch(current.lastBatchElapsedMs, enterNow)) {
                val nextSelection = selectHomeHeroVStage(
                    allTracks = allTracks,
                    excludedTrackId = excludedId,
                    seed = heroRandom.nextLong(),
                )
                heroRuntimeState.value = HomeHeroRuntimeState(
                    selection = nextSelection,
                    lastBatchElapsedMs = enterNow,
                    lastHighlightElapsedMs = enterNow,
                )
            } else if (reducedMotion && !current.selection.isEmpty) {
                val apexOrFirst = if (HeroSlot.APEX in current.selection.slots) {
                    HeroSlot.APEX
                } else {
                    HERO_SLOT_ORDER.firstOrNull { it in current.selection.slots }
                }
                if (current.selection.highlightedSlot != apexOrFirst) {
                    heroRuntimeState.value = current.copy(
                        selection = current.selection.copy(highlightedSlot = apexOrFirst),
                        lastHighlightElapsedMs = enterNow,
                    )
                }
            } else if (current.lastHighlightElapsedMs == 0L) {
                heroRuntimeState.value = current.copy(lastHighlightElapsedMs = enterNow)
            }
        }

        while (currentCoroutineContext().isActive) {
            val waitMs = synchronized(heroLock) {
                val current = heroRuntimeState.value
                val now = SystemClock.elapsedRealtime()
                val batchBase = current.lastBatchElapsedMs
                val remainingBatch = if (batchBase == null) {
                    Long.MAX_VALUE
                } else {
                    (batchBase + HERO_BATCH_INTERVAL_MS - now).coerceAtLeast(0L)
                }
                val remainingHighlight = if (
                    reducedMotion ||
                    current.selection.slots.size <= 1 ||
                    current.lastBatchElapsedMs == null
                ) {
                    Long.MAX_VALUE
                } else {
                    (current.lastHighlightElapsedMs + HERO_HIGHLIGHT_INTERVAL_MS - now).coerceAtLeast(0L)
                }
                minOf(remainingBatch, remainingHighlight)
            }

            if (waitMs == Long.MAX_VALUE) {
                tickerWake.receive()
                continue
            }

            val wokenEarly = withTimeoutOrNull(waitMs.coerceAtLeast(50L)) {
                tickerWake.receive()
            } != null
            if (wokenEarly) continue

            val nowAfter = SystemClock.elapsedRealtime()
            synchronized(heroLock) {
                val current = heroRuntimeState.value
                val allTracks = latestAllTracks
                val excludedId = latestExcludedTrackId
                if (allTracks.isEmpty()) return@synchronized

                if (shouldPickNewHeroBatch(current.lastBatchElapsedMs, nowAfter)) {
                    val nextSelection = selectHomeHeroVStage(
                        allTracks = allTracks,
                        excludedTrackId = excludedId,
                        seed = heroRandom.nextLong(),
                    )
                    heroRuntimeState.value = HomeHeroRuntimeState(
                        selection = nextSelection,
                        lastBatchElapsedMs = nowAfter,
                        lastHighlightElapsedMs = nowAfter,
                    )
                } else if (
                    !reducedMotion &&
                    current.selection.slots.size > 1 &&
                    (nowAfter - current.lastHighlightElapsedMs) >= HERO_HIGHLIGHT_INTERVAL_MS
                ) {
                    val nextSlot = nextHighlightedHeroSlot(
                        slots = current.selection.slots,
                        currentSlot = current.selection.highlightedSlot,
                    )
                    heroRuntimeState.value = current.copy(
                        selection = current.selection.copy(highlightedSlot = nextSlot),
                        lastHighlightElapsedMs = nowAfter,
                    )
                }
            }
        }
    }

    fun onHeroCoverClick(slot: HeroSlot, track: Track) {
        playbackController.playOrInsertNext(track)
        val allTracks = latestAllTracks
        val nowElapsedMs = SystemClock.elapsedRealtime()
        synchronized(heroLock) {
            val current = heroRuntimeState.value
            val nextSelection = replaceHeroSlot(
                current = current.selection,
                slotToReplace = slot,
                allTracks = allTracks,
                excludedTrackId = track.mediaStoreId,
                random = heroRandom,
                highlightSlotOverride = HeroSlot.APEX,
            )
            heroRuntimeState.value = current.copy(
                selection = nextSelection,
                // Preserve lastBatchElapsedMs so a tap does NOT reset the 90 s batch timer.
                lastHighlightElapsedMs = nowElapsedMs,
            )
        }
        tickerWake.trySend(Unit)
    }

    fun onHeroPlayRandomClick() {
        val picked = synchronized(heroLock) {
            val slots = heroRuntimeState.value.selection.slots
            val track = pickRandomHeroTrack(slots, heroRandom) ?: return
            val slot = HERO_SLOT_ORDER.firstOrNull { slots[it]?.mediaStoreId == track.mediaStoreId }
                ?: return
            slot to track
        }
        onHeroCoverClick(picked.first, picked.second)
    }

    fun onHeroPlayClick(onOpenNowPlaying: () -> Unit) {
        val state = uiState.value
        when (val action = resolveHomeHeroAction(state.heroSubject, state.activeTrackId, state.isPlaying)) {
            HomeHeroAction.OpenNowPlaying -> onOpenNowPlaying()
            is HomeHeroAction.ResumeLoadedTrack -> playbackController.playCurrent()
            is HomeHeroAction.StartPlayedTrack -> {
                viewModelScope.launch {
                    val tracksSortSpec = preferencesRepository.observeTrackSortSpec(SortScreen.TRACKS).first()
                    val tracksQueue = libraryRepository.observeTracks(
                        sortSpec = tracksSortSpec,
                        filterState = TrackFilterState(),
                        searchQuery = "",
                    ).first()
                    playbackController.playTracksFromSavedOrFallback(
                        fallbackTracks = tracksQueue,
                        targetTrack = action.track,
                    )
                }
            }
            is HomeHeroAction.StartAlbum -> playbackController.playTracks(action.albumTracks, 0)
            HomeHeroAction.None -> Unit
        }
    }

    fun shuffleAll() {
        viewModelScope.launch {
            val tracks = libraryRepository.tracks.first()
            if (tracks.isNotEmpty()) {
                playbackController.playShuffled(tracks)
            }
        }
    }

    fun playRecentAt(index: Int) {
        val recents = uiState.value.recentTracks
        if (index in recents.indices) {
            playbackController.playTracks(recents, index)
        }
    }

    fun playRecentlyAddedAt(index: Int) {
        val recentlyAdded = uiState.value.recentlyAddedTracks
        if (index in recentlyAdded.indices) {
            playbackController.playTracks(recentlyAdded, index)
        }
    }

    fun playOnRepeatAt(index: Int) {
        val mostPlayed = uiState.value.mostPlayedTracks
        if (index in mostPlayed.indices) {
            playbackController.playTracks(mostPlayed, index)
        }
    }

    fun scanLibrary() {
        viewModelScope.launch {
            libraryRepository.syncLibrary()
        }
    }

    fun showAllMusic() {
        viewModelScope.launch {
            libraryRepository.setScopeMode(LibraryScopeMode.ALL)
        }
    }
}
