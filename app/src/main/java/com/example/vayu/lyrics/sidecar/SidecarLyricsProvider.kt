package com.example.vayu.lyrics.sidecar

import com.example.vayu.lyrics.model.LyricsCandidate
import com.example.vayu.lyrics.model.LyricsPayload
import com.example.vayu.lyrics.model.LyricsQuery
import com.example.vayu.lyrics.model.MatchQuality
import com.example.vayu.lyrics.parser.LrcParser
import com.example.vayu.lyrics.provider.LyricsProvider
import com.example.vayu.lyrics.provider.ProviderFetchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.Charset
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SidecarLyricsProvider @Inject constructor(
    private val fileLocator: TrackFileLocator,
) : LyricsProvider {

    override val id: String = PROVIDER_ID
    override val displayName: String = "Sidecar .lrc / .txt"
    override val description: String = "Reads matching .lrc or .txt files next to your audio (requires All files access)"
    override val isNetworkBacked: Boolean = false

    override suspend fun fetchLyrics(query: LyricsQuery): ProviderFetchResult = withContext(Dispatchers.IO) {
        if (!fileLocator.hasAllFilesAccess()) {
            return@withContext ProviderFetchResult.NotFound
        }

        val audioFile = fileLocator.resolveAudioFile(
            contentUri = query.contentUri,
            relativePath = query.relativePath,
            displayName = query.displayName,
        ) ?: return@withContext ProviderFetchResult.NotFound

        val parentDir = audioFile.parentFile ?: return@withContext ProviderFetchResult.NotFound
        val stem = audioFile.nameWithoutExtension
        if (stem.isBlank()) return@withContext ProviderFetchResult.NotFound

        val lrcFile = findMatchingSidecar(parentDir, stem, "lrc")
        if (lrcFile != null) {
            val payload = readSidecarFile(lrcFile, preferSynced = true)
            if (payload != null) return@withContext ProviderFetchResult.Found(payload)
        }

        val txtFile = findMatchingSidecar(parentDir, stem, "txt")
        if (txtFile != null) {
            val payload = readSidecarFile(txtFile, preferSynced = false)
            if (payload != null) return@withContext ProviderFetchResult.Found(payload)
        }

        ProviderFetchResult.NotFound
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

    private fun findMatchingSidecar(parentDir: File, stem: String, ext: String): File? {
        val direct = File(parentDir, "$stem.$ext")
        if (direct.isFile && direct.canRead()) return direct
        val targetName = "$stem.$ext"
        return parentDir.listFiles()?.firstOrNull { file ->
            file.isFile && file.canRead() && file.name.equals(targetName, ignoreCase = true)
        }
    }

    private fun readSidecarFile(file: File, preferSynced: Boolean): LyricsPayload? {
        if (file.length() <= 0L || file.length() > MAX_SIDECAR_BYTES) return null
        val raw = runCatching { decodeTextBytes(file.readBytes()) }.getOrNull()?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return null

        val parsed = LrcParser.parse(raw)
        val hasSynced = parsed.lines.any { it.text.isNotBlank() }
        return if (hasSynced || (preferSynced && LrcParser.isSyncedLrc(raw))) {
            LyricsPayload(
                plainText = parsed.plainText.ifBlank { null },
                syncedLrc = raw,
                sourceId = id,
                sourceLabel = "Sidecar (${file.name})",
                matchQuality = MatchQuality.EXACT,
            )
        } else {
            LyricsPayload(
                plainText = raw,
                syncedLrc = null,
                sourceId = id,
                sourceLabel = "Sidecar (${file.name})",
                matchQuality = MatchQuality.EXACT,
            )
        }
    }

    private fun decodeTextBytes(bytes: ByteArray): String {
        if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        ) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2) {
            if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
                return String(bytes, 2, bytes.size - 2, Charset.forName("UTF-16LE"))
            }
            if (bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
                return String(bytes, 2, bytes.size - 2, Charset.forName("UTF-16BE"))
            }
        }
        return String(bytes, Charsets.UTF_8)
    }

    companion object {
        const val PROVIDER_ID = "sidecar"
        private const val MAX_SIDECAR_BYTES = 512L * 1024L
    }
}
