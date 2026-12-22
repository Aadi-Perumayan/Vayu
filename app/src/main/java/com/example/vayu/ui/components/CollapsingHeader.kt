package com.example.vayu.ui.components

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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.dp

/**
 * Pure scroll-coupled state for a top header block that moves 1:1 with the list scroll—hiding
 * when scrolling down and revealing immediately when scrolling up, anywhere in the list.
 *
 * Read [offsetPx] / [visibleHeightPx] only inside `graphicsLayer`, `offset`, `derivedStateOf`,
 * or draw-phase lambdas to avoid per-frame recomposition while scrolling.
 */
@Stable
class CollapsingHeaderState(
    initialHeightPx: Float = 0f,
    topScrollOffsetPx: (() -> Int?)? = null,
) {

    var heightPx: Float by mutableFloatStateOf(initialHeightPx.coerceAtLeast(0f))
        private set

    private var rawOffsetPx: Float by mutableFloatStateOf(0f)

    private var topScrollOffsetProvider: (() -> Int?)? = topScrollOffsetPx

    val offsetPx: Float
        get() {
            val raw = rawOffsetPx
            val topOffset = topScrollOffsetProvider?.invoke() ?: return raw
            return raw.coerceAtLeast(-topOffset.coerceAtLeast(0).toFloat()).coerceIn(-heightPx, 0f)
        }

    val visibleHeightPx: Float
        get() = (heightPx + offsetPx).coerceAtLeast(0f)

    internal fun setTopScrollOffsetProvider(provider: (() -> Int?)?) {
        topScrollOffsetProvider = provider
    }

    fun updateHeight(newHeightPx: Float) {
        val clampedHeight = newHeightPx.coerceAtLeast(0f)
        heightPx = clampedHeight
        rawOffsetPx = rawOffsetPx.coerceIn(-clampedHeight, 0f)
    }

    /**
     * Clamps the stored offset against the list's scroll position when item 0 is visible so the
     * header and the first rows never disagree.
     */
    fun syncWithTopScroll() {
        val topOffset = topScrollOffsetProvider?.invoke() ?: return
        val clamped = rawOffsetPx
            .coerceAtLeast(-topOffset.coerceAtLeast(0).toFloat())
            .coerceIn(-heightPx, 0f)
        if (rawOffsetPx != clamped) {
            rawOffsetPx = clamped
        }
    }

    /**
     * Applies a vertical scroll delta (`< 0` scrolling down/hiding, `> 0` scrolling up/revealing)
     * 1:1 with the scroll, clamped to `[-heightPx, 0f]`.
     */
    fun onDelta(deltaY: Float) {
        if (heightPx <= 0f || deltaY == 0f) return
        val newOffset = (rawOffsetPx + deltaY).coerceIn(-heightPx, 0f)
        if (rawOffsetPx != newOffset) {
            rawOffsetPx = newOffset
        }
    }

    fun reset() {
        rawOffsetPx = 0f
    }
}

@Composable
fun rememberCollapsingHeaderState(initialHeightPx: Float = 0f): CollapsingHeaderState =
    remember { CollapsingHeaderState(initialHeightPx) }

internal fun createCollapsingHeaderConnection(
    headerState: CollapsingHeaderState,
    enabled: () -> Boolean = { true },
): NestedScrollConnection = object : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (enabled()) {
            headerState.syncWithTopScroll()
        }
        return Offset.Zero
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (enabled() && consumed.y != 0f) {
            headerState.onDelta(consumed.y)
            headerState.syncWithTopScroll()
        }
        return Offset.Zero
    }
}

/**
 * Creates a non-consuming [NestedScrollConnection] bound to [headerState] that tracks the list's
 * actual scrolled delta 1:1 without delaying list scroll or settling after a fling.
 */
@Composable
fun rememberCollapsingHeaderConnection(
    headerState: CollapsingHeaderState,
    @Suppress("UNUSED_PARAMETER") reducedMotion: Boolean = false,
    enabled: Boolean = true,
    topScrollOffsetPx: (() -> Int?)? = null,
): NestedScrollConnection {
    val latestEnabled by rememberUpdatedState(enabled)
    val latestTopScrollOffsetPx by rememberUpdatedState(topScrollOffsetPx)

    return remember(headerState) {
        headerState.setTopScrollOffsetProvider { latestTopScrollOffsetPx?.invoke() }
        createCollapsingHeaderConnection(
            headerState = headerState,
            enabled = { latestEnabled },
        )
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
