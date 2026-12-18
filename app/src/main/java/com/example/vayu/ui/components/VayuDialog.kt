package com.example.vayu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.vayu.core.designsystem.GlassStyle
import com.example.vayu.core.designsystem.GlassSurface
import com.example.vayu.core.designsystem.LocalDarkSurfaceContext
import com.example.vayu.core.designsystem.LocalVayuColors
import com.example.vayu.core.designsystem.VayuGlassSpec
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.resolveSurfaceContextColors
import com.example.vayu.core.designsystem.toMaterialColorScheme
import com.example.vayu.ui.navigation.rememberPredictiveBackProgress
import kotlin.math.max

private val DialogShape = RoundedCornerShape(28.dp)

/**
 * Shared dialog surface: 28dp corners, sheet veil/border glass surface, #100B08A0 scrim,
 * 24dp padding, ~400dp max width, 20sp bold title, 14sp secondary body, pill >=48dp buttons
 * (confirm filled with accent + #211610 text or destructive coral, cancel text pill, stacking
 * vertically with confirm on top when narrow/large font), and imePadding + scrollable content.
 */
@Composable
fun VayuDialog(
    title: String,
    onDismissRequest: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    body: String? = null,
    confirmEnabled: Boolean = true,
    isDestructive: Boolean = false,
    dismissLabel: String? = "Cancel",
    onDismissAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    dismissOnClickOutside: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val appColors = VayuThemeTokens.colors
    val darkContext = LocalDarkSurfaceContext.current
    val resolvedColors = resolveSurfaceContextColors(
        appColors = appColors,
        darkSurfaceContext = darkContext,
    )
    val shapes = VayuThemeTokens.shapes
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current

    val titleStyle = remember(typography.sectionHeading) {
        TextStyle(
            fontFamily = typography.sectionHeading.fontFamily,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val bodyStyle = remember(typography.body) {
        TextStyle(
            fontFamily = typography.body.fontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = dismissOnClickOutside,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val view = LocalView.current
        if (!view.isInEditMode) {
            val underlyingIsLight = appColors.isLight && !darkContext.isDarkContext
            SideEffect {
                val dialogWindow = (view.parent as? DialogWindowProvider)?.window
                if (dialogWindow != null) {
                    dialogWindow.setDimAmount(0f)
                    val controller = WindowCompat.getInsetsController(dialogWindow, view)
                    controller.isAppearanceLightStatusBars = underlyingIsLight
                    controller.isAppearanceLightNavigationBars = underlyingIsLight
                }
            }
        }

        val resolvedScheme = remember(resolvedColors) { resolvedColors.toMaterialColorScheme() }
        val backProgress = rememberPredictiveBackProgress(
            enabled = true,
            reducedMotion = motion.reducedMotion,
            onCommit = onDismissRequest,
        )

        CompositionLocalProvider(LocalVayuColors provides resolvedColors) {
            MaterialTheme(colorScheme = resolvedScheme) {
                val scrimInteraction = remember { MutableInteractionSource() }
                val cardInteraction = remember { MutableInteractionSource() }
                val enterProgress = remember { Animatable(0f) }
                LaunchedEffect(motion.reducedMotion) {
                    val spec = if (motion.reducedMotion) {
                        tween<Float>(durationMillis = com.example.vayu.core.designsystem.VayuMotion.SHORT_FADE_MS, easing = EaseOut)
                    } else {
                        motion.mediumFade()
                    }
                    enterProgress.animateTo(1f, animationSpec = spec)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawRect(
                                VayuGlassSpec.OverlayScrimColor.copy(
                                    alpha = VayuGlassSpec.OverlayScrimColor.alpha * enterProgress.value,
                                ),
                            )
                        }
                        .clickable(
                            interactionSource = scrimInteraction,
                            indication = null,
                            enabled = dismissOnClickOutside,
                            onClick = onDismissRequest,
                        )
                        .systemBarsPadding()
                        .imePadding()
                        .padding(horizontal = spacing.screenHorizontal, vertical = spacing.component),
                    contentAlignment = Alignment.Center,
                ) {
                    val dialogShape = VayuThemeTokens.shapes.dialog
                    GlassSurface(
                        style = GlassStyle.Floating,
                        shape = dialogShape,
                        immersiveDark = !resolvedColors.isLight,
                        veilAlphaOverride = VayuGlassSpec.SHEET_DIALOG_VEIL_ALPHA,
                        modifier = modifier
                            .fillMaxWidth()
                            .widthIn(max = 400.dp)
                            .graphicsLayer {
                                val enter = enterProgress.value
                                val enterScale = if (motion.reducedMotion) {
                                    1f
                                } else {
                                    com.example.vayu.core.designsystem.VayuMotion.SHEET_ENTER_SCALE +
                                        (1f - com.example.vayu.core.designsystem.VayuMotion.SHEET_ENTER_SCALE) * enter
                                }
                                val p = backProgress.value
                                val backScale = if (p > 0f && !motion.reducedMotion) 1f - 0.06f * p else 1f
                                scaleX = enterScale * backScale
                                scaleY = enterScale * backScale
                                if (p > 0f && !motion.reducedMotion) {
                                    translationY = with(density) { 16.dp.toPx() * p }
                                }
                                alpha = enter * (if (p > 0f && !motion.reducedMotion) 1f - 0.35f * p else 1f)
                            }
                            .clickable(
                                interactionSource = cardInteraction,
                                indication = null,
                                onClick = {},
                            )
                            .semantics { paneTitle = title },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(spacing.section),
                        ) {
                            Text(
                                text = title,
                                style = titleStyle,
                                color = resolvedColors.primaryText,
                                modifier = Modifier.semantics { heading() },
                            )

                            if (!body.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(spacing.compact))
                                Text(
                                    text = body,
                                    style = bodyStyle,
                                    color = resolvedColors.secondaryText,
                                )
                            }

                            if (content != null) {
                                Spacer(modifier = Modifier.height(spacing.component))
                                content()
                            }

                            Spacer(modifier = Modifier.height(spacing.section))

                            DialogButtonsRow(
                                confirmButton = {
                                    val containerColor = if (isDestructive) {
                                        resolvedColors.destructive
                                    } else {
                                        resolvedColors.accent
                                    }
                                    val contentColor = if (isDestructive) {
                                        resolvedColors.onDestructive
                                    } else {
                                        resolveSegmentedSelectedTextColor(
                                            accentColor = resolvedColors.accent,
                                            preferredOnAccent = resolvedColors.onAccent,
                                        )
                                    }
                                    Button(
                                        onClick = onConfirm,
                                        enabled = confirmEnabled,
                                        shape = shapes.pill,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = containerColor,
                                            contentColor = contentColor,
                                            disabledContainerColor = containerColor.copy(alpha = 0.38f),
                                            disabledContentColor = contentColor.copy(alpha = 0.60f),
                                        ),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                        modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                                    ) {
                                        Text(
                                            text = confirmLabel,
                                            style = typography.trackTitle,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                },
                                secondaryButton = if (!secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null) {
                                    {
                                        TextButton(
                                            onClick = onSecondaryAction,
                                            shape = shapes.pill,
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                            modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                                        ) {
                                            Text(
                                                text = secondaryActionLabel,
                                                style = typography.trackTitle,
                                                color = resolvedColors.accentText,
                                            )
                                        }
                                    }
                                } else {
                                    null
                                },
                                dismissButton = if (!dismissLabel.isNullOrBlank()) {
                                    {
                                        TextButton(
                                            onClick = onDismissAction ?: onDismissRequest,
                                            shape = shapes.pill,
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                            modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                                        ) {
                                            Text(
                                                text = dismissLabel,
                                                style = typography.trackTitle,
                                                color = resolvedColors.secondaryText,
                                            )
                                        }
                                    }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Places dialog action pills horizontally when they fit on one line, or stacks them
 * vertically (confirm on top, secondary middle, cancel bottom) when space is tight.
 */
@Composable
private fun DialogButtonsRow(
    confirmButton: @Composable () -> Unit,
    secondaryButton: (@Composable () -> Unit)?,
    dismissButton: (@Composable () -> Unit)?,
) {
    // Emit children in visual-stack order: Confirm first (top when stacked, rightmost when horizontal).
    Layout(
        content = {
            confirmButton()
            secondaryButton?.invoke()
            dismissButton?.invoke()
        },
        modifier = Modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val gapPx = 8.dp.roundToPx()
        val maxW = constraints.maxWidth
        val looseConstraints = constraints.copy(minWidth = 0)
        val naturalPlaceables = measurables.map { it.measure(looseConstraints) }
        val totalNaturalWidth = naturalPlaceables.sumOf { it.width } +
            gapPx * (naturalPlaceables.size - 1).coerceAtLeast(0)

        if (totalNaturalWidth <= maxW) {
            // Horizontal row: right-aligned [dismiss] [secondary] [confirm]
            val rowHeight = naturalPlaceables.maxOfOrNull { it.height } ?: 0
            layout(maxW, rowHeight) {
                var x = maxW
                for (placeable in naturalPlaceables) {
                    x -= placeable.width
                    val y = (rowHeight - placeable.height) / 2
                    placeable.placeRelative(x, y)
                    x -= gapPx
                }
            }
        } else {
            // Vertical stack: confirm on top, full-width pills
            val fullWidthConstraints = constraints.copy(minWidth = maxW, maxWidth = maxW)
            val stacked: List<Placeable> = measurables.map { it.measure(fullWidthConstraints) }
            val totalHeight = stacked.sumOf { it.height } +
                gapPx * (stacked.size - 1).coerceAtLeast(0)
            layout(maxW, max(0, totalHeight)) {
                var y = 0
                for (placeable in stacked) {
                    placeable.placeRelative(0, y)
                    y += placeable.height + gapPx
                }
            }
        }
    }
}
