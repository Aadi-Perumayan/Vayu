package com.example.vayu.lyrics.provider

import com.example.vayu.lyrics.model.LyricsCandidate
import com.example.vayu.lyrics.model.LyricsPayload
import com.example.vayu.lyrics.model.LyricsQuery
import com.example.vayu.lyrics.model.MatchQuality
import com.example.vayu.lyrics.parser.LrcParser
import com.example.vayu.lyrics.parser.LyricsNormalizer
import kotlinx.coroutines.CancellationException
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToLong

@Singleton
class LrcLibProvider @Inject constructor(
    private val okHttpClient: OkHttpClient,
) : LyricsProvider {

    override val id: String = PROVIDER_ID
    override val displayName: String = "LRCLIB"
    override val description: String = "Open lyrics database with synced & plain lyrics"

    override suspend fun fetchLyrics(query: LyricsQuery): ProviderFetchResult {
        val variants = LyricsNormalizer.buildSearchVariants(
            rawTitle = query.title,
            rawArtist = query.artist,
            rawAlbum = query.album,
        )
        if (variants.isEmpty()) return ProviderFetchResult.NotFound

        var sawNetworkError = false
        var sawTransientError = false
        var lastErrorMessage: String? = null

        // 1. Exact / normalized /get attempt on first variant
        val primaryVariant = variants.first()
        when (val exactResult = fetchExactGet(query, primaryVariant.title, primaryVariant.artist, primaryVariant.album)) {
            is ProviderFetchResult.Found -> return exactResult
            is ProviderFetchResult.Error -> {
                sawNetworkError = sawNetworkError || exactResult.isNetworkUnavailable
                sawTransientError = sawTransientError || exactResult.isTransient
                lastErrorMessage = exactResult.message
            }
            ProviderFetchResult.NotFound -> Unit
        }

        // 2. Fallback /search attempt using primary artist + cleaned title
        val searchVariant = variants.last()
        return when (val searchResult = fetchBestFromSearch(query, searchVariant.title, searchVariant.artist)) {
            is ProviderFetchResult.Found -> searchResult
            is ProviderFetchResult.Error -> searchResult
            ProviderFetchResult.NotFound -> {
                if (sawNetworkError || sawTransientError) {
                    ProviderFetchResult.Error(
                        isNetworkUnavailable = sawNetworkError,
                        isTransient = sawTransientError || sawNetworkError,
                        message = lastErrorMessage,
                    )
                } else {
                    ProviderFetchResult.NotFound
                }
            }
        }
    }

    override suspend fun searchCandidates(query: LyricsQuery): List<LyricsCandidate> {
        val cleanTitle = LyricsNormalizer.cleanTitleForSearch(query.title)
        val primaryArtist = LyricsNormalizer.extractPrimaryArtist(query.artist)
        if (cleanTitle.isBlank() || primaryArtist.isBlank() ||
            primaryArtist.equals("Unknown Artist", ignoreCase = true)
        ) {
            return emptyList()
        }

        val url = SEARCH_URL.toHttpUrl().newBuilder()
            .addQueryParameter("track_name", cleanTitle)
            .addQueryParameter("artist_name", primaryArtist)
            .build()

        val jsonText = executeGetText(url.toString())?.getOrNull() ?: return emptyList()
        return parseCandidateArray(jsonText, query, strictMatch = false)
    }

    private suspend fun fetchExactGet(
        query: LyricsQuery,
        trackName: String,
        artistName: String,
        albumName: String?,
    ): ProviderFetchResult {
        val urlBuilder = GET_URL.toHttpUrl().newBuilder()
            .addQueryParameter("track_name", trackName)
            .addQueryParameter("artist_name", artistName)
        if (!albumName.isNullOrBlank()) {
            urlBuilder.addQueryParameter("album_name", albumName)
        }
        if (query.durationMs > 0L) {
            urlBuilder.addQueryParameter("duration", (query.durationMs / 1000.0).roundToLong().toString())
        }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        return try {
            okHttpClient.executeCancellable(request).use { response ->
                when {
                    isDefiniteNotFoundHttpStatus(response.code) -> ProviderFetchResult.NotFound
                    isTransientHttpStatus(response.code) -> ProviderFetchResult.Error(
                        isNetworkUnavailable = false,
                        isTransient = true,
                        message = "HTTP ${response.code}",
                    )
                    !response.isSuccessful -> ProviderFetchResult.Error(
                        isNetworkUnavailable = false,
                        isTransient = false,
                        message = "HTTP ${response.code}",
                    )
                    else -> {
                        val body = response.body?.string().orEmpty()
                        val obj = runCatching { JSONObject(body) }.getOrNull()
                            ?: return ProviderFetchResult.Error(
                                isNetworkUnavailable = false,
                                isTransient = true,
                                message = "Invalid LRCLIB response",
                            )
                        val candidate = parseSingleEntry(obj, query, strictMatch = true)
                            ?: return ProviderFetchResult.NotFound
                        ProviderFetchResult.Found(candidate.payload)
                    }
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            ProviderFetchResult.Error(
                isNetworkUnavailable = t.isOfflineOrNetworkFailure(),
                isTransient = t.isTransientIoFailure(),
                message = t.message,
            )
        }
    }

    private suspend fun fetchBestFromSearch(
        query: LyricsQuery,
        trackName: String,
        artistName: String,
    ): ProviderFetchResult {
        val url = SEARCH_URL.toHttpUrl().newBuilder()
            .addQueryParameter("track_name", trackName)
            .addQueryParameter("artist_name", artistName)
            .build()

        val result = executeGetText(url.toString()) ?: return ProviderFetchResult.NotFound
        return result.fold(
            onSuccess = { body ->
                val candidates = parseCandidateArray(body, query, strictMatch = true)
                val best = candidates.firstOrNull()
                if (best != null) {
                    ProviderFetchResult.Found(best.payload)
                } else {
                    ProviderFetchResult.NotFound
                }
            },
            onFailure = { t ->
                val httpErr = t as? HttpStatusException
                ProviderFetchResult.Error(
                    isNetworkUnavailable = t.isOfflineOrNetworkFailure(),
                    isTransient = httpErr?.isTransient ?: t.isTransientIoFailure(),
                    message = t.message,
                )
            },
        )
    }

    private suspend fun executeGetText(url: String): Result<String>? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        return try {
            okHttpClient.executeCancellable(request).use { response ->
                when {
                    isDefiniteNotFoundHttpStatus(response.code) -> null
                    isTransientHttpStatus(response.code) -> Result.failure(
                        HttpStatusException(response.code, isTransient = true),
                    )
                    !response.isSuccessful -> Result.failure(
                        HttpStatusException(response.code, isTransient = false),
                    )
                    else -> Result.success(response.body?.string().orEmpty())
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private class HttpStatusException(
        val code: Int,
        val isTransient: Boolean,
    ) : IllegalStateException("HTTP $code")

    internal fun parseCandidateArray(
        jsonText: String,
        query: LyricsQuery,
        strictMatch: Boolean,
    ): List<LyricsCandidate> {
        val array = runCatching { JSONArray(jsonText) }.getOrNull() ?: return emptyList()
        val parsed = buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                parseSingleEntry(obj, query, strictMatch)?.let(::add)
            }
        }
        return parsed.sortedWith(
            compareBy<LyricsCandidate>(
                { it.matchQuality.ordinal },
                { !it.isSynced },
                { !it.isInstrumental },
            ),
        )
    }

    internal fun parseSingleEntry(
        obj: JSONObject,
        query: LyricsQuery,
        strictMatch: Boolean,
    ): LyricsCandidate? {
        val id = obj.optLong("id", 0L)
        val trackName = obj.optString("trackName").trim()
        val artistName = obj.optString("artistName").trim()
        val albumName = obj.optString("albumName").trim().takeIf { it.isNotEmpty() && it != "null" }
        val durationSec = obj.optDouble("duration", Double.NaN)
        val durationMs = if (!durationSec.isNaN() && durationSec > 0.0) {
            (durationSec * 1000.0).roundToLong()
        } else {
            null
        }
        val instrumental = obj.optBoolean("instrumental", false)
        val syncedRaw = obj.optString("syncedLyrics")
            .takeIf { it.isNotBlank() && it != "null" }
        val plainRaw = obj.optString("plainLyrics")
            .takeIf { it.isNotBlank() && it != "null" }

        if (!instrumental && syncedRaw == null && plainRaw == null) return null

        val matchQuality = LyricsNormalizer.evaluateMatch(
            queryTitle = query.title,
            queryArtist = query.artist,
            queryDurationMs = query.durationMs,
            candidateTitle = trackName,
            candidateArtist = artistName,
            candidateDurationMs = durationMs,
            requireDurationWhenPresent = strictMatch,
        ) ?: if (strictMatch) {
            return null
        } else {
            MatchQuality.FALLBACK
        }

        val derivedPlain = if (syncedRaw != null) {
            LrcParser.parse(syncedRaw).plainText.ifBlank { plainRaw }
        } else {
            plainRaw
        }

        val payload = LyricsPayload(
            plainText = if (instrumental) null else derivedPlain,
            syncedLrc = if (instrumental) null else syncedRaw,
            isInstrumental = instrumental,
            sourceId = PROVIDER_ID,
            sourceLabel = displayName,
            matchQuality = matchQuality,
        )

        return LyricsCandidate(
            id = "${PROVIDER_ID}_$id",
            title = trackName.ifBlank { query.title },
            artist = artistName.ifBlank { query.artist },
            album = albumName,
            durationMs = durationMs,
            isSynced = payload.hasSynced,
            isInstrumental = instrumental,
            matchQuality = matchQuality,
            sourceId = PROVIDER_ID,
            sourceLabel = displayName,
            payload = payload,
        )
    }

    companion object {
        const val PROVIDER_ID = "lrclib"
        private const val GET_URL = "https://lrclib.net/api/get"
        private const val SEARCH_URL = "https://lrclib.net/api/search"
        private const val USER_AGENT = "Vayu/1.0 (Android local music player)"
    }
}
