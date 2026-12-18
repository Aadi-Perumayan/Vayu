package com.example.vayu.ui.player

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.vayuSurface
import java.util.Locale

internal data class FocusStopwatchState(
    val isRunning: Boolean = false,
    val accumulatedMs: Long = 0L,
    val startElapsedMs: Long? = null,
)

internal object FocusStopwatchMath {
    fun elapsedMs(state: FocusStopwatchState, nowElapsedMs: Long): Long {
        val activeDelta = if (state.isRunning && state.startElapsedMs != null) {
            (nowElapsedMs - state.startElapsedMs).coerceAtLeast(0L)
        } else {
            0L
        }
        return (state.accumulatedMs + activeDelta).coerceAtLeast(0L)
    }

    fun start(state: FocusStopwatchState, nowElapsedMs: Long): FocusStopwatchState {
        if (state.isRunning) return state
        return state.copy(
            isRunning = true,
            startElapsedMs = nowElapsedMs,
        )
    }

    fun pause(state: FocusStopwatchState, nowElapsedMs: Long): FocusStopwatchState {
        if (!state.isRunning) return state
        return FocusStopwatchState(
            isRunning = false,
            accumulatedMs = elapsedMs(state, nowElapsedMs),
            startElapsedMs = null,
        )
    }

    fun toggle(state: FocusStopwatchState, nowElapsedMs: Long): FocusStopwatchState =
        if (state.isRunning) pause(state, nowElapsedMs) else start(state, nowElapsedMs)

    fun reset(): FocusStopwatchState = FocusStopwatchState()

    fun formatElapsed(elapsedMs: Long): String {
        val totalSeconds = elapsedMs.coerceAtLeast(0L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatElapsedInWords(elapsedMs: Long): String {
        val totalSeconds = elapsedMs.coerceAtLeast(0L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        val parts = buildList {
            if (hours > 0L) add(if (hours == 1L) "1 hour" else "$hours hours")
            if (minutes > 0L || hours > 0L) add(if (minutes == 1L) "1 minute" else "$minutes minutes")
            add(if (seconds == 1L) "1 second" else "$seconds seconds")
        }
        return parts.joinToString(", ")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FocusStopwatchBar(
    elapsedMs: Long,
    isRunning: Boolean,
    onToggleRunning: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val startCd = stringResource(R.string.focus_stopwatch_start)
    val pauseCd = stringResource(R.string.focus_stopwatch_pause)
    val resetCd = stringResource(R.string.focus_stopwatch_reset)
    val totalSeconds = elapsedMs.coerceAtLeast(0L) / 1000L
    val formattedTime = remember(totalSeconds) { FocusStopwatchMath.formatElapsed(totalSeconds * 1000L) }
    val spokenTime = remember(totalSeconds) { FocusStopwatchMath.formatElapsedInWords(totalSeconds * 1000L) }
    val canReset = elapsedMs > 0L

    FlowRow(
        modifier = modifier
            .vayuSurface(
                shape = RoundedCornerShape(999.dp),
                immersiveDark = true,
                isFloatingOrControl = true,
            )
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.Center,
    ) {
        VayuColorText(
            text = formattedTime,
            color = { colors.primaryText },
            style = TextStyle(
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .padding(horizontal = 6.dp)
                .semantics { contentDescription = spokenTime },
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            StopwatchActionButton(
                icon = if (isRunning) VayuIcons.Pause else VayuIcons.Play,
                contentDescription = if (isRunning) pauseCd else startCd,
                enabled = true,
                highlighted = isRunning,
                onClick = onToggleRunning,
            )
            StopwatchActionButton(
                icon = VayuIcons.Restore,
                contentDescription = resetCd,
                enabled = canReset,
                highlighted = false,
                onClick = onReset,
            )
        }
    }
}

@Composable
private fun StopwatchActionButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = spacing.minTouchTarget, minHeight = spacing.minTouchTarget)
            .size(spacing.minTouchTarget)
            .pressScale(interactionSource = interactionSource, enabled = enabled)
            .clip(CircleShape)
            .drawBehind {
                if (highlighted) {
                    drawCircle(color = colors.selectedFill)
                }
            }
            .indication(interactionSource, LocalIndication.current)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        VayuTintedIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = {
                when {
                    !enabled -> colors.secondaryText.copy(alpha = 0.35f)
                    highlighted -> colors.accentText
                    else -> colors.primaryText
                }
            },
            modifier = Modifier.size(20.dp),
        )
    }
}
