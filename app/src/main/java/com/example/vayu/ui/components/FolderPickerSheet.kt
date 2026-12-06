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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.FolderPickerTreeBuilder
import com.example.vayu.core.model.LibraryScopeFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderPickerSheet(
    title: String,
    folderStats: Map<String, Int>,
    isLoading: Boolean,
    initialSelectedPaths: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    var currentPath by remember { mutableStateOf("") }
    val selectedPaths = remember(initialSelectedPaths) {
        mutableStateListOf<String>().apply {
            addAll(initialSelectedPaths.map { LibraryScopeFilter.normalizePath(it) }.distinctBy { it.lowercase() })
        }
    }

    val levelNodes = remember(folderStats, currentPath) {
        FolderPickerTreeBuilder.buildLevel(folderStats, currentPath)
    }

    val togglePath: (String) -> Unit = { path ->
        val normalized = LibraryScopeFilter.normalizePath(path)
        val existingIdx = selectedPaths.indexOfFirst { it.equals(normalized, ignoreCase = true) }
        if (existingIdx >= 0) {
            selectedPaths.removeAt(existingIdx)
        } else {
            selectedPaths.add(normalized)
        }
    }

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = title,
        scrollable = false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = spacing.compact),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = typography.sectionHeading,
                        color = colors.primaryText,
                    )
                    val countText = if (selectedPaths.size == 1) {
                        "1 folder selected"
                    } else {
                        "${selectedPaths.size} folders selected"
                    }
                    Text(
                        text = countText,
                        style = typography.artistMetadata,
                        color = colors.secondaryText,
                    )
                }
                Button(
                    onClick = { onConfirm(selectedPaths.toList()) },
                    shape = shapes.smallButton,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                    modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                ) {
                    Text("Done", style = typography.trackTitle)
                }
            }

            Spacer(modifier = Modifier.height(spacing.compact))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .padding(horizontal = spacing.compact),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (currentPath.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            currentPath = if (currentPath.contains('/')) {
                                currentPath.substringBeforeLast('/')
                            } else {
                                ""
                            }
                        },
                        modifier = Modifier.size(spacing.minTouchTarget),
                    ) {
                        Icon(
                            imageVector = VayuIcons.Back,
                            contentDescription = "Up one folder",
                            tint = colors.primaryText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(spacing.standard))
                }
                Text(
                    text = if (currentPath.isEmpty()) "Device storage" else "Device storage / $currentPath",
                    style = typography.supportingLabel,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider(color = colors.divider)

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = colors.accent)
                    }
                }
                levelNodes.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .padding(horizontal = spacing.screenHorizontal),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (currentPath.isEmpty()) {
                                "No audio folders found in MediaStore."
                            } else {
                                "No subfolders inside $currentPath."
                            },
                            style = typography.body,
                            color = colors.secondaryText,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                    ) {
                        items(
                            items = levelNodes,
                            key = { it.path.ifEmpty { "__root__" } },
                            contentType = { "folder_picker_node" },
                        ) { node ->
                            val isSelected = selectedPaths.any { it.equals(node.path, ignoreCase = true) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .clickable {
                                        if (node.hasSubfolders) {
                                            currentPath = node.path
                                        } else {
                                            togglePath(node.path)
                                        }
                                    }
                                    .padding(
                                        start = spacing.compact,
                                        end = spacing.standard,
                                        top = 4.dp,
                                        bottom = 4.dp,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { togglePath(node.path) },
                                    modifier = Modifier.semantics {
                                        contentDescription = "Select ${node.name}"
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = colors.accent,
                                        checkmarkColor = colors.onAccent,
                                        uncheckedColor = colors.secondaryText,
                                    ),
                                )
                                Surface(
                                    shape = shapes.thumbnail,
                                    color = colors.secondarySurface,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = VayuIcons.Folders,
                                            contentDescription = null,
                                            tint = colors.accentText,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(spacing.standard))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = node.name,
                                        style = typography.trackTitle,
                                        color = colors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val countText = buildString {
                                        val suffix = if (node.totalTrackCount == 1) "track" else "tracks"
                                        append("${node.totalTrackCount} $suffix")
                                        if (node.hasSubfolders && node.directTrackCount > 0) {
                                            append(" · ${node.directTrackCount} here")
                                        }
                                    }
                                    Text(
                                        text = countText,
                                        style = typography.artistMetadata,
                                        color = colors.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (node.hasSubfolders) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Open ${node.name}",
                                        tint = colors.secondaryText,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
