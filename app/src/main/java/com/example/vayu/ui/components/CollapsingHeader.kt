package com.example.vayu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal const val COLLAPSING_HEADER_SETTLE_MS = 150

/**
 * Pure scroll-coupled state for a top header block that hides when scrolling down and
 * immediately reveals when scrolling up, anywhere in the list.
 *
 * Read [offsetPx] / [visibleHeightPx] only inside `graphicsLayer`, `offset`, `derivedStateOf`,
 * or draw-phase lambdas to avoid per-frame recomposition while scrolling.
 */
@Stable
class CollapsingHeaderState(initialHeightPx: Float = 0f) {

    var heightPx: Float by mutableFloatStateOf(initialHeightPx.coerceAtLeast(0f))
        private set

    var offsetPx: Float by mutableFloatStateOf(0f)
        private set

    val visibleHeightPx: Float
        get() = (heightPx + offsetPx).coerceAtLeast(0f)

    fun updateHeight(newHeightPx: Float) {
        val clampedHeight = newHeightPx.coerceAtLeast(0f)
        heightPx = clampedHeight
        offsetPx = offsetPx.coerceIn(-clampedHeight, 0f)
    }

    /**
     * Applies a vertical scroll delta (`< 0` scrolling down/hiding, `> 0` scrolling up/revealing).
     * Returns the delta actually consumed by the header offset.
     */
    fun onDelta(deltaY: Float): Float {
        if (heightPx <= 0f || deltaY == 0f) return 0f
        val oldOffset = offsetPx
        val newOffset = (oldOffset + deltaY).coerceIn(-heightPx, 0f)
        offsetPx = newOffset
        return newOffset - oldOffset
    }

    fun needsSettle(): Boolean = heightPx > 0f && offsetPx < 0f && offsetPx > -heightPx

    /**
     * Chooses the nearest end (`0f` fully shown or `-heightPx` fully hidden).
     */
    fun settleTarget(): Float {
        if (heightPx <= 0f) return 0f
        return if (offsetPx >= -heightPx * 0.5f) 0f else -heightPx
    }

    fun snapTo(targetOffsetPx: Float) {
        offsetPx = targetOffsetPx.coerceIn(-heightPx, 0f)
    }

    fun reset() {
        offsetPx = 0f
    }

    suspend fun settle(reducedMotion: Boolean) {
        if (!needsSettle()) return
        val target = settleTarget()
        if (reducedMotion) {
            snapTo(target)
            return
        }
        val animatable = Animatable(offsetPx)
        animatable.animateTo(
            targetValue = target,
            animationSpec = tween(
                durationMillis = COLLAPSING_HEADER_SETTLE_MS,
                easing = FastOutSlowInEasing,
            ),
        ) {
            this@CollapsingHeaderState.snapTo(value)
        }
    }
}

@Composable
fun rememberCollapsingHeaderState(initialHeightPx: Float = 0f): CollapsingHeaderState =
    remember { CollapsingHeaderState(initialHeightPx) }

/**
 * Creates a [NestedScrollConnection] bound to [headerState] that hides/shows the header on
 * vertical scroll and settles to the nearest end after a fling finishes.
 */
@Composable
fun rememberCollapsingHeaderConnection(
    headerState: CollapsingHeaderState,
    reducedMotion: Boolean,
    enabled: Boolean = true,
): NestedScrollConnection {
    val scope: CoroutineScope = rememberCoroutineScope()
    val latestReducedMotion by rememberUpdatedState(reducedMotion)
    val latestEnabled by rememberUpdatedState(enabled)
    val settleJobHolder = remember { arrayOfNulls<Job>(1) }

    return remember(headerState, scope) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!latestEnabled || available.y == 0f) return Offset.Zero
                settleJobHolder[0]?.cancel()
                settleJobHolder[0] = null
                val consumedY = headerState.onDelta(available.y)
                return if (consumedY != 0f) Offset(0f, consumedY) else Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!latestEnabled || available.y <= 0f) return Offset.Zero
                val consumedY = headerState.onDelta(available.y)
                return if (consumedY != 0f) Offset(0f, consumedY) else Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (!latestEnabled || !headerState.needsSettle()) return Velocity.Zero
                settleJobHolder[0]?.cancel()
                val job = scope.launch {
                    headerState.settle(reducedMotion = latestReducedMotion)
                }
                settleJobHolder[0] = job
                return Velocity.Zero
            }
        }
    }
}

/**
 * Shared single-file, horizontally scrollable floating pills row (16 dp side padding, 8 dp spacing)
 * with NO background, strip, scrim, or blur behind it.
 */
@Composable
fun FloatingPillsRow(
    modifier: Modifier = Modifier,
    horizontalPaddingDp: Int = 16,
    itemSpacingDp: Int = 8,
    content: @Composable RowScope.() -> Unit,
) {
    val scrollState = rememberScrollState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = horizontalPaddingDp.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(itemSpacingDp.dp),
        content = content,
    )
}
