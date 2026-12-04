package com.example.vayu.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class VayuColors(
    val background: Color,
    val primarySurface: Color,
    val secondarySurface: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accent: Color,
    val accentContainer: Color,
    val onAccent: Color,
    val onAccentContainer: Color,
    val divider: Color,
    val error: Color,
    val onError: Color,
    val isLight: Boolean,
)

val LightVayuColors = VayuColors(
    background = Color(0xFFF5F1EA),
    primarySurface = Color(0xFFFFFDF8),
    secondarySurface = Color(0xFFEAE3D9),
    primaryText = Color(0xFF302A25),
    secondaryText = Color(0xFF83796F),
    accent = Color(0xFFA77C61),
    accentContainer = Color(0xFFE8D3C2),
    onAccent = Color(0xFFFFFDF8),
    onAccentContainer = Color(0xFF302A25),
    divider = Color(0xFFE8E0D7),
    error = Color(0xFFB35444),
    onError = Color(0xFFFFFDF8),
    isLight = true,
)

val DarkVayuColors = VayuColors(
    background = Color(0xFF171513),
    primarySurface = Color(0xFF24211E),
    secondarySurface = Color(0xFF302B27),
    primaryText = Color(0xFFF4EEE7),
    secondaryText = Color(0xFFA69B90),
    accent = Color(0xFFC69A7D),
    accentContainer = Color(0xFF49382D),
    onAccent = Color(0xFF171513),
    onAccentContainer = Color(0xFFF4EEE7),
    divider = Color(0xFF39332E),
    error = Color(0xFFD98070),
    onError = Color(0xFF171513),
    isLight = false,
)

internal fun VayuColors.toMaterialColorScheme(): ColorScheme =
    if (isLight) {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            secondary = secondarySurface,
            onSecondary = primaryText,
            secondaryContainer = accentContainer,
            onSecondaryContainer = onAccentContainer,
            background = background,
            onBackground = primaryText,
            surface = primarySurface,
            onSurface = primaryText,
            surfaceVariant = secondarySurface,
            onSurfaceVariant = secondaryText,
            surfaceContainerLowest = primarySurface,
            surfaceContainerLow = primarySurface,
            surfaceContainer = secondarySurface,
            surfaceContainerHigh = secondarySurface,
            surfaceContainerHighest = divider,
            outline = divider,
            outlineVariant = divider,
            error = error,
            onError = onError,
        )
    } else {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            secondary = secondarySurface,
            onSecondary = primaryText,
            secondaryContainer = accentContainer,
            onSecondaryContainer = onAccentContainer,
            background = background,
            onBackground = primaryText,
            surface = primarySurface,
            onSurface = primaryText,
            surfaceVariant = secondarySurface,
            onSurfaceVariant = secondaryText,
            surfaceContainerLowest = background,
            surfaceContainerLow = primarySurface,
            surfaceContainer = primarySurface,
            surfaceContainerHigh = secondarySurface,
            surfaceContainerHighest = secondarySurface,
            outline = divider,
            outlineVariant = divider,
            error = error,
            onError = onError,
        )
    }

val LocalVayuColors = staticCompositionLocalOf { LightVayuColors }
