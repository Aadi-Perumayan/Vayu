package com.example.vayu.lyrics.embedded

import android.net.Uri
import com.example.vayu.lyrics.model.LyricsCandidate
import com.example.vayu.lyrics.model.LyricsQuery
import com.example.vayu.lyrics.model.MatchQuality
import com.example.vayu.lyrics.provider.LyricsProvider
import com.example.vayu.lyrics.provider.ProviderFetchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EmbeddedLyricsProvider @Inject constructor(
    private val reader: EmbeddedLyricsReader,
) : LyricsProvider {

    override val id: String = PROVIDER_ID
    override val displayName: String = "Embedded tags"
    override val description: String = "Reads ID3 USLT/SYLT and FLAC/Vorbis LYRICS tags inside your audio files"
    override val isNetworkBacked: Boolean = false

    override suspend fun fetchLyrics(query: LyricsQuery): ProviderFetchResult = withContext(Dispatchers.IO) {
        val payload = reader.readLyrics(Uri.parse(query.contentUri), query.format)
            ?: return@withContext ProviderFetchResult.NotFound
        ProviderFetchResult.Found(payload)
    }

    override suspend fun searchCandidates(query: LyricsQuery): List<LyricsCandidate> {
        val result = fetchLyrics(query)
        return if (result is ProviderFetchResult.Found) {
            listOf(
                LyricsCandidate(
                    id = "${id}_${query.mediaStoreId}",
                    title = query.title,
                    artist = query.artist,
                    album = query.album,
                    durationMs = query.durationMs,
                    isSynced = result.payload.hasSynced,
                    matchQuality = MatchQuality.EXACT,
                    sourceId = id,
                    sourceLabel = result.payload.sourceLabel,
                    payload = result.payload,
                ),
            )
        } else {
            emptyList()
        }
    }

    companion object {
        const val PROVIDER_ID = "embedded"
    }
}
