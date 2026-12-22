package com.example.vayu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.vayu.core.designsystem.GlassStyle
import com.example.vayu.core.designsystem.GlassSurface
import com.example.vayu.core.designsystem.LocalVayuBackdropSource
import com.example.vayu.core.designsystem.SurfaceRole
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuGlassSpec
import com.example.vayu.core.designsystem.VayuMeshBackground
import com.example.vayu.core.designsystem.VayuMotion
import com.example.vayu.core.designsystem.VayuTheme
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.DockLabelsMode
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import com.example.vayu.ui.navigation.TabVisibilityConfig
import com.example.vayu.ui.navigation.VayuDestination
import com.example.vayu.ui.navigation.visibleVayuDestinations
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

private val DEFAULT_VISIBLE_DESTINATIONS: List<VayuDestination> =
    visibleVayuDestinations(TabVisibilityConfig())

/**
 * Pure target position in tab order (`0f..(N-1)f`) for the dock indicator.
 */
internal fun resolveDockIndicatorTarget(
    destination: VayuDestination,
    visibleDestinations: List<VayuDestination> = DEFAULT_VISIBLE_DESTINATIONS,
): Float = visibleDestinations.indexOf(destination).coerceAtLeast(0).toFloat()

internal sealed interface DockScrubReleaseDecision {
    data class CommitTab(val targetIndex: Int) : DockScrubReleaseDecision
    data object SameTab : DockScrubReleaseDecision
    data object Cancel : DockScrubReleaseDecision
}

/**
 * Maps a horizontal finger position [fingerX] within dock bounds `[dockLeft, dockLeft + dockWidth]`
 * (or measured [tabCentersX]) to a continuous highlight position clamped to `0..(tabCount - 1)`.
 */
internal fun dockFingerXToHighlightPosition(
    fingerX: Float,
    dockLeft: Float,
    dockWidth: Float,
    tabCount: Int = DEFAULT_VISIBLE_DESTINATIONS.size,
    tabCentersX: FloatArray? = null,
): Float {
    if (tabCount <= 1 || !fingerX.isFinite()) return 0f
    val maxPos = (tabCount - 1).toFloat()
    if (tabCentersX != null && tabCentersX.size == tabCount && hasMonotonicCenters(tabCentersX)) {
        if (fingerX <= tabCentersX[0]) return 0f
        if (fingerX >= tabCentersX[tabCount - 1]) return maxPos
        for (i in 0 until tabCount - 1) {
            val leftCenter = tabCentersX[i]
            val rightCenter = tabCentersX[i + 1]
            if (fingerX <= rightCenter) {
                val span = rightCenter - leftCenter
                return if (span > 0f) {
                    (i + (fingerX - leftCenter) / span).coerceIn(0f, maxPos)
                } else {
                    i.toFloat()
                }
            }
        }
        return maxPos
    }
    if (dockWidth <= 0f) return 0f
    val tabWidth = dockWidth / tabCount.toFloat()
    val firstCenter = dockLeft + tabWidth * 0.5f
    return ((fingerX - firstCenter) / tabWidth).coerceIn(0f, maxPos)
}

private fun hasMonotonicCenters(centersX: FloatArray): Boolean {
    if (centersX.isEmpty() || centersX[0] <= 0f) return false
    for (i in 1 until centersX.size) {
        if (centersX[i] <= centersX[i - 1]) return false
    }
    return true
}

/**
 * Maps a continuous highlight position to the nearest tab index in `0 until tabCount`.
 */
internal fun highlightPositionToNearestTab(
    highlightPosition: Float,
    tabCount: Int = DEFAULT_VISIBLE_DESTINATIONS.size,
): Int {
    if (tabCount <= 1 || !highlightPosition.isFinite()) return 0
    return highlightPosition.roundToInt().coerceIn(0, tabCount - 1)
}

/**
 * Computes vertical distance in pixels outside `[boundsTop, boundsBottom]`, or `0f` when inside.
 */
internal fun computeVerticalDistanceOutsideBounds(
    fingerY: Float,
    boundsTop: Float,
    boundsBottom: Float,
): Float = when {
    fingerY < boundsTop -> boundsTop - fingerY
    fingerY > boundsBottom -> fingerY - boundsBottom
    else -> 0f
}

/**
 * Pure decision on dock scrub release or cancellation.
 */
internal fun resolveDockScrubRelease(
    currentTabIndex: Int,
    highlightPosition: Float,
    verticalDistanceOutsideDockPx: Float,
    cancelVerticalThresholdPx: Float,
    isSystemCancelled: Boolean,
    tabCount: Int = DEFAULT_VISIBLE_DESTINATIONS.size,
): DockScrubReleaseDecision {
    if (isSystemCancelled || verticalDistanceOutsideDockPx > cancelVerticalThresholdPx) {
        return DockScrubReleaseDecision.Cancel
    }
    val nearestIndex = highlightPositionToNearestTab(highlightPosition, tabCount)
    return if (nearestIndex != currentTabIndex) {
        DockScrubReleaseDecision.CommitTab(nearestIndex)
    } else {
        DockScrubReleaseDecision.SameTab
    }
}

private class DockIndicatorAnchors(count: Int) {
    var rowCoordinates: LayoutCoordinates? = null
    val centersX = FloatArray(count)
    val centersY = FloatArray(count)
}

@Composable
fun VayuNavigationDock(
    currentDestination: VayuDestination,
    onSelectDestination: (VayuDestination) -> Unit,
    modifier: Modifier = Modifier,
    visibleDestinations: List<VayuDestination> = DEFAULT_VISIBLE_DESTINATIONS,
    onBarHeightChanged: ((Int) -> Unit)? = null,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val motion = VayuThemeTokens.motion
    val dockLabelsMode = VayuThemeTokens.dockLabelsMode

    val isLargeFontScale = LocalDensity.current.fontScale >= NAV_BAR_LARGE_FONT_SCALE_THRESHOLD
    val expandSelectedColumnForLabels = isLargeFontScale && dockLabelsMode != DockLabelsMode.NONE
    val labelStyle = remember(typography.supportingLabel) {
        typography.supportingLabel.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp,
        )
    }

    val destinations = visibleDestinations
    val targetIndicatorPosition = resolveDockIndicatorTarget(currentDestination, destinations)
    val selectedIndex = targetIndicatorPosition.toInt().coerceIn(0, destinations.lastIndex)
    var scrubNearestIndex by remember { mutableStateOf<Int?>(null) }
    val visualSelectedIndex = scrubNearestIndex ?: selectedIndex
    val indicatorPosition = remember { Animatable(targetIndicatorPosition) }
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val cancelVerticalThresholdPx = with(density) { NAV_SCRUB_CANCEL_VERTICAL_THRESHOLD.toPx() }
    val dockPaddingPx = with(density) { spacing.iconGap.toPx() }
    val latestCurrentIndex by rememberUpdatedState(selectedIndex)
    val latestMotion by rememberUpdatedState(motion)
    val latestOnSelectDestination by rememberUpdatedState(onSelectDestination)

    LaunchedEffect(selectedIndex) {
        if (scrubNearestIndex == selectedIndex) {
            scrubNearestIndex = null
        }
    }

    LaunchedEffect(targetIndicatorPosition, motion.reducedMotion) {
        if (motion.reducedMotion) {
            indicatorPosition.snapTo(targetIndicatorPosition)
        } else {
            indicatorPosition.animateTo(
                targetValue = targetIndicatorPosition,
                animationSpec = motion.floatSpring(),
            )
        }
    }
    val anchors = remember(destinations.size) { DockIndicatorAnchors(destinations.size) }
    val veilAlphaOverride = if (colors.isLight) {
        NAV_BAR_LIGHT_VEIL_ALPHA
    } else {
        NAV_BAR_DARK_VEIL_ALPHA
    }

    val surfaceModifier = Modifier
        .fillMaxWidth()
        .systemGestureExclusion()
        .let { base ->
            if (onBarHeightChanged != null) {
                base.onSizeChanged { size -> onBarHeightChanged(size.height) }
            } else {
                base
            }
        }

    var settleJob by remember { mutableStateOf<Job?>(null) }

    GlassSurface(
        style = GlassStyle.Floating,
        shape = shapes.pill,
        veilAlphaOverride = veilAlphaOverride,
        surfaceRole = SurfaceRole.BAR,
        backdrop = LocalVayuBackdropSource.current,
        blurRadius = VayuGlassSpec.PILL_BLUR_RADIUS,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.standard)
            .then(surfaceModifier),
    ) {
        VayuNavBarRow(
            selectedIndex = visualSelectedIndex,
            isLargeFontScale = expandSelectedColumnForLabels,
            minUnselectedColumnWidth = spacing.minTouchTarget,
            minRowHeight = spacing.minTouchTarget,
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.iconGap)
                .onPlaced { coordinates -> anchors.rowCoordinates = coordinates }
                .pointerInput(destinations) {
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial,
                        )
                        val touchSlop = viewConfiguration.touchSlop
                        var inScrubMode = false
                        var systemCancelled = false
                        var lastPosition = down.position
                        var lastNearestTab = latestCurrentIndex

                        try {
                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null) {
                                    systemCancelled = true
                                    break
                                }
                                lastPosition = change.position
                                if (change.isConsumed) {
                                    systemCancelled = true
                                    break
                                }
                                if (!change.pressed) {
                                    if (inScrubMode) {
                                        change.consume()
                                    }
                                    break
                                }

                                val dx = change.position.x - down.position.x
                                val dy = change.position.y - down.position.y

                                if (!inScrubMode) {
                                    val absDx = abs(dx)
                                    val absDy = abs(dy)
                                    if (absDx > touchSlop && absDx > absDy) {
                                        inScrubMode = true
                                        settleJob?.cancel()
                                        settleJob = null
                                        change.consume()

                                        val pos = dockFingerXToHighlightPosition(
                                            fingerX = change.position.x,
                                            dockLeft = 0f,
                                            dockWidth = size.width.toFloat(),
                                            tabCount = destinations.size,
                                            tabCentersX = anchors.centersX,
                                        )
                                        coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                            indicatorPosition.snapTo(pos)
                                        }
                                        val nearest = highlightPositionToNearestTab(pos, destinations.size)
                                        lastNearestTab = nearest
                                        scrubNearestIndex = if (nearest != latestCurrentIndex) nearest else null
                                    } else if (absDy > touchSlop && absDy >= absDx) {
                                        // Vertical gesture: leave unconsumed and stop tracking scrub.
                                        break
                                    }
                                } else {
                                    change.consume()
                                    val pos = dockFingerXToHighlightPosition(
                                        fingerX = change.position.x,
                                        dockLeft = 0f,
                                        dockWidth = size.width.toFloat(),
                                        tabCount = destinations.size,
                                        tabCentersX = anchors.centersX,
                                    )
                                    coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                        indicatorPosition.snapTo(pos)
                                    }
                                    val nearest = highlightPositionToNearestTab(pos, destinations.size)
                                    if (nearest != lastNearestTab) {
                                        lastNearestTab = nearest
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scrubNearestIndex = if (nearest != latestCurrentIndex) nearest else null
                                    }
                                }
                            }
                        } catch (e: CancellationException) {
                            if (inScrubMode) {
                                scrubNearestIndex = null
                                val fallbackTarget = latestCurrentIndex.toFloat()
                                settleJob = coroutineScope.launch {
                                    if (latestMotion.reducedMotion) {
                                        indicatorPosition.snapTo(fallbackTarget)
                                    } else {
                                        indicatorPosition.animateTo(
                                            targetValue = fallbackTarget,
                                            animationSpec = latestMotion.floatSpring(),
                                        )
                                    }
                                }
                            }
                            throw e
                        }

                        if (inScrubMode) {
                            val verticalOutsidePx = computeVerticalDistanceOutsideBounds(
                                fingerY = lastPosition.y,
                                boundsTop = -dockPaddingPx,
                                boundsBottom = size.height.toFloat() + dockPaddingPx,
                            )
                            val decision = resolveDockScrubRelease(
                                currentTabIndex = latestCurrentIndex,
                                highlightPosition = indicatorPosition.value,
                                verticalDistanceOutsideDockPx = verticalOutsidePx,
                                cancelVerticalThresholdPx = cancelVerticalThresholdPx,
                                isSystemCancelled = systemCancelled,
                                tabCount = destinations.size,
                            )
                            when (decision) {
                                is DockScrubReleaseDecision.CommitTab -> {
                                    val targetIndex = decision.targetIndex
                                    scrubNearestIndex = targetIndex
                                    latestOnSelectDestination(destinations[targetIndex])
                                    settleJob = coroutineScope.launch {
                                        val targetPos = targetIndex.toFloat()
                                        if (latestMotion.reducedMotion) {
                                            indicatorPosition.snapTo(targetPos)
                                        } else {
                                            indicatorPosition.animateTo(
                                                targetValue = targetPos,
                                                animationSpec = latestMotion.floatSpring(),
                                            )
                                        }
                                        if (latestCurrentIndex != targetIndex) {
                                            val revertPos = latestCurrentIndex.toFloat()
                                            if (latestMotion.reducedMotion) {
                                                indicatorPosition.snapTo(revertPos)
                                            } else {
                                                indicatorPosition.animateTo(
                                                    targetValue = revertPos,
                                                    animationSpec = latestMotion.floatSpring(),
                                                )
                                            }
                                        }
                                        if (scrubNearestIndex == targetIndex) {
                                            scrubNearestIndex = null
                                        }
                                    }
                                }
                                DockScrubReleaseDecision.SameTab,
                                DockScrubReleaseDecision.Cancel,
                                -> {
                                    scrubNearestIndex = null
                                    val targetPos = latestCurrentIndex.toFloat()
                                    settleJob = coroutineScope.launch {
                                        if (latestMotion.reducedMotion) {
                                            indicatorPosition.snapTo(targetPos)
                                        } else {
                                            indicatorPosition.animateTo(
                                                targetValue = targetPos,
                                                animationSpec = latestMotion.floatSpring(),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                .drawBehind {
                    val count = destinations.size
                    if (count <= 0) return@drawBehind
                    val pos = indicatorPosition.value.coerceIn(0f, (count - 1).toFloat())
                    val lower = floor(pos).toInt().coerceIn(0, count - 1)
                    val upper = ceil(pos).toInt().coerceIn(0, count - 1)
                    val fraction = pos - lower
                    val cx = lerp(anchors.centersX[lower], anchors.centersX[upper], fraction)
                    val cy = lerp(anchors.centersY[lower], anchors.centersY[upper], fraction)
                    if (cx > 0f && cy > 0f) {
                        val pillW = NAV_INDICATOR_WIDTH.toPx()
                        val pillH = NAV_INDICATOR_HEIGHT.toPx()
                        val radius = pillH * 0.5f
                        drawRoundRect(
                            color = colors.selectedFill,
                            topLeft = Offset(cx - pillW * 0.5f, cy - pillH * 0.5f),
                            size = Size(pillW, pillH),
                            cornerRadius = CornerRadius(radius, radius),
                        )
                    }
                }
                .selectableGroup(),
        ) {
            destinations.forEachIndexed { index, destination ->
                val isSelected = destination == currentDestination
                val isVisuallySelected = index == visualSelectedIndex
                val showLabel = when (dockLabelsMode) {
                    DockLabelsMode.ALWAYS -> !isLargeFontScale || isVisuallySelected
                    DockLabelsMode.SELECTED_ONLY -> isVisuallySelected
                    DockLabelsMode.NONE -> false
                }
                VayuNavBarItem(
                    index = index,
                    destination = destination,
                    isSelected = isSelected,
                    isVisuallySelected = isVisuallySelected,
                    showLabel = showLabel,
                    labelStyle = labelStyle,
                    indicatorPosition = { indicatorPosition.value },
                    anchors = anchors,
                    onSelectDestination = onSelectDestination,
                )
            }
        }
    }
}

@Composable
private fun VayuNavBarRow(
    selectedIndex: Int,
    isLargeFontScale: Boolean,
    minUnselectedColumnWidth: Dp,
    minRowHeight: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        content = content,
        modifier = modifier,
    ) { measurables, constraints ->
        val count = measurables.size
        if (count == 0) {
            return@Layout layout(constraints.minWidth, minRowHeight.roundToPx()) {}
        }

        val minUnselectedPx = minUnselectedColumnWidth.roundToPx()
        val minTouchPx = minRowHeight.roundToPx()
        val availableWidth = if (constraints.hasBoundedWidth) {
            constraints.maxWidth
        } else {
            max(constraints.minWidth, count * minUnselectedPx)
        }

        val placeables = arrayOfNulls<Placeable>(count)
        val colWidths = IntArray(count)

        if (!isLargeFontScale || count == 1) {
            val baseWidth = availableWidth / count
            val remainder = availableWidth % count
            var maxH = minTouchPx
            for (i in 0 until count) {
                val w = baseWidth + if (i < remainder) 1 else 0
                colWidths[i] = w
                val p = measurables[i].measure(
                    Constraints(
                        minWidth = w,
                        maxWidth = w,
                        minHeight = minTouchPx,
                        maxHeight = constraints.maxHeight,
                    ),
                )
                placeables[i] = p
                if (p.height > maxH) maxH = p.height
            }
            layout(availableWidth, maxH) {
                var x = 0
                for (i in 0 until count) {
                    val p = placeables[i]!!
                    val y = (maxH - p.height) / 2
                    p.placeRelative(x = x, y = y)
                    x += p.width
                }
            }
        } else {
            val clampedSelected = selectedIndex.coerceIn(0, count - 1)
            val equalWidth = availableWidth / count
            val maxSelectedWidth = (availableWidth - (count - 1) * minUnselectedPx)
                .coerceAtLeast(equalWidth)
                .coerceAtMost(availableWidth)

            val selectedPlaceable = measurables[clampedSelected].measure(
                Constraints(
                    minWidth = equalWidth.coerceAtMost(maxSelectedWidth),
                    maxWidth = maxSelectedWidth,
                    minHeight = minTouchPx,
                    maxHeight = constraints.maxHeight,
                ),
            )
            placeables[clampedSelected] = selectedPlaceable
            val selectedWidth = selectedPlaceable.width.coerceIn(equalWidth.coerceAtMost(maxSelectedWidth), maxSelectedWidth)
            colWidths[clampedSelected] = selectedWidth

            val remainingWidth = (availableWidth - selectedWidth).coerceAtLeast(0)
            val unselectedCount = count - 1
            val unselectedBase = remainingWidth / unselectedCount
            val unselectedRemainder = remainingWidth % unselectedCount
            val targetHeight = max(selectedPlaceable.height, minTouchPx)

            var unselectedSeen = 0
            for (i in 0 until count) {
                if (i == clampedSelected) continue
                val w = unselectedBase + if (unselectedSeen < unselectedRemainder) 1 else 0
                unselectedSeen++
                colWidths[i] = w
                val p = measurables[i].measure(
                    Constraints(
                        minWidth = w,
                        maxWidth = w,
                        minHeight = targetHeight,
                        maxHeight = constraints.maxHeight,
                    ),
                )
                placeables[i] = p
            }

            val rowHeight = placeables.maxOf { it?.height ?: minTouchPx }.coerceAtLeast(minTouchPx)
            layout(availableWidth, rowHeight) {
                var x = 0
                for (i in 0 until count) {
                    val p = placeables[i]!!
                    val y = (rowHeight - p.height) / 2
                    p.placeRelative(x = x, y = y)
                    x += p.width
                }
            }
        }
    }
}

@Composable
private fun VayuNavBarItem(
    index: Int,
    destination: VayuDestination,
    isSelected: Boolean,
    isVisuallySelected: Boolean,
    showLabel: Boolean,
    labelStyle: androidx.compose.ui.text.TextStyle,
    indicatorPosition: () -> Float,
    anchors: DockIndicatorAnchors,
    onSelectDestination: (VayuDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val shapes = VayuThemeTokens.shapes
    val spacing = VayuThemeTokens.spacing

    val itemSelectionFraction = remember(indicatorPosition, index) {
        { (1f - abs(indicatorPosition() - index)).coerceIn(0f, 1f) }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val onClick = remember(onSelectDestination, destination) {
        { onSelectDestination(destination) }
    }

    Column(
        modifier = modifier
            .heightIn(min = spacing.minTouchTarget)
            .testTag("nav_tab_${destination.name.lowercase()}")
            .pressScale(interactionSource)
            .clip(shapes.pill)
            .selectable(
                selected = isSelected,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick,
            )
            .then(
                if (!showLabel || destination.contentDescription != destination.label) {
                    Modifier.semantics(mergeDescendants = true) {
                        contentDescription = destination.contentDescription
                    }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = NAV_INDICATOR_WIDTH, height = NAV_INDICATOR_HEIGHT)
                .onPlaced { iconCoords ->
                    val rowCoords = anchors.rowCoordinates
                    if (rowCoords != null && rowCoords.isAttached && iconCoords.isAttached) {
                        val center = rowCoords.localPositionOf(
                            iconCoords,
                            Offset(iconCoords.size.width * 0.5f, iconCoords.size.height * 0.5f),
                        )
                        anchors.centersX[index] = center.x
                        anchors.centersY[index] = center.y
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            VayuTintedIcon(
                imageVector = destination.icon,
                contentDescription = null,
                tint = {
                    lerp(
                        colors.secondaryText,
                        colors.primaryText,
                        itemSelectionFraction(),
                    )
                },
                modifier = Modifier.size(NAV_ICON_SIZE),
            )
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(2.dp))
            VayuColorText(
                text = destination.label,
                style = labelStyle,
                color = {
                    lerp(
                        colors.secondaryText,
                        colors.accentText,
                        itemSelectionFraction(),
                    )
                },
                fontWeight = if (isVisuallySelected) FontWeight.Bold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal const val NAV_INDICATOR_TRANSITION_MS = VayuMotion.NAV_INDICATOR_TRANSITION_MS
internal const val NAV_BAR_LARGE_FONT_SCALE_THRESHOLD = 1.2f
internal const val NAV_BAR_DARK_VEIL_ALPHA = MINI_PLAYER_DARK_VEIL_ALPHA
internal const val NAV_BAR_LIGHT_VEIL_ALPHA = MINI_PLAYER_LIGHT_VEIL_ALPHA

private val NAV_INDICATOR_WIDTH = 48.dp
private val NAV_INDICATOR_HEIGHT = 28.dp
private val NAV_ICON_SIZE = 20.dp
private val NAV_SCRUB_CANCEL_VERTICAL_THRESHOLD = 64.dp

@Composable
private fun VayuNavigationDockPreviewHost(
    themeMode: ThemeMode,
    dynamicArtworkEnabled: Boolean,
    samplePalette: CoverPalette?,
    selectedDestination: VayuDestination = VayuDestination.HOME,
) {
    VayuTheme(
        themeMode = themeMode,
        dynamicPalette = samplePalette,
        dynamicArtworkEnabled = dynamicArtworkEnabled,
    ) {
        val colors = VayuThemeTokens.colors
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (dynamicArtworkEnabled && samplePalette != null) {
                VayuMeshBackground(
                    isDynamicMeshActive = true,
                    isDarkAppearance = themeMode == ThemeMode.DARK,
                    dynamicArtworkEnabled = true,
                    isBedsideVisible = false,
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background),
                )
            }
            VayuNavigationDock(
                currentDestination = selectedDestination,
                onSelectDestination = {},
            )
        }
    }
}

private fun navBarPreviewPalette(appearance: CoverAppearance): CoverPalette {
    val pixels = IntArray(16) { index ->
        when (index) {
            0, 1, 4, 5 -> 0xFFC26A27.toInt()
            2, 3, 6, 7 -> 0xFF3E6C96.toInt()
            8, 9, 12, 13 -> 0xFF7B3B48.toInt()
            else -> 0xFF285E58.toInt()
        }
    }
    return CoverPalette.extract(CoverPixels(4, 4, pixels), appearance)
}

@Preview(name = "NavBar - Default Dark", showBackground = true, widthDp = 412)
@Composable
private fun VayuNavigationDockDefaultDarkPreview() {
    VayuNavigationDockPreviewHost(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = false,
        samplePalette = null,
    )
}

@Preview(name = "NavBar - Default Light", showBackground = true, widthDp = 412)
@Composable
private fun VayuNavigationDockDefaultLightPreview() {
    VayuNavigationDockPreviewHost(
        themeMode = ThemeMode.LIGHT,
        dynamicArtworkEnabled = false,
        samplePalette = null,
    )
}

@Preview(name = "NavBar - Dynamic Dark", showBackground = true, widthDp = 412)
@Composable
private fun VayuNavigationDockDynamicDarkPreview() {
    VayuNavigationDockPreviewHost(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = true,
        samplePalette = navBarPreviewPalette(CoverAppearance.DARK),
        selectedDestination = VayuDestination.TRACKS,
    )
}

@Preview(name = "NavBar - Dynamic Light", showBackground = true, widthDp = 412)
@Composable
private fun VayuNavigationDockDynamicLightPreview() {
    VayuNavigationDockPreviewHost(
        themeMode = ThemeMode.LIGHT,
        dynamicArtworkEnabled = true,
        samplePalette = navBarPreviewPalette(CoverAppearance.LIGHT),
        selectedDestination = VayuDestination.PLAYLISTS,
    )
}

@Preview(name = "NavBar - 200% Font Scale", showBackground = true, widthDp = 412, fontScale = 2.0f)
@Composable
private fun VayuNavigationDockLargeFontPreview() {
    VayuNavigationDockPreviewHost(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = true,
        samplePalette = navBarPreviewPalette(CoverAppearance.DARK),
        selectedDestination = VayuDestination.PLAYLISTS,
    )
}
