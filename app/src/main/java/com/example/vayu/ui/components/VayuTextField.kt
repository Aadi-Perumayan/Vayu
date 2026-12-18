package com.example.vayu.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.resolveFlatSurfaceFill
import com.example.vayu.core.model.SurfaceStyle
import kotlin.math.max

/**
 * Shared translucent rounded text field matching the Tracks search pill style.
 */
@Composable
fun VayuTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    enabled: Boolean = true,
    isError: Boolean = false,
    errorMessage: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    contentDescriptionText: String? = label ?: placeholder.takeIf { it.isNotBlank() },
) {
    val colors = VayuThemeTokens.colors
    val surfaceStyle = LocalSurfaceStyle.current
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    val isMultiline = !singleLine || minLines > 1 || maxLines > 1
    val cornerRadius = if (isMultiline) 20.dp else 16.dp
    val fieldShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val focusRequester = remember { FocusRequester() }
    val tapInteractionSource = remember { MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }

    val inputStyle = remember(typography.body, colors.primaryText) {
        typography.body.copy(
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = colors.primaryText,
        )
    }
    val placeholderStyle = remember(typography.body) {
        typography.body.copy(
            fontSize = 15.sp,
            lineHeight = 22.sp,
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f),
    ) {
        if (!label.isNullOrBlank()) {
            VayuColorText(
                text = label,
                style = typography.supportingLabel,
                color = {
                    when {
                        isError -> colors.destructive
                        isFocused -> colors.accentText
                        else -> colors.secondaryText
                    }
                },
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = spacing.minTouchTarget)
                .clip(fieldShape)
                .drawWithCache {
                    val strokePx = max(1f, 1.dp.toPx())
                    val halfStroke = strokePx * 0.5f
                    val outerRadiusPx = cornerRadius.toPx()
                    val innerRadiusPx = (outerRadiusPx - halfStroke).coerceAtLeast(0f)
                    val borderCorner = CornerRadius(innerRadiusPx, innerRadiusPx)
                    val borderTopLeft = Offset(halfStroke, halfStroke)
                    val borderSize = Size(
                        width = (size.width - strokePx).coerceAtLeast(0f),
                        height = (size.height - strokePx).coerceAtLeast(0f),
                    )
                    val stroke = Stroke(width = strokePx)
                    onDrawBehind {
                        val fillColor = if (surfaceStyle == SurfaceStyle.FLAT) {
                            resolveFlatSurfaceFill(
                                colors = colors,
                                isFloatingOrControl = true,
                                immersiveDark = false,
                            )
                        } else if (colors.isLight) {
                            colors.primaryText.copy(alpha = 0.055f)
                        } else {
                            Color.White.copy(alpha = 0.08f)
                        }
                        drawRect(fillColor)
                        val borderColor = when {
                            isError -> colors.destructive
                            isFocused -> colors.accent
                            else -> colors.border
                        }
                        drawRoundRect(
                            color = borderColor,
                            topLeft = borderTopLeft,
                            size = borderSize,
                            cornerRadius = borderCorner,
                            style = stroke,
                        )
                    }
                }
                .clickable(
                    enabled = enabled,
                    interactionSource = tapInteractionSource,
                    indication = null,
                ) {
                    focusRequester.requestFocus()
                }
                .padding(horizontal = spacing.component, vertical = 12.dp),
            contentAlignment = if (isMultiline) Alignment.TopStart else Alignment.CenterStart,
        ) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                VayuColorText(
                    text = placeholder,
                    style = placeholderStyle,
                    color = { colors.secondaryText },
                    maxLines = if (isMultiline) 3 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                textStyle = inputStyle,
                cursorBrush = SolidColor(if (isError) colors.destructive else colors.accent),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { focusState -> isFocused = focusState.isFocused }
                    .semantics {
                        if (!contentDescriptionText.isNullOrBlank()) {
                            contentDescription = contentDescriptionText
                        }
                        if (isError && !errorMessage.isNullOrBlank()) {
                            error(errorMessage)
                        }
                    },
            )
        }

        if (isError && !errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            VayuColorText(
                text = errorMessage,
                style = typography.supportingLabel,
                color = { colors.destructive },
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}
