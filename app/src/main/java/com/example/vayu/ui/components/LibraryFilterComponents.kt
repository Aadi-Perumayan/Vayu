package com.example.vayu.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.LibraryFilterBannerState
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LibraryScopeMode

@Composable
fun LibraryFilterIndicator(
    bannerState: LibraryFilterBannerState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!bannerState.shouldShow) return

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Surface(
        shape = shapes.pill,
        color = colors.accentContainer,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.iconGap)
            .heightIn(min = spacing.minTouchTarget)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {},
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = spacing.minTouchTarget)
                .padding(horizontal = spacing.component, vertical = spacing.compact),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = VayuIcons.Filters,
                contentDescription = null,
                tint = colors.onAccentContainer,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(spacing.compact))
            Text(
                text = "Filter active: ${bannerState.scopeConfig.activeFilterSummary()}",
                style = typography.supportingLabel,
                fontWeight = FontWeight.Medium,
                color = colors.onAccentContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(spacing.compact))
            Text(
                text = "Edit",
                style = typography.supportingLabel,
                fontWeight = FontWeight.SemiBold,
                color = colors.accentText,
            )
        }
    }
}

@Composable
fun EmptyFilteredLibraryContent(
    scopeConfig: LibraryScopeConfig,
    onChangeFolders: () -> Unit,
    onShowAllMusic: () -> Unit,
    bottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    val isWhitelist = scopeConfig.mode == LibraryScopeMode.WHITELIST
    val title = if (isWhitelist) {
        if (scopeConfig.whitelistFolders.isEmpty()) {
            "No folders selected"
        } else {
            "No tracks in selected folders"
        }
    } else {
        "All tracks are hidden by folder exclusions"
    }

    val description = if (isWhitelist) {
        if (scopeConfig.whitelistFolders.isEmpty()) {
            "Library scope is set to Only selected folders, but no folders are picked yet."
        } else {
            "Your library filter is set to Only selected folders, and none of the chosen folders contain indexed tracks."
        }
    } else {
        "Your current excluded-folders list hides all indexed tracks on this device."
    }

    Box(
        modifier = modifier.padding(
            start = spacing.screenHorizontal,
            end = spacing.screenHorizontal,
            bottom = bottomPadding,
        ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                shape = shapes.artwork,
                color = colors.secondarySurface,
                modifier = Modifier.size(72.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOff,
                        contentDescription = null,
                        tint = colors.secondaryText,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(spacing.section))
            Text(
                text = title,
                style = typography.sectionHeading,
                color = colors.primaryText,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(spacing.compact))
            Text(
                text = description,
                style = typography.body,
                color = colors.secondaryText,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(spacing.section))
            Button(
                onClick = onChangeFolders,
                shape = shapes.smallButton,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
                modifier = Modifier.heightIn(min = spacing.minTouchTarget),
            ) {
                Text("Change library folders", style = typography.trackTitle)
            }
            Spacer(modifier = Modifier.height(spacing.compact))
            OutlinedButton(
                onClick = onShowAllMusic,
                shape = shapes.smallButton,
                modifier = Modifier.heightIn(min = spacing.minTouchTarget),
            ) {
                Text("Show all music", style = typography.trackTitle, color = colors.primaryText)
            }
        }
    }
}
