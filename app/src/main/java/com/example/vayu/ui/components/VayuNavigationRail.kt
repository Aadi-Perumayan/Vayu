package com.example.vayu.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.ui.navigation.VayuDestination

@Composable
fun VayuNavigationRail(
    currentDestination: VayuDestination,
    onSelectDestination: (VayuDestination) -> Unit,
    modifier: Modifier = Modifier,
    visibleDestinations: List<VayuDestination> = VayuDestination.entries,
) {
    val colors = VayuThemeTokens.colors
    val shapes = VayuThemeTokens.shapes
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .drawBehind { drawRect(colors.primarySurface) },
        color = Color.Transparent,
        tonalElevation = 0.dp,
    ) {
        Row(modifier = Modifier.fillMaxHeight()) {
            Column(
                modifier = Modifier
                    .width(84.dp)
                    .fillMaxHeight()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Vertical + WindowInsetsSides.Start,
                        ),
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.compact, vertical = spacing.standard),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            ) {
                visibleDestinations.forEach { destination ->
                    val isSelected = destination == currentDestination
                    val selectionFraction by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0f,
                        animationSpec = motion.gentleSpring(),
                        label = "railSelectionFraction",
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .clip(shapes.pill)
                            .drawBehind {
                                if (selectionFraction > 0f) {
                                    drawRect(colors.accentContainer.copy(alpha = colors.accentContainer.alpha * selectionFraction))
                                }
                            }
                            .semantics { selected = isSelected }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelectDestination(destination) },
                            )
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        VayuTintedIcon(
                            imageVector = destination.icon,
                            contentDescription = destination.contentDescription,
                            tint = { lerp(colors.secondaryText, colors.onAccentContainer, selectionFraction) },
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        VayuColorText(
                            text = destination.label,
                            style = VayuThemeTokens.typography.supportingLabel,
                            color = { lerp(colors.secondaryText, colors.onAccentContainer, selectionFraction) },
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            VerticalDivider(color = colors.divider)
        }
    }
}
