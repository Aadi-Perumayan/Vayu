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
    data class TransientError(
        val message: String? = null,
        val incompleteMetadata: Boolean = false,
    ) : LyricsResolutionOutcome
}

internal enum class LyricsFailureClassification {
    DEFINITE_NOT_FOUND,
    TRANSIENT_ERROR,
    OFFLINE,
    INCOMPLETE_METADATA,
}

internal fun classifyLyricsFailure(
    hasSearchableMetadata: Boolean,
    sawNetworkUnavailable: Boolean,
    sawTransientFailure: Boolean,
): LyricsFailureClassification = when {
    sawNetworkUnavailable -> LyricsFailureClassification.OFFLINE
    sawTransientFailure -> LyricsFailureClassification.TRANSIENT_ERROR
    !hasSearchableMetadata -> LyricsFailureClassification.INCOMPLETE_METADATA
    else -> LyricsFailureClassification.DEFINITE_NOT_FOUND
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
