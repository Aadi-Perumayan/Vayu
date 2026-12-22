package com.example.vayu.playback

import com.example.vayu.data.preferences.AppPreferencesDataStore
import com.example.vayu.data.repository.PlaylistRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

object PlaybackSourceRules {
    fun onPlaylistPlay(playlistId: Long): Long? = playlistId.takeIf { it > 0L }

    fun onOtherQueueReplacement(): Long? = null

    fun onQueueMutation(currentSourceId: Long?): Long? = currentSourceId

    fun onClearQueue(): Long? = null

    fun validateRestored(storedId: Long?, playlistExists: Boolean): Long? =
        if (storedId != null && storedId > 0L && playlistExists) storedId else null
}

@Singleton
class PlaybackSourceRepository @Inject constructor(
    private val preferencesDataStore: AppPreferencesDataStore,
    private val playlistRepository: PlaylistRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _sourcePlaylistId = MutableStateFlow<Long?>(null)
    val sourcePlaylistId: StateFlow<Long?> = _sourcePlaylistId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val sourcePlaylistName: Flow<String?> = _sourcePlaylistId
        .flatMapLatest { playlistId ->
            if (playlistId == null || playlistId <= 0L) {
                flowOf(null)
            } else {
                playlistRepository.observePlaylistDetails(playlistId)
                    .map { details -> details?.playlist?.name?.takeIf { it.isNotBlank() } }
            }
        }
        .distinctUntilChanged()

    val sourcePlaylistNameState: StateFlow<String?> = sourcePlaylistName.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = null,
    )

    init {
        scope.launch {
            restoreAndValidate()
        }
    }

    suspend fun restoreAndValidate(): Long? {
        val storedId = preferencesDataStore.getQueueSourcePlaylistId()
        val exists = if (storedId != null && storedId > 0L) {
            playlistRepository.observePlaylistDetails(storedId).firstOrNull() != null
        } else {
            false
        }
        val validated = PlaybackSourceRules.validateRestored(storedId, exists)
        _sourcePlaylistId.value = validated
        if (storedId != null && validated == null) {
            preferencesDataStore.setQueueSourcePlaylistId(null)
        }
        return validated
    }

    fun setPlaylistSource(playlistId: Long) {
        val next = PlaybackSourceRules.onPlaylistPlay(playlistId)
        updateSource(next)
    }

    fun clearSource() {
        val next = PlaybackSourceRules.onOtherQueueReplacement()
        updateSource(next)
    }

    private fun updateSource(nextId: Long?) {
        val previous = _sourcePlaylistId.value
        _sourcePlaylistId.value = nextId
        if (previous != nextId) {
            scope.launch {
                preferencesDataStore.setQueueSourcePlaylistId(nextId)
            }
        }
    }
}
