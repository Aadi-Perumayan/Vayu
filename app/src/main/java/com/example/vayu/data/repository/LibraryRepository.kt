package com.example.vayu.data.repository

import com.example.vayu.core.model.ArtistSummary
import com.example.vayu.core.model.FolderScopeRule
import com.example.vayu.core.model.HistorySmartListRow
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.PlaybackHistoryEntry
import com.example.vayu.core.model.PostcardHistoryRow
import com.example.vayu.core.model.StatsPlayHistoryRow
import com.example.vayu.core.model.StatsTrackRow
import com.example.vayu.core.model.SyncState
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.TrackFilterState
import com.example.vayu.core.model.TrackPlayStats
import com.example.vayu.core.model.TrackSortSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

data class DeviceDeleteResult(
    val deletedTracks: List<Track> = emptyList(),
    val failedTracks: List<Track> = emptyList(),
)

data class TrackLibraryDetails(
    val track: Track? = null,
    val countedPlays: Int = 0,
    val lastPlayedAtMs: Long? = null,
    val isFavorite: Boolean = false,
    val playlistCount: Int = 0,
)

interface LibraryRepository {
    val tracks: Flow<List<Track>>
    val trackCount: Flow<Int>
    val totalTrackCount: Flow<Int>
    val syncState: StateFlow<SyncState>
    val favoriteIds: Flow<Set<Long>>
    val favoriteCount: Flow<Int>

    fun observeTracks(
        sortSpec: TrackSortSpec,
        filterState: TrackFilterState,
        searchQuery: String,
    ): Flow<List<Track>>

    fun observeStatsTracks(): Flow<List<StatsTrackRow>>
    fun observeArtistSummaries(): Flow<List<ArtistSummary>> = kotlinx.coroutines.flow.flowOf(emptyList())
    fun observeStatsPlayHistory(): Flow<List<StatsPlayHistoryRow>>
    fun observeStatsPlayHistoryInRange(startMs: Long, endMs: Long): Flow<List<StatsPlayHistoryRow>> =
        kotlinx.coroutines.flow.flowOf(emptyList())
    fun observeEarliestPlayTimestamp(): Flow<Long?> = kotlinx.coroutines.flow.flowOf(null)
    suspend fun getPostcardHistory(): List<PostcardHistoryRow> = emptyList()
    suspend fun getTrackById(mediaStoreId: Long): Track? = null
    fun observeHistorySmartListRows(): Flow<List<HistorySmartListRow>>

    fun observeRecentlyAdded(limit: Int = 12): Flow<List<Track>>
    fun observeAvailableGenres(): Flow<List<String>>
    fun observeAvailableFolders(): Flow<List<String>>
    fun observeFavoriteTracks(): Flow<List<Track>>
    fun observePlayStats(): Flow<Map<Long, TrackPlayStats>>
    fun observePlaybackHistory(limit: Int = 500): Flow<List<PlaybackHistoryEntry>>
    fun observeRecentlyPlayed(limit: Int = 12): Flow<List<Track>>
    fun observeMostRecentPlayHistoryTrack(): Flow<Track?>

    suspend fun recordTrackPlayed(mediaStoreId: Long)
    suspend fun toggleFavorite(track: Track): Boolean
    suspend fun setFavorites(tracks: List<Track>, favorite: Boolean)
    suspend fun clearPlaybackHistory()
    suspend fun updateVerifiedCodec(mediaStoreId: Long, codec: String)

    fun hasAllFilesAccess(): Boolean
    suspend fun deleteTracksDirectly(tracks: List<Track>): DeviceDeleteResult
    suspend fun verifyAndCleanupMediaStoreDeletion(requestedTracks: List<Track>): DeviceDeleteResult

    suspend fun syncLibrary()
    suspend fun rebuildLibrary()
    fun setAppInForeground(inForeground: Boolean)
    fun observeUncheckedAudioInfoCount(trackIds: Collection<Long>): Flow<Int> = kotlinx.coroutines.flow.flowOf(0)
    fun observeTrackLibraryDetails(mediaStoreId: Long): Flow<TrackLibraryDetails> =
        kotlinx.coroutines.flow.flowOf(TrackLibraryDetails())
    suspend fun queryDeviceFolderStats(): Map<String, Int>
    suspend fun setScopeMode(mode: LibraryScopeMode)
    suspend fun setWhitelistFolders(rules: List<FolderScopeRule>)
    suspend fun setBlacklistFolders(rules: List<FolderScopeRule>)
    suspend fun setDefaultExclusionEnabled(name: String, enabled: Boolean)
    suspend fun restoreLibraryDefaults()
}
