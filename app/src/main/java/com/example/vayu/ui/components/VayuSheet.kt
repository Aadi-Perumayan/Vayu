package com.example.vayu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.vayu.R
import com.example.vayu.core.designsystem.GlassStyle
import com.example.vayu.core.designsystem.GlassSurface
import com.example.vayu.core.designsystem.LocalDarkSurfaceContext
import com.example.vayu.core.designsystem.LocalVayuColors
import com.example.vayu.core.designsystem.VayuGlassSpec
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.resolveSurfaceContextColors
import com.example.vayu.core.designsystem.toMaterialColorScheme
import kotlinx.coroutines.launch

internal val VayuSheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
private val VayuSheetMaxWidth = 640.dp
private const val VAYU_SHEET_MAX_HEIGHT_FRACTION = 0.87f

/**
 * Shared modal bottom sheet wrapper: 32dp top corners, 36x4dp muted drag handle with TalkBack
 * dismiss action, #100B08A0 scrim, max height 87% of screen, max width 640dp centered on wide
 * screens, 7b translucent glass veil (no blur) + 1dp top border, safe-area bottom padding
 * (navigation bar inset + 16dp), and dark player context propagation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VayuSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    paneTitle: String? = null,
    scrollable: Boolean = true,
    dismissOnBackPress: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val appColors = VayuThemeTokens.colors
    val darkContext = LocalDarkSurfaceContext.current
    val resolvedColors = resolveSurfaceContextColors(
        appColors = appColors,
        darkSurfaceContext = darkContext,
    )
    val shapes = VayuThemeTokens.shapes
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val maxSheetHeight = remember(screenHeightDp) {
        (screenHeightDp * VAYU_SHEET_MAX_HEIGHT_FRACTION).dp
    }
    val underlyingIsLight = appColors.isLight && !darkContext.isDarkContext
    val dismissActionLabel = stringResource(R.string.sheet_drag_handle_dismiss)
    val scope = rememberCoroutineScope()

    val dismissWithState: () -> Unit = {
        scope.launch {
            sheetState.hide()
        }.invokeOnCompletion {
            if (!sheetState.isVisible) {
                onDismissRequest()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        sheetMaxWidth = VayuSheetMaxWidth,
        shape = VayuSheetShape,
        containerColor = Color.Transparent,
        contentColor = resolvedColors.primaryText,
        tonalElevation = 0.dp,
        scrimColor = VayuGlassSpec.OverlayScrimColor,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        properties = ModalBottomSheetProperties(
            isAppearanceLightStatusBars = underlyingIsLight,
            isAppearanceLightNavigationBars = underlyingIsLight,
            shouldDismissOnBackPress = dismissOnBackPress,
            shouldDismissOnClickOutside = true,
        ),
        modifier = modifier,
    ) {
        val resolvedScheme = remember(resolvedColors) { resolvedColors.toMaterialColorScheme() }

        CompositionLocalProvider(LocalVayuColors provides resolvedColors) {
            MaterialTheme(colorScheme = resolvedScheme) {
                GlassSurface(
                    style = GlassStyle.Sheet,
                    shape = VayuSheetShape,
                    immersiveDark = !resolvedColors.isLight,
                    veilAlphaOverride = VayuGlassSpec.SHEET_DIALOG_VEIL_ALPHA,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxSheetHeight)
                        .semantics {
                            if (!paneTitle.isNullOrBlank()) {
                                this.paneTitle = paneTitle
                            }
                        },
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val handleInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = handleInteraction,
                                    indication = null,
                                    onClick = dismissWithState,
                                )
                                .semantics(mergeDescendants = true) {
                                    contentDescription = dismissActionLabel
                                    role = Role.Button
                                    onClick(label = dismissActionLabel) {
                                        dismissWithState()
                                        true
                                    }
                                }
                                .padding(top = 12.dp, bottom = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(shapes.pill)
                                    .background(resolvedColors.primaryText.copy(alpha = 0.28f)),
                            )
                        }

                        val bodyModifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (scrollable) {
                                    Modifier.verticalScroll(rememberScrollState())
                                } else {
                                    Modifier
                                },
                            )
                            .navigationBarsPadding()
                            .padding(bottom = 16.dp)

                        Column(
                            modifier = bodyModifier,
                            content = content,
                        )
                    }
                }
            }
        }
    }
}
