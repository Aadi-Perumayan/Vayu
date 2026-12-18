package com.example.vayu.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.vayu.R
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuMotion
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.resolveControlSurfaceFill
import com.example.vayu.core.model.SurfaceStyle
import kotlin.math.hypot

/**
 * Shared 44dp visual / 48dp touch-target flat translucent circular button used in
 * always-dark player headers (Now Playing, Focus, and Bedside).
 */
@Composable
internal fun PlayerTopBarCircleButton(
    icon: ImageVector,
    contentDescription: String,
    tintProvider: () -> Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    iconSize: Dp = 20.dp,
    backgroundColorProvider: (() -> Color)? = null,
    enabled: Boolean = true,
    showBadgeDot: Boolean = false,
    stateDescriptionText: String? = null,
) {
    val colors = VayuThemeTokens.colors
    val surfaceStyle = LocalSurfaceStyle.current
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Box(
        modifier = modifier
            .size(spacing.minTouchTarget)
            .pressScale(interactionSource, enabled = enabled)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                this.contentDescription = contentDescription
                if (stateDescriptionText != null) {
                    this.stateDescription = stateDescriptionText
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .indication(interactionSource, indication)
                .drawBehind {
                    val fill = resolveControlSurfaceFill(
                        colors = colors,
                        surfaceStyle = surfaceStyle,
                        glassFill = backgroundColorProvider?.invoke()
                            ?: colors.primaryText.copy(alpha = 0.10f),
                        immersiveDark = backgroundColorProvider != null,
                    )
                    drawCircle(color = fill)
                    if (surfaceStyle == SurfaceStyle.FLAT) {
                        drawCircle(
                            color = colors.border,
                            style = Stroke(width = 1.dp.toPx().coerceAtLeast(1f)),
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            VayuTintedIcon(
                imageVector = icon,
                contentDescription = null,
                tint = tintProvider,
                modifier = iconModifier.size(iconSize),
            )
        }
        if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .size(7.dp)
                    .drawBehind {
                        drawCircle(color = colors.accent)
                    },
            )
        }
    }
}

internal enum class ControlsSize {
    REGULAR,
    COMPACT,
}

internal const val FOCUS_BEDSIDE_PRESS_SCALE = 0.90f
private const val ACTION_RIPPLE_DURATION_MS = 500
private const val ACTION_RIPPLE_MAX_ALPHA = 0.10f

@Stable
internal class PlayerRippleState {
    var originInRoot by mutableStateOf<Offset?>(null)
        private set
    var triggerCount by mutableIntStateOf(0)
        private set

    fun trigger(centerInRoot: Offset) {
        originInRoot = centerInRoot
        triggerCount++
    }
}

@Composable
internal fun rememberPlayerRippleState(): PlayerRippleState = remember { PlayerRippleState() }

@Composable
internal fun PlayerScreenRippleOverlay(
    rippleState: PlayerRippleState,
    rippleColorProvider: () -> Color,
    modifier: Modifier = Modifier,
) {
    val motion = VayuThemeTokens.motion
    if (motion.reducedMotion) return
    val triggerCount = rippleState.triggerCount
    val originInRoot = rippleState.originInRoot
    if (triggerCount == 0 || originInRoot == null) return

    val progress = remember { Animatable(0f) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(triggerCount) {
        isRunning = true
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = ACTION_RIPPLE_DURATION_MS,
                easing = EaseOut,
            ),
        )
        isRunning = false
    }

    if (!isRunning) return

    var overlayOffsetInRoot by remember { mutableStateOf(Offset.Zero) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                overlayOffsetInRoot = coords.positionInRoot()
            },
    ) {
        val t = progress.value.coerceIn(0f, 1f)
        if (t >= 1f) return@Canvas
        val localCenter = originInRoot - overlayOffsetInRoot
        val dx = maxOf(localCenter.x, size.width - localCenter.x).coerceAtLeast(0f)
        val dy = maxOf(localCenter.y, size.height - localCenter.y).coerceAtLeast(0f)
        val maxRadius = hypot(dx, dy).coerceAtLeast(1f)
        val radius = maxRadius * t
        val alpha = ACTION_RIPPLE_MAX_ALPHA * (1f - t)
        if (alpha > 0f && radius > 0f) {
            drawCircle(
                color = rippleColorProvider().copy(alpha = alpha),
                radius = radius,
                center = localCenter,
            )
        }
    }
}

/**
 * Shared transport row (Previous, Play/Pause, Next) used by Now Playing and Focus.
 */
@Composable
internal fun NowPlayingTransportRow(
    isPlaying: Boolean,
    playButtonScale: Float,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
    controlsSize: ControlsSize = ControlsSize.REGULAR,
    useDeepQuickPress: Boolean = false,
    onButtonActivated: ((Offset) -> Unit)? = null,
) {
    val prevCd = stringResource(R.string.now_playing_previous)
    val nextCd = stringResource(R.string.now_playing_next)

    val maxRowWidth = when (controlsSize) {
        ControlsSize.REGULAR -> TRANSPORT_MAX_WIDTH_DP
        ControlsSize.COMPACT -> COMPACT_TRANSPORT_MAX_WIDTH_DP
    }
    val skipTouchSize = when (controlsSize) {
        ControlsSize.REGULAR -> TRANSPORT_SKIP_TOUCH_SIZE_DP
        ControlsSize.COMPACT -> COMPACT_TRANSPORT_SKIP_TOUCH_SIZE_DP
    }
    val skipIconSize = when (controlsSize) {
        ControlsSize.REGULAR -> TRANSPORT_SKIP_ICON_SIZE_DP
        ControlsSize.COMPACT -> COMPACT_TRANSPORT_SKIP_ICON_SIZE_DP
    }
    val playTouchSize = when (controlsSize) {
        ControlsSize.REGULAR -> TRANSPORT_PLAY_TOUCH_SIZE_DP
        ControlsSize.COMPACT -> COMPACT_TRANSPORT_PLAY_TOUCH_SIZE_DP
    }
    val playIconSize = when (controlsSize) {
        ControlsSize.REGULAR -> TRANSPORT_PLAY_ICON_SIZE_DP
        ControlsSize.COMPACT -> COMPACT_TRANSPORT_PLAY_ICON_SIZE_DP
    }
    val pressedScale = if (useDeepQuickPress) FOCUS_BEDSIDE_PRESS_SCALE else VayuMotion.PRESS_SCALE

    Row(
        modifier = modifier
            .widthIn(max = maxRowWidth)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerTransportIconButton(
            icon = VayuIcons.Previous,
            contentDescription = prevCd,
            onClick = onSkipPrevious,
            touchSize = skipTouchSize,
            iconSize = skipIconSize,
            tintProvider = { NowPlayingPrimaryWhite },
            rippleColor = NowPlayingPrimaryWhite,
            pressedScale = pressedScale,
            useQuickPressSpring = useDeepQuickPress,
            onActivatedAt = onButtonActivated,
        )

        PlayerPlayPauseButton(
            isPlaying = isPlaying,
            playButtonScale = playButtonScale,
            onTogglePlayPause = onTogglePlayPause,
            buttonSize = playTouchSize,
            iconSize = playIconSize,
            containerColorProvider = { Color.Transparent },
            glyphTintProvider = { NowPlayingPrimaryWhite },
            rippleColor = NowPlayingPrimaryWhite,
            pressedScale = pressedScale,
            useQuickPressSpring = useDeepQuickPress,
            onActivatedAt = onButtonActivated,
        )

        PlayerTransportIconButton(
            icon = VayuIcons.Next,
            contentDescription = nextCd,
            onClick = onSkipNext,
            touchSize = skipTouchSize,
            iconSize = skipIconSize,
            tintProvider = { NowPlayingPrimaryWhite },
            rippleColor = NowPlayingPrimaryWhite,
            pressedScale = pressedScale,
            useQuickPressSpring = useDeepQuickPress,
            onActivatedAt = onButtonActivated,
        )
    }
}

private val TRANSPORT_MAX_WIDTH_DP = 360.dp
private val TRANSPORT_SKIP_TOUCH_SIZE_DP = 72.dp
private val TRANSPORT_SKIP_ICON_SIZE_DP = 48.dp
private val TRANSPORT_PLAY_TOUCH_SIZE_DP = 80.dp
private val TRANSPORT_PLAY_ICON_SIZE_DP = 56.dp

private val COMPACT_TRANSPORT_MAX_WIDTH_DP = 300.dp
private val COMPACT_TRANSPORT_SKIP_TOUCH_SIZE_DP = 56.dp
private val COMPACT_TRANSPORT_SKIP_ICON_SIZE_DP = 36.dp
private val COMPACT_TRANSPORT_PLAY_TOUCH_SIZE_DP = 64.dp
private val COMPACT_TRANSPORT_PLAY_ICON_SIZE_DP = 42.dp

internal const val TRANSPORT_RIPPLE_ALPHA = 0.20f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WithTransportRipple(
    rippleColor: Color?,
    rippleAlpha: Float,
    content: @Composable (Indication) -> Unit,
) {
    if (rippleColor == null) {
        content(LocalIndication.current)
    } else {
        val indication = remember(rippleColor) {
            ripple(bounded = true, color = rippleColor)
        }
        val config = remember(rippleColor, rippleAlpha) {
            RippleConfiguration(
                color = rippleColor,
                rippleAlpha = RippleAlpha(
                    draggedAlpha = rippleAlpha,
                    focusedAlpha = rippleAlpha,
                    hoveredAlpha = rippleAlpha * 0.5f,
                    pressedAlpha = rippleAlpha,
                ),
            )
        }
        CompositionLocalProvider(LocalRippleConfiguration provides config) {
            content(indication)
        }
    }
}

/**
 * Shared circular touch-target transport icon button (Previous / Next).
 */
@Composable
internal fun PlayerTransportIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    touchSize: Dp? = null,
    iconSize: Dp = 28.dp,
    tintProvider: (() -> Color)? = null,
    rippleColor: Color? = null,
    rippleAlpha: Float = TRANSPORT_RIPPLE_ALPHA,
    enabled: Boolean = true,
    pressedScale: Float = VayuMotion.PRESS_SCALE,
    useQuickPressSpring: Boolean = false,
    onActivatedAt: ((Offset) -> Unit)? = null,
) {
    val colors = VayuThemeTokens.colors
    val surfaceStyle = LocalSurfaceStyle.current
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val resolvedTouchSize = touchSize ?: spacing.minTouchTarget
    var centerInRoot by remember { mutableStateOf(Offset.Zero) }

    WithTransportRipple(rippleColor = rippleColor, rippleAlpha = rippleAlpha) { indication ->
        Box(
            modifier = modifier
                .size(resolvedTouchSize)
                .onGloballyPositioned { coords ->
                    val sz = coords.size
                    centerInRoot = coords.positionInRoot() + Offset(sz.width * 0.5f, sz.height * 0.5f)
                }
                .pressScale(
                    interactionSource = interactionSource,
                    enabled = enabled,
                    pressedScale = pressedScale,
                    useQuickPressSpring = useQuickPressSpring,
                )
                .clip(CircleShape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = indication,
                    role = Role.Button,
                    onClick = {
                        onActivatedAt?.invoke(centerInRoot)
                        onClick()
                    },
                )
                .semantics { this.contentDescription = contentDescription },
            contentAlignment = Alignment.Center,
        ) {
            VayuTintedIcon(
                imageVector = icon,
                contentDescription = null,
                tint = { tintProvider?.invoke() ?: colors.primaryText },
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * Shared Play/Pause circle button with spring bounce and icon transition.
 */
@Composable
internal fun PlayerPlayPauseButton(
    isPlaying: Boolean,
    playButtonScale: Float,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 64.dp,
    iconSize: Dp = 28.dp,
    containerColorProvider: (() -> Color)? = null,
    borderWidth: Dp = 0.dp,
    borderColorProvider: (() -> Color)? = null,
    glyphTintProvider: (() -> Color)? = null,
    rippleColor: Color? = null,
    rippleAlpha: Float = TRANSPORT_RIPPLE_ALPHA,
    pressedScale: Float = VayuMotion.PRESS_SCALE,
    useQuickPressSpring: Boolean = false,
    onActivatedAt: ((Offset) -> Unit)? = null,
) {
    val colors = VayuThemeTokens.colors
    val motion = VayuThemeTokens.motion
    val playInteraction = remember { MutableInteractionSource() }
    var centerInRoot by remember { mutableStateOf(Offset.Zero) }
    val contentDesc = stringResource(
        if (isPlaying) R.string.now_playing_pause else R.string.now_playing_play,
    )

    WithTransportRipple(rippleColor = rippleColor, rippleAlpha = rippleAlpha) { playIndication ->
        Box(
            modifier = modifier
                .size(buttonSize)
                .onGloballyPositioned { coords ->
                    val sz = coords.size
                    centerInRoot = coords.positionInRoot() + Offset(sz.width * 0.5f, sz.height * 0.5f)
                }
                .scale(playButtonScale)
                .pressScale(
                    interactionSource = playInteraction,
                    enabled = true,
                    pressedScale = pressedScale,
                    useQuickPressSpring = useQuickPressSpring,
                )
                .clip(CircleShape)
                .indication(playInteraction, playIndication)
                .drawBehind {
                    val fillColor = containerColorProvider?.invoke() ?: colors.accent
                    if (fillColor.alpha > 0f) {
                        drawCircle(color = fillColor)
                    }
                    if (borderWidth > 0.dp) {
                        val strokePx = borderWidth.toPx()
                        val radius = (minOf(size.width, size.height) - strokePx) * 0.5f
                        if (radius > 0f) {
                            drawCircle(
                                color = borderColorProvider?.invoke() ?: colors.primaryText,
                                radius = radius,
                                style = Stroke(width = strokePx),
                            )
                        }
                    }
                }
                .clickable(
                    enabled = true,
                    interactionSource = playInteraction,
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        onActivatedAt?.invoke(centerInRoot)
                        onTogglePlayPause()
                    },
                )
                .semantics {
                    contentDescription = contentDesc
                },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = isPlaying,
                transitionSpec = {
                    if (motion.reducedMotion) {
                        fadeIn(motion.shortFade()) togetherWith fadeOut(motion.shortFade())
                    } else {
                        (fadeIn(motion.shortFade()) + scaleIn(
                            initialScale = 0.85f,
                            animationSpec = motion.quickPressSpring(),
                        )) togetherWith (fadeOut(motion.shortFade()) + scaleOut(
                            targetScale = 0.85f,
                            animationSpec = motion.shortFade(),
                        ))
                    }
                },
                label = "playPauseIcon",
            ) { playing ->
                VayuTintedIcon(
                    imageVector = if (playing) VayuIcons.Pause else VayuIcons.Play,
                    contentDescription = null,
                    tint = { glyphTintProvider?.invoke() ?: colors.onAccent },
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}

@Composable
internal fun rememberPlayButtonBounceScale(isPlaying: Boolean): Float {
    val motion = VayuThemeTokens.motion
    val playButtonScale = remember { Animatable(1f) }
    var prevIsPlaying by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(isPlaying, motion.reducedMotion) {
        val prev = prevIsPlaying
        prevIsPlaying = isPlaying
        if (prev != null && prev != isPlaying) {
            if (motion.reducedMotion) {
                playButtonScale.snapTo(1f)
            } else {
                playButtonScale.snapTo(1.10f)
                playButtonScale.animateTo(1f, animationSpec = motion.floatSpring())
            }
        }
    }
    return playButtonScale.value
}
