package com.example.vayu.lyrics.provider

import com.example.vayu.lyrics.model.LyricsCandidate
import com.example.vayu.lyrics.model.LyricsPayload
import com.example.vayu.lyrics.model.LyricsQuery
import com.example.vayu.lyrics.model.MatchQuality
import com.example.vayu.lyrics.parser.LyricsNormalizer
import kotlinx.coroutines.CancellationException
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LyricsOvhProvider @Inject constructor(
    private val okHttpClient: OkHttpClient,
) : LyricsProvider {

    override val id: String = PROVIDER_ID
    override val displayName: String = "lyrics.ovh"
    override val description: String = "Last-resort fallback for plain-text lyrics"
    override val supportsSynced: Boolean = false

    override suspend fun fetchLyrics(query: LyricsQuery): ProviderFetchResult {
        val cleanTitle = LyricsNormalizer.cleanTitleForSearch(query.title)
        val primaryArtist = LyricsNormalizer.extractPrimaryArtist(query.artist)
        if (cleanTitle.isBlank() ||
            primaryArtist.isBlank() ||
            primaryArtist.equals("Unknown Artist", ignoreCase = true)
        ) {
            return ProviderFetchResult.NotFound
        }

        val url = BASE_URL.toHttpUrl().newBuilder()
            .addPathSegment(primaryArtist)
            .addPathSegment(cleanTitle)
            .build()

        val request = Request.Builder()
            .url(url)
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
                            ?: return ProviderFetchResult.NotFound
                        val text = obj.optString("lyrics")
                            .replace("\r\n", "\n")
                            .trim()
                            .takeIf { it.isNotEmpty() && it != "null" }
                            ?: return ProviderFetchResult.NotFound

                        ProviderFetchResult.Found(
                            LyricsPayload(
                                plainText = text,
                                syncedLrc = null,
                                sourceId = PROVIDER_ID,
                                sourceLabel = displayName,
                                matchQuality = MatchQuality.FALLBACK,
                            ),
                        )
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

    override suspend fun searchCandidates(query: LyricsQuery): List<LyricsCandidate> {
        val result = fetchLyrics(query)
        return if (result is ProviderFetchResult.Found) {
            listOf(
                LyricsCandidate(
                    id = "${PROVIDER_ID}_${query.mediaStoreId}",
                    title = LyricsNormalizer.cleanTitleForSearch(query.title),
                    artist = LyricsNormalizer.extractPrimaryArtist(query.artist),
                    isSynced = false,
                    matchQuality = MatchQuality.FALLBACK,
                    sourceId = PROVIDER_ID,
                    sourceLabel = displayName,
                    payload = result.payload,
                ),
            )
        } else {
            emptyList()
        }
    }

    companion object {
        const val PROVIDER_ID = "lyrics_ovh"
        private const val BASE_URL = "https://api.lyrics.ovh/v1"
        private const val USER_AGENT = "Vayu/1.0 (Android local music player)"
    }
}
