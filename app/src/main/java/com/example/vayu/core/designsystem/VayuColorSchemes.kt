package com.example.vayu.core.designsystem

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import com.example.vayu.core.model.ColorTheme
import com.example.vayu.core.palette.CoverColorSample
import com.example.vayu.core.palette.CoverCorner
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverZonePosition
import com.example.vayu.core.palette.ZoneColorSample
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val MIN_CONTRAST_RATIO = 4.5f
private val DARK_INK = Color(0xFF111111)

fun isDynamicColorAvailable(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

fun resolveBaseColorScheme(
    context: Context,
    colorTheme: ColorTheme,
    isDark: Boolean,
    dynamicAvailable: Boolean = isDynamicColorAvailable(),
): Pair<ColorScheme, Boolean> = resolveBaseColorScheme(
    colorTheme = colorTheme,
    isDark = isDark,
    dynamicSchemeProvider = { dark ->
        if (!dynamicAvailable) {
            null
        } else {
            runCatching {
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }.getOrNull()
        }
    },
)

internal fun resolveBaseColorScheme(
    @Suppress("UNUSED_PARAMETER") colorTheme: ColorTheme,
    isDark: Boolean,
    dynamicSchemeProvider: (isDark: Boolean) -> ColorScheme?,
): Pair<ColorScheme, Boolean> {
    val dynamicScheme = dynamicSchemeProvider(isDark)
    return if (dynamicScheme != null) {
        dynamicScheme to false
    } else {
        val fallback = if (isDark) DarkVayuColors else LightVayuColors
        fallback.toMaterialColorScheme() to true
    }
}

/**
 * Converts a Material 3 [ColorScheme] into Vayu's [VayuColors] token model, preserving
 * Classic byte-for-byte when [isClassic] is true and enforcing 4.5:1 contrast for body
 * text, button labels, and accent text otherwise.
 */
fun ColorScheme.toVayuColors(
    isLight: Boolean,
    isClassic: Boolean = false,
): VayuColors {
    if (isClassic) {
        return if (isLight) LightVayuColors else DarkVayuColors
    }

    val screenBackground = background
    val primarySurf = surfaceContainerLow.takeIf { it != Color.Unspecified } ?: surface
    val secondarySurf = surfaceContainer.takeIf { it != Color.Unspecified } ?: surfaceVariant
    val surfaceHigh = surfaceContainerHigh.takeIf { it != Color.Unspecified } ?: secondarySurf
    val textSurfaces = listOf(screenBackground, primarySurf, secondarySurf, surfaceHigh)

    val resolvedPrimaryText = ensureSchemeTextContrast(
        seed = onBackground,
        surfaces = textSurfaces,
        isLightTheme = isLight,
    )
    val resolvedSecondaryText = ensureSchemeTextContrast(
        seed = onSurfaceVariant,
        surfaces = textSurfaces,
        isLightTheme = isLight,
    )

    val resolvedOnAccent = if (VayuGlassContrast.contrastRatio(onPrimary, primary) >= MIN_CONTRAST_RATIO) {
        onPrimary
    } else {
        pickBestContrastInk(primary)
    }

    val resolvedOnAccentContainer = if (
        VayuGlassContrast.contrastRatio(onPrimaryContainer, primaryContainer) >= MIN_CONTRAST_RATIO
    ) {
        onPrimaryContainer
    } else {
        pickBestContrastInk(primaryContainer)
    }

    val veilAlpha = if (isLight) 0.88f else 0.86f
    val veilColor = secondarySurf.copy(alpha = veilAlpha)
    val veilComposite = veilColor.compositeOver(screenBackground)
    val selectedFillColor = primary.copy(alpha = if (isLight) 0.16f else 0.24f)
    val selectedComposite = selectedFillColor.compositeOver(primarySurf)
    val accentTargets = textSurfaces + listOf(veilComposite, selectedComposite)

    val resolvedAccentText = ensureAccentTextContrastForScheme(
        seed = primary,
        isLight = isLight,
        targets = accentTargets,
        fallback = resolvedPrimaryText,
    )

    val resolvedError = ensureSchemeTextContrast(
        seed = error,
        surfaces = textSurfaces,
        isLightTheme = isLight,
    )
    val resolvedOnError = if (VayuGlassContrast.contrastRatio(onError, resolvedError) >= MIN_CONTRAST_RATIO) {
        onError
    } else {
        pickBestContrastInk(resolvedError)
    }

    val borderColor = outlineVariant.takeIf { it != Color.Unspecified } ?: outline
    val glassFill = if (isLight) {
        surfaceContainerLowest.takeIf { it != Color.Unspecified } ?: primarySurf
    } else {
        surfaceHigh
    }
    val rimColor = if (isLight) {
        surfaceContainerLowest.takeIf { it != Color.Unspecified } ?: Color.White
    } else {
        Color.White.copy(alpha = 0.82f)
    }

    return VayuColors(
        background = screenBackground,
        primarySurface = primarySurf,
        secondarySurface = secondarySurf,
        primaryText = resolvedPrimaryText,
        secondaryText = resolvedSecondaryText,
        accent = primary,
        accentContainer = primaryContainer,
        onAccent = resolvedOnAccent,
        onAccentContainer = resolvedOnAccentContainer,
        divider = borderColor,
        error = resolvedError,
        onError = resolvedOnError,
        destructive = resolvedError,
        onDestructive = resolvedOnError,
        isLight = isLight,
        glassSurface = glassFill,
        selectedFill = selectedFillColor,
        border = borderColor,
        rim = rimColor,
        rimSubtle = borderColor,
        veil = veilColor,
        glow = primary.copy(alpha = 0.42f),
        accentText = resolvedAccentText,
        rail = resolvedPrimaryText.copy(alpha = 0.22f),
        switchOff = resolvedPrimaryText.copy(alpha = 0.22f),
        meshTopLeft = screenBackground,
        meshTopRight = screenBackground,
        meshBottomLeft = screenBackground,
        meshBottomRight = screenBackground,
        secondaryContainer = secondaryContainer,
        tertiaryContainer = tertiaryContainer,
        isDynamicPalette = false,
        isAmoledBlack = false,
    )
}

/**
 * Builds a synthetic [CoverColorSample] from the active theme's primary, secondary, and
 * tertiary container colors so shared cover-derived glows use wallpaper colors without
 * falling back to neutral grey haze.
 */
fun buildThemeTintColorSample(
    primaryContainer: Color,
    secondaryContainer: Color,
    tertiaryContainer: Color,
): CoverColorSample = CoverColorSample(
    zoneColors = listOf(
        ZoneColorSample(argb = primaryContainer.toArgb(), position = CoverZonePosition.TOP_LEFT),
        ZoneColorSample(argb = secondaryContainer.toArgb(), position = CoverZonePosition.TOP_RIGHT),
        ZoneColorSample(argb = tertiaryContainer.toArgb(), position = CoverZonePosition.BOTTOM_LEFT),
    ),
    brightestCorner = CoverCorner.TOP_LEFT,
    isNeutral = false,
)

internal fun pickBestContrastInk(background: Color): Color {
    val whiteContrast = VayuGlassContrast.contrastRatio(Color.White, background)
    val darkContrast = VayuGlassContrast.contrastRatio(DARK_INK, background)
    return if (darkContrast >= whiteContrast) DARK_INK else Color.White
}

private fun ensureSchemeTextContrast(
    seed: Color,
    surfaces: List<Color>,
    isLightTheme: Boolean,
): Color {
    val existingMin = surfaces.minOf { VayuGlassContrast.contrastRatio(seed, it) }
    if (existingMin >= MIN_CONTRAST_RATIO) return seed

    val (h, s, initialL) = schemeColorToHsl(seed)
    var l = initialL
    var best = seed
    var bestMin = existingMin
    if (isLightTheme) {
        while (l > 0.05f) {
            l = (l - 0.02f).coerceAtLeast(0.05f)
            val candidate = schemeHslToColor(h, s, l)
            val minC = surfaces.minOf { VayuGlassContrast.contrastRatio(candidate, it) }
            if (minC > bestMin) {
                bestMin = minC
                best = candidate
            }
            if (minC >= MIN_CONTRAST_RATIO) return candidate
        }
    } else {
        while (l < 0.96f) {
            l = (l + 0.02f).coerceAtMost(0.96f)
            val candidate = schemeHslToColor(h, s, l)
            val minC = surfaces.minOf { VayuGlassContrast.contrastRatio(candidate, it) }
            if (minC > bestMin) {
                bestMin = minC
                best = candidate
            }
            if (minC >= MIN_CONTRAST_RATIO) return candidate
        }
    }
    return if (bestMin >= MIN_CONTRAST_RATIO) best else if (isLightTheme) DARK_INK else Color.White
}

private fun ensureAccentTextContrastForScheme(
    seed: Color,
    isLight: Boolean,
    targets: List<Color>,
    fallback: Color,
): Color {
    val existing = targets.minOf { VayuGlassContrast.contrastRatio(seed, it) }
    if (existing >= MIN_CONTRAST_RATIO) return seed

    val (h, s, initialL) = schemeColorToHsl(seed)
    var l = initialL
    var best = seed
    var bestMin = existing
    if (isLight) {
        while (l > 0.14f) {
            l = (l - 0.02f).coerceAtLeast(0.14f)
            val candidate = schemeHslToColor(h, s, l)
            val minC = targets.minOf { VayuGlassContrast.contrastRatio(candidate, it) }
            if (minC > bestMin) {
                bestMin = minC
                best = candidate
            }
            if (minC >= MIN_CONTRAST_RATIO) return candidate
        }
    } else {
        while (l < 0.90f) {
            l = (l + 0.02f).coerceAtMost(0.90f)
            val candidate = schemeHslToColor(h, s, l)
            val minC = targets.minOf { VayuGlassContrast.contrastRatio(candidate, it) }
            if (minC > bestMin) {
                bestMin = minC
                best = candidate
            }
            if (minC >= MIN_CONTRAST_RATIO) return candidate
        }
    }
    return if (bestMin >= MIN_CONTRAST_RATIO) best else fallback
}

private fun schemeColorToHsl(color: Color): Triple<Float, Float, Float> {
    val r = color.red.coerceIn(0f, 1f)
    val g = color.green.coerceIn(0f, 1f)
    val b = color.blue.coerceIn(0f, 1f)
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val l = (minC + maxC) * 0.5f
    if (maxC == minC) return Triple(0f, 0f, l)
    val d = maxC - minC
    val s = if (l <= 0.5f) d / (maxC + minC) else d / (2f - maxC - minC)
    val rawHue = when {
        r == maxC -> ((maxC - b) / d) - ((maxC - g) / d)
        g == maxC -> 2f + ((maxC - r) / d) - ((maxC - b) / d)
        else -> 4f + ((maxC - g) / d) - ((maxC - r) / d)
    }
    val h = (((rawHue / 6f) % 1f + 1f) % 1f) * 360f
    return Triple(h, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
}

private fun schemeHslToColor(hDegrees: Float, s: Float, l: Float): Color {
    val hNorm = (((hDegrees % 360f) + 360f) % 360f) / 360f
    val sc = s.coerceIn(0f, 1f)
    val lc = l.coerceIn(0f, 1f)
    if (sc == 0f) return Color(lc, lc, lc, 1f)
    val m2 = if (lc <= 0.5f) lc * (1f + sc) else lc + sc - lc * sc
    val m1 = 2f * lc - m2
    fun chan(raw: Float): Float {
        val hue = ((raw % 1f) + 1f) % 1f
        return when {
            hue < 1f / 6f -> m1 + (m2 - m1) * hue * 6f
            hue < 0.5f -> m2
            hue < 2f / 3f -> m1 + (m2 - m1) * (2f / 3f - hue) * 6f
            else -> m1
        }
    }
    val r = (chan(hNorm + 1f / 3f) * 255f).roundToInt().coerceIn(0, 255)
    val g = (chan(hNorm) * 255f).roundToInt().coerceIn(0, 255)
    val b = (chan(hNorm - 1f / 3f) * 255f).roundToInt().coerceIn(0, 255)
    return Color(red = r / 255f, green = g / 255f, blue = b / 255f, alpha = 1f)
}
