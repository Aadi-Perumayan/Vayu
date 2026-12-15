package com.example.vayu.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Window
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Pure decision for whether the screen should be kept awake on Lyrics, Bedside, or Focus.
 */
internal fun shouldKeepScreenOn(
    settingEnabled: Boolean,
    isScreenActive: Boolean,
    isForeground: Boolean,
    isPlaying: Boolean,
): Boolean = settingEnabled && isScreenActive && isForeground && isPlaying

/**
 * Keeps the screen awake via [android.view.View.setKeepScreenOn] while [settingEnabled],
 * [isScreenActive], foreground lifecycle, and [isPlaying] are all true. Clears immediately
 * whenever any condition becomes false or the composable leaves composition.
 */
@Composable
internal fun KeepScreenOnEffect(
    settingEnabled: Boolean,
    isPlaying: Boolean,
    isScreenActive: Boolean = true,
) {
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isForeground by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        isForeground = true
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        isForeground = false
    }

    val keepOn = shouldKeepScreenOn(
        settingEnabled = settingEnabled,
        isScreenActive = isScreenActive,
        isForeground = isForeground,
        isPlaying = isPlaying,
    )

    DisposableEffect(view, keepOn) {
        view.keepScreenOn = keepOn
        onDispose {
            view.keepScreenOn = false
        }
    }
}

/**
 * Hides the system status bar with transient swipe-to-reveal while [active] and resumed,
 * and restores it on pause, exit, or disposal. Leaves the navigation bar untouched.
 */
@Composable
internal fun ImmersiveStatusBarEffect(
    active: Boolean = true,
) {
    val view = LocalView.current
    val window = remember(view) { view.context.findActivityWindow() }
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isResumed = true
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        isResumed = false
    }

    val shouldHideStatusBar = active && isResumed
    DisposableEffect(window, view, shouldHideStatusBar) {
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            if (shouldHideStatusBar) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.statusBars())
            } else {
                controller.show(WindowInsetsCompat.Type.statusBars())
            }
        }
        onDispose {
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.show(WindowInsetsCompat.Type.statusBars())
            }
        }
    }
}

/**
 * Applies cutout-safe and navigation-bar padding while keeping top status-bar space stable
 * across status bar hide/show transitions so content never jumps.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Modifier.stableImmersiveBarsPadding(): Modifier = this.windowInsetsPadding(
    WindowInsets.displayCutout
        .union(WindowInsets.statusBarsIgnoringVisibility.only(WindowInsetsSides.Top))
        .union(WindowInsets.navigationBars),
)

internal tailrec fun Context.findActivityWindow(): Window? = when (this) {
    is Activity -> window
    is ContextWrapper -> baseContext.findActivityWindow()
    else -> null
}
