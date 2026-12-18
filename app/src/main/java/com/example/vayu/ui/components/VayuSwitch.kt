package com.example.vayu.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuGlassContrast
import com.example.vayu.core.designsystem.VayuThemeTokens

internal object VayuSwitchSpec {
    val TRACK_WIDTH = 48.dp
    val TRACK_HEIGHT = 28.dp
    val KNOB_SIZE = 22.dp
    val KNOB_INSET = 3.dp
    const val OFF_TRACK_ALPHA = 0.16f
    const val OFF_KNOB_ALPHA = 0.60f
    const val DISABLED_ALPHA = 0.38f
    val ON_KNOB_COLOR = Color(0xFF29201B)
}

internal data class VayuSwitchVisualState(
    val knobFraction: Float,
    val trackColor: Color,
    val knobColor: Color,
)

/**
 * Pure state-to-position and color mapping for [VayuSwitch].
 */
internal fun resolveVayuSwitchVisualState(
    checked: Boolean,
    accentColor: Color,
    onSurfaceColor: Color,
    onAccentColor: Color = VayuSwitchSpec.ON_KNOB_COLOR,
): VayuSwitchVisualState = if (checked) {
    val preferredContrast = VayuGlassContrast.contrastRatio(onAccentColor, accentColor)
    val knobColor = if (preferredContrast >= 3.0f) {
        onAccentColor
    } else {
        val whiteContrast = VayuGlassContrast.contrastRatio(Color.White, accentColor)
        val darkContrast = VayuGlassContrast.contrastRatio(Color(0xFF111111), accentColor)
        when {
            whiteContrast >= darkContrast && whiteContrast >= preferredContrast -> Color.White
            darkContrast >= preferredContrast -> Color(0xFF111111)
            else -> onAccentColor
        }
    }
    VayuSwitchVisualState(
        knobFraction = 1f,
        trackColor = accentColor,
        knobColor = knobColor,
    )
} else {
    VayuSwitchVisualState(
        knobFraction = 0f,
        trackColor = onSurfaceColor.copy(alpha = VayuSwitchSpec.OFF_TRACK_ALPHA),
        knobColor = onSurfaceColor.copy(alpha = VayuSwitchSpec.OFF_KNOB_ALPHA),
    )
}

/**
 * Shared custom switch: 48x28dp pill with 22dp knob (3dp inset), spring-animated movement and
 * color via [VayuMotion], draw-phase knob offset reading, 48dp touch target, and Switch semantics.
 */
@Composable
fun VayuSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion

    val stateLabel = stringResource(
        if (checked) R.string.switch_state_on else R.string.switch_state_off,
    )

    val progressState = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = motion.quickPressSpring(),
        label = "vayuSwitchProgress",
    )

    val toggleModifier = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            interactionSource = interactionSource,
            indication = null,
            onValueChange = onCheckedChange,
        )
    } else {
        Modifier
    }

    val offState = resolveVayuSwitchVisualState(
        checked = false,
        accentColor = colors.accent,
        onSurfaceColor = colors.primaryText,
    )
    val onState = resolveVayuSwitchVisualState(
        checked = true,
        accentColor = colors.accent,
        onSurfaceColor = colors.primaryText,
        onAccentColor = colors.onAccent,
    )

    Box(
        modifier = modifier
            .sizeIn(minWidth = spacing.minTouchTarget, minHeight = spacing.minTouchTarget)
            .alpha(if (enabled) 1f else VayuSwitchSpec.DISABLED_ALPHA)
            .then(toggleModifier)
            .semantics {
                role = Role.Switch
                stateDescription = stateLabel
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier.size(
                width = VayuSwitchSpec.TRACK_WIDTH,
                height = VayuSwitchSpec.TRACK_HEIGHT,
            ),
        ) {
            val t = progressState.value.coerceIn(0f, 1f)
            val trackColor = lerp(offState.trackColor, onState.trackColor, t)
            val knobColor = lerp(offState.knobColor, onState.knobColor, t)

            val cornerRadius = size.height * 0.5f
            drawRoundRect(
                color = trackColor,
                cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            )

            val insetPx = VayuSwitchSpec.KNOB_INSET.toPx()
            val knobDiameterPx = VayuSwitchSpec.KNOB_SIZE.toPx()
            val knobRadiusPx = knobDiameterPx * 0.5f
            val travelPx = (size.width - insetPx * 2f - knobDiameterPx).coerceAtLeast(0f)
            val centerX = insetPx + knobRadiusPx + t * travelPx
            val centerY = size.height * 0.5f

            drawCircle(
                color = knobColor,
                radius = knobRadiusPx,
                center = Offset(centerX, centerY),
            )
        }
    }
}
