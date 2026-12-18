package com.example.vayu.ui.components

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
import kotlin.math.max

/**
 * Fixed Settings section order. Empty sections are skipped by [buildVisibleSettingsSections].
 */
enum class SettingsSectionId {
    APPEARANCE,
    LIBRARY,
    PLAYBACK,
    LYRICS,
    OTHER,
    LISTENING_HISTORY,
    DANGER_ZONE,
    ABOUT,
}

data class SettingsSubGroupSpec<T>(
    val id: String,
    val title: String,
    val keywords: List<String> = emptyList(),
    val items: List<T>,
)

data class SettingsSectionSpec<T>(
    val id: SettingsSectionId,
    val items: List<T> = emptyList(),
    val subGroups: List<SettingsSubGroupSpec<T>> = emptyList(),
) {
    val allItems: List<T>
        get() = if (subGroups.isEmpty()) items else subGroups.flatMap { it.items } + items
}

interface SettingsSearchable {
    val title: String
    val subtitle: String?
    val keywords: List<String>
}

internal fun matchesSettingsQuery(
    entry: SettingsSearchable,
    query: String,
): Boolean {
    val needle = query.trim()
    if (needle.isEmpty()) return true
    if (entry.title.contains(needle, ignoreCase = true)) return true
    if (entry.subtitle?.contains(needle, ignoreCase = true) == true) return true
    return entry.keywords.any { it.contains(needle, ignoreCase = true) }
}

internal fun matchesSubGroupQuery(
    subGroup: SettingsSubGroupSpec<*>,
    query: String,
): Boolean {
    val needle = query.trim()
    if (needle.isEmpty()) return true
    if (subGroup.title.contains(needle, ignoreCase = true)) return true
    return subGroup.keywords.any { it.contains(needle, ignoreCase = true) }
}

/**
 * Filters sections and nested sub-groups by [query] across row title, subtitle, keywords,
 * and sub-group title/keywords while preserving the fixed [SettingsSectionId] order and
 * hiding empty sections or sub-groups.
 */
internal fun <T : SettingsSearchable> filterSettingsSections(
    sections: List<SettingsSectionSpec<T>>,
    query: String,
): List<SettingsSectionSpec<T>> {
    val visible = buildVisibleSettingsSections(sections)
    if (query.isBlank()) return visible
    return visible.mapNotNull { section ->
        val matchedFlatItems = section.items.filter { matchesSettingsQuery(it, query) }
        val matchedSubGroups = section.subGroups.mapNotNull { subGroup ->
            if (matchesSubGroupQuery(subGroup, query)) {
                subGroup.takeIf { it.items.isNotEmpty() }
            } else {
                val matchedItems = subGroup.items.filter { matchesSettingsQuery(it, query) }
                if (matchedItems.isEmpty()) null else subGroup.copy(items = matchedItems)
            }
        }
        if (matchedFlatItems.isEmpty() && matchedSubGroups.isEmpty()) {
            null
        } else {
            section.copy(items = matchedFlatItems, subGroups = matchedSubGroups)
        }
    }
}

/**
 * Resolves which sections should render open. While [query] is non-blank, all matching
 * sections render open without mutating [userExpanded].
 */
internal fun resolveEffectiveExpandedSections(
    userExpanded: Set<SettingsSectionId>,
    visibleSections: List<SettingsSectionSpec<*>>,
    query: String,
): Set<SettingsSectionId> = if (query.isNotBlank()) {
    visibleSections.mapTo(mutableSetOf()) { it.id }
} else {
    userExpanded
}

/**
 * Resolves which sub-groups should render open. While [query] is non-blank, all matching
 * sub-groups render open without mutating [userExpandedSubGroups].
 */
internal fun resolveEffectiveExpandedSubGroups(
    userExpandedSubGroups: Set<String>,
    visibleSections: List<SettingsSectionSpec<*>>,
    query: String,
): Set<String> = if (query.isNotBlank()) {
    visibleSections.flatMapTo(mutableSetOf()) { section ->
        section.subGroups.map { it.id }
    }
} else {
    userExpandedSubGroups
}

/**
 * Opens both the parent [sectionId] and optional [subGroupId] when selecting a search result.
 */
internal fun expandPathForSearchResult(
    userExpandedSections: Set<SettingsSectionId>,
    userExpandedSubGroups: Set<String>,
    sectionId: SettingsSectionId,
    subGroupId: String?,
): Pair<Set<SettingsSectionId>, Set<String>> {
    val nextSections = userExpandedSections + sectionId
    val nextSubGroups = if (subGroupId != null) {
        userExpandedSubGroups + subGroupId
    } else {
        userExpandedSubGroups
    }
    return nextSections to nextSubGroups
}

/**
 * Filters out empty sections and empty sub-groups, returning visible sections in the fixed
 * [SettingsSectionId] order.
 */
internal fun <T> buildVisibleSettingsSections(
    sections: List<SettingsSectionSpec<T>>,
): List<SettingsSectionSpec<T>> {
    val byId = sections.associateBy { it.id }
    return SettingsSectionId.entries.mapNotNull { id ->
        val spec = byId[id] ?: return@mapNotNull null
        val nonEmptySubGroups = spec.subGroups.filter { it.items.isNotEmpty() }
        val cleaned = spec.copy(subGroups = nonEmptySubGroups)
        if (cleaned.allItems.isNotEmpty()) cleaned else null
    }
}

@Immutable
internal data class PaletteTweakAvailability(
    val enabled: Boolean,
    val disabledDescription: String?,
)

/**
 * Palette-tweak rows (soft-floor retry, amber hue rotation) stay visible under the artwork
 * selector and are disabled with "Available with Dynamic artwork" when Default artwork is selected.
 */
internal fun resolvePaletteTweakAvailability(
    dynamicArtworkEnabled: Boolean,
    disabledDescription: String = "Available with Dynamic artwork",
): PaletteTweakAvailability = if (dynamicArtworkEnabled) {
    PaletteTweakAvailability(enabled = true, disabledDescription = null)
} else {
    PaletteTweakAvailability(enabled = false, disabledDescription = disabledDescription)
}

/**
 * Normalizes a git remote URL (SSH or HTTPS, with or without `.git` and userinfo) into a clean
 * HTTPS repository URL suitable for an `ACTION_VIEW` browser intent, or `null` when empty/invalid.
 */
internal fun normalizeGitHubRemoteUrl(rawRemoteUrl: String?): String? {
    val trimmed = rawRemoteUrl?.trim().orEmpty()
    if (trimmed.isEmpty()) return null

    val sshMatch = Regex("""^(?:ssh://)?[^@\s/]+@([^:/\s]+)[:/](.+)$""").matchEntire(trimmed)
    val rawHttps = if (sshMatch != null) {
        val host = sshMatch.groupValues[1]
        val path = sshMatch.groupValues[2].trimStart('/')
        "https://$host/$path"
    } else {
        val schemeSplit = trimmed.split("://", limit = 2)
        if (schemeSplit.size != 2) return null
        val scheme = schemeSplit[0].lowercase()
        if (scheme != "https" && scheme != "http") return null
        val authorityAndPath = schemeSplit[1]
        val slashIndex = authorityAndPath.indexOf('/')
        val rawAuthority = if (slashIndex >= 0) authorityAndPath.substring(0, slashIndex) else authorityAndPath
        val rawPath = if (slashIndex >= 0) authorityAndPath.substring(slashIndex) else ""
        val hostOnly = rawAuthority.substringAfterLast('@')
        if (hostOnly.isBlank()) return null
        "https://$hostOnly$rawPath"
    }

    val withoutTrailingSlash = rawHttps.trimEnd('/')
    val withoutGitSuffix = if (withoutTrailingSlash.endsWith(".git", ignoreCase = true)) {
        withoutTrailingSlash.dropLast(4)
    } else {
        withoutTrailingSlash
    }
    return withoutGitSuffix.trimEnd('/').takeIf { it.length > "https://".length }
}

internal fun formatAppVersionDisplay(versionName: String?): String {
    val cleaned = versionName?.trim().orEmpty()
    return if (cleaned.isEmpty()) {
        "Version unavailable"
    } else {
        "Version $cleaned"
    }
}

internal fun resolveRuntimeVersionName(context: Context): String? = runCatching {
    context.packageManager.getPackageInfo(
        context.packageName,
        PackageManager.PackageInfoFlags.of(0),
    ).versionName
}.getOrNull()

@Composable
fun SettingsSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    contentPadding: PaddingValues = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp),
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val headerStyle = remember(typography.supportingLabel) {
        TextStyle(
            fontFamily = typography.supportingLabel.fontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val subtitleStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
    ) {
        VayuColorText(
            text = title,
            style = headerStyle,
            color = { colors.accentText },
            modifier = Modifier.semantics { heading() },
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            VayuColorText(
                text = subtitle,
                style = subtitleStyle,
                color = { colors.secondaryText },
            )
        }
    }
}

/**
 * Grouped Settings card: 16dp horizontal margin, 24dp radius, flat translucent theme surface +
 * 1dp subtle border (matching the 7c-3 Albums cards), no blur, no glow, no shadow.
 */
@Composable
fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val shapes = VayuThemeTokens.shapes

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shapes.card)
            .drawWithCache {
                val strokePx = max(1f, 1.dp.toPx())
                val halfStroke = strokePx * 0.5f
                val outerRadiusPx = shapes.cardRadiusDp.toPx()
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
            },
        content = content,
    )
}

@Composable
fun SettingsRowDivider(
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    HorizontalDivider(
        color = colors.border,
        thickness = 1.dp,
        modifier = modifier.padding(start = 56.dp, end = 16.dp),
    )
}

sealed interface SettingsRowTrailing {
    data object None : SettingsRowTrailing
    data class Switch(
        val checked: Boolean,
        val onCheckedChange: (Boolean) -> Unit,
    ) : SettingsRowTrailing

    data class Value(
        val value: String,
        val showChevron: Boolean = true,
        val trailingIcon: ImageVector? = null,
        val highlightValue: Boolean = false,
    ) : SettingsRowTrailing

    data class Chevron(
        val icon: ImageVector = VayuIcons.ChevronRight,
    ) : SettingsRowTrailing

    data object Loading : SettingsRowTrailing
}

/**
 * Shared Settings row: 56dp minimum height (grows with content), 16dp horizontal padding inside
 * the card, 24dp leading [VayuIcons] glyph, 16sp title, optional 13sp muted wrapping description,
 * optional trailing control, standard ripple (no pressScale), disabled alpha, and merged semantics.
 */
@Composable
fun SettingsRow(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    trailing: SettingsRowTrailing = SettingsRowTrailing.None,
    isDestructive: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    actionContentDescription: String? = null,
    dimBelowContent: Boolean = true,
    belowContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val titleStyle = remember(typography.trackTitle) {
        TextStyle(
            fontFamily = typography.trackTitle.fontFamily,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val descriptionStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }
    val valueStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    val switchStateLabel = if (trailing is SettingsRowTrailing.Switch) {
        stringResource(
            if (trailing.checked) R.string.switch_state_on else R.string.switch_state_off,
        )
    } else {
        null
    }

    val interactionModifier = when {
        trailing is SettingsRowTrailing.Switch -> {
            Modifier
                .toggleable(
                    value = trailing.checked,
                    enabled = enabled,
                    role = Role.Switch,
                    interactionSource = interactionSource,
                    indication = indication,
                    onValueChange = trailing.onCheckedChange,
                )
                .semantics(mergeDescendants = true) {
                    if (switchStateLabel != null) {
                        stateDescription = switchStateLabel
                    }
                }
        }
        onClick != null -> {
            Modifier
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = indication,
                    role = Role.Button,
                    onClick = onClick,
                )
                .semantics(mergeDescendants = true) {
                    if (!actionContentDescription.isNullOrBlank()) {
                        contentDescription = actionContentDescription
                    }
                }
        }
        else -> {
            Modifier.semantics(mergeDescendants = true) {}
        }
    }

    val rowAlpha = if (enabled || !dimBelowContent) 1f else 0.38f
    val headerAlpha = if (enabled) 1f else 0.38f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(rowAlpha)
            .then(interactionModifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 32.dp)
                .alpha(if (dimBelowContent) 1f else headerAlpha),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VayuTintedIcon(
                imageVector = icon,
                contentDescription = null,
                tint = { if (isDestructive) colors.destructive else colors.primaryText },
                modifier = Modifier.size(24.dp),
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                VayuColorText(
                    text = title,
                    style = titleStyle,
                    color = { if (isDestructive) colors.destructive else colors.primaryText },
                )
                if (!description.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    VayuColorText(
                        text = description,
                        style = descriptionStyle,
                        color = { colors.secondaryText },
                    )
                }
            }

            when (trailing) {
                SettingsRowTrailing.None -> Unit
                is SettingsRowTrailing.Switch -> {
                    Spacer(modifier = Modifier.width(spacing.compact))
                    VayuSwitch(
                        checked = trailing.checked,
                        onCheckedChange = null,
                        enabled = enabled,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
                is SettingsRowTrailing.Value -> {
                    Spacer(modifier = Modifier.width(spacing.compact))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 4.dp),
                    ) {
                        VayuColorText(
                            text = trailing.value,
                            style = valueStyle,
                            color = { if (trailing.highlightValue) colors.accentText else colors.secondaryText },
                            modifier = Modifier.widthIn(max = 160.dp),
                        )
                        val iconToDraw = trailing.trailingIcon
                            ?: if (trailing.showChevron) VayuIcons.ChevronRight else null
                        if (iconToDraw != null) {
                            Spacer(modifier = Modifier.width(4.dp))
                            VayuTintedIcon(
                                imageVector = iconToDraw,
                                contentDescription = null,
                                tint = { colors.secondaryText },
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                is SettingsRowTrailing.Chevron -> {
                    Spacer(modifier = Modifier.width(spacing.compact))
                    VayuTintedIcon(
                        imageVector = trailing.icon,
                        contentDescription = null,
                        tint = { if (isDestructive) colors.destructive else colors.secondaryText },
                        modifier = Modifier.size(20.dp),
                    )
                }
                SettingsRowTrailing.Loading -> {
                    Spacer(modifier = Modifier.width(spacing.compact))
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = colors.accent,
                    )
                }
            }
        }

        if (belowContent != null) {
            Spacer(modifier = Modifier.height(12.dp))
            belowContent()
        }
    }
}

@Composable
fun SettingsSubBlockHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val headerStyle = remember(typography.supportingLabel) {
        TextStyle(
            fontFamily = typography.supportingLabel.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }

    VayuColorText(
        text = title,
        style = headerStyle,
        color = { colors.accentText },
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

@Composable
fun SettingsCollapsibleSectionHeader(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val motion = VayuThemeTokens.motion
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val expandedStateLabel = stringResource(R.string.settings_section_state_expanded)
    val collapsedStateLabel = stringResource(R.string.settings_section_state_collapsed)
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = motion.floatSpring(),
        label = "settings_section_chevron",
    )

    val titleStyle = remember(typography.sectionHeading) {
        TextStyle(
            fontFamily = typography.sectionHeading.fontFamily,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .pressScale(interactionSource = interactionSource)
            .heightIn(min = 56.dp)
            .clip(SettingsSectionPillShape)
            .drawWithCache {
                val strokePx = max(1f, 1.dp.toPx())
                val halfStroke = strokePx * 0.5f
                val cornerRadiusPx = size.height * 0.5f
                val innerRadiusPx = (cornerRadiusPx - halfStroke).coerceAtLeast(0f)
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
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onToggle,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = title
                stateDescription = if (expanded) expandedStateLabel else collapsedStateLabel
            }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        VayuColorText(
            text = title,
            style = titleStyle,
            color = { colors.primaryText },
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )

        VayuTintedIcon(
            imageVector = VayuIcons.ChevronDown,
            contentDescription = null,
            tint = { colors.secondaryText },
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = chevronRotation },
        )
    }
}

@Composable
fun SettingsCollapsibleSubSectionHeader(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val motion = VayuThemeTokens.motion
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val expandedStateLabel = stringResource(R.string.settings_section_state_expanded)
    val collapsedStateLabel = stringResource(R.string.settings_section_state_collapsed)
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = motion.floatSpring(),
        label = "settings_subsection_chevron",
    )

    val titleStyle = remember(typography.trackTitle) {
        TextStyle(
            fontFamily = typography.trackTitle.fontFamily,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 16.dp)
            .pressScale(interactionSource = interactionSource)
            .heightIn(min = 48.dp)
            .clip(SettingsSectionPillShape)
            .drawWithCache {
                val strokePx = max(1f, 1.dp.toPx())
                val halfStroke = strokePx * 0.5f
                val cornerRadiusPx = size.height * 0.5f
                val innerRadiusPx = (cornerRadiusPx - halfStroke).coerceAtLeast(0f)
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
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onToggle,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = title
                stateDescription = if (expanded) expandedStateLabel else collapsedStateLabel
            }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        VayuColorText(
            text = title,
            style = titleStyle,
            color = { colors.primaryText },
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )

        VayuTintedIcon(
            imageVector = VayuIcons.ChevronDown,
            contentDescription = null,
            tint = { colors.secondaryText },
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer { rotationZ = chevronRotation },
        )
    }
}

private val SETTINGS_CARD_RADIUS = 24.dp
private val SettingsCardShape = RoundedCornerShape(SETTINGS_CARD_RADIUS)
private val SettingsSectionPillShape = RoundedCornerShape(percent = 50)
