package com.example.vayu.lyrics.repository

import com.example.vayu.data.local.db.LyricsContentEntity
import com.example.vayu.data.local.db.LyricsDao
import com.example.vayu.data.local.db.TrackLyricsJoined
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.lyrics.model.LyricsCandidate
import com.example.vayu.lyrics.model.LyricsPayload
import com.example.vayu.lyrics.model.LyricsProviderInfo
import com.example.vayu.lyrics.model.LyricsQuery
import com.example.vayu.lyrics.model.MatchQuality
import com.example.vayu.lyrics.parser.LrcParser
import com.example.vayu.lyrics.provider.LyricsProvider
import com.example.vayu.lyrics.provider.ProviderFetchResult
import com.example.vayu.lyrics.provider.isOfflineOrNetworkFailure
import com.example.vayu.lyrics.provider.isTransientIoFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LyricsRepositoryImpl internal constructor(
    private val lyricsDao: LyricsDao,
    private val preferencesRepository: PreferencesRepository,
    private val providers: List<LyricsProvider>,
    private val clockMs: () -> Long,
) : LyricsRepository {

    @Inject
    constructor(
        lyricsDao: LyricsDao,
        preferencesRepository: PreferencesRepository,
        providers: Set<@JvmSuppressWildcards LyricsProvider>,
    ) : this(
        lyricsDao = lyricsDao,
        preferencesRepository = preferencesRepository,
        providers = providers.toList(),
        clockMs = System::currentTimeMillis,
    )

    private val providerById: Map<String, LyricsProvider> = providers.associateBy { it.id }

    override val providerInfos: Flow<List<LyricsProviderInfo>> = combine(
        preferencesRepository.lyricsProviderOrder,
        preferencesRepository.disabledLyricsProviders,
    ) { order, disabled ->
        val orderedIds = buildList {
            order.forEach { if (it in providerById) add(it) }
            providerById.keys.forEach { if (it !in this) add(it) }
        }
        orderedIds.mapNotNull { id ->
            val provider = providerById[id] ?: return@mapNotNull null
            LyricsProviderInfo(
                id = provider.id,
                displayName = provider.displayName,
                description = provider.description,
                isUnofficial = provider.isUnofficial,
                isEnabled = id !in disabled,
            )
        }
    }

    override suspend fun resolveLyrics(
        query: LyricsQuery,
        forceRefresh: Boolean,
    ): LyricsResolutionOutcome = withContext(Dispatchers.IO) {
        val now = clockMs()
        val cached = lyricsDao.getTrackLyrics(query.mediaStoreId)

        if (cached != null) {
            if (cached.isUserProvided == true && cached.status == STATUS_FOUND) {
                return@withContext cached.toPayload()?.let { LyricsResolutionOutcome.Loaded(it) }
                    ?: LyricsResolutionOutcome.NotFound
            }

            if (!forceRefresh) {
                when (cached.status) {
                    STATUS_INSTRUMENTAL -> return@withContext LyricsResolutionOutcome.Instrumental
                    STATUS_NOT_FOUND -> {
                        if (now - cached.lastCheckedAtMs < NEGATIVE_CACHE_TTL_MS) {
                            return@withContext LyricsResolutionOutcome.NotFound
                        }
                    }
                    STATUS_FOUND -> {
                        val payload = cached.toPayload()
                        if (payload != null) {
                            val needsSyncedUpgrade = !payload.hasSynced &&
                                (now - cached.lastCheckedAtMs >= PLAIN_UPGRADE_RETRY_MS)
                            if (!needsSyncedUpgrade) {
                                return@withContext LyricsResolutionOutcome.Loaded(payload)
                            }
                        }
                    }
                }
            }
        }

        val cachedPlainFallback = if (cached?.status == STATUS_FOUND && cached.syncedLrc.isNullOrBlank()) {
            cached.toPayload()
        } else {
            null
        }

        val activeProviders = resolveOrderedEnabledProviders()
        var bestPlainFallback: LyricsPayload? = null
        var sawNetworkUnavailable = false
        var sawTransientFailure = false
        var lastErrorMessage: String? = null
        val hasSearchableMetadata = query.hasSearchableOnlineMetadata()

        for (provider in activeProviders) {
            // If we already found a plain-text result from an earlier provider (or cache),
            // skip plain-only providers so we don't waste requests or downgrade.
            if ((bestPlainFallback != null || cachedPlainFallback != null) && !provider.supportsSynced) {
                continue
            }

            if (provider.isNetworkBacked && !hasSearchableMetadata) {
                continue
            }

            val result = try {
                provider.fetchLyrics(query)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                ProviderFetchResult.Error(
                    isNetworkUnavailable = t.isOfflineOrNetworkFailure(),
                    isTransient = t.isTransientIoFailure() || t !is IllegalArgumentException,
                    message = t.message,
                )
            }

            when (result) {
                is ProviderFetchResult.Found -> {
                    val payload = result.payload
                    if (payload.isInstrumental) {
                        saveOutcomeToCache(query.mediaStoreId, payload, now)
                        return@withContext LyricsResolutionOutcome.Instrumental
                    }
                    if (payload.hasSynced) {
                        saveOutcomeToCache(query.mediaStoreId, payload, now)
                        return@withContext LyricsResolutionOutcome.Loaded(payload)
                    }
                    if (payload.hasPlain) {
                        if (!provider.isNetworkBacked) {
                            // Local embedded/sidecar lyrics resolve immediately without network use.
                            saveOutcomeToCache(query.mediaStoreId, payload, now)
                            return@withContext LyricsResolutionOutcome.Loaded(payload)
                        }
                        if (bestPlainFallback == null) {
                            bestPlainFallback = payload
                        }
                    }
                }
                is ProviderFetchResult.Error -> {
                    if (result.isNetworkUnavailable) {
                        sawNetworkUnavailable = true
                    }
                    if (result.isTransient || result.isNetworkUnavailable) {
                        sawTransientFailure = true
                    }
                    if (!result.message.isNullOrBlank()) {
                        lastErrorMessage = result.message
                    }
                }
                ProviderFetchResult.NotFound -> Unit
            }
        }

        if (bestPlainFallback != null) {
            saveOutcomeToCache(query.mediaStoreId, bestPlainFallback, now)
            return@withContext LyricsResolutionOutcome.Loaded(bestPlainFallback)
        }

        if (cachedPlainFallback != null) {
            // Keep existing cached plain lyrics if no synced upgrade succeeded.
            if (!sawNetworkUnavailable && !sawTransientFailure) {
                saveOutcomeToCache(query.mediaStoreId, cachedPlainFallback, now)
            }
            return@withContext LyricsResolutionOutcome.Loaded(cachedPlainFallback)
        }

        when (
            classifyLyricsFailure(
                hasSearchableMetadata = hasSearchableMetadata,
                sawNetworkUnavailable = sawNetworkUnavailable,
                sawTransientFailure = sawTransientFailure,
            )
        ) {
            LyricsFailureClassification.OFFLINE -> LyricsResolutionOutcome.Offline
            LyricsFailureClassification.TRANSIENT_ERROR -> LyricsResolutionOutcome.TransientError(
                message = lastErrorMessage,
                incompleteMetadata = false,
            )
            LyricsFailureClassification.INCOMPLETE_METADATA -> LyricsResolutionOutcome.TransientError(
                message = "Missing track metadata",
                incompleteMetadata = true,
            )
            LyricsFailureClassification.DEFINITE_NOT_FOUND -> {
                lyricsDao.saveTrackLyrics(
                    mediaStoreId = query.mediaStoreId,
                    status = STATUS_NOT_FOUND,
                    lastCheckedAtMs = now,
                    matchQuality = null,
                    content = null,
                )
                LyricsResolutionOutcome.NotFound
            }
        }
    }

    override suspend fun searchAllCandidates(query: LyricsQuery): List<LyricsCandidate> =
        withContext(Dispatchers.IO) {
            val activeProviders = resolveOrderedEnabledProviders()
            val all = mutableListOf<LyricsCandidate>()
            for (provider in activeProviders) {
                runCatching { provider.searchCandidates(query) }
                    .getOrNull()
                    ?.let(all::addAll)
            }
            all.distinctBy { it.id }
                .sortedWith(
                    compareBy<LyricsCandidate>(
                        { !it.isSynced },
                        { it.matchQuality.ordinal },
                    ),
                )
        }

    override suspend fun selectCandidate(
        query: LyricsQuery,
        candidate: LyricsCandidate,
    ): LyricsResolutionOutcome = withContext(Dispatchers.IO) {
        val now = clockMs()
        val userPayload = candidate.payload.copy(
            sourceLabel = "${candidate.sourceLabel} (selected)",
            isUserProvided = true,
            matchQuality = candidate.matchQuality,
        )
        saveOutcomeToCache(query.mediaStoreId, userPayload, now)
        if (userPayload.isInstrumental) {
            LyricsResolutionOutcome.Instrumental
        } else {
            LyricsResolutionOutcome.Loaded(userPayload)
        }
    }

    override suspend fun saveUserLyrics(
        query: LyricsQuery,
        rawText: String,
        sourceId: String,
        sourceLabel: String,
    ): LyricsResolutionOutcome = withContext(Dispatchers.IO) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return@withContext LyricsResolutionOutcome.NotFound

        val parsed = LrcParser.parse(trimmed)
        val isSynced = parsed.lines.any { it.text.isNotBlank() }
        val payload = LyricsPayload(
            plainText = if (isSynced) parsed.plainText.ifBlank { trimmed } else trimmed,
            syncedLrc = if (isSynced) trimmed else null,
            isInstrumental = false,
            sourceId = sourceId,
            sourceLabel = sourceLabel,
            matchQuality = MatchQuality.USER,
            isUserProvided = true,
        )
        saveOutcomeToCache(query.mediaStoreId, payload, clockMs())
        LyricsResolutionOutcome.Loaded(payload)
    }

    override suspend fun setProviderEnabled(providerId: String, enabled: Boolean) {
        preferencesRepository.setLyricsProviderEnabled(providerId, enabled)
    }

    override suspend fun moveProvider(providerId: String, delta: Int) {
        val current = providerInfos.first().map { it.id }.toMutableList()
        val idx = current.indexOf(providerId)
        if (idx == -1) return
        val target = (idx + delta).coerceIn(0, current.lastIndex)
        if (target == idx) return
        val moved = current.removeAt(idx)
        current.add(target, moved)
        preferencesRepository.setLyricsProviderOrder(current)
    }

    override suspend fun clearCache(): Int = withContext(Dispatchers.IO) {
        lyricsDao.clearAutomaticCache()
    }

    override suspend fun getCacheStats(): LyricsCacheStats = withContext(Dispatchers.IO) {
        val count = lyricsDao.countAutoCachedEntries()
        val bytes = lyricsDao.getAutoCachedContentTexts().sumOf { row ->
            (row.plainText?.toByteArray(Charsets.UTF_8)?.size ?: 0).toLong() +
                (row.syncedLrc?.toByteArray(Charsets.UTF_8)?.size ?: 0).toLong()
        }
        LyricsCacheStats(entryCount = count, sizeBytes = bytes)
    }

    private suspend fun resolveOrderedEnabledProviders(): List<LyricsProvider> {
        val order = preferencesRepository.lyricsProviderOrder.first()
        val disabled = preferencesRepository.disabledLyricsProviders.first()
        val orderedIds = buildList {
            order.forEach { if (it in providerById) add(it) }
            providerById.keys.forEach { if (it !in this) add(it) }
        }
        return orderedIds
            .filter { it !in disabled }
            .mapNotNull { providerById[it] }
    }

    private suspend fun saveOutcomeToCache(
        mediaStoreId: Long,
        payload: LyricsPayload,
        timestampMs: Long,
    ) {
        val status = if (payload.isInstrumental) STATUS_INSTRUMENTAL else STATUS_FOUND
        val hash = computeContentHash(payload)
        val contentEntity = LyricsContentEntity(
            contentHash = hash,
            plainText = payload.plainText,
            syncedLrc = payload.syncedLrc,
            isInstrumental = payload.isInstrumental,
            sourceId = payload.sourceId,
            sourceLabel = payload.sourceLabel,
            isUserProvided = payload.isUserProvided,
            createdAtMs = timestampMs,
        )
        lyricsDao.saveTrackLyrics(
            mediaStoreId = mediaStoreId,
            status = status,
            lastCheckedAtMs = timestampMs,
            matchQuality = payload.matchQuality.name,
            content = contentEntity,
        )
    }

    private fun TrackLyricsJoined.toPayload(): LyricsPayload? {
        val quality = MatchQuality.entries.firstOrNull { it.name == matchQuality } ?: MatchQuality.EXACT
        if (status == STATUS_INSTRUMENTAL || isInstrumental == true) {
            return LyricsPayload(
                isInstrumental = true,
                sourceId = sourceId ?: "cache",
                sourceLabel = sourceLabel ?: "Cached",
                matchQuality = quality,
                isUserProvided = isUserProvided == true,
            )
        }
        if (plainText.isNullOrBlank() && syncedLrc.isNullOrBlank()) return null
        return LyricsPayload(
            plainText = plainText,
            syncedLrc = syncedLrc,
            isInstrumental = false,
            sourceId = sourceId ?: "cache",
            sourceLabel = sourceLabel ?: "Cached",
            matchQuality = quality,
            isUserProvided = isUserProvided == true,
        )
    }

    private fun computeContentHash(payload: LyricsPayload): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val material = listOf(
            payload.syncedLrc.orEmpty(),
            payload.plainText.orEmpty(),
            payload.isInstrumental.toString(),
            payload.sourceId,
            payload.sourceLabel,
            payload.isUserProvided.toString(),
        ).joinToString("\u0000")
        return digest.digest(material.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val STATUS_FOUND = "FOUND"
        const val STATUS_INSTRUMENTAL = "INSTRUMENTAL"
        const val STATUS_NOT_FOUND = "NOT_FOUND"
        const val NEGATIVE_CACHE_TTL_MS = 5L * 24L * 60L * 60L * 1000L
        const val PLAIN_UPGRADE_RETRY_MS = 7L * 24L * 60L * 60L * 1000L
    }
}
