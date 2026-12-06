package com.example.vayu.lyrics.provider

import com.example.vayu.lyrics.model.LyricsCandidate
import com.example.vayu.lyrics.model.LyricsPayload
import com.example.vayu.lyrics.model.LyricsQuery
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

sealed interface ProviderFetchResult {
    data class Found(
        val payload: LyricsPayload,
    ) : ProviderFetchResult

    data object NotFound : ProviderFetchResult

    data class Error(
        val isNetworkUnavailable: Boolean = false,
        val isTransient: Boolean = true,
        val message: String? = null,
    ) : ProviderFetchResult
}

interface LyricsProvider {
    val id: String
    val displayName: String
    val description: String
    val isUnofficial: Boolean get() = false
    val supportsSynced: Boolean get() = true
    val isNetworkBacked: Boolean get() = true

    suspend fun fetchLyrics(query: LyricsQuery): ProviderFetchResult

    suspend fun searchCandidates(query: LyricsQuery): List<LyricsCandidate>
}

internal fun isTransientHttpStatus(code: Int): Boolean =
    code == 408 || code == 429 || code in 500..599

internal fun isDefiniteNotFoundHttpStatus(code: Int): Boolean =
    code == 404 || code == 410

internal fun Throwable.isOfflineOrNetworkFailure(): Boolean =
    this is UnknownHostException ||
        this is ConnectException ||
        this is NoRouteToHostException ||
        this is SocketException ||
        this is InterruptedIOException ||
        this is SSLException

internal fun Throwable.isTransientIoFailure(): Boolean =
    this is IOException || isOfflineOrNetworkFailure()
