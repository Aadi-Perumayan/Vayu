package com.example.vayu.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

internal class JumpToCurrentTrackRegistration(
    val owner: Any,
    val priority: Int,
    val canJumpState: State<Boolean>,
    val onJump: () -> Unit,
)

/**
 * Shared holder observed by the mini player for the front-most list's jump-to-current target.
 * Reads [canJump] through [derivedStateOf] so list scrolling only invalidates observers when
 * visibility flips.
 */
@Stable
class JumpToCurrentTrackHost {
    private var registrations by mutableStateOf<List<JumpToCurrentTrackRegistration>>(emptyList())

    private val activeRegistration: JumpToCurrentTrackRegistration? by derivedStateOf {
        var best: JumpToCurrentTrackRegistration? = null
        for (entry in registrations) {
            if (best == null || entry.priority >= best.priority) {
                best = entry
            }
        }
        best
    }

    val canJump: Boolean by derivedStateOf {
        activeRegistration?.canJumpState?.value == true
    }

    fun jump() {
        activeRegistration?.onJump?.invoke()
    }

    internal fun register(
        owner: Any,
        priority: Int,
        canJumpState: State<Boolean>,
        onJump: () -> Unit,
    ) {
        val updated = JumpToCurrentTrackRegistration(
            owner = owner,
            priority = priority,
            canJumpState = canJumpState,
            onJump = onJump,
        )
        registrations = registrations.filterNot { it.owner === owner } + updated
    }

    internal fun unregister(owner: Any) {
        if (registrations.any { it.owner === owner }) {
            registrations = registrations.filterNot { it.owner === owner }
        }
    }
}

val LocalJumpToCurrentTrackHost = staticCompositionLocalOf<JumpToCurrentTrackHost?> { null }

internal const val JUMP_PRIORITY_TAB = 1
internal const val JUMP_PRIORITY_DETAIL = 2

/**
 * Registers the front list screen's jump-to-current target with [LocalJumpToCurrentTrackHost]
 * while [enabled] is true, and unregisters on disposal or when no longer in front.
 */
@Composable
fun RegisterJumpToCurrentTrackTarget(
    listState: LazyListState,
    targetIndex: Int?,
    enabled: Boolean,
    priority: Int = JUMP_PRIORITY_TAB,
    bottomOverlayInsetPx: () -> Float = { 0f },
) {
    val host = LocalJumpToCurrentTrackHost.current ?: return
    val motion = VayuThemeTokens.motion
    val coroutineScope = rememberCoroutineScope()
    val visibleState = rememberJumpToCurrentTrackVisible(
        listState = listState,
        targetIndex = targetIndex,
        bottomOverlayInsetPx = bottomOverlayInsetPx,
    )
    val latestTargetIndex by rememberUpdatedState(targetIndex)
    val latestReducedMotion by rememberUpdatedState(motion.reducedMotion)
    val owner = remember { Any() }

    DisposableEffect(host, owner, enabled, priority) {
        if (enabled) {
            host.register(
                owner = owner,
                priority = priority,
                canJumpState = visibleState,
                onJump = {
                    val idx = latestTargetIndex
                    val total = listState.layoutInfo.totalItemsCount
                    if (idx != null && idx in 0 until total) {
                        coroutineScope.launch {
                            if (latestReducedMotion) {
                                listState.scrollToItem(idx)
                            } else {
                                listState.animateScrollToItem(idx)
                            }
                        }
                    }
                },
            )
        } else {
            host.unregister(owner)
        }
        onDispose {
            host.unregister(owner)
        }
    }
}

internal data class JumpListItemBounds(
    val index: Int,
    val topPx: Int,
    val bottomPx: Int,
)

/**
 * Pure visibility check for [JumpToCurrentTrackButton].
 *
 * Returns `true` only when [targetIndex] is a valid item index (`0 until totalItemCount`),
 * the list has laid out visible items, and [targetIndex] is not visible inside
 * `[viewportTopPx, viewportBottomPx)`.
 */
internal fun shouldShowJumpToCurrentTrack(
    targetIndex: Int?,
    totalItemCount: Int,
    visibleItems: List<JumpListItemBounds>,
    viewportTopPx: Int,
    viewportBottomPx: Int,
): Boolean {
    if (targetIndex == null || totalItemCount <= 0 || targetIndex !in 0 until totalItemCount) {
        return false
    }
    if (visibleItems.isEmpty() || viewportBottomPx <= viewportTopPx) {
        return false
    }
    val targetBounds = visibleItems.firstOrNull { it.index == targetIndex } ?: return true
    return targetBounds.bottomPx <= viewportTopPx || targetBounds.topPx >= viewportBottomPx
}

/**
 * Shared scroll-visibility state backed by [derivedStateOf] so scrolling lists do not recompose
 * on every scroll frame.
 */
@Composable
fun rememberJumpToCurrentTrackVisible(
    listState: LazyListState,
    targetIndex: Int?,
    bottomOverlayInsetPx: () -> Float = { 0f },
): State<Boolean> {
    val latestTargetIndex by rememberUpdatedState(targetIndex)
    val latestBottomInset by rememberUpdatedState(bottomOverlayInsetPx)
    return remember(listState) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            val insetPx = latestBottomInset().roundToInt().coerceAtLeast(0)
            val rawBottom = layoutInfo.viewportEndOffset
            val effectiveBottom = if (rawBottom - insetPx > layoutInfo.viewportStartOffset) {
                rawBottom - insetPx
            } else {
                rawBottom
            }
            shouldShowJumpToCurrentTrack(
                targetIndex = latestTargetIndex,
                totalItemCount = layoutInfo.totalItemsCount,
                visibleItems = visibleItems.map { item ->
                    JumpListItemBounds(
                        index = item.index,
                        topPx = item.offset,
                        bottomPx = item.offset + item.size,
                    )
                },
                viewportTopPx = layoutInfo.viewportStartOffset,
                viewportBottomPx = effectiveBottom,
            )
        }
    }
}

/**
 * Floating round button shown when the currently playing track is in the visible list and
 * scrolled off-screen. Tapping scrolls to [targetIndex] (instant when Reduce motion is on).
 */
@Composable
fun JumpToCurrentTrackButton(
    listState: LazyListState,
    targetIndex: Int?,
    modifier: Modifier = Modifier,
    bottomOverlayInsetPx: () -> Float = { 0f },
) {
    val motion = VayuThemeTokens.motion
    val coroutineScope = rememberCoroutineScope()

    val visibleState = rememberJumpToCurrentTrackVisible(
        listState = listState,
        targetIndex = targetIndex,
        bottomOverlayInsetPx = bottomOverlayInsetPx,
    )
    val latestTargetIndex by rememberUpdatedState(targetIndex)
    val enterTransition = remember(motion) {
        if (motion.reducedMotion) {
            fadeIn(animationSpec = tween(durationMillis = REDUCED_MOTION_FADE_IN_MS))
        } else {
            fadeIn(animationSpec = motion.shortTween(160)) +
                scaleIn(
                    initialScale = ENTRY_SCALE,
                    animationSpec = motion.floatSpring(),
                )
        }
    }
    val exitTransition = remember(motion) {
        if (motion.reducedMotion) {
            fadeOut(animationSpec = tween(durationMillis = REDUCED_MOTION_FADE_OUT_MS))
        } else {
            fadeOut(animationSpec = motion.shortTween(140)) +
                scaleOut(
                    targetScale = ENTRY_SCALE,
                    animationSpec = motion.shortTween(140),
                )
        }
    }

    AnimatedVisibility(
        visible = visibleState.value,
        enter = enterTransition,
        exit = exitTransition,
        modifier = modifier,
    ) {
        JumpToCurrentTrackIconButton(
            onClick = {
                val idx = latestTargetIndex
                val total = listState.layoutInfo.totalItemsCount
                if (idx != null && idx in 0 until total) {
                    coroutineScope.launch {
                        if (motion.reducedMotion) {
                            listState.scrollToItem(idx)
                        } else {
                            listState.animateScrollToItem(idx)
                        }
                    }
                }
            },
        )
    }
}

/**
 * Shared round "Jump to current track" button used inside the mini player pill and as the
 * floating button in Queue when the mini player is not visible.
 */
@Composable
fun JumpToCurrentTrackIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val jumpDescription = stringResource(R.string.jump_to_current_track)
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Box(
        modifier = modifier
            .size(spacing.minTouchTarget)
            .pressScale(interactionSource)
            .clip(CircleShape)
            .drawWithCache {
                val strokePx = max(1f, 1.dp.toPx())
                val radius = (minOf(size.width, size.height) - strokePx) * 0.5f
                val stroke = Stroke(width = strokePx)
                onDrawBehind {
                    drawRect(colors.primarySurface)
                    drawRect(colors.selectedFill)
                    drawCircle(
                        color = colors.accent,
                        radius = radius.coerceAtLeast(0f),
                        style = stroke,
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = jumpDescription
            },
        contentAlignment = Alignment.Center,
    ) {
        VayuTintedIcon(
            imageVector = VayuIcons.LocateTrack,
            contentDescription = null,
            tint = { colors.accentText },
            modifier = Modifier.size(20.dp),
        )
    }
}

private const val ENTRY_SCALE = 0.85f
private const val REDUCED_MOTION_FADE_IN_MS = 120
private const val REDUCED_MOTION_FADE_OUT_MS = 100
