package com.example.vayu.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.example.vayu.core.designsystem.CoverGradientSpec
import com.example.vayu.core.designsystem.CoverGradientStops
import com.example.vayu.core.designsystem.LocalIsAmoledActive
import com.example.vayu.core.designsystem.LocalThemeTintSample
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.resolveCoverGradientColorsFromSample
import com.example.vayu.core.model.CoverGradientStrength
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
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
 * Lazily resolves the multi-stop [CoverGradientStops] for [source] using the shared
 * [CoverColorSampler] (cached in [ThemePaletteCache] at ~64px) without blocking composition.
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
    heightFraction: Float = CoverGradientSpec.GRADIENT_HEIGHT_FRACTION,
): CoverGradientStops? {
    val isDarkAppearance = appearance == CoverAppearance.DARK
    if (!enabled) return null
    val themeTintSample = LocalThemeTintSample.current
    val nonDynamicAccent = VayuThemeTokens.colors.accent
    val isAmoledBlack = LocalIsAmoledActive.current
    if (!dynamicArtworkEnabled && themeTintSample == null) {
        return remember(isDarkAppearance, nonDynamicAccent, strength, heightFraction, isAmoledBlack) {
            resolveCoverGradientColorsFromSample(
                enabled = true,
                dynamicArtworkEnabled = false,
                isDarkAppearance = isDarkAppearance,
                colorSample = null,
                strength = strength,
                heightFraction = heightFraction,
                nonDynamicAccent = nonDynamicAccent,
                isAmoledBlack = isAmoledBlack,
            )
        }
    }

    val colorSample = themeTintSample ?: rememberCoverGradientColorSample(
        source = source,
        enabled = true,
        dynamicArtworkEnabled = true,
        embeddedArtworkLoader = embeddedArtworkLoader,
    )

    return remember(colorSample, isDarkAppearance, strength, heightFraction, nonDynamicAccent, isAmoledBlack) {
        resolveCoverGradientColorsFromSample(
            enabled = true,
            dynamicArtworkEnabled = true,
            isDarkAppearance = isDarkAppearance,
            colorSample = colorSample,
            strength = strength,
            heightFraction = heightFraction,
            nonDynamicAccent = nonDynamicAccent,
            isAmoledBlack = isAmoledBlack,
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
