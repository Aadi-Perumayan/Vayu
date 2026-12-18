package com.example.vayu.ui.player

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuGlassContrast
import com.example.vayu.core.designsystem.VayuGlassSpec
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.glassClipReveal
import com.example.vayu.core.designsystem.resolveGlassVeilColor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

enum class DockPanel {
    None,
    Lyrics,
    Queue,
    Modes,
}

internal fun toggleDockPanel(
    current: DockPanel,
    target: DockPanel,
): DockPanel = if (target == DockPanel.None || current == target) {
    DockPanel.None
} else {
    target
}

internal fun dismissDockPanel(): DockPanel = DockPanel.None

internal fun resolveDockPanelOnBack(
    current: DockPanel,
): DockPanel = DockPanel.None

internal fun resolveDockPanelOnNavigateAway(): DockPanel = DockPanel.None

internal data class DockPanelDimensions(
    val widthDp: Dp,
    val maxHeightDp: Dp,
    val fixedHeightDp: Dp?,
)

internal fun resolveEffectiveAvailablePanelSpaceDp(
    availableAboveDockDp: Dp,
    availableGapDp: Dp?,
    fallbackThresholdDp: Dp = DOCK_PANEL_GAP_FALLBACK_THRESHOLD_DP,
): Pair<Dp, Boolean> {
    if (availableGapDp == null || availableGapDp < fallbackThresholdDp) {
        return availableAboveDockDp.coerceAtLeast(DOCK_PANEL_MIN_HEIGHT_DP) to true
    }
    return availableGapDp.coerceAtLeast(DOCK_PANEL_MIN_HEIGHT_DP) to false
}

internal fun computeDockPanelDimensions(
    panel: DockPanel,
    windowHeightDp: Dp,
    dockWidthDp: Dp,
    fontScale: Float = 1f,
    availableAboveDockDp: Dp = windowHeightDp,
): DockPanelDimensions {
    val safeWidthDp = minOf(dockWidthDp.coerceAtLeast(0.dp), DOCK_PANEL_MAX_WIDTH_DP)
    if (panel == DockPanel.None) {
        return DockPanelDimensions(
            widthDp = safeWidthDp,
            maxHeightDp = 0.dp,
            fixedHeightDp = 0.dp,
        )
    }

    val safeAvailableDp = availableAboveDockDp.coerceAtLeast(DOCK_PANEL_MIN_HEIGHT_DP)
    val safeFontScale = fontScale.coerceAtLeast(1f)

    return when (panel) {
        DockPanel.Modes -> DockPanelDimensions(
            widthDp = safeWidthDp,
            maxHeightDp = safeAvailableDp,
            fixedHeightDp = null,
        )

        DockPanel.Lyrics -> {
            val lineHeightDp = (LYRICS_PANEL_LINE_HEIGHT_SP * safeFontScale).dp
            val fiveLinesHeightDp = (lineHeightDp * LYRICS_PANEL_TARGET_LINES) +
                (LYRICS_PANEL_LINE_SPACING_DP * (LYRICS_PANEL_TARGET_LINES - 1)) +
                (LYRICS_PANEL_VERTICAL_PADDING_DP * 2)
            val windowCapDp = (windowHeightDp * LYRICS_PANEL_MAX_HEIGHT_FRACTION)
                .coerceAtLeast(DOCK_PANEL_MIN_HEIGHT_DP)
            val resolvedHeightDp = minOf(fiveLinesHeightDp, windowCapDp, safeAvailableDp)
                .coerceAtLeast(DOCK_PANEL_MIN_HEIGHT_DP)
            DockPanelDimensions(
                widthDp = safeWidthDp,
                maxHeightDp = resolvedHeightDp,
                fixedHeightDp = resolvedHeightDp,
            )
        }

        DockPanel.Queue -> {
            val windowCapDp = (windowHeightDp * QUEUE_PANEL_MAX_HEIGHT_FRACTION)
                .coerceAtLeast(DOCK_PANEL_MIN_HEIGHT_DP)
            val resolvedMaxDp = minOf(windowCapDp, safeAvailableDp)
                .coerceAtLeast(DOCK_PANEL_MIN_HEIGHT_DP)
            DockPanelDimensions(
                widthDp = safeWidthDp,
                maxHeightDp = resolvedMaxDp,
                fixedHeightDp = null,
            )
        }

        DockPanel.None -> DockPanelDimensions(
            widthDp = safeWidthDp,
            maxHeightDp = 0.dp,
            fixedHeightDp = 0.dp,
        )
    }
}

internal fun compositeDockPanelSurface(
    veilToken: Color,
    isDynamicPalette: Boolean,
    backdrop: Color = Color.White,
    veilAlpha: Float = DOCK_PANEL_VEIL_ALPHA,
    sheenSample: Color = Color.Transparent,
): Color {
    val veil = resolveGlassVeilColor(
        veilToken = veilToken,
        isLight = false,
        isDynamicPalette = isDynamicPalette,
        veilAlphaOverride = veilAlpha,
    )
    return VayuGlassContrast.compositeGlassSurface(
        backdrop = backdrop,
        veil = veil,
        sheenSample = sheenSample,
    )
}

internal const val DOCK_PANEL_VEIL_ALPHA = 0.92f
internal val DOCK_PANEL_CORNER_RADIUS_DP = 28.dp
internal val DOCK_PANEL_DOCK_GAP_DP = 8.dp
internal val DOCK_PANEL_MAX_WIDTH_DP = 640.dp
internal val DOCK_PANEL_MIN_HEIGHT_DP = 120.dp
internal val DOCK_PANEL_GAP_FALLBACK_THRESHOLD_DP = 140.dp
internal val DOCK_PANEL_CONTROLS_TOP_GAP_DP = 8.dp
internal const val LYRICS_PANEL_MAX_HEIGHT_FRACTION = 0.50f
internal const val QUEUE_PANEL_MAX_HEIGHT_FRACTION = 0.60f
internal const val LYRICS_PANEL_TARGET_LINES = 5
internal val LYRICS_PANEL_LINE_SPACING_DP = 12.dp
internal val LYRICS_PANEL_VERTICAL_PADDING_DP = 18.dp
internal const val LYRICS_PANEL_LINE_HEIGHT_SP = 24f

private val DockPanelScrimColor = Color(0x48000000)
private val DockPanelTopScreenPaddingDp = 16.dp
private const val PANEL_SWITCH_FADE_IN_MS = 160
private const val PANEL_SWITCH_FADE_OUT_MS = 120

@Composable
internal fun DockPanelHost(
    activePanel: DockPanel,
    dockBoundsInOverlay: Rect?,
    controlsBottomInOverlay: Float? = null,
    lyricsButtonFocusRequester: FocusRequester,
    queueButtonFocusRequester: FocusRequester,
    modesButtonFocusRequester: FocusRequester,
    isChildBackHandlingActive: Boolean = false,
    onDismiss: (returnFocusToDock: Boolean) -> Unit,
    lyricsContent: @Composable (visible: Boolean) -> Unit,
    queueContent: @Composable (visible: Boolean) -> Unit,
    modesContent: @Composable (visible: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current

    val isOpen = activePanel != DockPanel.None
    var renderedPanel by remember { mutableStateOf(activePanel) }
    var lastOpenedPanel by remember { mutableStateOf(DockPanel.None) }
    if (activePanel != DockPanel.None) {
        renderedPanel = activePanel
        lastOpenedPanel = activePanel
    }

    val revealProgress = remember { Animatable(if (isOpen) 1f else 0f) }
    LaunchedEffect(isOpen, motion.reducedMotion) {
        val target = if (isOpen) 1f else 0f
        if (motion.reducedMotion) {
            revealProgress.snapTo(target)
        } else {
            revealProgress.animateTo(
                targetValue = target,
                animationSpec = motion.floatSpring(),
            )
        }
    }

    val panelFocusRequester = remember { FocusRequester() }
    LaunchedEffect(activePanel) {
        if (activePanel != DockPanel.None) {
            runCatching { panelFocusRequester.requestFocus() }
        }
    }

    val returnFocusToActiveButton: () -> Unit = {
        val targetRequester = when (lastOpenedPanel) {
            DockPanel.Lyrics -> lyricsButtonFocusRequester
            DockPanel.Queue -> queueButtonFocusRequester
            DockPanel.Modes -> modesButtonFocusRequester
            DockPanel.None -> null
        }
        if (targetRequester != null) {
            runCatching { targetRequester.requestFocus() }
        }
    }

    val dismissWithFocusReturn: () -> Unit = {
        onDismiss(true)
        returnFocusToActiveButton()
    }

    if (LocalOnBackPressedDispatcherOwner.current != null) {
        PredictiveBackHandler(enabled = isOpen && !isChildBackHandlingActive) { backEvents ->
            try {
                backEvents.collect { event ->
                    if (!motion.reducedMotion) {
                        revealProgress.snapTo((1f - event.progress).coerceIn(0f, 1f))
                    }
                }
                if (motion.reducedMotion) {
                    revealProgress.snapTo(0f)
                }
                dismissWithFocusReturn()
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

    if (!isOpen && revealProgress.value <= 0.001f) return
    val bounds = dockBoundsInOverlay ?: return
    val panelToRender = if (isOpen) activePanel else renderedPanel
    if (panelToRender == DockPanel.None) return

    val windowHeightDp = configuration.screenHeightDp.dp
    val dockWidthDp = with(density) { bounds.width.toDp() }
    val gapPx = with(density) { DOCK_PANEL_DOCK_GAP_DP.roundToPx() }
    val topMarginPx = with(density) { DockPanelTopScreenPaddingDp.toPx() }
    val controlsTopGapPx = with(density) { DOCK_PANEL_CONTROLS_TOP_GAP_DP.toPx() }
    val rawAboveDockDp = with(density) {
        (bounds.top - gapPx - topMarginPx).coerceAtLeast(DOCK_PANEL_MIN_HEIGHT_DP.toPx()).toDp()
    }
    val rawControlsGapDp = controlsBottomInOverlay?.let { controlsBottom ->
        with(density) { ((bounds.top - gapPx) - (controlsBottom + controlsTopGapPx)).toDp() }
    }
    val (availableAboveDockDp, _) = resolveEffectiveAvailablePanelSpaceDp(
        availableAboveDockDp = rawAboveDockDp,
        availableGapDp = rawControlsGapDp,
    )

    val dimensions = computeDockPanelDimensions(
        panel = panelToRender,
        windowHeightDp = windowHeightDp,
        dockWidthDp = dockWidthDp,
        fontScale = density.fontScale,
        availableAboveDockDp = availableAboveDockDp,
    )

    val panelWidthPx = with(density) { dimensions.widthDp.toPx() }
    val panelLeftPx = (bounds.left + (bounds.width - panelWidthPx) * 0.5f).roundToInt().coerceAtLeast(0)
    val anchorBottomPx = (bounds.top.roundToInt() - gapPx).coerceAtLeast(0)
    val anchorContainerHeightDp = with(density) { anchorBottomPx.toDp() }

    val paneTitleText = when (panelToRender) {
        DockPanel.Lyrics -> stringResource(R.string.lyrics_panel_title)
        DockPanel.Queue -> stringResource(R.string.queue_title_up_next)
        DockPanel.Modes -> stringResource(R.string.modes_panel_title)
        DockPanel.None -> ""
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Light dim scrim covering the screen outside the dock capsule so the active dock
        // highlight stays crisp and un-dimmed.
        val scrimInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val dockCutout = Path().apply {
                        val r = bounds.height * 0.5f
                        addRoundRect(
                            RoundRect(
                                rect = bounds,
                                cornerRadius = CornerRadius(r, r),
                            ),
                        )
                    }
                    val full = Path().apply {
                        addRect(Rect(0f, 0f, size.width, size.height))
                    }
                    val scrimPath = Path.combine(PathOperation.Difference, full, dockCutout)
                    onDrawBehind {
                        val p = revealProgress.value.coerceIn(0f, 1f)
                        if (p > 0.001f) {
                            drawPath(
                                path = scrimPath,
                                color = DockPanelScrimColor.copy(alpha = DockPanelScrimColor.alpha * p),
                            )
                        }
                    }
                }
                .clickable(
                    enabled = isOpen,
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClick = dismissWithFocusReturn,
                ),
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(panelLeftPx, 0) }
                .width(dimensions.widthDp)
                .height(anchorContainerHeightDp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val panelInteraction = remember { MutableInteractionSource() }
            AnimatedContent(
                targetState = panelToRender,
                transitionSpec = {
                    val contentFade = if (motion.reducedMotion) {
                        fadeIn(motion.shortTween(0)) togetherWith fadeOut(motion.shortTween(0))
                    } else {
                        fadeIn(motion.shortTween(PANEL_SWITCH_FADE_IN_MS)) togetherWith
                            fadeOut(motion.shortTween(PANEL_SWITCH_FADE_OUT_MS))
                    }
                    contentFade using SizeTransform(clip = false) { _, _ ->
                        motion.intSizeSpring()
                    }
                },
                label = "dockPanelSwitch",
                modifier = Modifier
                    .fillMaxWidth()
                    .glassClipReveal(
                        cornerRadius = DOCK_PANEL_CORNER_RADIUS_DP,
                        revealProgress = { revealProgress.value },
                        immersiveDark = true,
                        veilAlphaOverride = DOCK_PANEL_VEIL_ALPHA,
                    )
                    .clickable(
                        interactionSource = panelInteraction,
                        indication = null,
                        onClick = {},
                    )
                    .focusRequester(panelFocusRequester)
                    .focusable()
                    .testTag("dock_panel_${panelToRender.name.lowercase()}")
                    .semantics {
                        if (paneTitleText.isNotEmpty()) {
                            paneTitle = paneTitleText
                        }
                    },
            ) { targetPanel ->
                val panelDims = computeDockPanelDimensions(
                    panel = targetPanel,
                    windowHeightDp = windowHeightDp,
                    dockWidthDp = dockWidthDp,
                    fontScale = density.fontScale,
                    availableAboveDockDp = availableAboveDockDp,
                )
                val sizeModifier = if (panelDims.fixedHeightDp != null) {
                    Modifier
                        .fillMaxWidth()
                        .height(panelDims.fixedHeightDp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = panelDims.maxHeightDp)
                }
                Box(
                    modifier = sizeModifier
                        .graphicsLayer {
                            val p = revealProgress.value.coerceIn(0f, 1f)
                            alpha = ((p - 0.5f) * 2f).coerceIn(0f, 1f)
                        },
                ) {
                    val panelVisible = isOpen && activePanel == targetPanel
                    when (targetPanel) {
                        DockPanel.Lyrics -> lyricsContent(panelVisible)
                        DockPanel.Queue -> queueContent(panelVisible)
                        DockPanel.Modes -> modesContent(panelVisible)
                        DockPanel.None -> Unit
                    }
                }
            }
        }
    }
}
