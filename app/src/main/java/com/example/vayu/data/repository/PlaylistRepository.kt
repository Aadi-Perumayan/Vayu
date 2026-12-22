package com.example.vayu.data.repository

import android.graphics.Bitmap
import android.net.Uri
import com.example.vayu.core.model.Playlist
import com.example.vayu.core.model.PlaylistInfoState
import com.example.vayu.core.model.PlaylistStatsRow
import com.example.vayu.core.model.PlaylistTrackEntry
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.sortPlaylistStatsRows
import com.example.vayu.data.local.db.PlaylistDao
import com.example.vayu.data.local.db.PlaylistEntity
import com.example.vayu.data.local.db.toDomainEntry
import com.example.vayu.data.local.db.toDomainPlaylist
import com.example.vayu.data.local.db.toPlaylistTrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class PlaylistStatistics(
    val playlistCount: Int = 0,
    val distinctTrackCount: Int = 0,
    val totalDurationMs: Long = 0L,
    val largestPlaylistName: String? = null,
    val largestPlaylistTrackCount: Int = 0,
)

data class PlaylistDetails(
    val playlist: Playlist,
    val entries: List<PlaylistTrackEntry>,
    val infoState: PlaylistInfoState = PlaylistInfoState(),
)

sealed interface PlaylistCoverUpdate {
    data object Keep : PlaylistCoverUpdate
    data object Reset : PlaylistCoverUpdate
    data class Replace(val bitmap: Bitmap) : PlaylistCoverUpdate
}

interface PlaylistRepository {
    fun observePlaylists(): Flow<List<Playlist>>
    fun observePlaylistDetails(playlistId: Long): Flow<PlaylistDetails?>
    fun observePlaylistStats(): Flow<PlaylistStatistics> = flowOf(PlaylistStatistics())
    fun observePerPlaylistStats(startMs: Long? = null, endMs: Long? = null): Flow<List<PlaylistStatsRow>> =
        flowOf(emptyList())
    suspend fun createPlaylist(name: String, description: String?): Long
    suspend fun renamePlaylist(playlistId: Long, name: String, description: String?)
    suspend fun updatePlaylist(
        playlistId: Long,
        name: String,
        description: String?,
        coverUpdate: PlaylistCoverUpdate,
    )
    suspend fun loadOrientedCoverBitmap(uri: Uri): Bitmap?
    suspend fun deletePlaylist(playlistId: Long)
    suspend fun addTracksToPlaylist(playlistId: Long, tracks: List<Track>)
    suspend fun getPlaylistTrackIds(playlistId: Long): List<Long>
    suspend fun moveTrack(playlistId: Long, fromIndex: Int, toIndex: Int)
    suspend fun removeTrack(playlistId: Long, entryId: Long)
    suspend fun removeTracks(playlistId: Long, entryIds: Set<Long>)
    suspend fun restoreTrackAtPosition(playlistId: Long, track: Track, positionOrder: Int)
    suspend fun restoreTracksAtPositions(playlistId: Long, entries: List<PlaylistTrackEntry>)
    suspend fun setPlaylistPinned(playlistId: Long, pinned: Boolean)
}

@Singleton
class PlaylistRepositoryImpl @Inject constructor(
    private val playlistDao: PlaylistDao,
    private val coverStorage: PlaylistCoverStorage,
) : PlaylistRepository {

    override fun observePlaylists(): Flow<List<Playlist>> =
        playlistDao.observePlaylistsWithTracks().map { list ->
            list.map { it.toDomainPlaylist() }
        }

    override fun observePlaylistDetails(playlistId: Long): Flow<PlaylistDetails?> =
        playlistDao.observePlaylistWithTracks(playlistId).map { relation ->
            relation?.let {
                val sorted = it.tracks.sortedBy { entry -> entry.positionOrder }
                PlaylistDetails(
                    playlist = it.toDomainPlaylist(),
                    entries = sorted.map { entry -> entry.toDomainEntry() },
                )
            }
        }

    override fun observePlaylistStats(): Flow<PlaylistStatistics> =
        combine(
            playlistDao.observePlaylistCount(),
            playlistDao.observeDistinctLibraryTrackCountInPlaylists(),
            playlistDao.observeDistinctLibraryDurationInPlaylists(),
            playlistDao.observeLargestPlaylist(),
        ) { playlistCount, distinctTracks, totalDurationMs, largest ->
            PlaylistStatistics(
                playlistCount = playlistCount,
                distinctTrackCount = distinctTracks,
                totalDurationMs = totalDurationMs,
                largestPlaylistName = largest?.name,
                largestPlaylistTrackCount = largest?.trackCount ?: 0,
            )
        }

    override fun observePerPlaylistStats(startMs: Long?, endMs: Long?): Flow<List<PlaylistStatsRow>> {
        val playCountsFlow = if (startMs != null && endMs != null) {
            playlistDao.observePlaylistPlayCountsInRange(startMs = startMs, endMs = endMs)
        } else {
            playlistDao.observePlaylistPlayCountsAllTime()
        }
        val topTracksFlow = if (startMs != null && endMs != null) {
            playlistDao.observePlaylistTopTracksInRange(startMs = startMs, endMs = endMs)
        } else {
            playlistDao.observePlaylistTopTracksAllTime()
        }
        return combine(
            playlistDao.observePerPlaylistSummary(),
            playCountsFlow,
            topTracksFlow,
        ) { summaries, playCounts, topTracks ->
            val playsByPlaylist = playCounts.associateBy({ it.playlistId }, { it.playCount })
            val topByPlaylist = topTracks.associateBy({ it.playlistId }, { it.topTrackTitle })
            sortPlaylistStatsRows(
                summaries.map { summary ->
                    PlaylistStatsRow(
                        playlistId = summary.playlistId,
                        name = summary.name,
                        trackCount = summary.trackCount,
                        totalDurationMs = summary.totalDurationMs,
                        playCount = playsByPlaylist[summary.playlistId] ?: 0,
                        topTrackTitle = topByPlaylist[summary.playlistId]?.takeIf { it.isNotBlank() },
                    )
                },
            )
        }
    }

    override suspend fun createPlaylist(name: String, description: String?): Long =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            playlistDao.insertPlaylist(
                PlaylistEntity(
                    name = name.trim(),
                    description = description?.trim()?.takeIf { it.isNotEmpty() },
                    createdAtMs = now,
                    updatedAtMs = now,
                ),
            )
        }

    override suspend fun renamePlaylist(playlistId: Long, name: String, description: String?) {
        updatePlaylist(playlistId, name, description, PlaylistCoverUpdate.Keep)
    }

    override suspend fun updatePlaylist(
        playlistId: Long,
        name: String,
        description: String?,
        coverUpdate: PlaylistCoverUpdate,
    ) {
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            playlistDao.renamePlaylist(
                playlistId = playlistId,
                name = name.trim(),
                description = description?.trim()?.takeIf { it.isNotEmpty() },
                updatedAtMs = now,
            )
            when (coverUpdate) {
                PlaylistCoverUpdate.Keep -> Unit
                PlaylistCoverUpdate.Reset -> {
                    val oldPath = playlistDao.getPlaylistCoverPath(playlistId)
                    playlistDao.updateCustomCoverPath(playlistId, null, now)
                    coverStorage.deleteCoverFile(oldPath)
                }
                is PlaylistCoverUpdate.Replace -> {
                    val oldPath = playlistDao.getPlaylistCoverPath(playlistId)
                    val newPath = coverStorage.saveCroppedCover(playlistId, coverUpdate.bitmap)
                    if (newPath != null) {
                        playlistDao.updateCustomCoverPath(playlistId, newPath, now)
                        if (oldPath != newPath) {
                            coverStorage.deleteCoverFile(oldPath)
                        }
                    }
                }
            }
        }
    }

    override suspend fun loadOrientedCoverBitmap(uri: Uri): Bitmap? =
        coverStorage.loadOrientedBitmap(uri)

    override suspend fun deletePlaylist(playlistId: Long) {
        withContext(Dispatchers.IO) {
            val oldCoverPath = playlistDao.getPlaylistCoverPath(playlistId)
            playlistDao.deletePlaylist(playlistId)
            coverStorage.deleteCoverFile(oldCoverPath)
        }
    }

    override suspend fun addTracksToPlaylist(playlistId: Long, tracks: List<Track>) {
        if (tracks.isEmpty()) return
        withContext(Dispatchers.IO) {
            playlistDao.appendTracksToPlaylist(
                playlistId = playlistId,
                itemsBuilder = { startOrder ->
                    tracks.mapIndexed { offset, track ->
                        track.toPlaylistTrackEntity(
                            playlistId = playlistId,
                            positionOrder = startOrder + offset,
                        )
                    }
                },
                updatedAtMs = System.currentTimeMillis(),
            )
        }
    }

    override suspend fun getPlaylistTrackIds(playlistId: Long): List<Long> =
        withContext(Dispatchers.IO) {
            playlistDao.getPlaylistTrackIds(playlistId)
        }

    override suspend fun moveTrack(playlistId: Long, fromIndex: Int, toIndex: Int) {
        withContext(Dispatchers.IO) {
            playlistDao.moveTrackInPlaylist(
                playlistId = playlistId,
                fromIndex = fromIndex,
                toIndex = toIndex,
                updatedAtMs = System.currentTimeMillis(),
            )
        }
    }

    override suspend fun removeTrack(playlistId: Long, entryId: Long) {
        withContext(Dispatchers.IO) {
            playlistDao.removeTrackAndReindex(
                playlistId = playlistId,
                entryId = entryId,
                updatedAtMs = System.currentTimeMillis(),
            )
        }
    }

    override suspend fun removeTracks(playlistId: Long, entryIds: Set<Long>) {
        if (entryIds.isEmpty()) return
        withContext(Dispatchers.IO) {
            playlistDao.removeTracksAndReindex(
                playlistId = playlistId,
                entryIds = entryIds,
                updatedAtMs = System.currentTimeMillis(),
            )
        }
    }

    override suspend fun restoreTrackAtPosition(playlistId: Long, track: Track, positionOrder: Int) {
        withContext(Dispatchers.IO) {
            playlistDao.restoreTrackAtPosition(
                playlistId = playlistId,
                entity = track.toPlaylistTrackEntity(playlistId = playlistId, positionOrder = positionOrder),
                updatedAtMs = System.currentTimeMillis(),
            )
        }
    }

    override suspend fun restoreTracksAtPositions(playlistId: Long, entries: List<PlaylistTrackEntry>) {
        if (entries.isEmpty()) return
        withContext(Dispatchers.IO) {
            playlistDao.restoreTracksAtPositions(
                playlistId = playlistId,
                entities = entries.map { it.track.toPlaylistTrackEntity(playlistId = playlistId, positionOrder = it.positionOrder) },
                updatedAtMs = System.currentTimeMillis(),
            )
        }
    }

    override suspend fun setPlaylistPinned(playlistId: Long, pinned: Boolean) {
        withContext(Dispatchers.IO) {
            val pinnedAt = if (pinned) System.currentTimeMillis() else null
            playlistDao.setPinnedAt(playlistId, pinnedAt)
        }
    }
}
