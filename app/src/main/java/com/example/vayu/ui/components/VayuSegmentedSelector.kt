package com.example.vayu.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.VayuGlassContrast
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.resolveChipUnselectedFill
import kotlin.math.max

@Immutable
internal data class SegmentedIndicatorPlacement(
    val offsetPx: Float,
    val lengthPx: Float,
)

/**
 * Pure mapping from the (possibly animating) selected option index to the sliding pill
 * indicator offset and length along the selector's primary axis.
 */
internal fun computeSegmentedIndicatorPlacement(
    animatedIndex: Float,
    optionCount: Int,
    containerLengthPx: Float,
    insetPx: Float,
): SegmentedIndicatorPlacement {
    if (optionCount <= 0 || containerLengthPx <= 0f) {
        return SegmentedIndicatorPlacement(offsetPx = 0f, lengthPx = 0f)
    }
    val safeInset = insetPx.coerceAtLeast(0f)
    val usableLength = (containerLengthPx - safeInset * 2f).coerceAtLeast(0f)
    val slotLength = usableLength / optionCount.toFloat()
    val clampedIndex = animatedIndex.coerceIn(0f, (optionCount - 1).toFloat())
    return SegmentedIndicatorPlacement(
        offsetPx = safeInset + clampedIndex * slotLength,
        lengthPx = slotLength,
    )
}

/**
 * Pure stacking decision for [VayuSegmentedSelector].
 *
 * Stacks vertically when equal-width horizontal slots cannot hold the longest single word or
 * when large font scales would force excessive wrapping.
 */
internal fun shouldStackSegmentedSelector(
    optionCount: Int,
    containerWidthPx: Float,
    insetPx: Float,
    optionHorizontalPaddingPx: Float,
    maxSingleLineLabelWidthPx: Float,
    maxSingleWordWidthPx: Float,
    fontScale: Float,
): Boolean {
    if (optionCount <= 1 || containerWidthPx <= 0f) return false
    val usableWidth = (containerWidthPx - insetPx * 2f).coerceAtLeast(0f)
    val slotWidth = usableWidth / optionCount.toFloat()
    val slotContentWidth = (slotWidth - optionHorizontalPaddingPx * 2f).coerceAtLeast(0f)
    if (slotContentWidth <= 0f) return true
    if (maxSingleWordWidthPx > slotContentWidth) return true
    if (fontScale >= 1.5f && maxSingleLineLabelWidthPx > slotContentWidth * 1.25f) return true
    return maxSingleLineLabelWidthPx > slotContentWidth * 1.85f
}

internal fun resolveSegmentedSelectedTextColor(
    accentColor: Color,
    preferredOnAccent: Color,
): Color {
    if (VayuGlassContrast.contrastRatio(preferredOnAccent, accentColor) >= 4.5f) {
        return preferredOnAccent
    }
    val darkInk = Color(0xFF111111)
    val lightInk = Color(0xFFFFFFFF)
    val darkContrast = VayuGlassContrast.contrastRatio(darkInk, accentColor)
    val lightContrast = VayuGlassContrast.contrastRatio(lightInk, accentColor)
    return if (darkContrast >= lightContrast) darkInk else lightInk
}

/**
 * Shared segmented pill selector: rounded translucent pill with 1dp border, equal-width
 * 48dp options (wrapping/shrinking or stacking vertically at large font scale), spring-animated
 * sliding indicator read in the draw phase via [VayuMotion.floatSpring], and RadioButton
 * semantics inside a [selectableGroup].
 */
@Composable
fun VayuSegmentedSelector(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    optionRole: Role = Role.RadioButton,
) {
    if (options.isEmpty()) return

    val colors = VayuThemeTokens.colors
    val surfaceStyle = LocalSurfaceStyle.current
    val typography = VayuThemeTokens.typography
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val safeSelectedIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val animatedIndexState = animateFloatAsState(
        targetValue = safeSelectedIndex.toFloat(),
        animationSpec = motion.floatSpring(),
        label = "vayuSegmentedIndicator",
    )

    val baseLabelStyle = remember(typography.supportingLabel) {
        TextStyle(
            fontFamily = typography.supportingLabel.fontFamily,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val compactLabelStyle = remember(typography.supportingLabel) {
        TextStyle(
            fontFamily = typography.supportingLabel.fontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.38f),
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val insetPx = with(density) { SEGMENTED_INSET.toPx() }
        val horizontalPaddingPx = with(density) { OPTION_HORIZONTAL_PADDING.toPx() }

        val maxBaseLabelWidthPx = remember(options, baseLabelStyle, density) {
            options.maxOfOrNull { label ->
                textMeasurer.measure(text = label, style = baseLabelStyle, maxLines = 1).size.width.toFloat()
            } ?: 0f
        }
        val maxCompactLabelWidthPx = remember(options, compactLabelStyle, density) {
            options.maxOfOrNull { label ->
                textMeasurer.measure(text = label, style = compactLabelStyle, maxLines = 1).size.width.toFloat()
            } ?: 0f
        }
        val maxCompactWordWidthPx = remember(options, compactLabelStyle, density) {
            options
                .flatMap { it.split(' ') }
                .filter { it.isNotBlank() }
                .maxOfOrNull { word ->
                    textMeasurer.measure(text = word, style = compactLabelStyle, maxLines = 1).size.width.toFloat()
                } ?: 0f
        }

        val slotContentWidthAtBase = ((containerWidthPx - insetPx * 2f) / options.size - horizontalPaddingPx * 2f)
            .coerceAtLeast(0f)
        val useCompactLabel = maxBaseLabelWidthPx > slotContentWidthAtBase

        val shouldStack = shouldStackSegmentedSelector(
            optionCount = options.size,
            containerWidthPx = containerWidthPx,
            insetPx = insetPx,
            optionHorizontalPaddingPx = horizontalPaddingPx,
            maxSingleLineLabelWidthPx = if (useCompactLabel) maxCompactLabelWidthPx else maxBaseLabelWidthPx,
            maxSingleWordWidthPx = maxCompactWordWidthPx,
            fontScale = density.fontScale,
        )

        val effectiveLabelStyle = if (useCompactLabel && !shouldStack) compactLabelStyle else baseLabelStyle
        val containerShape = if (shouldStack) StackedContainerShape else CircleShape
        val selectedTextColor = remember(colors.accent, colors.onAccent) {
            resolveSegmentedSelectedTextColor(colors.accent, colors.onAccent)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(containerShape)
                .drawWithCache {
                    val strokePx = max(1f, 1.dp.toPx())
                    val halfStroke = strokePx * 0.5f
                    val containerCornerPx = if (shouldStack) {
                        STACKED_CONTAINER_RADIUS.toPx()
                    } else {
                        size.height * 0.5f
                    }
                    val borderCorner = CornerRadius(
                        (containerCornerPx - halfStroke).coerceAtLeast(0f),
                        (containerCornerPx - halfStroke).coerceAtLeast(0f),
                    )
                    val borderTopLeft = Offset(halfStroke, halfStroke)
                    val borderSize = Size(
                        width = (size.width - strokePx).coerceAtLeast(0f),
                        height = (size.height - strokePx).coerceAtLeast(0f),
                    )
                    val stroke = Stroke(width = strokePx)
                    val inset = SEGMENTED_INSET.toPx()

                    onDrawBehind {
                        val trackFill = resolveChipUnselectedFill(colors, surfaceStyle)
                        drawRect(trackFill)

                        val currentIndex = animatedIndexState.value
                        if (shouldStack) {
                            val placement = computeSegmentedIndicatorPlacement(
                                animatedIndex = currentIndex,
                                optionCount = options.size,
                                containerLengthPx = size.height,
                                insetPx = inset,
                            )
                            val pillWidth = (size.width - inset * 2f).coerceAtLeast(0f)
                            val pillRadius = (STACKED_INDICATOR_RADIUS.toPx())
                                .coerceAtMost(placement.lengthPx * 0.5f)
                            drawRoundRect(
                                color = colors.accent,
                                topLeft = Offset(inset, placement.offsetPx),
                                size = Size(pillWidth, placement.lengthPx),
                                cornerRadius = CornerRadius(pillRadius, pillRadius),
                            )
                        } else {
                            val placement = computeSegmentedIndicatorPlacement(
                                animatedIndex = currentIndex,
                                optionCount = options.size,
                                containerLengthPx = size.width,
                                insetPx = inset,
                            )
                            val pillHeight = (size.height - inset * 2f).coerceAtLeast(0f)
                            val pillRadius = pillHeight * 0.5f
                            drawRoundRect(
                                color = colors.accent,
                                topLeft = Offset(placement.offsetPx, inset),
                                size = Size(placement.lengthPx, pillHeight),
                                cornerRadius = CornerRadius(pillRadius, pillRadius),
                            )
                        }

                        drawRoundRect(
                            color = colors.border,
                            topLeft = borderTopLeft,
                            size = borderSize,
                            cornerRadius = borderCorner,
                            style = stroke,
                        )
                    }
                }
                .padding(SEGMENTED_INSET)
                .selectableGroup(),
        ) {
            if (shouldStack) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    options.forEachIndexed { index, label ->
                        SegmentedOptionItem(
                            label = label,
                            selected = index == safeSelectedIndex,
                            enabled = enabled,
                            optionRole = optionRole,
                            labelStyle = effectiveLabelStyle,
                            selectedTextColor = selectedTextColor,
                            unselectedTextColor = colors.primaryText,
                            onClick = { onSelect(index) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    options.forEachIndexed { index, label ->
                        SegmentedOptionItem(
                            label = label,
                            selected = index == safeSelectedIndex,
                            enabled = enabled,
                            optionRole = optionRole,
                            labelStyle = effectiveLabelStyle,
                            selectedTextColor = selectedTextColor,
                            unselectedTextColor = colors.primaryText,
                            onClick = { onSelect(index) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentedOptionItem(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    optionRole: Role,
    labelStyle: TextStyle,
    selectedTextColor: Color,
    unselectedTextColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val motion = VayuThemeTokens.motion
    val animatedTextColor by animateColorAsState(
        targetValue = if (selected) selectedTextColor else unselectedTextColor,
        animationSpec = motion.shortFade(),
        label = "segmentedOptionTextColor",
    )

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource, enabled = enabled)
            .clip(CircleShape)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = optionRole,
                interactionSource = interactionSource,
                indication = indication,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = OPTION_HORIZONTAL_PADDING, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = labelStyle,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = animatedTextColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

private val SEGMENTED_INSET = 3.dp
private val OPTION_HORIZONTAL_PADDING = 10.dp
private val STACKED_CONTAINER_RADIUS = 24.dp
private val STACKED_INDICATOR_RADIUS = 21.dp
private val StackedContainerShape = RoundedCornerShape(STACKED_CONTAINER_RADIUS)
