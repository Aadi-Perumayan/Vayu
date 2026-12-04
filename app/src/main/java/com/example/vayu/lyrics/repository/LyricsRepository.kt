package com.example.vayu.lyrics.repository

import com.example.vayu.lyrics.model.LyricsCandidate
import com.example.vayu.lyrics.model.LyricsPayload
import com.example.vayu.lyrics.model.LyricsProviderInfo
import com.example.vayu.lyrics.model.LyricsQuery
import com.example.vayu.lyrics.model.MatchQuality
import kotlinx.coroutines.flow.Flow

sealed interface LyricsResolutionOutcome {
    data class Loaded(val payload: LyricsPayload) : LyricsResolutionOutcome
    data object Instrumental : LyricsResolutionOutcome
    data object NotFound : LyricsResolutionOutcome
    data object Offline : LyricsResolutionOutcome
}

data class LyricsCacheStats(
    val entryCount: Int = 0,
    val sizeBytes: Long = 0L,
)

interface LyricsRepository {
    val providerInfos: Flow<List<LyricsProviderInfo>>

    suspend fun resolveLyrics(
        query: LyricsQuery,
        forceRefresh: Boolean = false,
    ): LyricsResolutionOutcome

    suspend fun searchAllCandidates(query: LyricsQuery): List<LyricsCandidate>

    suspend fun selectCandidate(query: LyricsQuery, candidate: LyricsCandidate): LyricsResolutionOutcome

    suspend fun saveUserLyrics(
        query: LyricsQuery,
        rawText: String,
        sourceId: String,
        sourceLabel: String,
    ): LyricsResolutionOutcome

    suspend fun setProviderEnabled(providerId: String, enabled: Boolean)

    suspend fun moveProvider(providerId: String, delta: Int)

    suspend fun clearCache(): Int

    suspend fun getCacheStats(): LyricsCacheStats
}
