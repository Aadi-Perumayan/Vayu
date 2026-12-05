package com.example.vayu.core.designsystem

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    dynamicPalette: CoverPalette? = null,
    dynamicArtworkEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val targetColors = remember(darkTheme, dynamicPalette, dynamicArtworkEnabled) {
        when {
            dynamicArtworkEnabled && dynamicPalette != null -> dynamicPalette.toVayuColors()
            darkTheme -> DarkVayuColors
            else -> LightVayuColors
        }
    }

    // Keep a single stable State-backed VayuColors instance in LocalVayuColors
    // so color changes update draw-phase readers without recomposing lists.
    val colorState = remember { targetColors.copyOf() }
    colorState.updateFrom(targetColors)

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

    val effectiveIsLight = targetColors.isLight
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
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
