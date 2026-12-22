package com.example.vayu.core.designsystem

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.min

/**
 * Shared edge-fade band height applied at the top and bottom edges of scrolling lists.
 */
val VERTICAL_EDGE_FADE_HEIGHT: Dp = 24.dp

/**
 * Draw-phase dock and mini-player height metrics provided by [com.example.vayu.ui.navigation.VayuAppScaffold]
 * so scrolling lists can align their bottom fade edge with the live glass dock / mini-player
 * without recomposing during scroll or layout updates.
 */
@Stable
class VayuDockOverlayMetrics {
    var hasBottomNavBar: Boolean by mutableStateOf(false)
    var hasMiniPlayer: Boolean by mutableStateOf(false)
    var navBarBottomInsetPx: Float by mutableFloatStateOf(0f)
    var bottomMarginPx: Float by mutableFloatStateOf(0f)
    var miniToNavGapPx: Float by mutableFloatStateOf(0f)
    var navBarHeightPx: Float by mutableFloatStateOf(0f)
    var miniPlayerHeightPx: Float by mutableFloatStateOf(0f)

    fun bottomLineInsetPx(isTabScreen: Boolean): Float {
        val navVisible = isTabScreen && hasBottomNavBar
        val miniVisible = hasMiniPlayer
        return when {
            navVisible && miniVisible ->
                navBarBottomInsetPx + bottomMarginPx + navBarHeightPx + miniToNavGapPx + miniPlayerHeightPx
            navVisible ->
                navBarBottomInsetPx + bottomMarginPx + navBarHeightPx
            miniVisible ->
                navBarBottomInsetPx + bottomMarginPx + miniPlayerHeightPx
            else -> 0f
        }
    }
}

val LocalVayuDockOverlayMetrics = staticCompositionLocalOf { VayuDockOverlayMetrics() }

@Immutable
internal data class VerticalEdgeFadeFractions(
    val top: Float,
    val bottom: Float,
)

/**
 * Pure computation of top (`f`) and bottom (`g`) edge-fade fractions in `0f..1f`.
 *
 * - Non-scrolling or empty lists return `(0f, 0f)`.
 * - `top` (`f`) is `0` at rest, ramps up to `1` over [fadeHeightPx] of the first item's
 *   scroll offset, and stays `1` once the first item scrolls out of view.
 * - `bottom` (`g`) is `0` when the list cannot scroll forward, `1` when more items exist beyond
 *   the last visible item or `>= fadeHeightPx` of content remains beyond [bottomLineLayoutOffsetPx],
 *   and ramps proportionally when `< fadeHeightPx` remains beyond the bottom line.
 */
internal fun computeVerticalEdgeFadeFractions(
    canScrollBackward: Boolean,
    canScrollForward: Boolean,
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffsetPx: Int,
    lastVisibleItemIndex: Int,
    totalItemsCount: Int,
    lastVisibleItemBottomPx: Int,
    bottomLineLayoutOffsetPx: Float,
    fadeHeightPx: Float,
): VerticalEdgeFadeFractions {
    if (totalItemsCount <= 0 || fadeHeightPx <= 0f || (!canScrollBackward && !canScrollForward)) {
        return VerticalEdgeFadeFractions(top = 0f, bottom = 0f)
    }

    val topFraction = when {
        !canScrollBackward -> 0f
        firstVisibleItemIndex > 0 -> 1f
        else -> (firstVisibleItemScrollOffsetPx.toFloat().coerceAtLeast(0f) / fadeHeightPx).coerceIn(0f, 1f)
    }

    val bottomFraction = when {
        !canScrollForward -> 0f
        lastVisibleItemIndex < totalItemsCount - 1 -> 1f
        else -> {
            val remainingPx = (lastVisibleItemBottomPx.toFloat() - bottomLineLayoutOffsetPx).coerceAtLeast(0f)
            (remainingPx / fadeHeightPx).coerceIn(0f, 1f)
        }
    }

    return VerticalEdgeFadeFractions(
        top = topFraction,
        bottom = bottomFraction,
    )
}

private class EdgeFadeMaskCache {
    private var lastWidth = -1f
    private var lastHeight = -1f
    private var cachedRect = Rect.Zero

    private var lastTopEdgeY = -1f
    private var lastBottomEdgeY = -1f
    private var lastTopFraction = -1f
    private var lastBottomFraction = -1f
    private var lastFadePx = -1f
    private var cachedBrush: Brush? = null
    private val stopsScratch = ArrayList<Pair<Float, Color>>(6)

    fun rectForSize(width: Float, height: Float): Rect {
        if (width != lastWidth || height != lastHeight) {
            lastWidth = width
            lastHeight = height
            cachedRect = Rect(0f, 0f, width, height)
        }
        return cachedRect
    }

    fun getOrBuildBrush(
        height: Float,
        topEdgeY: Float,
        bottomEdgeY: Float,
        topFraction: Float,
        bottomFraction: Float,
        fadeHeightPx: Float,
    ): Brush {
        val current = cachedBrush
        if (current != null &&
            height == lastHeight &&
            abs(topEdgeY - lastTopEdgeY) < 0.25f &&
            abs(bottomEdgeY - lastBottomEdgeY) < 0.25f &&
            abs(topFraction - lastTopFraction) < 0.002f &&
            abs(bottomFraction - lastBottomFraction) < 0.002f &&
            abs(fadeHeightPx - lastFadePx) < 0.25f
        ) {
            return current
        }

        val h = height.coerceAtLeast(1f)
        val topAlpha = (1f - topFraction).coerceIn(0f, 1f)
        val bottomAlpha = (1f - bottomFraction).coerceIn(0f, 1f)
        val clampedTopY = topEdgeY.coerceIn(0f, h)
        val clampedBottomY = bottomEdgeY.coerceIn(clampedTopY, h)
        val availableSpan = (clampedBottomY - clampedTopY).coerceAtLeast(0f)
        val topFade = if (topFraction > 0f) min(fadeHeightPx, availableSpan * 0.5f) else 0f
        val bottomFade = if (bottomFraction > 0f) min(fadeHeightPx, availableSpan * 0.5f) else 0f

        stopsScratch.clear()
        var prevPos = 0f
        fun pushStop(rawPos: Float, alpha: Float) {
            val pos = rawPos.coerceIn(prevPos, 1f)
            stopsScratch.add(pos to Color.Black.copy(alpha = alpha))
            prevPos = pos
        }

        pushStop(0f, topAlpha)
        if (clampedTopY > 0f) {
            pushStop(clampedTopY / h, topAlpha)
        }
        if (topFade > 0f) {
            pushStop((clampedTopY + topFade) / h, 1f)
        }
        if (bottomFade > 0f) {
            pushStop((clampedBottomY - bottomFade) / h, 1f)
        }
        if (clampedBottomY < h) {
            pushStop(clampedBottomY / h, bottomAlpha)
        }
        pushStop(1f, bottomAlpha)

        val built = Brush.verticalGradient(
            colorStops = stopsScratch.toTypedArray(),
            startY = 0f,
            endY = h,
        )
        lastHeight = height
        lastTopEdgeY = topEdgeY
        lastBottomEdgeY = bottomEdgeY
        lastTopFraction = topFraction
        lastBottomFraction = bottomFraction
        lastFadePx = fadeHeightPx
        cachedBrush = built
        return built
    }
}

private fun Modifier.verticalEdgeFadeCore(
    fadeHeight: Dp,
    topEdgeInsetPx: () -> Float,
    bottomEdgeInsetPx: () -> Float,
    enableTopFade: Boolean,
    enableBottomFade: Boolean,
    computeFractions: (fadeHeightPx: Float, bottomInsetPx: Float) -> VerticalEdgeFadeFractions,
): Modifier = if (!enableTopFade && !enableBottomFade) {
    this
} else {
    drawWithCache {
        val fadeHeightPx = fadeHeight.toPx()
        val layerPaint = Paint()
        val maskCache = EdgeFadeMaskCache()

        onDrawWithContent {
            if (size.width <= 0f || size.height <= 0f) {
                drawContent()
                return@onDrawWithContent
            }
            val topInset = if (enableTopFade) topEdgeInsetPx().coerceIn(0f, size.height) else 0f
            val bottomInset = if (enableBottomFade) {
                bottomEdgeInsetPx().coerceIn(0f, (size.height - topInset).coerceAtLeast(0f))
            } else {
                0f
            }
            val rawFractions = computeFractions(fadeHeightPx, bottomInset)
            val fractions = VerticalEdgeFadeFractions(
                top = if (enableTopFade) rawFractions.top else 0f,
                bottom = if (enableBottomFade) rawFractions.bottom else 0f,
            )
            if (fractions.top <= 0.001f && fractions.bottom <= 0.001f) {
                drawContent()
                return@onDrawWithContent
            }

            val bottomEdgeY = (size.height - bottomInset).coerceIn(topInset, size.height)
            val layerRect = maskCache.rectForSize(size.width, size.height)
            drawContext.canvas.saveLayer(layerRect, layerPaint)
            try {
                drawContent()
                val maskBrush = maskCache.getOrBuildBrush(
                    height = size.height,
                    topEdgeY = topInset,
                    bottomEdgeY = bottomEdgeY,
                    topFraction = fractions.top,
                    bottomFraction = fractions.bottom,
                    fadeHeightPx = fadeHeightPx,
                )
                drawRect(
                    brush = maskBrush,
                    blendMode = BlendMode.DstIn,
                )
            } finally {
                drawContext.canvas.restore()
            }
        }
    }
}

/**
 * Applies a single-pass vertical edge fade mask to a [LazyColumn] / [LazyRow] via [listState].
 * Reads scroll state and edge insets strictly in the Draw phase (zero scroll recomposition),
 * and skips offscreen compositing completely when both edge fade fractions are 0.
 */
fun Modifier.verticalEdgeFade(
    listState: LazyListState,
    topEdgeInsetPx: () -> Float = { 0f },
    bottomEdgeInsetPx: () -> Float = { 0f },
    fadeHeight: Dp = VERTICAL_EDGE_FADE_HEIGHT,
    enableTopFade: Boolean = true,
    enableBottomFade: Boolean = true,
): Modifier = verticalEdgeFadeCore(
    fadeHeight = fadeHeight,
    topEdgeInsetPx = topEdgeInsetPx,
    bottomEdgeInsetPx = bottomEdgeInsetPx,
    enableTopFade = enableTopFade,
    enableBottomFade = enableBottomFade,
) { fadeHeightPx, bottomInsetPx ->
    val layoutInfo = listState.layoutInfo
    val visibleItems = layoutInfo.visibleItemsInfo
    if (visibleItems.isEmpty()) {
        VerticalEdgeFadeFractions(top = 0f, bottom = 0f)
    } else {
        val lastItem = visibleItems.last()
        computeVerticalEdgeFadeFractions(
            canScrollBackward = listState.canScrollBackward,
            canScrollForward = listState.canScrollForward,
            firstVisibleItemIndex = listState.firstVisibleItemIndex,
            firstVisibleItemScrollOffsetPx = listState.firstVisibleItemScrollOffset,
            lastVisibleItemIndex = lastItem.index,
            totalItemsCount = layoutInfo.totalItemsCount,
            lastVisibleItemBottomPx = lastItem.offset + lastItem.size,
            bottomLineLayoutOffsetPx = layoutInfo.viewportEndOffset.toFloat() - bottomInsetPx,
            fadeHeightPx = fadeHeightPx,
        )
    }
}

/**
 * Applies a single-pass vertical edge fade mask to a [LazyVerticalGrid] via [gridState].
 * Reads scroll state and edge insets strictly in the Draw phase (zero scroll recomposition),
 * and skips offscreen compositing completely when both edge fade fractions are 0.
 */
fun Modifier.verticalEdgeFade(
    gridState: LazyGridState,
    topEdgeInsetPx: () -> Float = { 0f },
    bottomEdgeInsetPx: () -> Float = { 0f },
    fadeHeight: Dp = VERTICAL_EDGE_FADE_HEIGHT,
    enableTopFade: Boolean = true,
    enableBottomFade: Boolean = true,
): Modifier = verticalEdgeFadeCore(
    fadeHeight = fadeHeight,
    topEdgeInsetPx = topEdgeInsetPx,
    bottomEdgeInsetPx = bottomEdgeInsetPx,
    enableTopFade = enableTopFade,
    enableBottomFade = enableBottomFade,
) { fadeHeightPx, bottomInsetPx ->
    val layoutInfo = gridState.layoutInfo
    val visibleItems = layoutInfo.visibleItemsInfo
    if (visibleItems.isEmpty()) {
        VerticalEdgeFadeFractions(top = 0f, bottom = 0f)
    } else {
        var lastIndex = 0
        var maxBottom = Int.MIN_VALUE
        for (i in visibleItems.indices) {
            val item = visibleItems[i]
            if (item.index > lastIndex) lastIndex = item.index
            val itemBottom = item.offset.y + item.size.height
            if (itemBottom > maxBottom) maxBottom = itemBottom
        }
        computeVerticalEdgeFadeFractions(
            canScrollBackward = gridState.canScrollBackward,
            canScrollForward = gridState.canScrollForward,
            firstVisibleItemIndex = gridState.firstVisibleItemIndex,
            firstVisibleItemScrollOffsetPx = gridState.firstVisibleItemScrollOffset,
            lastVisibleItemIndex = lastIndex,
            totalItemsCount = layoutInfo.totalItemsCount,
            lastVisibleItemBottomPx = maxBottom,
            bottomLineLayoutOffsetPx = layoutInfo.viewportEndOffset.toFloat() - bottomInsetPx,
            fadeHeightPx = fadeHeightPx,
        )
    }
}
