package com.example.vayu.core.designsystem

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.vayu.core.model.CardRoundness
import com.example.vayu.core.model.ColorTheme
import com.example.vayu.core.model.ColourSource
import com.example.vayu.core.model.CoverShape
import com.example.vayu.core.model.DockLabelsMode
import com.example.vayu.core.model.ListDensity
import com.example.vayu.core.model.LyricsTextSize
import com.example.vayu.core.model.ProgressBarStyle
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.isTintCoversWithThemeEnabled
import com.example.vayu.core.model.resolveColourSchemeSource
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverColorSample
import com.example.vayu.core.palette.CoverPalette

object VayuThemeTokens {
    val colors: VayuColors
        @Composable
        @ReadOnlyComposable
        get() = LocalVayuColors.current

    val typography: VayuTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalVayuTypography.current

    val spacing: VayuSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalVayuSpacing.current

    val shapes: VayuShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalVayuShapes.current

    val motion: VayuMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalVayuMotion.current

    val surfaceStyle: SurfaceStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalSurfaceStyle.current

    val listDensity: VayuListDensityDimensions
        @Composable
        @ReadOnlyComposable
        get() = LocalVayuListDensity.current

    val coverShape: CoverShape
        @Composable
        @ReadOnlyComposable
        get() = LocalCoverShape.current

    val dockLabelsMode: DockLabelsMode
        @Composable
        @ReadOnlyComposable
        get() = LocalDockLabelsMode.current

    val progressBarStyle: ProgressBarStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalProgressBarStyle.current

    val lyricsTextSize: LyricsTextSize
        @Composable
        @ReadOnlyComposable
        get() = LocalLyricsTextSize.current
}

@Composable
fun resolveCoverAppearance(themeMode: ThemeMode): CoverAppearance {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    return if (darkTheme) CoverAppearance.DARK else CoverAppearance.LIGHT
}

@Composable
fun VayuTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorTheme: ColorTheme = ColorTheme.CLASSIC,
    colourSource: ColourSource? = null,
    tintCoversWithTheme: Boolean = false,
    surfaceStyle: SurfaceStyle = SurfaceStyle.GLASS,
    amoledBlack: Boolean = false,
    listDensity: ListDensity = ListDensity.DEFAULT,
    cardRoundness: CardRoundness = CardRoundness.DEFAULT,
    coverShape: CoverShape = CoverShape.DEFAULT,
    dockLabelsMode: DockLabelsMode = DockLabelsMode.DEFAULT,
    progressBarStyle: ProgressBarStyle = ProgressBarStyle.DEFAULT,
    lyricsTextSize: LyricsTextSize = LyricsTextSize.DEFAULT,
    dynamicPalette: CoverPalette? = null,
    dynamicArtworkEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val effectiveColourSource = colourSource ?: when {
        dynamicArtworkEnabled -> ColourSource.TRACK
        colorTheme != ColorTheme.WALLPAPER -> ColourSource.THEME
        else -> ColourSource.WALLPAPER
    }
    val effectiveTintWithTheme = effectiveColourSource == ColourSource.WALLPAPER && tintCoversWithTheme

    val (resolvedWallpaperScheme, isClassicWallpaperResolved) = remember(context, darkTheme) {
        resolveBaseColorScheme(
            context = context,
            colorTheme = ColorTheme.WALLPAPER,
            isDark = darkTheme,
        )
    }
    val (resolvedPresetScheme, isClassicPresetResolved) = remember(context, colorTheme, darkTheme) {
        resolveBaseColorScheme(
            context = context,
            colorTheme = colorTheme,
            isDark = darkTheme,
        )
    }
    val (resolvedBaseScheme, isClassicResolved) = remember(
        effectiveColourSource,
        colorTheme,
        resolvedWallpaperScheme,
        resolvedPresetScheme,
        isClassicWallpaperResolved,
        isClassicPresetResolved,
    ) {
        when (effectiveColourSource) {
            ColourSource.THEME -> resolvedPresetScheme to isClassicPresetResolved
            ColourSource.WALLPAPER, ColourSource.TRACK -> resolvedWallpaperScheme to isClassicWallpaperResolved
        }
    }
    val (resolvedDarkScheme, isClassicDarkResolved) = remember(context, effectiveColourSource, colorTheme) {
        val darkTargetTheme = if (effectiveColourSource == ColourSource.THEME) {
            colorTheme
        } else {
            ColorTheme.WALLPAPER
        }
        resolveBaseColorScheme(
            context = context,
            colorTheme = darkTargetTheme,
            isDark = true,
        )
    }
    val wallpaperThemeColors = remember(resolvedWallpaperScheme, darkTheme, isClassicWallpaperResolved) {
        resolvedWallpaperScheme.toVayuColors(isLight = !darkTheme, isClassic = isClassicWallpaperResolved)
    }
    val presetThemeColors = remember(resolvedPresetScheme, darkTheme, isClassicPresetResolved) {
        resolvedPresetScheme.toVayuColors(isLight = !darkTheme, isClassic = isClassicPresetResolved)
    }
    val baseDarkThemeColors = remember(resolvedDarkScheme, isClassicDarkResolved) {
        resolvedDarkScheme.toVayuColors(isLight = false, isClassic = isClassicDarkResolved)
    }
    val themeTintSample = remember(effectiveTintWithTheme, resolvedWallpaperScheme) {
        if (effectiveTintWithTheme) {
            buildThemeTintColorSample(
                primaryContainer = resolvedWallpaperScheme.primaryContainer,
                secondaryContainer = resolvedWallpaperScheme.secondaryContainer,
                tertiaryContainer = resolvedWallpaperScheme.tertiaryContainer,
            )
        } else {
            null
        }
    }

    val resolvedSource = remember(
        effectiveColourSource,
        colorTheme,
        wallpaperThemeColors,
        presetThemeColors,
        dynamicPalette,
        amoledBlack,
    ) {
        resolveColourSchemeSource(
            colourSource = effectiveColourSource,
            selectedPreset = colorTheme,
            wallpaperScheme = wallpaperThemeColors,
            presetScheme = presetThemeColors,
            trackScheme = dynamicPalette?.toVayuColors(),
            amoled = amoledBlack,
        )
    }

    val targetColors = remember(resolvedSource, surfaceStyle) {
        val base = resolvedSource.value
        val withAmoled = if (resolvedSource.amoled && !base.isLight) {
            base.withAmoledBlack()
        } else {
            base
        }
        if (surfaceStyle == SurfaceStyle.FLAT) {
            withAmoled.withFlatSurfaceStyle()
        } else {
            withAmoled
        }
    }

    // Keep a single stable State-backed VayuColors instance in LocalVayuColors
    // so color changes update draw-phase readers without recomposing lists.
    val colorState = remember { targetColors.copyOf() }
    val transitionProgress = remember { Animatable(1f) }
    val transitionTracker = remember {
        ThemeTransitionTracker(
            lastDarkTheme = darkTheme,
            lastColorTheme = colorTheme,
            lastColourSource = effectiveColourSource,
            lastTintCoversWithTheme = effectiveTintWithTheme,
            lastSurfaceStyle = surfaceStyle,
            lastDynamicArtworkEnabled = dynamicArtworkEnabled,
            lastAmoledBlack = amoledBlack,
        )
    }

    val typography = remember { VayuTypography() }
    val spacing = remember { VayuSpacing() }
    val shapes = remember(cardRoundness) { vayuShapesForRoundness(cardRoundness) }
    val densityDimensions = remember(listDensity) { listDensityDimensionsFor(listDensity) }
    var reducedMotion by remember(context) {
        mutableStateOf(isReducedMotionEnabled(context))
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        reducedMotion = isReducedMotionEnabled(context)
    }
    val motion = remember(reducedMotion) {
        VayuMotion(reducedMotion = reducedMotion)
    }

    LaunchedEffect(targetColors, motion.reducedMotion) {
        val sourceChanged = transitionTracker.lastColourSource != effectiveColourSource ||
            transitionTracker.lastColorTheme != colorTheme
        val modeChanged = transitionTracker.lastDarkTheme != darkTheme ||
            sourceChanged ||
            transitionTracker.lastTintCoversWithTheme != effectiveTintWithTheme ||
            transitionTracker.lastSurfaceStyle != surfaceStyle ||
            transitionTracker.lastDynamicArtworkEnabled != dynamicArtworkEnabled ||
            transitionTracker.lastAmoledBlack != amoledBlack
        transitionTracker.lastDarkTheme = darkTheme
        transitionTracker.lastColorTheme = colorTheme
        transitionTracker.lastColourSource = effectiveColourSource
        transitionTracker.lastTintCoversWithTheme = effectiveTintWithTheme
        transitionTracker.lastSurfaceStyle = surfaceStyle
        transitionTracker.lastDynamicArtworkEnabled = dynamicArtworkEnabled
        transitionTracker.lastAmoledBlack = amoledBlack

        if (colorState.matchesColors(targetColors)) {
            transitionProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (motion.reducedMotion || sourceChanged) {
            transitionProgress.snapTo(1f)
            colorState.updateFrom(targetColors)
            return@LaunchedEffect
        }

        // Interruptible: snapshot current on-screen colors (not previous target) as `from`.
        val fromSnapshot = colorState.toOklabSnapshot()
        val toSnapshot = targetColors.toOklabSnapshot()
        val durationMs = if (modeChanged) {
            VayuMotion.MODE_TRANSITION_DURATION_MS
        } else {
            VayuMotion.PALETTE_TRANSITION_DURATION_MS
        }
        transitionProgress.snapTo(0f)
        transitionProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = EaseOut),
        ) {
            colorState.interpolateOklabFrom(fromSnapshot, toSnapshot, value)
        }
        colorState.updateFrom(targetColors)
    }

    val effectiveIsLight = targetColors.isLight
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.setBackgroundDrawable(ColorDrawable(targetColors.background.toArgb()))
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = effectiveIsLight
                controller.isAppearanceLightNavigationBars = effectiveIsLight
            }
        }
    }

    val materialColorScheme = remember(targetColors, resolvedBaseScheme, resolvedSource, amoledBlack) {
        if (resolvedSource.kind == com.example.vayu.core.model.ResolvedSchemeKind.TRACK) {
            targetColors.toMaterialColorScheme()
        } else if (amoledBlack && !targetColors.isLight) {
            targetColors.toMaterialColorScheme()
        } else {
            resolvedBaseScheme
        }
    }

    CompositionLocalProvider(
        LocalVayuColors provides colorState,
        LocalIsAmoledActive provides targetColors.isAmoledBlack,
        LocalSurfaceStyle provides surfaceStyle,
        LocalThemeTintSample provides themeTintSample,
        LocalBaseDarkVayuColors provides baseDarkThemeColors,
        LocalVayuTypography provides typography,
        LocalVayuSpacing provides spacing,
        LocalVayuShapes provides shapes,
        LocalVayuListDensity provides densityDimensions,
        LocalCardRoundness provides cardRoundness,
        LocalCoverShape provides coverShape,
        LocalDockLabelsMode provides dockLabelsMode,
        LocalProgressBarStyle provides progressBarStyle,
        LocalLyricsTextSize provides lyricsTextSize,
        LocalVayuMotion provides motion,
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = typography.toMaterialTypography(),
            shapes = shapes.toMaterialShapes(),
            content = content,
        )
    }
}

/**
 * Provides an always-dark [LocalVayuColors] override (via [toNowPlayingDarkVayuColors]) with
 * 420ms OKLab track transitions and light status/navigation bar icons restored on leave.
 * Reused by Now Playing and Lyrics screens without duplicating state or system-bar handling.
 */
val LocalIsAmoledActive = staticCompositionLocalOf { false }

val LocalSurfaceStyle = staticCompositionLocalOf { SurfaceStyle.GLASS }

val LocalThemeTintSample = staticCompositionLocalOf<CoverColorSample?> { null }

val LocalBaseDarkVayuColors = staticCompositionLocalOf { DarkVayuColors }

@Immutable
data class DarkSurfaceContext(
    val isDarkContext: Boolean = false,
    val darkColors: VayuColors? = null,
)

val LocalDarkSurfaceContext = staticCompositionLocalOf { DarkSurfaceContext() }

/**
 * Pure token-selection helper for sheets and dialogs: uses the dark player tokens when
 * [darkSurfaceContext] is active (even in Light app mode), otherwise follows [appColors].
 */
fun resolveSurfaceContextColors(
    appColors: VayuColors,
    darkSurfaceContext: DarkSurfaceContext,
): VayuColors = if (darkSurfaceContext.isDarkContext) {
    darkSurfaceContext.darkColors ?: NowPlayingDefaultDarkVayuColors
} else {
    appColors
}

@Composable
fun VayuAlwaysDarkScope(
    darkCoverPalette: CoverPalette?,
    dynamicArtworkEnabled: Boolean,
    content: @Composable (appColors: VayuColors) -> Unit,
) {
    val appColors = VayuThemeTokens.colors
    val motion = VayuThemeTokens.motion
    val baseDarkColors = LocalBaseDarkVayuColors.current
    val themeTintActive = LocalThemeTintSample.current != null
    val view = LocalView.current
    val currentParentIsLight by rememberUpdatedState(appColors.isLight)

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
        DisposableEffect(view) {
            onDispose {
                val window = (view.context as? Activity)?.window
                if (window != null) {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = currentParentIsLight
                    controller.isAppearanceLightNavigationBars = currentParentIsLight
                }
            }
        }
    }

    val fallbackDarkTokens = remember(baseDarkColors) {
        baseDarkColors.toNowPlayingDarkColorsFromTheme()
    }
    val surfaceStyle = LocalSurfaceStyle.current
    val targetDarkColors = remember(
        darkCoverPalette,
        dynamicArtworkEnabled,
        appColors.isAmoledBlack,
        surfaceStyle,
        fallbackDarkTokens,
        themeTintActive,
    ) {
        val base = if (themeTintActive) {
            fallbackDarkTokens
        } else {
            darkCoverPalette.toNowPlayingDarkVayuColors(
                dynamicArtworkEnabled = dynamicArtworkEnabled,
                fallbackDarkColors = fallbackDarkTokens,
            )
        }
        val withAmoled = if (appColors.isAmoledBlack) base.withAmoledBlack() else base
        if (surfaceStyle == SurfaceStyle.FLAT) withAmoled.withFlatSurfaceStyle() else withAmoled
    }
    val darkColorState = remember { targetDarkColors.copyOf() }
    val transitionProgress = remember { Animatable(1f) }
    var lastDynamicArtworkEnabled by remember { mutableStateOf(dynamicArtworkEnabled) }
    var lastAmoledBlack by remember { mutableStateOf(appColors.isAmoledBlack) }
    var lastThemeTintActive by remember { mutableStateOf(themeTintActive) }

    LaunchedEffect(targetDarkColors, motion.reducedMotion) {
        val modeChanged = lastDynamicArtworkEnabled != dynamicArtworkEnabled ||
            lastAmoledBlack != appColors.isAmoledBlack ||
            lastThemeTintActive != themeTintActive
        lastDynamicArtworkEnabled = dynamicArtworkEnabled
        lastAmoledBlack = appColors.isAmoledBlack
        lastThemeTintActive = themeTintActive

        if (darkColorState.matchesColors(targetDarkColors)) {
            transitionProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (motion.reducedMotion) {
            transitionProgress.snapTo(1f)
            darkColorState.updateFrom(targetDarkColors)
            return@LaunchedEffect
        }
        val fromSnapshot = darkColorState.toOklabSnapshot()
        val toSnapshot = targetDarkColors.toOklabSnapshot()
        val durationMs = if (modeChanged) {
            VayuMotion.MODE_TRANSITION_DURATION_MS
        } else {
            VayuMotion.PALETTE_TRANSITION_DURATION_MS
        }
        transitionProgress.snapTo(0f)
        transitionProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = EaseOut),
        ) {
            darkColorState.interpolateOklabFrom(fromSnapshot, toSnapshot, value)
        }
        darkColorState.updateFrom(targetDarkColors)
    }

    CompositionLocalProvider(
        LocalVayuColors provides darkColorState,
        LocalDarkSurfaceContext provides DarkSurfaceContext(
            isDarkContext = true,
            darkColors = darkColorState,
        ),
    ) {
        content(appColors)
    }
}

private class ThemeTransitionTracker(
    var lastDarkTheme: Boolean,
    var lastColorTheme: ColorTheme,
    var lastColourSource: ColourSource,
    var lastTintCoversWithTheme: Boolean,
    var lastSurfaceStyle: SurfaceStyle,
    var lastDynamicArtworkEnabled: Boolean,
    var lastAmoledBlack: Boolean,
)
