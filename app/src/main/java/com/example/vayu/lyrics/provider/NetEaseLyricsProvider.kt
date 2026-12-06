package com.example.vayu.lyrics.provider

import com.example.vayu.lyrics.model.LyricsCandidate
import com.example.vayu.lyrics.model.LyricsPayload
import com.example.vayu.lyrics.model.LyricsQuery
import com.example.vayu.lyrics.model.MatchQuality
import com.example.vayu.lyrics.parser.LrcParser
import com.example.vayu.lyrics.parser.LyricsNormalizer
import kotlinx.coroutines.CancellationException
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Isolated adapter for NetEase Cloud Music's undocumented endpoints.
 * Any upstream format change, encryption, or anti-bot block returns NotFound/Error
 * without affecting other providers or playback.
 */
@Singleton
class NetEaseLyricsProvider @Inject constructor(
    private val okHttpClient: OkHttpClient,
) : LyricsProvider {

    override val id: String = PROVIDER_ID
    override val displayName: String = "NetEase Cloud Music"
    override val description: String = "Unofficial, may break · synced lyrics catalog"
    override val isUnofficial: Boolean = true

    override suspend fun fetchLyrics(query: LyricsQuery): ProviderFetchResult {
        val searchResult = searchMatchingSongs(query, strictOnly = true)
        val songs = when (searchResult) {
            is SearchOutcome.Error -> {
                return ProviderFetchResult.Error(
                    isNetworkUnavailable = searchResult.isNetworkUnavailable,
                    isTransient = searchResult.isTransient,
                    message = searchResult.message,
                )
            }
            is SearchOutcome.Success -> searchResult.songs
        }

        val bestSong = songs.firstOrNull() ?: return ProviderFetchResult.NotFound
        return fetchSongLyricById(bestSong)
    }

    override suspend fun searchCandidates(query: LyricsQuery): List<LyricsCandidate> {
        val searchResult = searchMatchingSongs(query, strictOnly = false)
        if (searchResult !is SearchOutcome.Success) return emptyList()

        val candidates = mutableListOf<LyricsCandidate>()
        for (song in searchResult.songs.take(MAX_CANDIDATE_LYRIC_FETCHES)) {
            val fetched = fetchSongLyricById(song)
            if (fetched is ProviderFetchResult.Found) {
                candidates += LyricsCandidate(
                    id = "${PROVIDER_ID}_${song.id}",
                    title = song.title,
                    artist = song.artist,
                    album = song.album,
                    durationMs = song.durationMs,
                    isSynced = fetched.payload.hasSynced,
                    isInstrumental = fetched.payload.isInstrumental,
                    matchQuality = song.matchQuality,
                    sourceId = PROVIDER_ID,
                    sourceLabel = displayName,
                    payload = fetched.payload,
                )
            }
        }
        return candidates
    }

    private suspend fun searchMatchingSongs(
        query: LyricsQuery,
        strictOnly: Boolean,
    ): SearchOutcome {
        val cleanTitle = LyricsNormalizer.cleanTitleForSearch(query.title)
        val primaryArtist = LyricsNormalizer.extractPrimaryArtist(query.artist)
        if (cleanTitle.isBlank() ||
            primaryArtist.isBlank() ||
            primaryArtist.equals("Unknown Artist", ignoreCase = true)
        ) {
            return SearchOutcome.Success(emptyList())
        }

        val body = FormBody.Builder()
            .add("s", "$cleanTitle $primaryArtist")
            .add("type", "1")
            .add("offset", "0")
            .add("limit", SEARCH_LIMIT.toString())
            .build()

        val request = Request.Builder()
            .url(CLOUDSEARCH_URL)
            .header("Referer", REFERER)
            .header("Cookie", COOKIE_OS_PC)
            .header("User-Agent", USER_AGENT)
            .post(body)
            .build()

        return try {
            okHttpClient.executeCancellable(request).use { response ->
                if (!response.isSuccessful) {
                    return SearchOutcome.Error(
                        isNetworkUnavailable = false,
                        isTransient = isTransientHttpStatus(response.code),
                        message = "HTTP ${response.code}",
                    )
                }
                val rawJson = response.body?.string().orEmpty()
                val songs = parseSearchResults(rawJson, query, strictOnly)
                SearchOutcome.Success(songs)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            SearchOutcome.Error(
                isNetworkUnavailable = t.isOfflineOrNetworkFailure(),
                isTransient = t.isTransientIoFailure(),
                message = t.message,
            )
        }
    }

    internal fun parseSearchResults(
        rawJson: String,
        query: LyricsQuery,
        strictOnly: Boolean,
    ): List<NetEaseSongMatch> {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        if (root.optInt("code", -1) != 200) return emptyList()
        // If NetEase returns an encrypted string instead of JSONObject for `result`, bail cleanly.
        val resultObj = root.optJSONObject("result") ?: return emptyList()
        val songsArray = resultObj.optJSONArray("songs") ?: return emptyList()

        val matches = buildList {
            for (i in 0 until songsArray.length()) {
                val song = songsArray.optJSONObject(i) ?: continue
                val id = song.optLong("id", 0L)
                if (id <= 0L) continue
                val name = song.optString("name").trim()
                val durationMs = song.optLong("dt", 0L).takeIf { it > 0L }
                val artists = extractArtistNames(song.optJSONArray("ar"))
                val album = song.optJSONObject("al")?.optString("name")?.trim()?.takeIf { it.isNotEmpty() }

                val quality = LyricsNormalizer.evaluateMatch(
                    queryTitle = query.title,
                    queryArtist = query.artist,
                    queryDurationMs = query.durationMs,
                    candidateTitle = name,
                    candidateArtist = artists,
                    candidateDurationMs = durationMs,
                    requireDurationWhenPresent = true,
                ) ?: if (strictOnly) {
                    continue
                } else {
                    MatchQuality.FALLBACK
                }

                add(
                    NetEaseSongMatch(
                        id = id,
                        title = name,
                        artist = artists,
                        album = album,
                        durationMs = durationMs,
                        matchQuality = quality,
                    ),
                )
            }
        }

        return matches.sortedBy { it.matchQuality.ordinal }
    }

    private suspend fun fetchSongLyricById(song: NetEaseSongMatch): ProviderFetchResult {
        val url = LYRIC_URL.toHttpUrl().newBuilder()
            .addQueryParameter("id", song.id.toString())
            .addQueryParameter("lv", "1")
            .addQueryParameter("kv", "1")
            .addQueryParameter("tv", "-1")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Referer", REFERER)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        return try {
            okHttpClient.executeCancellable(request).use { response ->
                if (isDefiniteNotFoundHttpStatus(response.code)) {
                    return ProviderFetchResult.NotFound
                }
                if (!response.isSuccessful) {
                    return ProviderFetchResult.Error(
                        isNetworkUnavailable = false,
                        isTransient = isTransientHttpStatus(response.code),
                        message = "HTTP ${response.code}",
                    )
                }
                val rawJson = response.body?.string().orEmpty()
                val payload = parseLyricResponse(rawJson, song.matchQuality)
                    ?: return ProviderFetchResult.NotFound
                ProviderFetchResult.Found(payload)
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

    internal fun parseLyricResponse(
        rawJson: String,
        matchQuality: MatchQuality,
    ): LyricsPayload? {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
        if (root.optInt("code", -1) != 200) return null
        if (root.optBoolean("pureMusic", false)) {
            return LyricsPayload(
                isInstrumental = true,
                sourceId = PROVIDER_ID,
                sourceLabel = displayName,
                matchQuality = matchQuality,
            )
        }

        val rawLrc = root.optJSONObject("lrc")
            ?.optString("lyric")
            ?.trim()
            ?.takeIf { it.isNotEmpty() && it != "null" }
            ?: return null

        val parsed = LrcParser.parse(rawLrc)
        val nonBlankLines = if (parsed.lines.isNotEmpty()) {
            parsed.lines.map { it.text }.filter { it.isNotBlank() }
        } else {
            LrcParser.parsePlainLines(rawLrc)
        }
        if (nonBlankLines.isEmpty()) return null

        if (nonBlankLines.size <= 2 && nonBlankLines.any { it.contains("纯音乐") }) {
            return LyricsPayload(
                isInstrumental = true,
                sourceId = PROVIDER_ID,
                sourceLabel = displayName,
                matchQuality = matchQuality,
            )
        }

        val hasSynced = parsed.lines.any { it.text.isNotBlank() }
        return LyricsPayload(
            plainText = if (hasSynced) parsed.plainText.ifBlank { null } else nonBlankLines.joinToString("\n"),
            syncedLrc = if (hasSynced) rawLrc else null,
            sourceId = PROVIDER_ID,
            sourceLabel = displayName,
            matchQuality = matchQuality,
        )
    }

    private fun extractArtistNames(array: JSONArray?): String {
        if (array == null) return ""
        val names = buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val name = item.optString("name").trim()
                if (name.isNotEmpty()) add(name)
            }
        }
        return names.joinToString(", ")
    }

    internal data class NetEaseSongMatch(
        val id: Long,
        val title: String,
        val artist: String,
        val album: String?,
        val durationMs: Long?,
        val matchQuality: MatchQuality,
    )

    private sealed interface SearchOutcome {
        data class Success(val songs: List<NetEaseSongMatch>) : SearchOutcome
        data class Error(
            val isNetworkUnavailable: Boolean,
            val isTransient: Boolean,
            val message: String?,
        ) : SearchOutcome
    }

    companion object {
        const val PROVIDER_ID = "netease"
        private const val CLOUDSEARCH_URL = "https://music.163.com/api/cloudsearch/pc"
        private const val LYRIC_URL = "https://music.163.com/api/song/lyric"
        private const val REFERER = "https://music.163.com/"
        private const val COOKIE_OS_PC = "os=pc"
        private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36"
        private const val SEARCH_LIMIT = 6
        private const val MAX_CANDIDATE_LYRIC_FETCHES = 3
    }
}
