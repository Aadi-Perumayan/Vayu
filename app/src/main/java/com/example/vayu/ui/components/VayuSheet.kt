package com.example.vayu.ui.components

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.vayu.R
import com.example.vayu.core.designsystem.GlassStyle
import com.example.vayu.core.designsystem.GlassSurface
import com.example.vayu.core.designsystem.LocalDarkSurfaceContext
import com.example.vayu.core.designsystem.LocalVayuColors
import com.example.vayu.core.designsystem.VayuGlassSpec
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.resolveSurfaceContextColors
import com.example.vayu.core.designsystem.toMaterialColorScheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal val VayuSheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
internal val VayuTopSheetShape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
private val VayuSheetMaxWidth = 640.dp
private const val VAYU_SHEET_MAX_HEIGHT_FRACTION = 0.87f
private val VAYU_TOP_SHEET_DISMISS_DRAG_DP = 72.dp
private val VAYU_TOP_SHEET_DISMISS_FLING_DP_PER_SEC = 550.dp

/**
 * Shared modal bottom sheet wrapper: 32dp top corners, 36x4dp muted drag handle with TalkBack
 * dismiss action, #100B08A0 scrim, max height 87% of screen, max width 640dp centered on wide
 * screens, 7b translucent glass veil (no blur) + 1dp top border, safe-area bottom padding
 * (navigation bar inset + 16dp), and dark player context propagation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VayuSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    paneTitle: String? = null,
    scrollable: Boolean = true,
    dismissOnBackPress: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val appColors = VayuThemeTokens.colors
    val darkContext = LocalDarkSurfaceContext.current
    val resolvedColors = resolveSurfaceContextColors(
        appColors = appColors,
        darkSurfaceContext = darkContext,
    )
    val shapes = VayuThemeTokens.shapes
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val maxSheetHeight = remember(screenHeightDp) {
        (screenHeightDp * VAYU_SHEET_MAX_HEIGHT_FRACTION).dp
    }
    val underlyingIsLight = appColors.isLight && !darkContext.isDarkContext
    val dismissActionLabel = stringResource(R.string.sheet_drag_handle_dismiss)
    val scope = rememberCoroutineScope()

    val dismissWithState: () -> Unit = {
        scope.launch {
            sheetState.hide()
        }.invokeOnCompletion {
            if (!sheetState.isVisible) {
                onDismissRequest()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        sheetMaxWidth = VayuSheetMaxWidth,
        shape = VayuSheetShape,
        containerColor = Color.Transparent,
        contentColor = resolvedColors.primaryText,
        tonalElevation = 0.dp,
        scrimColor = VayuGlassSpec.OverlayScrimColor,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        properties = ModalBottomSheetProperties(
            isAppearanceLightStatusBars = underlyingIsLight,
            isAppearanceLightNavigationBars = underlyingIsLight,
            shouldDismissOnBackPress = dismissOnBackPress,
            shouldDismissOnClickOutside = true,
        ),
        modifier = modifier,
    ) {
        val resolvedScheme = remember(resolvedColors) { resolvedColors.toMaterialColorScheme() }

        CompositionLocalProvider(LocalVayuColors provides resolvedColors) {
            MaterialTheme(colorScheme = resolvedScheme) {
                GlassSurface(
                    style = GlassStyle.Sheet,
                    shape = VayuThemeTokens.shapes.bottomSheet,
                    immersiveDark = !resolvedColors.isLight,
                    veilAlphaOverride = VayuGlassSpec.SHEET_DIALOG_VEIL_ALPHA,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxSheetHeight)
                        .semantics {
                            if (!paneTitle.isNullOrBlank()) {
                                this.paneTitle = paneTitle
                            }
                        },
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val handleInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = handleInteraction,
                                    indication = null,
                                    onClick = dismissWithState,
                                )
                                .semantics(mergeDescendants = true) {
                                    contentDescription = dismissActionLabel
                                    role = Role.Button
                                    onClick(label = dismissActionLabel) {
                                        dismissWithState()
                                        true
                                    }
                                }
                                .padding(top = 12.dp, bottom = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(shapes.pill)
                                    .background(resolvedColors.primaryText.copy(alpha = 0.28f)),
                            )
                        }

                        val bodyModifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (scrollable) {
                                    Modifier.verticalScroll(rememberScrollState())
                                } else {
                                    Modifier
                                },
                            )
                            .navigationBarsPadding()
                            .padding(bottom = 16.dp)

                        Column(
                            modifier = bodyModifier,
                            content = content,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Reusable top-anchored modal sheet variant matching [VayuSheet]'s glass styling:
 * full-width panel anchored to the top edge, sliding down with the shared spring,
 * 32dp bottom corners, status-bar & cutout top insets, dimmed scrim, swipe-up / scrim /
 * predictive-back dismissal, reduced-motion instant fade, and TalkBack focus transfer.
 */
@Composable
fun VayuTopSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    paneTitle: String? = null,
    scrollable: Boolean = true,
    dismissOnBackPress: Boolean = true,
    returnFocusRequester: FocusRequester? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val appColors = VayuThemeTokens.colors
    val darkContext = LocalDarkSurfaceContext.current
    val resolvedColors = resolveSurfaceContextColors(
        appColors = appColors,
        darkSurfaceContext = darkContext,
    )
    val motion = VayuThemeTokens.motion
    val shapes = VayuThemeTokens.shapes
    val density = LocalDensity.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val maxSheetHeight = remember(screenHeightDp) {
        (screenHeightDp * VAYU_SHEET_MAX_HEIGHT_FRACTION).dp
    }
    val dismissActionLabel = stringResource(R.string.sheet_drag_handle_dismiss)
    val scope = rememberCoroutineScope()

    val revealProgress = remember { Animatable(if (visible) 1f else 0f) }
    val dragOffsetPx = remember { Animatable(0f) }
    var panelHeightPx by remember { mutableIntStateOf(0) }
    var wasVisible by remember { mutableStateOf(visible) }
    val panelFocusRequester = remember { FocusRequester() }

    LaunchedEffect(visible, motion.reducedMotion) {
        if (visible) {
            dragOffsetPx.snapTo(0f)
            if (motion.reducedMotion) {
                revealProgress.snapTo(1f)
            } else {
                revealProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = motion.mediumFade(),
                )
            }
        } else {
            if (motion.reducedMotion) {
                revealProgress.snapTo(0f)
            } else {
                revealProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = motion.sheetExitFade(),
                )
            }
            dragOffsetPx.snapTo(0f)
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            runCatching { panelFocusRequester.requestFocus() }
        } else if (wasVisible) {
            runCatching { returnFocusRequester?.requestFocus() }
        }
        wasVisible = visible
    }

    if (LocalOnBackPressedDispatcherOwner.current != null) {
        PredictiveBackHandler(enabled = visible && dismissOnBackPress) { backEvents ->
            try {
                backEvents.collect { event ->
                    if (!motion.reducedMotion) {
                        revealProgress.snapTo((1f - event.progress).coerceIn(0f, 1f))
                    }
                }
                if (motion.reducedMotion) {
                    revealProgress.snapTo(0f)
                }
                onDismissRequest()
            } catch (e: CancellationException) {
                withContext(NonCancellable) {
                    if (motion.reducedMotion) {
                        revealProgress.snapTo(1f)
                    } else {
                        revealProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = motion.floatSpring(),
                        )
                    }
                }
                throw e
            }
        }
    }

    if (!visible && revealProgress.value <= 0.001f) return

    val dismissThresholdPx = with(density) { VAYU_TOP_SHEET_DISMISS_DRAG_DP.toPx() }
    val dismissFlingPxPerSec = with(density) { VAYU_TOP_SHEET_DISMISS_FLING_DP_PER_SEC.toPx() }
    val scrollState = rememberScrollState()

    val nestedScrollDismiss = remember(visible, motion.reducedMotion, dismissThresholdPx, dismissFlingPxPerSec) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!visible || source != NestedScrollSource.UserInput) return Offset.Zero
                val currentDrag = dragOffsetPx.value
                if (currentDrag < 0f && available.y > 0f) {
                    val next = (currentDrag + available.y).coerceAtMost(0f)
                    val consumedY = next - currentDrag
                    scope.launch { dragOffsetPx.snapTo(next) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!visible || source != NestedScrollSource.UserInput) return Offset.Zero
                if (available.y < 0f) {
                    val next = (dragOffsetPx.value + available.y).coerceAtMost(0f)
                    scope.launch { dragOffsetPx.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (!visible) return Velocity.Zero
                val currentDrag = dragOffsetPx.value
                if (currentDrag < 0f) {
                    if (-currentDrag >= dismissThresholdPx || available.y <= -dismissFlingPxPerSec) {
                        onDismissRequest()
                    } else if (motion.reducedMotion) {
                        dragOffsetPx.snapTo(0f)
                    } else {
                        dragOffsetPx.animateTo(0f, animationSpec = motion.floatSpring())
                    }
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val resolvedScheme = remember(resolvedColors) { resolvedColors.toMaterialColorScheme() }

    CompositionLocalProvider(LocalVayuColors provides resolvedColors) {
        MaterialTheme(colorScheme = resolvedScheme) {
            Box(modifier = modifier.fillMaxSize()) {
                val scrimInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = revealProgress.value.coerceIn(0f, 1f)
                        }
                        .background(VayuGlassSpec.OverlayScrimColor)
                        .clickable(
                            enabled = visible,
                            interactionSource = scrimInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onDismissRequest,
                        )
                        .semantics {
                            contentDescription = dismissActionLabel
                            onClick(label = dismissActionLabel) {
                                onDismissRequest()
                                true
                            }
                        },
                )

                val panelInteraction = remember { MutableInteractionSource() }
                GlassSurface(
                    style = GlassStyle.Sheet,
                    shape = VayuThemeTokens.shapes.topSheet,
                    immersiveDark = !resolvedColors.isLight,
                    veilAlphaOverride = VayuGlassSpec.SHEET_DIALOG_VEIL_ALPHA,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .heightIn(max = maxSheetHeight)
                        .onSizeChanged { panelHeightPx = it.height }
                        .graphicsLayer {
                            val p = revealProgress.value.coerceIn(0f, 1f)
                            if (motion.reducedMotion) {
                                alpha = p
                                translationY = 0f
                            } else {
                                alpha = p
                                val hiddenOffset = if (panelHeightPx > 0) {
                                    -panelHeightPx.toFloat()
                                } else {
                                    -1_200f
                                }
                                translationY = hiddenOffset * (1f - p) + dragOffsetPx.value.coerceAtMost(0f)
                            }
                        }
                        .nestedScroll(nestedScrollDismiss)
                        .clickable(
                            interactionSource = panelInteraction,
                            indication = null,
                            onClick = {},
                        )
                        .focusRequester(panelFocusRequester)
                        .focusable()
                        .semantics {
                            if (!paneTitle.isNullOrBlank()) {
                                this.paneTitle = paneTitle
                            }
                        },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.statusBars
                                    .union(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                            ),
                    ) {
                        val bodyModifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .then(
                                if (scrollable) {
                                    Modifier.verticalScroll(scrollState)
                                } else {
                                    Modifier
                                },
                            )
                            .padding(top = 8.dp)

                        Column(
                            modifier = bodyModifier,
                            content = content,
                        )

                        val handleInteraction = remember { MutableInteractionSource() }
                        var handleDragAccumulated by remember { mutableIntStateOf(0) }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(visible, motion.reducedMotion, dismissThresholdPx) {
                                    if (!visible) return@pointerInput
                                    detectVerticalDragGestures(
                                        onDragStart = { handleDragAccumulated = 0 },
                                        onVerticalDrag = { _, dragAmount ->
                                            val next = (dragOffsetPx.value + dragAmount).coerceAtMost(0f)
                                            handleDragAccumulated = (-next).toInt()
                                            scope.launch { dragOffsetPx.snapTo(next) }
                                        },
                                        onDragEnd = {
                                            if (handleDragAccumulated >= dismissThresholdPx) {
                                                onDismissRequest()
                                            } else {
                                                scope.launch {
                                                    if (motion.reducedMotion) {
                                                        dragOffsetPx.snapTo(0f)
                                                    } else {
                                                        dragOffsetPx.animateTo(
                                                            targetValue = 0f,
                                                            animationSpec = motion.floatSpring(),
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            scope.launch {
                                                if (motion.reducedMotion) {
                                                    dragOffsetPx.snapTo(0f)
                                                } else {
                                                    dragOffsetPx.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = motion.floatSpring(),
                                                    )
                                                }
                                            }
                                        },
                                    )
                                }
                                .clickable(
                                    interactionSource = handleInteraction,
                                    indication = null,
                                    onClick = onDismissRequest,
                                )
                                .semantics(mergeDescendants = true) {
                                    contentDescription = dismissActionLabel
                                    role = Role.Button
                                    onClick(label = dismissActionLabel) {
                                        onDismissRequest()
                                        true
                                    }
                                }
                                .padding(top = 10.dp, bottom = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(shapes.pill)
                                    .background(resolvedColors.primaryText.copy(alpha = 0.28f)),
                            )
                        }
                    }
                }
            }
        }
    }
}
