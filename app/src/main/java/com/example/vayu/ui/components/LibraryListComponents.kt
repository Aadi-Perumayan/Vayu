package com.example.vayu.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vayu.core.designsystem.GlassStyle
import com.example.vayu.core.designsystem.LocalVayuDockOverlayMetrics
import com.example.vayu.core.designsystem.SurfaceRole
import com.example.vayu.core.designsystem.VayuBackdropSource
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuGlassSpec
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuMeshBackground
import com.example.vayu.core.designsystem.VayuTheme
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.glass
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.vayuSurface
import com.example.vayu.core.designsystem.verticalEdgeFade
import com.example.vayu.core.model.AlbumSummary
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.TrackFilterState
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import com.example.vayu.playback.TrackArtworkRequest
import com.example.vayu.ui.adaptive.LocalVayuAdaptiveLayout
import com.example.vayu.ui.adaptive.computeAdaptiveGridColumns
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Shared responsive card grid for Albums and Artists tabs.
 */
@Composable
fun <T> LibraryCardGrid(
    items: List<T>,
    key: (T) -> Any,
    contentType: (T) -> Any?,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    gridState: LazyGridState = rememberLazyGridState(),
    extraEndPadding: Dp = 0.dp,
    topContentPadding: Dp? = null,
    topEdgeInsetPx: () -> Float = { 0f },
    isTabScreen: Boolean = true,
    itemContent: @Composable (item: T, coverMaxDimPx: Int) -> Unit,
) {
    val spacing = VayuThemeTokens.spacing
    val adaptive = LocalVayuAdaptiveLayout.current
    val dockOverlayMetrics = LocalVayuDockOverlayMetrics.current
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columnCount = if (adaptive.widthSizeClass == WindowWidthSizeClass.Compact) {
            2
        } else {
            computeAdaptiveGridColumns(
                availableWidthDp = (maxWidth - extraEndPadding).value.toInt(),
                horizontalPaddingDp = 40,
                minCellWidthDp = 156,
                minColumns = 2,
            )
        }
        val coverWidthDp = (
            (maxWidth - spacing.screenHorizontal * 2 - extraEndPadding - spacing.standard * (columnCount - 1)) /
                columnCount - spacing.compact * 2
            ).coerceAtLeast(64.dp)
        val coverMaxDimPx = remember(coverWidthDp, density) {
            with(density) {
                coverWidthDp.toPx().roundToInt()
                    .coerceIn(TrackArtworkRequest.THUMBNAIL_DIM_PX, TrackArtworkRequest.ALBUM_CARD_DIM_PX)
            }
        }
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columnCount),
            modifier = Modifier
                .fillMaxSize()
                .verticalEdgeFade(
                    gridState = gridState,
                    topEdgeInsetPx = topEdgeInsetPx,
                    bottomEdgeInsetPx = { dockOverlayMetrics.bottomLineInsetPx(isTabScreen = isTabScreen) },
                    enableTopFade = false,
                    enableBottomFade = false,
                ),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal + extraEndPadding,
                top = topContentPadding ?: spacing.standard,
                bottom = contentPadding.calculateBottomPadding() + spacing.component,
            ),
            horizontalArrangement = Arrangement.spacedBy(spacing.standard),
            verticalArrangement = Arrangement.spacedBy(spacing.standard),
        ) {
            items(
                items = items,
                key = key,
                contentType = contentType,
            ) { item ->
                itemContent(item, coverMaxDimPx)
            }
        }
    }
}

/**
 * Shared library grid card used by Albums and Artists tabs.
 */
@Composable
fun LibraryGridCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    artwork: @Composable (coverShape: Shape, modifier: Modifier) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val coverShape = com.example.vayu.core.designsystem.resolveCoverShape(
        VayuThemeTokens.coverShape,
        LibraryGridCardCoverShape,
    )
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val titleStyle = remember(typography.trackTitle) {
        typography.trackTitle.copy(
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val subtitleStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interactionSource)
            .clip(shapes.card)
            .vayuSurface(
                shape = shapes.card,
                isSelected = isSelected,
                selectedBorder = isSelected,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                if (isSelected) {
                    selected = true
                }
            }
            .padding(spacing.compact),
    ) {
        artwork(
            coverShape,
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
        )
        Spacer(modifier = Modifier.height(spacing.iconGap))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.iconGap),
        ) {
            VayuColorText(
                text = title,
                style = titleStyle,
                color = { if (isSelected) colors.accentText else colors.primaryText },
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            VayuColorText(
                text = subtitle,
                style = subtitleStyle,
                color = { colors.secondaryText },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val LIBRARY_GRID_CARD_CORNER_RADIUS = 24.dp
private val LibraryGridCardShape = RoundedCornerShape(LIBRARY_GRID_CARD_CORNER_RADIUS)
private val LibraryGridCardCoverShape = RoundedCornerShape(16.dp)

/**
 * Album pill row for Stage 7c-3 (UI_SPEC Section 9.3).
 * Uses flat draw-phase translucent tinting (`glassSurface`, plus `selectedFill` when selected)
 * with no per-row blur or shadow.
 */
@Composable
fun AlbumPillRow(
    album: AlbumSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val listDensity = VayuThemeTokens.listDensity
    val coverShape = com.example.vayu.core.designsystem.resolveCoverShape(
        VayuThemeTokens.coverShape,
        CircleShape,
    )

    val isLargeFontScale = LocalDensity.current.fontScale >= COMPONENT_LARGE_FONT_SCALE_THRESHOLD
    val titleMaxLines = if (isLargeFontScale) 2 else 1

    val titleStyle = remember(typography.trackTitle) {
        typography.trackTitle.copy(
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val artistStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.iconGap)
            .heightIn(min = listDensity.albumPillRowMinHeight)
            .pressScale(interactionSource)
            .clip(LargePillRowShape)
            .vayuSurface(
                shape = LargePillRowShape,
                isSelected = isSelected,
                selectedBorder = isSelected,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                if (isSelected) {
                    selected = true
                }
            }
            .padding(
                start = listDensity.albumPillVerticalPadding,
                end = spacing.screenHorizontal,
                top = listDensity.albumPillVerticalPadding,
                bottom = listDensity.albumPillVerticalPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArtworkBox(
            album = album,
            shape = coverShape,
            largePlaceholder = false,
            maxDimensionPx = TrackArtworkRequest.THUMBNAIL_DIM_PX,
            modifier = Modifier.size(listDensity.albumPillThumbnailSize),
        )

        Spacer(modifier = Modifier.width(spacing.standard))

        Column(modifier = Modifier.weight(1f)) {
            VayuColorText(
                text = album.title,
                style = titleStyle,
                color = { if (isSelected) colors.accentText else colors.primaryText },
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
            VayuColorText(
                text = album.artist,
                style = artistStyle,
                color = { colors.secondaryText },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Full-round search input pill for Stage 7c-2 (UI_SPEC Section 9.2).
 */
@Composable
fun VayuSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Find a song by title or artist",
    focusRequester: FocusRequester? = null,
    onSearchAction: (() -> Unit)? = null,
    contentDescription: String = placeholder,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isLargeFontScale = LocalDensity.current.fontScale >= COMPONENT_LARGE_FONT_SCALE_THRESHOLD

    val effectiveFocusRequester = focusRequester ?: remember { FocusRequester() }
    val pillTapInteractionSource = remember { MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }

    val inputStyle = typography.body.copy(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        color = colors.primaryText,
    )
    val placeholderStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    val dismissKeyboard: () -> Unit = {
        keyboardController?.hide()
        focusManager.clearFocus()
        onSearchAction?.invoke()
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = spacing.minTouchTarget)
            .clip(LargePillRowShape)
            .vayuSurface(
                shape = LargePillRowShape,
                isSelected = false,
                selectedBorder = isFocused,
                isFloatingOrControl = true,
            )
            .clickable(
                interactionSource = pillTapInteractionSource,
                indication = null,
            ) {
                effectiveFocusRequester.requestFocus()
            }
            .padding(
                start = spacing.component,
                end = if (query.isNotEmpty()) spacing.iconGap else spacing.component,
                top = 4.dp,
                bottom = 4.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VayuTintedIcon(
            imageVector = VayuIcons.Search,
            contentDescription = null,
            tint = { colors.secondaryText },
            modifier = Modifier.size(18.dp),
        )

        Spacer(modifier = Modifier.width(spacing.standard))

        val fieldModifier = Modifier
            .weight(1f)
            .onFocusChanged { focusState -> isFocused = focusState.isFocused }
            .focusRequester(effectiveFocusRequester)

        Box(
            modifier = fieldModifier,
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) {
                VayuColorText(
                    text = placeholder,
                    style = placeholderStyle,
                    color = { colors.secondaryText },
                    maxLines = if (isLargeFontScale) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = inputStyle,
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { dismissKeyboard() },
                    onDone = { dismissKeyboard() },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        this.contentDescription = contentDescription
                    },
            )
        }

        if (query.isNotEmpty()) {
            IconButton(
                onClick = onClear,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.Unspecified,
                    disabledContainerColor = Color.Transparent,
                    disabledContentColor = Color.Unspecified,
                ),
                modifier = Modifier.size(spacing.minTouchTarget),
            ) {
                VayuTintedIcon(
                    imageVector = VayuIcons.Close,
                    contentDescription = "Clear search",
                    tint = { colors.secondaryText },
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Play/Pause action pill for Stage 7c-2 library tool row (UI_SPEC Section 9.2).
 */
@Composable
fun LibraryPlayPausePill(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    playLabel: String = "Play",
    pauseLabel: String = "Pause",
) {
    LibraryActionPill(
        icon = if (isPlaying) VayuIcons.Pause else VayuIcons.Play,
        label = if (isPlaying) pauseLabel else playLabel,
        highlighted = true,
        enabled = enabled,
        onClick = onClick,
        modifier = modifier,
    )
}

/**
 * Secondary Shuffle action pill for Stage 7c-2 library tool row.
 */
@Composable
fun LibraryShufflePill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String = "Shuffle",
) {
    LibraryActionPill(
        icon = Icons.Rounded.Shuffle,
        label = label,
        highlighted = false,
        enabled = enabled,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
fun LibraryActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    enabled: Boolean = true,
    contentDescription: String? = null,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val labelStyle = remember(typography.trackTitle) {
        typography.trackTitle.copy(
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
        )
    }

    val backgroundModifier = Modifier.vayuSurface(
        shape = CircleShape,
        isSelected = highlighted,
        selectedBorder = false,
        isFloatingOrControl = true,
        showBorder = !highlighted,
    )

    Row(
        modifier = modifier
            .heightIn(min = spacing.minTouchTarget)
            .alpha(if (enabled) 1f else 0.45f)
            .pressScale(interactionSource, enabled = enabled)
            .clip(CircleShape)
            .then(backgroundModifier)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        VayuTintedIcon(
            imageVector = icon,
            contentDescription = null,
            tint = { if (highlighted) colors.accentText else colors.primaryText },
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(spacing.compact))
        VayuColorText(
            text = label,
            style = labelStyle,
            color = { if (highlighted) colors.accentText else colors.primaryText },
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Circular 48dp icon button for Sort / Filters in the library tool row (UI_SPEC Section 9.2).
 */
@Composable
fun LibraryCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    enabled: Boolean = true,
    useGlassPill: Boolean = false,
    glassBackdrop: VayuBackdropSource? = null,
    glassVeilAlphaProvider: (() -> Float)? = null,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Box(
        modifier = modifier
            .size(spacing.minTouchTarget)
            .alpha(if (enabled) 1f else 0.45f)
            .pressScale(interactionSource, enabled = enabled)
            .clip(CircleShape)
            .then(
                if (useGlassPill) {
                    Modifier.glass(
                        style = GlassStyle.Floating,
                        shape = CircleShape,
                        veilAlphaProvider = glassVeilAlphaProvider,
                        surfaceRole = SurfaceRole.PILL,
                        isSelected = isHighlighted,
                        borderColorOverride = if (isHighlighted) {
                            { colors.accent }
                        } else {
                            null
                        },
                        backdrop = glassBackdrop,
                        blurRadius = VayuGlassSpec.PILL_BLUR_RADIUS,
                    )
                } else {
                    Modifier.vayuSurface(
                        shape = CircleShape,
                        isSelected = isHighlighted,
                        selectedBorder = isHighlighted,
                        isFloatingOrControl = true,
                    )
                },
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                this.contentDescription = contentDescription
                if (isHighlighted) {
                    selected = true
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        VayuTintedIcon(
            imageVector = icon,
            contentDescription = null,
            tint = { if (isHighlighted) colors.accentText else colors.primaryText },
            modifier = Modifier.size(20.dp),
        )
    }
}

internal data class LibraryToolRowSingleLinePlan(
    val availableLeadingWidth: Int,
)

internal fun resolveLibraryToolRowSingleLinePlan(
    maxWidth: Int,
    leadingIntrinsicWidth: Int,
    trailingWidths: List<Int>,
    gapPx: Int,
): LibraryToolRowSingleLinePlan? {
    if (maxWidth == Constraints.Infinity) return null
    val itemCount = 1 + trailingWidths.size
    val totalGaps = gapPx * (itemCount - 1).coerceAtLeast(0)
    val trailingContentWidth = trailingWidths.sum()
    val totalIntrinsicWidth = leadingIntrinsicWidth + trailingContentWidth + totalGaps
    if (totalIntrinsicWidth > maxWidth) return null
    val availableLeadingWidth = (maxWidth - trailingContentWidth - totalGaps).coerceAtLeast(0)
    return LibraryToolRowSingleLinePlan(availableLeadingWidth = availableLeadingWidth)
}

/**
 * Convenience tool row pairing [LibraryShufflePill] and Sort / Filters [LibraryCircleIconButton]s.
 * Shuffle expands to fill the leading space alongside the trailing buttons on a single row, and
 * wraps cleanly onto multiple rows at large font scales.
 */
@Composable
fun LibraryToolRow(
    isFilterActive: Boolean,
    activeFilterCount: Int,
    onOpenSort: () -> Unit,
    onOpenFilters: () -> Unit,
    modifier: Modifier = Modifier,
    onShuffle: () -> Unit = {},
    shuffleEnabled: Boolean = true,
) {
    val spacing = VayuThemeTokens.spacing
    val filterDescription = if (isFilterActive && activeFilterCount > 0) {
        "Filter tracks ($activeFilterCount active)"
    } else {
        "Filter tracks"
    }
    val gapPx = with(LocalDensity.current) { spacing.compact.roundToPx() }

    Layout(
        modifier = modifier.fillMaxWidth(),
        content = {
            LibraryShufflePill(
                enabled = shuffleEnabled,
                onClick = onShuffle,
            )
            LibraryCircleIconButton(
                icon = VayuIcons.Sort,
                contentDescription = "Sort tracks",
                onClick = onOpenSort,
            )
            LibraryCircleIconButton(
                icon = VayuIcons.Filters,
                contentDescription = filterDescription,
                isHighlighted = isFilterActive,
                onClick = onOpenFilters,
            )
        },
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val trailingCount = 2
        val trailingStartIndex = (measurables.size - trailingCount).coerceAtLeast(0)
        val trailingPlaceables = measurables.subList(trailingStartIndex, measurables.size)
            .map { it.measure(childConstraints) }
        val leadingMeasurables = measurables.subList(0, trailingStartIndex)

        val maxWidth = constraints.maxWidth
        val singleLinePlan = if (leadingMeasurables.size == 1) {
            val leadingIntrinsicWidth = leadingMeasurables[0].maxIntrinsicWidth(constraints.maxHeight)
            resolveLibraryToolRowSingleLinePlan(
                maxWidth = maxWidth,
                leadingIntrinsicWidth = leadingIntrinsicWidth,
                trailingWidths = trailingPlaceables.map { it.width },
                gapPx = gapPx,
            )
        } else {
            null
        }

        if (singleLinePlan != null) {
            val expandedShuffle = leadingMeasurables[0].measure(
                childConstraints.copy(
                    minWidth = singleLinePlan.availableLeadingWidth,
                    maxWidth = singleLinePlan.availableLeadingWidth,
                ),
            )
            val placeables = listOf(expandedShuffle) + trailingPlaceables
            val rowHeight = placeables.maxOfOrNull { it.height } ?: 0
            layout(maxWidth, rowHeight) {
                expandedShuffle.placeRelative(0, (rowHeight - expandedShuffle.height) / 2)
                var endX = maxWidth
                for (i in trailingPlaceables.lastIndex downTo 0) {
                    val p = trailingPlaceables[i]
                    endX -= p.width
                    p.placeRelative(endX, (rowHeight - p.height) / 2)
                    endX -= gapPx
                }
            }
        } else {
            val allPlaceables = leadingMeasurables.map { it.measure(childConstraints) } + trailingPlaceables
            val rows = mutableListOf<MutableList<Placeable>>()
            var currentRow = mutableListOf<Placeable>()
            var currentWidth = 0
            for (p in allPlaceables) {
                val needed = if (currentRow.isEmpty()) p.width else currentWidth + gapPx + p.width
                if (currentRow.isNotEmpty() && maxWidth != Constraints.Infinity && needed > maxWidth) {
                    rows.add(currentRow)
                    currentRow = mutableListOf(p)
                    currentWidth = p.width
                } else {
                    currentRow.add(p)
                    currentWidth = needed
                }
            }
            if (currentRow.isNotEmpty()) {
                rows.add(currentRow)
            }
            val rowHeights = rows.map { row -> row.maxOf { it.height } }
            val totalHeight = rowHeights.sum() + gapPx * (rows.size - 1).coerceAtLeast(0)
            val layoutWidth = if (maxWidth != Constraints.Infinity) {
                maxWidth
            } else {
                rows.maxOfOrNull { row ->
                    row.sumOf { it.width } + gapPx * (row.size - 1).coerceAtLeast(0)
                } ?: 0
            }
            layout(layoutWidth, totalHeight) {
                var y = 0
                rows.forEachIndexed { rowIndex, row ->
                    val rowHeight = rowHeights[rowIndex]
                    var x = 0
                    for (p in row) {
                        p.placeRelative(x, y + (rowHeight - p.height) / 2)
                        x += p.width + gapPx
                    }
                    y += rowHeight + gapPx
                }
            }
        }
    }
}

/**
 * Formats [TrackFilterState] into a concise summary like `"Lossless · Favorites"` for
 * [ActiveFiltersBannerPill].
 */
fun formatActiveFiltersSummary(filterState: TrackFilterState): String {
    if (!filterState.isActive) return ""
    val parts = buildList {
        if (filterState.losslessOnly) add("Lossless")
        if (filterState.favoritesOnly) add("Favorites")
        filterState.formats.sortedBy { it.ordinal }.forEach { fmt ->
            add(if (fmt == AudioFormat.M4A) "M4A / AAC" else fmt.label)
        }
        filterState.genres.sorted().forEach { add(it) }
        filterState.folders.sorted().forEach { folder ->
            add(folder.substringAfterLast('/').ifBlank { "Device root" })
        }
    }
    return parts.joinToString(" · ")
}

/**
 * Active-filters banner pill for Stage 7c-2 (UI_SPEC Section 9.2), e.g. `"Lossless · Favorites" [Clear]`.
 */
@Composable
fun ActiveFiltersBannerPill(
    summary: String,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    if (summary.isBlank()) return

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    val isLargeFontScale = LocalDensity.current.fontScale >= COMPONENT_LARGE_FONT_SCALE_THRESHOLD
    val summaryStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val clearStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
        )
    }

    val bannerInteractionSource = remember { MutableInteractionSource() }
    val clearInteractionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val containerClickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = bannerInteractionSource,
            indication = indication,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = spacing.minTouchTarget)
            .clip(LargePillRowShape)
            .drawWithCache {
                val strokePx = max(1f, 1.dp.toPx())
                val halfStroke = strokePx * 0.5f
                val outerRadiusPx = LARGE_PILL_CORNER_RADIUS.toPx()
                val innerRadiusPx = (outerRadiusPx - halfStroke).coerceAtLeast(0f)
                val borderCorner = CornerRadius(innerRadiusPx, innerRadiusPx)
                val borderTopLeft = Offset(halfStroke, halfStroke)
                val borderSize = Size(
                    width = (size.width - strokePx).coerceAtLeast(0f),
                    height = (size.height - strokePx).coerceAtLeast(0f),
                )
                val stroke = Stroke(width = strokePx)
                onDrawBehind {
                    drawRect(colors.glassSurface)
                    drawRoundRect(
                        color = colors.border,
                        topLeft = borderTopLeft,
                        size = borderSize,
                        cornerRadius = borderCorner,
                        style = stroke,
                    )
                }
            }
            .then(containerClickModifier)
            .padding(start = spacing.component, end = spacing.iconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VayuTintedIcon(
            imageVector = VayuIcons.Filters,
            contentDescription = null,
            tint = { colors.accentText },
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(spacing.compact))
        VayuColorText(
            text = summary,
            style = summaryStyle,
            color = { colors.primaryText },
            maxLines = if (isLargeFontScale) 2 else 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = spacing.compact),
        )
        Box(
            modifier = Modifier
                .heightIn(min = spacing.minTouchTarget)
                .pressScale(clearInteractionSource)
                .clip(CircleShape)
                .clickable(
                    interactionSource = clearInteractionSource,
                    indication = indication,
                    role = Role.Button,
                    onClick = onClear,
                )
                .padding(horizontal = spacing.standard),
            contentAlignment = Alignment.Center,
        ) {
            VayuColorText(
                text = "Clear",
                style = clearStyle,
                color = { colors.accentText },
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * Shared scanning skeleton state for library tabs (Tracks, Albums, Folders) per UI_SPEC Section 9.15.
 */
@Composable
fun LibraryLoadingSkeletonContent(
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.component,
            ),
        verticalArrangement = Arrangement.spacedBy(spacing.standard),
    ) {
        VayuColorText(
            text = "Scanning library…",
            style = typography.body,
            color = { colors.secondaryText },
        )
        repeat(4) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(CircleShape)
                    .drawBehind {
                        drawRect(colors.selectedFill)
                    },
            )
        }
    }
}

/**
 * Shared empty library state for library tabs (Tracks, Albums, Folders) per UI_SPEC Section 9.15.
 */
@Composable
fun LibraryEmptyContent(
    onScanClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.largeSection,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VayuTintedIcon(
            imageVector = VayuIcons.Tracks,
            contentDescription = null,
            tint = { colors.secondaryText },
            modifier = Modifier.size(40.dp),
        )
        Spacer(modifier = Modifier.height(spacing.component))
        VayuColorText(
            text = "Nothing here yet",
            style = typography.sectionHeading,
            color = { colors.primaryText },
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(spacing.compact))
        VayuColorText(
            text = "Music added to your device will appear here.",
            style = typography.body,
            color = { colors.secondaryText },
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(spacing.section))
        Box(
            modifier = Modifier
                .heightIn(min = spacing.minTouchTarget)
                .pressScale(interactionSource)
                .clip(CircleShape)
                .drawBehind {
                    drawRect(colors.glassSurface)
                    drawRect(colors.selectedFill)
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = indication,
                    role = Role.Button,
                    onClick = onScanClick,
                )
                .padding(horizontal = spacing.section, vertical = spacing.standard),
            contentAlignment = Alignment.Center,
        ) {
            VayuColorText(
                text = "Scan library",
                style = typography.trackTitle,
                fontWeight = FontWeight.Bold,
                color = { colors.accentText },
            )
        }
    }
}

/**
 * Shared empty search/filter results state for library screens per UI_SPEC Section 9.2.
 */
@Composable
fun LibraryNoMatchingContent(
    modifier: Modifier = Modifier,
    title: String = "No matching tracks",
    subtitle: String = "Try another search or clear your filters.",
    icon: ImageVector = VayuIcons.Tracks,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.largeSection,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VayuTintedIcon(
            imageVector = icon,
            contentDescription = null,
            tint = { colors.secondaryText },
            modifier = Modifier.size(40.dp),
        )
        Spacer(modifier = Modifier.height(spacing.component))
        VayuColorText(
            text = title,
            style = typography.sectionHeading,
            color = { colors.primaryText },
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(spacing.compact))
        VayuColorText(
            text = subtitle,
            style = typography.body,
            color = { colors.secondaryText },
            textAlign = TextAlign.Center,
        )
    }
}

private val ALBUM_PILL_ROW_MIN_HEIGHT = 64.dp
private val ALBUM_PILL_THUMBNAIL_SIZE = 52.dp
private val LARGE_PILL_CORNER_RADIUS = 32.dp
private val LargePillRowShape = RoundedCornerShape(LARGE_PILL_CORNER_RADIUS)
private const val COMPONENT_LARGE_FONT_SCALE_THRESHOLD = 1.5f

// --- Previews ---

private fun previewAlbumTrack(id: Long = 1L): Track = Track(
    mediaStoreId = id,
    contentUri = "content://media/external/audio/media/$id",
    title = "Sample Track",
    artist = "Claude Debussy",
    artistId = id,
    album = "Suite bergamasque",
    albumId = 0L,
    albumArtist = null,
    genre = "Classical",
    trackNumber = 1,
    year = 2021,
    durationMs = 240_000L,
    sizeBytes = 24_000_000L,
    mimeType = "audio/flac",
    format = AudioFormat.FLAC,
    displayName = "sample.flac",
    relativePath = "Music/Classical/",
    dateAddedSec = 1_700_000_000L,
    dateModifiedSec = 1_700_000_000L,
    isTagFallbackChecked = true,
)

private fun previewAlbumsSample(): List<AlbumSummary> = listOf(
    AlbumSummary(
        albumKey = "a1",
        albumId = 0L,
        title = "Complete Nocturnes",
        artist = "Frederic Chopin",
        year = 2020,
        trackCount = 21,
        totalDurationMs = 5_400_000L,
        representativeTrack = previewAlbumTrack(1L),
    ),
    AlbumSummary(
        albumKey = "a2",
        albumId = 0L,
        title = "The Köln Concert (Remastered 24-bit Master Edition)",
        artist = "Keith Jarrett & Solo Piano Recordings",
        year = 1975,
        trackCount = 4,
        totalDurationMs = 3_960_000L,
        representativeTrack = previewAlbumTrack(2L),
    ),
)

private fun componentsPreviewPalette(appearance: CoverAppearance): CoverPalette {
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

@Composable
private fun LibraryListComponentsPreviewHost(
    themeMode: ThemeMode,
    dynamicArtworkEnabled: Boolean,
    useMeshBackdrop: Boolean,
    isFilterActive: Boolean = true,
    searchQuery: String = "",
) {
    val appearance = if (themeMode == ThemeMode.DARK) CoverAppearance.DARK else CoverAppearance.LIGHT
    val palette = if (dynamicArtworkEnabled) componentsPreviewPalette(appearance) else null
    val albums = remember { previewAlbumsSample() }

    VayuTheme(
        themeMode = themeMode,
        dynamicPalette = palette,
        dynamicArtworkEnabled = dynamicArtworkEnabled,
    ) {
        val colors = VayuThemeTokens.colors
        val spacing = VayuThemeTokens.spacing
        Box(modifier = Modifier.fillMaxWidth()) {
            if (useMeshBackdrop && palette != null) {
                VayuMeshBackground(
                    isDynamicMeshActive = true,
                    isDarkAppearance = themeMode == ThemeMode.DARK,
                    dynamicArtworkEnabled = true,
                    isBedsideVisible = false,
                    modifier = Modifier.matchParentSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(colors.background),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LibraryToolRow(
                    isFilterActive = isFilterActive,
                    activeFilterCount = if (isFilterActive) 2 else 0,
                    onShuffle = {},
                    onOpenSort = {},
                    onOpenFilters = {},
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                )
                VayuSearchPill(
                    query = searchQuery,
                    onQueryChange = {},
                    onClear = {},
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                )
                if (isFilterActive) {
                    ActiveFiltersBannerPill(
                        summary = "Lossless · Favorites",
                        onClear = {},
                        onClick = {},
                        modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                    )
                }
                AlbumPillRow(
                    album = albums[0],
                    isSelected = false,
                    onClick = {},
                )
                AlbumPillRow(
                    album = albums[1],
                    isSelected = true,
                    onClick = {},
                )
            }
        }
    }
}

@Preview(name = "7c-1 Components - Default Light", showBackground = true, widthDp = 412)
@Composable
private fun LibraryListComponentsDefaultLightPreview() {
    LibraryListComponentsPreviewHost(
        themeMode = ThemeMode.LIGHT,
        dynamicArtworkEnabled = false,
        useMeshBackdrop = false,
        isFilterActive = true,
        searchQuery = "",
    )
}

@Preview(name = "7c-1 Components - Default Dark", showBackground = true, widthDp = 412)
@Composable
private fun LibraryListComponentsDefaultDarkPreview() {
    LibraryListComponentsPreviewHost(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = false,
        useMeshBackdrop = false,
        isFilterActive = false,
        searchQuery = "Debussy",
    )
}

@Preview(name = "7c-1 Components - Dynamic Light Mesh", showBackground = true, widthDp = 412)
@Composable
private fun LibraryListComponentsDynamicLightMeshPreview() {
    LibraryListComponentsPreviewHost(
        themeMode = ThemeMode.LIGHT,
        dynamicArtworkEnabled = true,
        useMeshBackdrop = true,
        isFilterActive = true,
        searchQuery = "Chopin",
    )
}

@Preview(name = "7c-1 Components - Dynamic Dark Mesh", showBackground = true, widthDp = 412)
@Composable
private fun LibraryListComponentsDynamicDarkMeshPreview() {
    LibraryListComponentsPreviewHost(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = true,
        useMeshBackdrop = true,
        isFilterActive = true,
        searchQuery = "",
    )
}

@Preview(name = "7c-1 Components - 200% Font Scale", showBackground = true, widthDp = 412, fontScale = 2.0f)
@Composable
private fun LibraryListComponentsLargeFontPreview() {
    LibraryListComponentsPreviewHost(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = true,
        useMeshBackdrop = true,
        isFilterActive = true,
        searchQuery = "Lossless Piano",
    )
}
