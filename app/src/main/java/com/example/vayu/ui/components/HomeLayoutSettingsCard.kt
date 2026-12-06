package com.example.vayu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.model.HomeLayoutConfig
import com.example.vayu.core.model.HomeSectionId

@Composable
fun HomeLayoutSettingsContent(
    homeLayout: HomeLayoutConfig,
    onSaveOrder: (List<String>) -> Unit,
    onToggleSectionVisible: (String, Boolean) -> Unit,
    onResetToDefault: () -> Unit,
    onDragActiveChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current

    var workingOrder by remember { mutableStateOf(homeLayout.order) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var initialOrderOnDragStart by remember { mutableStateOf(homeLayout.order) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val rowHeightsPx = remember { mutableStateMapOf<String, Int>() }

    LaunchedEffect(homeLayout.order, draggingId) {
        if (draggingId == null) {
            workingOrder = homeLayout.order
        }
    }

    val latestOnDragActiveChange by rememberUpdatedState(onDragActiveChange)
    val latestOnSaveOrder by rememberUpdatedState(onSaveOrder)
    val latestWorkingOrder by rememberUpdatedState(workingOrder)

    DisposableEffect(Unit) {
        onDispose {
            latestOnDragActiveChange(false)
        }
    }

    val defaultRowHeightPx = with(density) { 56.dp.toPx() }
    val targetTops = remember(workingOrder, rowHeightsPx.toMap(), defaultRowHeightPx) {
        var runningTop = 0f
        buildMap {
            workingOrder.forEach { id ->
                put(id, runningTop)
                runningTop += (rowHeightsPx[id]?.toFloat() ?: defaultRowHeightPx)
            }
        }
    }

    val titleStyle = remember(typography.trackTitle) {
        TextStyle(
            fontFamily = typography.trackTitle.fontFamily,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Medium,
        )
    }

    val moveUpLabel = stringResource(R.string.settings_home_layout_action_move_up)
    val moveDownLabel = stringResource(R.string.settings_home_layout_action_move_down)
    val hideLabel = stringResource(R.string.settings_home_layout_action_hide)
    val showLabel = stringResource(R.string.settings_home_layout_action_show)
    val shownStateLabel = stringResource(R.string.settings_home_layout_shown_state)
    val hiddenStateLabel = stringResource(R.string.settings_home_layout_hidden_state)
    val resetAnnouncement = stringResource(R.string.settings_home_layout_reset_announcement)

    Column(modifier = modifier.fillMaxWidth()) {
        workingOrder.forEachIndexed { index, sectionId ->
            val section = HomeSectionId.fromId(sectionId) ?: return@forEachIndexed
            val sectionTitle = homeSectionTitle(section)
            val isVisible = homeLayout.isVisible(sectionId)
            val isDragging = draggingId == sectionId
            val targetTopPx = targetTops[sectionId] ?: 0f

            val reorderCd = stringResource(R.string.settings_home_layout_reorder_cd, sectionTitle)
            val toggleCd = stringResource(R.string.settings_home_layout_toggle_cd, sectionTitle)
            val movedUpAnnouncement = stringResource(
                R.string.settings_home_layout_moved_announcement,
                sectionTitle,
                index,
                workingOrder.size,
            )
            val movedDownAnnouncement = stringResource(
                R.string.settings_home_layout_moved_announcement,
                sectionTitle,
                index + 2,
                workingOrder.size,
            )
            val visibilityAnnouncement = stringResource(
                R.string.settings_home_layout_visibility_announcement,
                sectionTitle,
                if (isVisible) hiddenStateLabel else shownStateLabel,
            )

            key(sectionId) {
                var lastTargetTopPx by remember { mutableFloatStateOf(targetTopPx) }
                val animOffsetY = remember { Animatable(0f) }

                LaunchedEffect(targetTopPx, isDragging, motion.reducedMotion) {
                    val delta = lastTargetTopPx - targetTopPx
                    lastTargetTopPx = targetTopPx
                    if (!isDragging && delta != 0f) {
                        if (motion.reducedMotion) {
                            animOffsetY.snapTo(0f)
                        } else {
                            animOffsetY.snapTo(animOffsetY.value + delta)
                            animOffsetY.animateTo(0f, animationSpec = motion.floatSpring())
                        }
                    } else if (isDragging) {
                        animOffsetY.snapTo(0f)
                    }
                }

                val liftScale by animateFloatAsState(
                    targetValue = if (isDragging && !motion.reducedMotion) 1.02f else 1f,
                    animationSpec = motion.floatSpring(),
                    label = "homeLayoutRowLift",
                )

                val rowActions = buildList {
                    if (index > 0) {
                        add(
                            CustomAccessibilityAction(moveUpLabel) {
                                val next = workingOrder.toMutableList().apply {
                                    add(index - 1, removeAt(index))
                                }
                                workingOrder = next
                                onSaveOrder(next)
                                announceLayoutChange(view, movedUpAnnouncement)
                                true
                            },
                        )
                    }
                    if (index < workingOrder.lastIndex) {
                        add(
                            CustomAccessibilityAction(moveDownLabel) {
                                val next = workingOrder.toMutableList().apply {
                                    add(index + 1, removeAt(index))
                                }
                                workingOrder = next
                                onSaveOrder(next)
                                announceLayoutChange(view, movedDownAnnouncement)
                                true
                            },
                        )
                    }
                    if (section.canHide) {
                        add(
                            CustomAccessibilityAction(if (isVisible) hideLabel else showLabel) {
                                onToggleSectionVisible(sectionId, !isVisible)
                                announceLayoutChange(view, visibilityAnnouncement)
                                true
                            },
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .onSizeChanged { rowHeightsPx[sectionId] = it.height }
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else animOffsetY.value
                            scaleX = liftScale
                            scaleY = liftScale
                        }
                        .drawBehind {
                            if (isDragging) {
                                drawRect(colors.selectedFill)
                            } else if (index < workingOrder.lastIndex) {
                                val dividerStart = 56.dp.toPx()
                                val dividerEnd = (size.width - 16.dp.toPx()).coerceAtLeast(dividerStart)
                                val stroke = 1.dp.toPx()
                                drawLine(
                                    color = colors.border,
                                    start = Offset(dividerStart, size.height - stroke * 0.5f),
                                    end = Offset(dividerEnd, size.height - stroke * 0.5f),
                                    strokeWidth = stroke,
                                )
                            }
                        }
                        .semantics {
                            customActions = rowActions
                        }
                        .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(spacing.minTouchTarget)
                            .pointerInput(sectionId) {
                                detectDragGestures(
                                    onDragStart = {
                                        draggingId = sectionId
                                        initialOrderOnDragStart = latestWorkingOrder
                                        dragOffsetY = 0f
                                        latestOnDragActiveChange(true)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount.y
                                        while (true) {
                                            val currentOrder = latestWorkingOrder
                                            val currentIdx = currentOrder.indexOf(sectionId)
                                            if (currentIdx < 0) break

                                            if (dragOffsetY > 0f && currentIdx < currentOrder.lastIndex) {
                                                val nextId = currentOrder[currentIdx + 1]
                                                val nextHeight = (rowHeightsPx[nextId]?.toFloat() ?: defaultRowHeightPx)
                                                    .coerceAtLeast(1f)
                                                if (dragOffsetY > nextHeight * 0.5f) {
                                                    val swapped = currentOrder.toMutableList().apply {
                                                        add(currentIdx + 1, removeAt(currentIdx))
                                                    }
                                                    workingOrder = swapped
                                                    dragOffsetY -= nextHeight
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    continue
                                                }
                                            } else if (dragOffsetY < 0f && currentIdx > 0) {
                                                val prevId = currentOrder[currentIdx - 1]
                                                val prevHeight = (rowHeightsPx[prevId]?.toFloat() ?: defaultRowHeightPx)
                                                    .coerceAtLeast(1f)
                                                if (dragOffsetY < -prevHeight * 0.5f) {
                                                    val swapped = currentOrder.toMutableList().apply {
                                                        add(currentIdx - 1, removeAt(currentIdx))
                                                    }
                                                    workingOrder = swapped
                                                    dragOffsetY += prevHeight
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    continue
                                                }
                                            }
                                            break
                                        }

                                        val idxAfterSwap = latestWorkingOrder.indexOf(sectionId)
                                        if (idxAfterSwap == 0 && dragOffsetY < 0f) {
                                            dragOffsetY = 0f
                                        } else if (idxAfterSwap == latestWorkingOrder.lastIndex && dragOffsetY > 0f) {
                                            dragOffsetY = 0f
                                        }
                                    },
                                    onDragEnd = {
                                        val finalOrder = latestWorkingOrder
                                        val startOrder = initialOrderOnDragStart
                                        draggingId = null
                                        dragOffsetY = 0f
                                        latestOnDragActiveChange(false)
                                        if (finalOrder != startOrder) {
                                            latestOnSaveOrder(finalOrder)
                                        }
                                    },
                                    onDragCancel = {
                                        workingOrder = initialOrderOnDragStart
                                        draggingId = null
                                        dragOffsetY = 0f
                                        latestOnDragActiveChange(false)
                                    },
                                )
                            }
                            .semantics {
                                contentDescription = reorderCd
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        VayuTintedIcon(
                            imageVector = VayuIcons.DragHandle,
                            contentDescription = null,
                            tint = { colors.secondaryText },
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    VayuColorText(
                        text = sectionTitle,
                        style = titleStyle,
                        color = { colors.primaryText },
                        modifier = Modifier
                            .weight(1f)
                            .alpha(if (isVisible) 1f else 0.55f),
                    )

                    Spacer(modifier = Modifier.width(spacing.compact))

                    if (section.canHide) {
                        VayuSwitch(
                            checked = isVisible,
                            onCheckedChange = { visible ->
                                onToggleSectionVisible(sectionId, visible)
                            },
                            modifier = Modifier.semantics {
                                contentDescription = toggleCd
                            },
                        )
                    } else {
                        Spacer(modifier = Modifier.size(spacing.minTouchTarget))
                    }
                }
            }
        }

        SettingsRowDivider()

        SettingsRow(
            icon = VayuIcons.Restore,
            title = stringResource(R.string.settings_home_layout_reset),
            onClick = {
                workingOrder = HomeSectionId.DEFAULT_ORDER
                onResetToDefault()
                announceLayoutChange(view, resetAnnouncement)
            },
        )
    }
}

@Suppress("DEPRECATION")
private fun announceLayoutChange(view: android.view.View, message: String) {
    view.announceForAccessibility(message)
}

@Composable
private fun homeSectionTitle(section: HomeSectionId): String = when (section) {
    HomeSectionId.HERO -> stringResource(R.string.settings_home_layout_section_hero)
    HomeSectionId.QUICK_ACTIONS -> stringResource(R.string.settings_home_layout_section_quick_actions)
    HomeSectionId.RECENTLY_ADDED -> stringResource(R.string.settings_home_layout_section_recently_added)
    HomeSectionId.ON_REPEAT -> stringResource(R.string.settings_home_layout_section_on_repeat)
    HomeSectionId.RECENTLY_PLAYED -> stringResource(R.string.settings_home_layout_section_recently_played)
}
