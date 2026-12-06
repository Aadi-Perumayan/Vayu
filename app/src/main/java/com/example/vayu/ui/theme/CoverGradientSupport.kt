package com.example.vayu.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.example.vayu.core.designsystem.CoverGradientSpec
import com.example.vayu.core.designsystem.CoverGradientStops
import com.example.vayu.core.designsystem.resolveCoverGradientColors
import com.example.vayu.core.model.CoverGradientStrength
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPaletteCacheKey
import com.example.vayu.playback.EmbeddedArtworkLoader

enum class CoverGradientRoute {
    HOME,
    TAB,
    SETTINGS,
    ALBUM_DETAIL,
    PLAYLIST_DETAIL,
    SMART_LIST_DETAIL,
    OTHER,
}

@Immutable
sealed interface CoverGradientSource {
    data object None : CoverGradientSource
    data class TrackCover(val track: Track) : CoverGradientSource
    data class CustomCover(val coverPath: String, val updatedAtMs: Long) : CoverGradientSource
}

/**
 * Pure per-route color source selector for Tweak T5.
 */
fun resolveCoverGradientSource(
    route: CoverGradientRoute,
    currentTrack: Track? = null,
    lastPlayedTrack: Track? = null,
    homeHeroFallbackTrack: Track? = null,
    albumCoverTrack: Track? = null,
    playlistCustomCoverPath: String? = null,
    playlistUpdatedAtMs: Long = 0L,
    playlistFirstTrack: Track? = null,
    smartListFirstTrack: Track? = null,
): CoverGradientSource = when (route) {
    CoverGradientRoute.HOME -> {
        val target = currentTrack ?: lastPlayedTrack ?: homeHeroFallbackTrack
        if (target != null) CoverGradientSource.TrackCover(target) else CoverGradientSource.None
    }
    CoverGradientRoute.TAB,
    CoverGradientRoute.SETTINGS -> {
        val target = currentTrack ?: lastPlayedTrack
        if (target != null) CoverGradientSource.TrackCover(target) else CoverGradientSource.None
    }
    CoverGradientRoute.ALBUM_DETAIL -> {
        if (albumCoverTrack != null) CoverGradientSource.TrackCover(albumCoverTrack) else CoverGradientSource.None
    }
    CoverGradientRoute.PLAYLIST_DETAIL -> {
        val customPath = playlistCustomCoverPath?.takeIf { it.isNotBlank() }
        when {
            customPath != null -> CoverGradientSource.CustomCover(
                coverPath = customPath,
                updatedAtMs = playlistUpdatedAtMs,
            )
            playlistFirstTrack != null -> CoverGradientSource.TrackCover(playlistFirstTrack)
            else -> CoverGradientSource.None
        }
    }
    CoverGradientRoute.SMART_LIST_DETAIL -> {
        if (smartListFirstTrack != null) CoverGradientSource.TrackCover(smartListFirstTrack) else CoverGradientSource.None
    }
    CoverGradientRoute.OTHER -> CoverGradientSource.None
}

/**
 * Lazily resolves the multi-stop [CoverGradientStops] for [source] using [ThemePaletteCache]
 * at ~64px without performing off-screen work or blocking composition.
 * Strength ([CoverGradientStrength]) is applied at resolve/brush-build time, never stored in cache.
 */
@Composable
fun rememberCoverGradientStops(
    source: CoverGradientSource,
    enabled: Boolean,
    dynamicArtworkEnabled: Boolean,
    appearance: CoverAppearance,
    embeddedArtworkLoader: EmbeddedArtworkLoader?,
    strength: CoverGradientStrength = CoverGradientStrength.NORMAL,
): CoverGradientStops? {
    val isDarkAppearance = appearance == CoverAppearance.DARK
    if (!enabled) return null
    if (!dynamicArtworkEnabled) {
        return resolveCoverGradientColors(
            enabled = true,
            dynamicArtworkEnabled = false,
            isDarkAppearance = isDarkAppearance,
            palette = null,
            strength = strength,
        )
    }

    val cacheKey: CoverPaletteCacheKey? = remember(source, appearance, embeddedArtworkLoader != null) {
        when (source) {
            CoverGradientSource.None -> null
            is CoverGradientSource.TrackCover -> {
                if (embeddedArtworkLoader == null) {
                    null
                } else {
                    ThemePaletteCache.buildKey(source.track, appearance)
                }
            }
            is CoverGradientSource.CustomCover -> {
                ThemePaletteCache.buildCustomCoverKey(
                    coverPath = source.coverPath,
                    updatedAtMs = source.updatedAtMs,
                    appearance = appearance,
                )
            }
        }
    }

    val immediateCached = remember(cacheKey) {
        if (cacheKey != null) ThemePaletteCache.getCached(cacheKey) else null
    }
    var asyncPalette by remember(cacheKey) { mutableStateOf<CoverPalette?>(immediateCached) }

    LaunchedEffect(cacheKey, embeddedArtworkLoader) {
        if (cacheKey == null) {
            asyncPalette = null
            return@LaunchedEffect
        }
        val cached = ThemePaletteCache.getCached(cacheKey)
        if (cached != null) {
            asyncPalette = cached
            return@LaunchedEffect
        }
        if (ThemePaletteCache.hasKnownNoArtwork(cacheKey.coverIdentity)) {
            asyncPalette = null
            return@LaunchedEffect
        }
        asyncPalette = when (source) {
            CoverGradientSource.None -> null
            is CoverGradientSource.TrackCover -> {
                val loader = embeddedArtworkLoader ?: return@LaunchedEffect
                ThemePaletteCache.resolveForTrack(
                    track = source.track,
                    appearance = appearance,
                    embeddedArtworkLoader = loader,
                    maxDimensionPx = CoverGradientSpec.BITMAP_SAMPLE_DIM_PX,
                )
            }
            is CoverGradientSource.CustomCover -> {
                ThemePaletteCache.resolveForCustomCover(
                    coverPath = source.coverPath,
                    updatedAtMs = source.updatedAtMs,
                    appearance = appearance,
                    maxDimensionPx = CoverGradientSpec.BITMAP_SAMPLE_DIM_PX,
                )
            }
        }
    }

    val resolvedPalette = when {
        cacheKey == null -> null
        immediateCached != null -> immediateCached
        ThemePaletteCache.hasKnownNoArtwork(cacheKey.coverIdentity) -> null
        asyncPalette?.appearance == appearance -> asyncPalette
        else -> null
    }

    return remember(resolvedPalette, isDarkAppearance, strength) {
        resolveCoverGradientColors(
            enabled = true,
            dynamicArtworkEnabled = true,
            isDarkAppearance = isDarkAppearance,
            palette = resolvedPalette,
            strength = strength,
        )
    }
}

@Composable
fun rememberCoverGradientColor(
    source: CoverGradientSource,
    enabled: Boolean,
    dynamicArtworkEnabled: Boolean,
    appearance: CoverAppearance,
    embeddedArtworkLoader: EmbeddedArtworkLoader?,
    strength: CoverGradientStrength = CoverGradientStrength.NORMAL,
): Color? = rememberCoverGradientStops(
    source = source,
    enabled = enabled,
    dynamicArtworkEnabled = dynamicArtworkEnabled,
    appearance = appearance,
    embeddedArtworkLoader = embeddedArtworkLoader,
    strength = strength,
)?.primary
