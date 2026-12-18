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
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.palette.CoverAppearance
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
    amoledBlack: Boolean = false,
    dynamicPalette: CoverPalette? = null,
    dynamicArtworkEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val targetColors = remember(darkTheme, amoledBlack, dynamicPalette, dynamicArtworkEnabled) {
        val base = when {
            dynamicArtworkEnabled && dynamicPalette != null -> dynamicPalette.toVayuColors()
            darkTheme -> DarkVayuColors
            else -> LightVayuColors
        }
        if (amoledBlack && !base.isLight && dynamicArtworkEnabled) {
            base.withAmoledBlack()
        } else {
            base
        }
    }

    // Keep a single stable State-backed VayuColors instance in LocalVayuColors
    // so color changes update draw-phase readers without recomposing lists.
    val colorState = remember { targetColors.copyOf() }
    val transitionProgress = remember { Animatable(1f) }
    val transitionTracker = remember {
        ThemeTransitionTracker(
            lastDarkTheme = darkTheme,
            lastDynamicArtworkEnabled = dynamicArtworkEnabled,
            lastAmoledBlack = amoledBlack,
        )
    }

    val typography = remember { VayuTypography() }
    val spacing = remember { VayuSpacing() }
    val shapes = remember { VayuShapes() }
    val context = LocalContext.current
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
        val modeChanged = transitionTracker.lastDarkTheme != darkTheme ||
            transitionTracker.lastDynamicArtworkEnabled != dynamicArtworkEnabled ||
            transitionTracker.lastAmoledBlack != amoledBlack
        transitionTracker.lastDarkTheme = darkTheme
        transitionTracker.lastDynamicArtworkEnabled = dynamicArtworkEnabled
        transitionTracker.lastAmoledBlack = amoledBlack

        if (colorState.matchesColors(targetColors)) {
            transitionProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (motion.reducedMotion) {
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

    val materialColorScheme = remember(targetColors) {
        targetColors.toMaterialColorScheme()
    }

    CompositionLocalProvider(
        LocalVayuColors provides colorState,
        LocalIsAmoledActive provides targetColors.isAmoledBlack,
        LocalVayuTypography provides typography,
        LocalVayuSpacing provides spacing,
        LocalVayuShapes provides shapes,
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

    val targetDarkColors = remember(darkCoverPalette, dynamicArtworkEnabled, appColors.isAmoledBlack) {
        val base = darkCoverPalette.toNowPlayingDarkVayuColors(dynamicArtworkEnabled)
        if (appColors.isAmoledBlack) base.withAmoledBlack() else base
    }
    val darkColorState = remember { targetDarkColors.copyOf() }
    val transitionProgress = remember { Animatable(1f) }
    var lastDynamicArtworkEnabled by remember { mutableStateOf(dynamicArtworkEnabled) }
    var lastAmoledBlack by remember { mutableStateOf(appColors.isAmoledBlack) }

    LaunchedEffect(targetDarkColors, motion.reducedMotion) {
        val modeChanged = lastDynamicArtworkEnabled != dynamicArtworkEnabled ||
            lastAmoledBlack != appColors.isAmoledBlack
        lastDynamicArtworkEnabled = dynamicArtworkEnabled
        lastAmoledBlack = appColors.isAmoledBlack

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
    var lastDynamicArtworkEnabled: Boolean,
    var lastAmoledBlack: Boolean,
)
