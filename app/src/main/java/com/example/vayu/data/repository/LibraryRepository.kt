package com.example.vayu.data.repository

import com.example.vayu.core.model.FolderScopeRule
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.SyncState
import com.example.vayu.core.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface LibraryRepository {
    val tracks: Flow<List<Track>>
    val trackCount: Flow<Int>
    val totalTrackCount: Flow<Int>
    val syncState: StateFlow<SyncState>

    fun observeRecentlyPlayed(limit: Int = 12): Flow<List<Track>>
    suspend fun recordTrackPlayed(mediaStoreId: Long)
    suspend fun syncLibrary()
    suspend fun rebuildLibrary()
    suspend fun queryDeviceFolderStats(): Map<String, Int>
    suspend fun setScopeMode(mode: LibraryScopeMode)
    suspend fun setWhitelistFolders(rules: List<FolderScopeRule>)
    suspend fun setBlacklistFolders(rules: List<FolderScopeRule>)
    suspend fun setDefaultExclusionEnabled(name: String, enabled: Boolean)
    suspend fun restoreLibraryDefaults()
}
