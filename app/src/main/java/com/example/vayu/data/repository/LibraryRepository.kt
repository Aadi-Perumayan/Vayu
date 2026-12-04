package com.example.vayu.data.repository

import com.example.vayu.core.model.SyncState
import com.example.vayu.core.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface LibraryRepository {
    val tracks: Flow<List<Track>>
    val trackCount: Flow<Int>
    val syncState: StateFlow<SyncState>

    fun observeRecentlyPlayed(limit: Int = 12): Flow<List<Track>>
    suspend fun recordTrackPlayed(mediaStoreId: Long)
    suspend fun syncLibrary()
}
