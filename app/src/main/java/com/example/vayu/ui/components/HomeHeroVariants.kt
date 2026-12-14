package com.example.vayu.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.vayu.core.designsystem.VayuGlassContrast
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.playback.EmbeddedArtworkLoader
import com.example.vayu.playback.SidecarCoverLoader
import com.example.vayu.ui.player.NowPlayingCoverFallbackBlack
import com.example.vayu.ui.player.NowPlayingPrimaryWhite
import com.example.vayu.ui.player.NowPlayingSecondaryWhite
import com.example.vayu.ui.player.READABILITY_ALPHA_AT_TITLE
import com.example.vayu.ui.player.compositeReadabilityBackground
import com.example.vayu.ui.player.resolveReadabilityOverlayColor
import com.example.vayu.ui.theme.ThemePaletteCache
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

enum class HeroVariant {
    COLLAGE,
    FULL_BLEED,
}

@Immutable
data class HeroVariantSelection(
    val trackId: Long? = null,
    val variant: HeroVariant = HeroVariant.COLLAGE,
)

fun interface HeroTrackArtworkChecker {
    suspend fun hasArtwork(track: Track): Boolean
}

internal val NO_ARTWORK_ELIGIBLE_VARIANTS: List<HeroVariant> = listOf(
    HeroVariant.COLLAGE,
)

internal fun eligibleHeroVariants(hasArtwork: Boolean): List<HeroVariant> =
    if (hasArtwork) HeroVariant.entries else NO_ARTWORK_ELIGIBLE_VARIANTS

fun pickNextVariant(
    previous: HeroVariant?,
    eligible: List<HeroVariant>,
    random: Random = Random.Default,
): HeroVariant {
    if (eligible.isEmpty()) return HeroVariant.COLLAGE
    val distinct = eligible.distinct()
    if (distinct.size == 1) return distinct.first()
    val candidates = if (previous != null) {
        distinct.filter { it != previous }.ifEmpty { distinct }
    } else {
        distinct
    }
    return candidates[random.nextInt(candidates.size)]
}

/**
 * Resolves the readability gradient overlay color for [HeroVariant.FULL_BLEED] using the
 * 7f-3 [resolveReadabilityOverlayColor] approach, deepening toward [NowPlayingCoverFallbackBlack]
 * only if needed so `#FFFFFF` title and 75% white artist text stay >= 4.5:1 even over light pages.
 */
internal fun resolveFullBleedReadabilityOverlayColor(
    dynamicArtworkEnabled: Boolean,
    darkBackgroundToken: Color,
): Color {
    val base = resolveReadabilityOverlayColor(
        dynamicArtworkEnabled = dynamicArtworkEnabled,
        darkBackgroundToken = darkBackgroundToken,
    )
    fun meetsOnWhite(candidate: Color): Boolean {
        val worstComposite = compositeReadabilityBackground(
            backdropColor = Color.White,
            overlayColor = candidate,
            overlayAlpha = READABILITY_ALPHA_AT_TITLE,
        )
        return VayuGlassContrast.contrastRatio(NowPlayingPrimaryWhite, worstComposite) >= 4.5f &&
            VayuGlassContrast.contrastRatio(NowPlayingSecondaryWhite, worstComposite) >= 4.5f
    }
    if (meetsOnWhite(base)) return base
    for (step in 1..20) {
        val candidate = lerp(base, NowPlayingCoverFallbackBlack, step / 20f)
        if (meetsOnWhite(candidate)) return candidate
    }
    return NowPlayingCoverFallbackBlack
}

@Singleton
class HomeHeroVariantStateHolder private constructor(
    private val artworkChecker: HeroTrackArtworkChecker,
    private val random: Random,
    @Suppress("UNUSED_PARAMETER") marker: Unit,
) {
    @Inject
    constructor(
        artworkChecker: HeroTrackArtworkChecker,
    ) : this(
        artworkChecker = artworkChecker,
        random = Random.Default,
        marker = Unit,
    )

    internal constructor(
        artworkChecker: HeroTrackArtworkChecker,
        random: Random = Random.Default,
    ) : this(
        artworkChecker = artworkChecker,
        random = random,
        marker = Unit,
    )

    private val mutex = Mutex()
    private val _state = MutableStateFlow(HeroVariantSelection())
    val state: StateFlow<HeroVariantSelection> = _state.asStateFlow()

    suspend fun onTrackChanged(
        track: Track?,
        resetPrevious: Boolean = false,
    ): HeroVariantSelection = mutex.withLock {
        val current = _state.value
        if (track == null) {
            if (current.trackId == null && current.variant == HeroVariant.COLLAGE) {
                return current
            }
            val cleared = HeroVariantSelection(trackId = null, variant = HeroVariant.COLLAGE)
            _state.value = cleared
            return cleared
        }

        if (track.mediaStoreId == current.trackId) {
            return current
        }

        val hasArtwork = artworkChecker.hasArtwork(track)
        val eligible = eligibleHeroVariants(hasArtwork)
        val previous = if (resetPrevious || current.trackId == null) null else current.variant
        val nextVariant = pickNextVariant(
            previous = previous,
            eligible = eligible,
            random = random,
        )
        val next = HeroVariantSelection(
            trackId = track.mediaStoreId,
            variant = nextVariant,
        )
        _state.value = next
        return next
    }
}

@Singleton
class DefaultHeroTrackArtworkChecker @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val embeddedArtworkLoader: EmbeddedArtworkLoader,
    private val sidecarCoverLoader: SidecarCoverLoader,
) : HeroTrackArtworkChecker {

    private val cacheLock = Any()
    private val cache = object : LinkedHashMap<String, Boolean>(CACHE_LIMIT, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean =
            size > CACHE_LIMIT
    }

    override suspend fun hasArtwork(track: Track): Boolean {
        val cacheKey = "${track.mediaStoreId}_${track.dateModifiedSec}_${track.albumArtUri.orEmpty()}"
        synchronized(cacheLock) {
            cache[cacheKey]?.let { return it }
        }

        val darkPaletteKey = ThemePaletteCache.buildKey(track, CoverAppearance.DARK)
        if (ThemePaletteCache.getCached(darkPaletteKey) != null) {
            putCache(cacheKey, true)
            return true
        }
        val lightPaletteKey = ThemePaletteCache.buildKey(track, CoverAppearance.LIGHT)
        if (ThemePaletteCache.getCached(lightPaletteKey) != null) {
            putCache(cacheKey, true)
            return true
        }

        val detected = withContext(Dispatchers.IO) {
            val albumUri = track.albumArtUri?.let(Uri::parse)
            if (albumUri != null && hasDecodableStreamBounds(albumUri)) {
                return@withContext true
            }

            if (!ThemePaletteCache.hasKnownNoArtwork(darkPaletteKey.coverIdentity)) {
                val embedded = embeddedArtworkLoader.extractArtBytes(
                    contentUri = Uri.parse(track.contentUri),
                    format = track.format,
                )
                if (embedded != null && embedded.isNotEmpty()) {
                    return@withContext true
                }
            }

            val sidecar = sidecarCoverLoader.loadCoverBytes(
                contentUri = track.contentUri,
                relativePath = track.relativePath,
                displayName = track.displayName,
            )
            sidecar != null && sidecar.isNotEmpty()
        }

        putCache(cacheKey, detected)
        return detected
    }

    private fun hasDecodableStreamBounds(uri: Uri): Boolean = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeStream(stream, null, bounds)
            bounds.outWidth > 0 && bounds.outHeight > 0
        } ?: false
    }.getOrDefault(false)

    private fun putCache(key: String, value: Boolean) {
        synchronized(cacheLock) {
            cache[key] = value
        }
    }

    private companion object {
        const val CACHE_LIMIT = 128
    }
}
