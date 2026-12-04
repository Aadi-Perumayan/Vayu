package com.example.vayu.ui.theme

import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.palette.graphics.Palette
import com.example.vayu.core.designsystem.VayuColors
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.Track
import com.example.vayu.playback.EmbeddedArtworkLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

@Immutable
data class ExtractedSwatchColors(
    val dominant: Int? = null,
    val muted: Int? = null,
    val vibrant: Int? = null,
    val darkMuted: Int? = null,
    val lightMuted: Int? = null,
)

@Immutable
data class DynamicThemeTints(
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val ambientTop: Color,
    val ambientBottom: Color,
    val miniPlayerSurface: Color,
    val hasArtworkTint: Boolean = false,
)

data class CachedArtworkVisuals(
    val swatches: ExtractedSwatchColors?,
    val backdropBitmap: Bitmap?,
)

@Immutable
data class DynamicNowPlayingVisuals(
    val tints: DynamicThemeTints,
    val backdropBitmap: Bitmap?,
)

object DynamicArtworkPaletteCalculator {

    private val lightOnColor = Color(0xFFFFFDF8)
    private val darkOnColor = Color(0xFF171513)

    fun defaultTints(baseColors: VayuColors): DynamicThemeTints = DynamicThemeTints(
        accent = baseColors.accent,
        onAccent = baseColors.onAccent,
        accentContainer = baseColors.accentContainer,
        onAccentContainer = baseColors.onAccentContainer,
        ambientTop = baseColors.background,
        ambientBottom = baseColors.background,
        miniPlayerSurface = baseColors.primarySurface,
        hasArtworkTint = false,
    )

    fun computeTints(
        swatches: ExtractedSwatchColors?,
        baseColors: VayuColors,
    ): DynamicThemeTints {
        if (swatches == null) return defaultTints(baseColors)

        val accentSourceArgb = if (baseColors.isLight) {
            swatches.muted ?: swatches.dominant ?: swatches.darkMuted ?: swatches.vibrant
        } else {
            swatches.vibrant ?: swatches.muted ?: swatches.lightMuted ?: swatches.dominant
        }

        val ambientTopArgb = if (baseColors.isLight) {
            swatches.muted ?: swatches.dominant ?: swatches.lightMuted
        } else {
            swatches.darkMuted ?: swatches.muted ?: swatches.dominant
        }

        val ambientBottomArgb = swatches.muted ?: swatches.dominant ?: swatches.darkMuted

        // Blend softly with Vayu's warm-neutral identity so artwork only tints, never recolors.
        val blendedAccent = if (accentSourceArgb != null) {
            lerp(baseColors.accent, Color(accentSourceArgb), 0.52f)
        } else {
            baseColors.accent
        }

        val (resolvedAccent, resolvedOnAccent) = resolveAccessibleAccent(
            candidate = blendedAccent,
            baseColors = baseColors,
        )

        val containerCandidate = if (accentSourceArgb != null) {
            lerp(
                baseColors.accentContainer,
                Color(accentSourceArgb),
                if (baseColors.isLight) 0.25f else 0.30f,
            )
        } else {
            baseColors.accentContainer
        }
        val (resolvedContainer, resolvedOnContainer) = if (
            contrastRatio(baseColors.onAccentContainer, containerCandidate) >= 4.5f
        ) {
            containerCandidate to baseColors.onAccentContainer
        } else {
            baseColors.accentContainer to baseColors.onAccentContainer
        }

        val ambientTop = if (ambientTopArgb != null) {
            lerp(
                baseColors.background,
                Color(ambientTopArgb),
                if (baseColors.isLight) 0.14f else 0.28f,
            )
        } else {
            baseColors.background
        }

        val ambientBottom = if (ambientBottomArgb != null) {
            lerp(
                baseColors.background,
                Color(ambientBottomArgb),
                if (baseColors.isLight) 0.05f else 0.12f,
            )
        } else {
            baseColors.background
        }

        val miniSurfaceCandidate = if (ambientTopArgb != null) {
            lerp(
                baseColors.primarySurface,
                Color(ambientTopArgb),
                if (baseColors.isLight) 0.08f else 0.16f,
            )
        } else {
            baseColors.primarySurface
        }
        val resolvedMiniSurface = if (
            contrastRatio(baseColors.primaryText, miniSurfaceCandidate) >= 7.0f &&
            contrastRatio(baseColors.secondaryText, miniSurfaceCandidate) >= 3.8f
        ) {
            miniSurfaceCandidate
        } else {
            baseColors.primarySurface
        }

        return DynamicThemeTints(
            accent = resolvedAccent,
            onAccent = resolvedOnAccent,
            accentContainer = resolvedContainer,
            onAccentContainer = resolvedOnContainer,
            ambientTop = ambientTop,
            ambientBottom = ambientBottom,
            miniPlayerSurface = resolvedMiniSurface,
            hasArtworkTint = true,
        )
    }

    private fun resolveAccessibleAccent(
        candidate: Color,
        baseColors: VayuColors,
    ): Pair<Color, Color> {
        val bgOk = contrastRatio(candidate, baseColors.background) >= 3.0f
        val surfaceOk = contrastRatio(candidate, baseColors.primarySurface) >= 3.0f
        if (!bgOk || !surfaceOk) {
            return baseColors.accent to baseColors.onAccent
        }

        val lightContrast = contrastRatio(lightOnColor, candidate)
        val darkContrast = contrastRatio(darkOnColor, candidate)
        val onAccent = when {
            lightContrast >= 4.5f && darkContrast >= 4.5f ->
                if (baseColors.isLight) lightOnColor else darkOnColor
            lightContrast >= 4.5f -> lightOnColor
            darkContrast >= 4.5f -> darkOnColor
            else -> return baseColors.accent to baseColors.onAccent
        }
        return candidate to onAccent
    }

    fun contrastRatio(foreground: Color, background: Color): Float {
        val fgLum = relativeLuminance(foreground)
        val bgLum = relativeLuminance(background)
        val lighter = max(fgLum, bgLum)
        val darker = min(fgLum, bgLum)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private fun relativeLuminance(color: Color): Float {
        val r = linearizeChannel(color.red)
        val g = linearizeChannel(color.green)
        val b = linearizeChannel(color.blue)
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    private fun linearizeChannel(channel: Float): Float =
        if (channel <= 0.03928f) {
            channel / 12.92f
        } else {
            ((channel + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
        }
}

object ArtworkPaletteCache {
    private val cache = LruCache<Long, CachedArtworkVisuals>(24)

    fun get(mediaStoreId: Long): CachedArtworkVisuals? = cache.get(mediaStoreId)

    fun put(mediaStoreId: Long, visuals: CachedArtworkVisuals) {
        cache.put(mediaStoreId, visuals)
    }

    fun clear() {
        cache.evictAll()
    }
}

@Composable
fun rememberDynamicNowPlayingVisuals(
    track: Track?,
    embeddedArtworkLoader: EmbeddedArtworkLoader,
    enabled: Boolean = true,
): DynamicNowPlayingVisuals {
    val baseColors = VayuThemeTokens.colors
    val motion = VayuThemeTokens.motion

    var cachedVisuals by remember(track?.mediaStoreId, enabled) {
        mutableStateOf(
            if (enabled) track?.let { ArtworkPaletteCache.get(it.mediaStoreId) } else null,
        )
    }

    LaunchedEffect(track?.mediaStoreId, track?.contentUri, track?.albumArtUri, enabled) {
        if (!enabled || track == null) {
            cachedVisuals = null
            return@LaunchedEffect
        }
        val existing = ArtworkPaletteCache.get(track.mediaStoreId)
        if (existing != null) {
            cachedVisuals = existing
            return@LaunchedEffect
        }

        val loaded = withContext(Dispatchers.IO) {
            val bitmap = embeddedArtworkLoader.loadBitmap(
                albumArtUri = track.albumArtUri?.let(Uri::parse),
                trackContentUri = Uri.parse(track.contentUri),
                format = track.format,
                maxDimensionPx = 128,
            )
            if (bitmap == null) {
                CachedArtworkVisuals(swatches = null, backdropBitmap = null)
            } else {
                val palette = Palette.from(bitmap).maximumColorCount(16).generate()
                val swatches = ExtractedSwatchColors(
                    dominant = palette.dominantSwatch?.rgb,
                    muted = palette.mutedSwatch?.rgb,
                    vibrant = palette.vibrantSwatch?.rgb,
                    darkMuted = palette.darkMutedSwatch?.rgb,
                    lightMuted = palette.lightMutedSwatch?.rgb,
                )
                CachedArtworkVisuals(swatches = swatches, backdropBitmap = bitmap)
            }
        }
        ArtworkPaletteCache.put(track.mediaStoreId, loaded)
        cachedVisuals = loaded
    }

    val targetTints = remember(cachedVisuals?.swatches, baseColors) {
        DynamicArtworkPaletteCalculator.computeTints(
            swatches = cachedVisuals?.swatches,
            baseColors = baseColors,
        )
    }

    val spec = motion.paletteColorTween<Color>()
    val accent by animateColorAsState(targetTints.accent, spec, label = "dynAccent")
    val onAccent by animateColorAsState(targetTints.onAccent, spec, label = "dynOnAccent")
    val accentContainer by animateColorAsState(targetTints.accentContainer, spec, label = "dynContainer")
    val onAccentContainer by animateColorAsState(targetTints.onAccentContainer, spec, label = "dynOnContainer")
    val ambientTop by animateColorAsState(targetTints.ambientTop, spec, label = "dynAmbientTop")
    val ambientBottom by animateColorAsState(targetTints.ambientBottom, spec, label = "dynAmbientBottom")
    val miniPlayerSurface by animateColorAsState(targetTints.miniPlayerSurface, spec, label = "dynMiniSurface")

    return DynamicNowPlayingVisuals(
        tints = DynamicThemeTints(
            accent = accent,
            onAccent = onAccent,
            accentContainer = accentContainer,
            onAccentContainer = onAccentContainer,
            ambientTop = ambientTop,
            ambientBottom = ambientBottom,
            miniPlayerSurface = miniPlayerSurface,
            hasArtworkTint = targetTints.hasArtworkTint,
        ),
        backdropBitmap = cachedVisuals?.backdropBitmap,
    )
}
