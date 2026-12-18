package com.example.vayu.core.designsystem

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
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

/**
 * Builds a complete light or dark Material 3 [ColorScheme] from a single [seed] color
 * using HSL tonal steps, with neutral surfaces gently tinted by the seed hue and all
 * body text and button label pairs verified to meet at least 4.5:1 contrast.
 */
fun buildAccentColorScheme(seed: Color, isDark: Boolean): ColorScheme {
    val (h, rawS, _) = schemeColorToHsl(seed)
    val accentSat = rawS.coerceIn(0.48f, 0.82f)
    val neutralSat = (rawS * 0.14f).coerceIn(0.04f, 0.09f)
    val secondaryHue = (h + 24f) % 360f
    val tertiaryHue = (h + 60f) % 360f

    return if (!isDark) {
        val background = schemeHslToColor(h, neutralSat, 0.965f)
        val surfaceLowest = schemeHslToColor(h, neutralSat * 0.6f, 0.99f)
        val surfaceLow = schemeHslToColor(h, neutralSat, 0.975f)
        val surface = schemeHslToColor(h, neutralSat, 0.96f)
        val surfaceContainer = schemeHslToColor(h, neutralSat, 0.945f)
        val surfaceHigh = schemeHslToColor(h, neutralSat * 1.1f, 0.92f)
        val surfaceHighest = schemeHslToColor(h, neutralSat * 1.2f, 0.89f)
        val surfaceList = listOf(background, surfaceLowest, surfaceLow, surface, surfaceContainer, surfaceHigh, surfaceHighest)

        val onBackground = ensureSchemeTextContrast(
            seed = schemeHslToColor(h, neutralSat * 1.4f, 0.13f),
            surfaces = surfaceList,
            isLightTheme = true,
        )
        val onSurfaceVariant = ensureSchemeTextContrast(
            seed = schemeHslToColor(h, neutralSat * 1.3f, 0.33f),
            surfaces = surfaceList,
            isLightTheme = true,
        )

        val primary = ensureLightPrimaryContrast(
            hue = h,
            sat = accentSat,
            surfaces = surfaceList,
        )
        val onPrimary = pickBestContrastInk(primary)

        val primaryContainer = schemeHslToColor(h, (accentSat * 0.55f).coerceIn(0.24f, 0.52f), 0.88f)
        val onPrimaryContainer = ensureSchemeTextContrast(
            seed = schemeHslToColor(h, accentSat.coerceIn(0.35f, 0.68f), 0.16f),
            surfaces = listOf(primaryContainer),
            isLightTheme = true,
        )

        val secondary = ensureLightPrimaryContrast(
            hue = secondaryHue,
            sat = (accentSat * 0.58f).coerceIn(0.25f, 0.55f),
            surfaces = surfaceList,
        )
        val onSecondary = pickBestContrastInk(secondary)
        val secondaryContainer = schemeHslToColor(secondaryHue, (accentSat * 0.45f).coerceIn(0.20f, 0.45f), 0.89f)
        val onSecondaryContainer = ensureSchemeTextContrast(
            seed = schemeHslToColor(secondaryHue, (accentSat * 0.55f).coerceIn(0.25f, 0.55f), 0.16f),
            surfaces = listOf(secondaryContainer),
            isLightTheme = true,
        )

        val tertiary = ensureLightPrimaryContrast(
            hue = tertiaryHue,
            sat = (accentSat * 0.60f).coerceIn(0.25f, 0.58f),
            surfaces = surfaceList,
        )
        val onTertiary = pickBestContrastInk(tertiary)
        val tertiaryContainer = schemeHslToColor(tertiaryHue, (accentSat * 0.45f).coerceIn(0.20f, 0.48f), 0.89f)
        val onTertiaryContainer = ensureSchemeTextContrast(
            seed = schemeHslToColor(tertiaryHue, (accentSat * 0.55f).coerceIn(0.25f, 0.55f), 0.16f),
            surfaces = listOf(tertiaryContainer),
            isLightTheme = true,
        )

        val outline = schemeHslToColor(h, neutralSat * 1.4f, 0.72f)
        val outlineVariant = schemeHslToColor(h, neutralSat * 1.2f, 0.82f)
        val error = Color(0xFFB3261E)
        val onError = Color.White
        val errorContainer = Color(0xFFF9DEDC)
        val onErrorContainer = Color(0xFF410E0B)

        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onBackground,
            surfaceVariant = surfaceHighest,
            onSurfaceVariant = onSurfaceVariant,
            surfaceContainerLowest = surfaceLowest,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHighest,
            outline = outline,
            outlineVariant = outlineVariant,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
        )
    } else {
        val background = schemeHslToColor(h, neutralSat, 0.08f)
        val surfaceLowest = schemeHslToColor(h, neutralSat, 0.06f)
        val surfaceLow = schemeHslToColor(h, neutralSat, 0.11f)
        val surface = schemeHslToColor(h, neutralSat, 0.12f)
        val surfaceContainer = schemeHslToColor(h, neutralSat, 0.15f)
        val surfaceHigh = schemeHslToColor(h, neutralSat, 0.18f)
        val surfaceHighest = schemeHslToColor(h, neutralSat * 1.1f, 0.21f)
        val surfaceList = listOf(background, surfaceLowest, surfaceLow, surface, surfaceContainer, surfaceHigh, surfaceHighest)

        val onBackground = ensureSchemeTextContrast(
            seed = schemeHslToColor(h, neutralSat * 0.8f, 0.93f),
            surfaces = surfaceList,
            isLightTheme = false,
        )
        val onSurfaceVariant = ensureSchemeTextContrast(
            seed = schemeHslToColor(h, neutralSat * 0.9f, 0.72f),
            surfaces = surfaceList,
            isLightTheme = false,
        )

        val primary = ensureDarkPrimaryContrast(
            hue = h,
            sat = accentSat,
            surfaces = surfaceList,
        )
        val onPrimary = pickBestContrastInk(primary)

        val primaryContainer = schemeHslToColor(h, (accentSat * 0.55f).coerceIn(0.28f, 0.58f), 0.24f)
        val onPrimaryContainer = ensureSchemeTextContrast(
            seed = schemeHslToColor(h, (accentSat * 0.55f).coerceIn(0.25f, 0.60f), 0.92f),
            surfaces = listOf(primaryContainer),
            isLightTheme = false,
        )

        val secondary = ensureDarkPrimaryContrast(
            hue = secondaryHue,
            sat = (accentSat * 0.52f).coerceIn(0.25f, 0.55f),
            surfaces = surfaceList,
        )
        val onSecondary = pickBestContrastInk(secondary)
        val secondaryContainer = schemeHslToColor(secondaryHue, (accentSat * 0.45f).coerceIn(0.22f, 0.48f), 0.25f)
        val onSecondaryContainer = ensureSchemeTextContrast(
            seed = schemeHslToColor(secondaryHue, (accentSat * 0.45f).coerceIn(0.20f, 0.50f), 0.92f),
            surfaces = listOf(secondaryContainer),
            isLightTheme = false,
        )

        val tertiary = ensureDarkPrimaryContrast(
            hue = tertiaryHue,
            sat = (accentSat * 0.54f).coerceIn(0.25f, 0.58f),
            surfaces = surfaceList,
        )
        val onTertiary = pickBestContrastInk(tertiary)
        val tertiaryContainer = schemeHslToColor(tertiaryHue, (accentSat * 0.45f).coerceIn(0.22f, 0.48f), 0.25f)
        val onTertiaryContainer = ensureSchemeTextContrast(
            seed = schemeHslToColor(tertiaryHue, (accentSat * 0.45f).coerceIn(0.20f, 0.50f), 0.92f),
            surfaces = listOf(tertiaryContainer),
            isLightTheme = false,
        )

        val outline = schemeHslToColor(h, neutralSat * 1.3f, 0.32f)
        val outlineVariant = schemeHslToColor(h, neutralSat * 1.2f, 0.24f)
        val error = Color(0xFFF2B8B5)
        val onError = Color(0xFF601410)
        val errorContainer = Color(0xFF8C1D18)
        val onErrorContainer = Color(0xFFF9DEDC)

        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onBackground,
            surfaceVariant = surfaceHighest,
            onSurfaceVariant = onSurfaceVariant,
            surfaceContainerLowest = surfaceLowest,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHighest,
            outline = outline,
            outlineVariant = outlineVariant,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
        )
    }
}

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
    colorTheme: ColorTheme,
    isDark: Boolean,
    dynamicSchemeProvider: (isDark: Boolean) -> ColorScheme?,
): Pair<ColorScheme, Boolean> {
    return when (colorTheme) {
        ColorTheme.CLASSIC -> {
            val classic = if (isDark) DarkVayuColors else LightVayuColors
            classic.toMaterialColorScheme() to true
        }
        ColorTheme.WALLPAPER -> {
            val dynamicScheme = dynamicSchemeProvider(isDark)
            if (dynamicScheme != null) {
                dynamicScheme to false
            } else {
                val classic = if (isDark) DarkVayuColors else LightVayuColors
                classic.toMaterialColorScheme() to true
            }
        }
        else -> {
            val seedArgb = colorTheme.seedArgb
            if (seedArgb != null) {
                buildAccentColorScheme(Color(seedArgb), isDark = isDark) to false
            } else {
                val classic = if (isDark) DarkVayuColors else LightVayuColors
                classic.toMaterialColorScheme() to true
            }
        }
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

private fun ensureLightPrimaryContrast(
    hue: Float,
    sat: Float,
    surfaces: List<Color>,
): Color {
    var l = 0.40f
    var best = schemeHslToColor(hue, sat, l)
    var bestScore = minOf(
        VayuGlassContrast.contrastRatio(pickBestContrastInk(best), best),
        surfaces.minOf { VayuGlassContrast.contrastRatio(best, it) },
    )
    if (bestScore >= MIN_CONTRAST_RATIO) return best
    while (l >= 0.24f) {
        l -= 0.02f
        val candidate = schemeHslToColor(hue, sat, l.coerceAtLeast(0.24f))
        val ink = pickBestContrastInk(candidate)
        val score = minOf(
            VayuGlassContrast.contrastRatio(ink, candidate),
            surfaces.minOf { VayuGlassContrast.contrastRatio(candidate, it) },
        )
        if (score > bestScore) {
            bestScore = score
            best = candidate
        }
        if (score >= MIN_CONTRAST_RATIO) return candidate
    }
    return best
}

private fun ensureDarkPrimaryContrast(
    hue: Float,
    sat: Float,
    surfaces: List<Color>,
): Color {
    var l = 0.72f
    var best = schemeHslToColor(hue, sat, l)
    var bestScore = minOf(
        VayuGlassContrast.contrastRatio(pickBestContrastInk(best), best),
        surfaces.minOf { VayuGlassContrast.contrastRatio(best, it) },
    )
    if (bestScore >= MIN_CONTRAST_RATIO) return best
    while (l <= 0.84f) {
        l += 0.02f
        val candidate = schemeHslToColor(hue, sat, l.coerceAtMost(0.84f))
        val ink = pickBestContrastInk(candidate)
        val score = minOf(
            VayuGlassContrast.contrastRatio(ink, candidate),
            surfaces.minOf { VayuGlassContrast.contrastRatio(candidate, it) },
        )
        if (score > bestScore) {
            bestScore = score
            best = candidate
        }
        if (score >= MIN_CONTRAST_RATIO) return candidate
    }
    return best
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
