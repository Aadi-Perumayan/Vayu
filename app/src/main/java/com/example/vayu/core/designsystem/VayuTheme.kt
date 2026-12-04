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
fun VayuTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colors = if (darkTheme) DarkVayuColors else LightVayuColors
    val typography = VayuTypography()
    val spacing = VayuSpacing()
    val shapes = VayuShapes()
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

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalVayuColors provides colors,
        LocalVayuTypography provides typography,
        LocalVayuSpacing provides spacing,
        LocalVayuShapes provides shapes,
        LocalVayuMotion provides motion,
    ) {
        MaterialTheme(
            colorScheme = colors.toMaterialColorScheme(),
            typography = typography.toMaterialTypography(),
            shapes = shapes.toMaterialShapes(),
            content = content,
        )
    }
}
