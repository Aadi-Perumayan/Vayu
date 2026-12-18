package com.example.vayu.ui.player

import android.os.SystemClock
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.glassClipReveal
import com.example.vayu.core.model.RepeatMode
import com.example.vayu.core.model.SleepTimerMath
import com.example.vayu.core.model.SleepTimerMode
import com.example.vayu.core.model.SleepTimerState
import com.example.vayu.ui.components.ActionGroupDivider
import com.example.vayu.ui.components.ActionRow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.roundToInt

internal enum class ModesPanelItemId {
    FOCUS,
    BEDSIDE,
    VISUALIZER,
    SLEEP_TIMER,
    REPEAT_AND_SHUFFLE,
}

internal data class ModesPanelRowModel(
    val id: ModesPanelItemId,
    val group: Int,
)

internal fun buildModesPanelRowModels(): List<ModesPanelRowModel> = listOf(
    ModesPanelRowModel(id = ModesPanelItemId.FOCUS, group = 0),
    ModesPanelRowModel(id = ModesPanelItemId.BEDSIDE, group = 0),
    ModesPanelRowModel(id = ModesPanelItemId.VISUALIZER, group = 0),
    ModesPanelRowModel(id = ModesPanelItemId.SLEEP_TIMER, group = 1),
    ModesPanelRowModel(id = ModesPanelItemId.REPEAT_AND_SHUFFLE, group = 1),
)

internal fun formatModesRepeatStatus(repeatMode: RepeatMode): String = when (repeatMode) {
    RepeatMode.OFF -> "Off"
    RepeatMode.ALL -> "All"
    RepeatMode.ONE -> "One"
}

internal fun formatModesShuffleStatus(shuffleEnabled: Boolean): String =
    if (shuffleEnabled) "On" else "Off"

internal fun formatModesSleepTimerStatus(
    sleepTimerState: SleepTimerState,
    nowElapsedMs: Long,
): String {
    if (!sleepTimerState.isActive) return "Off"
    if (sleepTimerState.mode == SleepTimerMode.END_OF_TRACK) return "Stop after this track"
    val remainingMs = SleepTimerMath.remainingMs(sleepTimerState, nowElapsedMs)
    if (remainingMs <= 0L) return "Off"
    if (remainingMs < 60_000L) return "Less than 1 min left"
    val minutes = ceil(remainingMs / 60_000.0).toInt().coerceAtLeast(1)
    return "$minutes min left"
}

private val ModesPanelCornerRadius = 28.dp
private val ModesPanelDockGap = 8.dp
private val ModesPanelScrimColor = Color(0x48000000)
private const val MODES_PANEL_TIMER_POLL_MS = 15_000L

@Composable
fun NowPlayingModesOverlay(
    visible: Boolean,
    dockBoundsInOverlay: Rect?,
    sleepTimerState: SleepTimerState,
    repeatMode: RepeatMode,
    shuffleEnabled: Boolean = false,
    visualizerEnabled: Boolean = false,
    modesButtonFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onOpenFocusMode: () -> Unit,
    onOpenBedsideMode: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onToggleVisualizer: (Boolean) -> Unit = {},
    onCycleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current
    val revealProgress = remember { Animatable(0f) }

    LaunchedEffect(visible, motion.reducedMotion) {
        val target = if (visible) 1f else 0f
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
    LaunchedEffect(visible) {
        if (visible) {
            panelFocusRequester.requestFocus()
        }
    }

    val dismissAndReturnFocus: () -> Unit = {
        onDismiss()
        runCatching { modesButtonFocusRequester.requestFocus() }
    }

    if (LocalOnBackPressedDispatcherOwner.current != null) {
        PredictiveBackHandler(enabled = visible) { backEvents ->
            try {
                backEvents.collect { event ->
                    if (!motion.reducedMotion) {
                        revealProgress.snapTo((1f - event.progress).coerceIn(0f, 1f))
                    }
                }
                if (motion.reducedMotion) {
                    revealProgress.snapTo(0f)
                }
                dismissAndReturnFocus()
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
    val bounds = dockBoundsInOverlay ?: return

    var nowElapsedMs by remember(visible) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(
        lifecycleOwner,
        visible,
        sleepTimerState.isActive,
        sleepTimerState.mode,
        sleepTimerState.endElapsedMs,
    ) {
        if (visible && sleepTimerState.isActive && sleepTimerState.mode == SleepTimerMode.TIMED) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    nowElapsedMs = SystemClock.elapsedRealtime()
                    delay(MODES_PANEL_TIMER_POLL_MS)
                }
            }
        }
    }

    val rowModels = remember { buildModesPanelRowModels() }
    val paneTitleText = stringResource(R.string.modes_panel_title)
    val gapPx = with(density) { ModesPanelDockGap.roundToPx() }
    val dockWidthDp = with(density) { bounds.width.toDp() }
    val maxPanelHeightDp = with(density) {
        (bounds.top - gapPx - 16.dp.toPx()).coerceAtLeast(120f).toDp()
    }
    var panelHeightPx by remember { mutableLongStateOf(0L) }

    Box(modifier = modifier.fillMaxSize()) {
        // Light dim scrim covering the screen outside the dock capsule so the dock's active
        // Modes highlight remains un-dimmed.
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
                                color = ModesPanelScrimColor.copy(alpha = ModesPanelScrimColor.alpha * p),
                            )
                        }
                    }
                }
                .clickable(
                    enabled = visible,
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClick = dismissAndReturnFocus,
                ),
        )

        val panelInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .offset {
                    val x = bounds.left.roundToInt()
                    val y = (bounds.top.roundToInt() - gapPx - panelHeightPx.toInt()).coerceAtLeast(0)
                    IntOffset(x, y)
                }
                .width(dockWidthDp)
                .heightIn(max = maxPanelHeightDp)
                .onSizeChanged { size ->
                    panelHeightPx = size.height.toLong()
                }
                .glassClipReveal(
                    cornerRadius = ModesPanelCornerRadius,
                    revealProgress = { revealProgress.value },
                    immersiveDark = true,
                )
                .clickable(
                    interactionSource = panelInteraction,
                    indication = null,
                    onClick = {},
                )
                .focusRequester(panelFocusRequester)
                .focusable()
                .testTag("modes_panel")
                .semantics { paneTitle = paneTitleText },
        ) {
            ModesPanelContent(
                visible = visible,
                sleepTimerState = sleepTimerState,
                repeatMode = repeatMode,
                shuffleEnabled = shuffleEnabled,
                visualizerEnabled = visualizerEnabled,
                onDismiss = onDismiss,
                onOpenFocusMode = onOpenFocusMode,
                onOpenBedsideMode = onOpenBedsideMode,
                onOpenSleepTimer = onOpenSleepTimer,
                onToggleVisualizer = onToggleVisualizer,
                onCycleRepeat = onCycleRepeat,
                onToggleShuffle = onToggleShuffle,
                modifier = Modifier.graphicsLayer {
                    val p = revealProgress.value.coerceIn(0f, 1f)
                    alpha = ((p - 0.5f) * 2f).coerceIn(0f, 1f)
                },
            )
        }
    }
}

@Composable
internal fun ModesPanelContent(
    visible: Boolean,
    sleepTimerState: SleepTimerState,
    repeatMode: RepeatMode,
    shuffleEnabled: Boolean = false,
    visualizerEnabled: Boolean = false,
    onDismiss: () -> Unit,
    onOpenFocusMode: () -> Unit,
    onOpenBedsideMode: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onToggleVisualizer: (Boolean) -> Unit = {},
    onCycleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var nowElapsedMs by remember(visible) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(
        lifecycleOwner,
        visible,
        sleepTimerState.isActive,
        sleepTimerState.mode,
        sleepTimerState.endElapsedMs,
    ) {
        if (visible && sleepTimerState.isActive && sleepTimerState.mode == SleepTimerMode.TIMED) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    nowElapsedMs = SystemClock.elapsedRealtime()
                    delay(MODES_PANEL_TIMER_POLL_MS)
                }
            }
        }
    }

    val rowModels = remember { buildModesPanelRowModels() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
    ) {
        rowModels.forEachIndexed { index, row ->
            if (index > 0 && rowModels[index - 1].group != row.group) {
                ActionGroupDivider()
            }
            when (row.id) {
                ModesPanelItemId.FOCUS -> ActionRow(
                    icon = VayuIcons.Focus,
                    label = stringResource(R.string.modes_focus_label),
                    onClick = {
                        onDismiss()
                        onOpenFocusMode()
                    },
                )

                ModesPanelItemId.BEDSIDE -> ActionRow(
                    icon = VayuIcons.Bedside,
                    label = stringResource(R.string.modes_bedside_label),
                    onClick = {
                        onDismiss()
                        onOpenBedsideMode()
                    },
                )

                ModesPanelItemId.VISUALIZER -> {
                    val visualizerLabel = stringResource(R.string.visualizer_label)
                    val visualizerState = if (visualizerEnabled) "On" else "Off"
                    ActionRow(
                        icon = VayuIcons.Visualizer,
                        label = visualizerLabel,
                        trailingText = visualizerState,
                        accentHighlight = visualizerEnabled,
                        selected = visualizerEnabled,
                        onClick = { onToggleVisualizer(!visualizerEnabled) },
                        modifier = Modifier
                            .testTag("modes_visualizer_button")
                            .semantics {
                                stateDescription = visualizerState
                            },
                    )
                }

                ModesPanelItemId.SLEEP_TIMER -> {
                    val timerStatus = formatModesSleepTimerStatus(
                        sleepTimerState = sleepTimerState,
                        nowElapsedMs = nowElapsedMs,
                    )
                    ActionRow(
                        icon = VayuIcons.Moon,
                        label = stringResource(R.string.modes_sleep_timer_label),
                        trailingText = timerStatus,
                        accentHighlight = sleepTimerState.isActive,
                        onClick = {
                            onDismiss()
                            onOpenSleepTimer()
                        },
                    )
                }

                ModesPanelItemId.REPEAT_AND_SHUFFLE -> {
                    ModesSplitRepeatShuffleRow(
                        repeatMode = repeatMode,
                        shuffleEnabled = shuffleEnabled,
                        onCycleRepeat = onCycleRepeat,
                        onToggleShuffle = onToggleShuffle,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModesSplitRepeatShuffleRow(
    repeatMode: RepeatMode,
    shuffleEnabled: Boolean,
    onCycleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val repeatLabel = stringResource(R.string.modes_repeat_label)
    val repeatStatus = formatModesRepeatStatus(repeatMode)
    val shuffleLabel = "Shuffle"
    val shuffleStatus = formatModesShuffleStatus(shuffleEnabled)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        ModesHalfActionCell(
            icon = if (repeatMode == RepeatMode.ONE) VayuIcons.RepeatOne else VayuIcons.Repeat,
            label = repeatLabel,
            status = repeatStatus,
            active = repeatMode != RepeatMode.OFF,
            onClick = onCycleRepeat,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("modes_repeat_button"),
        )
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 10.dp)
                .width(1.dp)
                .background(colors.border),
        )
        ModesHalfActionCell(
            icon = VayuIcons.Shuffle,
            label = shuffleLabel,
            status = shuffleStatus,
            active = shuffleEnabled,
            onClick = onToggleShuffle,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("modes_shuffle_button"),
        )
    }
}

@Composable
private fun ModesHalfActionCell(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    status: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val interactionSource = remember { MutableInteractionSource() }
    val indication = androidx.compose.foundation.LocalIndication.current
    val labelStyle = remember(typography.trackTitle) {
        TextStyle(
            fontFamily = typography.trackTitle.fontFamily,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val statusStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    Row(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = status
                if (active) {
                    selected = true
                }
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        VayuTintedIcon(
            imageVector = icon,
            contentDescription = null,
            tint = { if (active) colors.accentText else colors.primaryText },
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            VayuColorText(
                text = label,
                style = labelStyle,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                color = { if (active) colors.accentText else colors.primaryText },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            VayuColorText(
                text = status,
                style = statusStyle,
                color = { if (active) colors.accentText else colors.secondaryText },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
