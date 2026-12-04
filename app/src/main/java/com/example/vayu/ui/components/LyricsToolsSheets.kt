package com.example.vayu.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.lyrics.model.LyricsCandidate
import com.example.vayu.ui.player.formatTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsCandidatesSheet(
    trackTitle: String,
    isLoading: Boolean,
    candidates: List<LyricsCandidate>,
    errorMessage: String?,
    onSelectCandidate: (LyricsCandidate) -> Unit,
    onRetrySearch: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    VayuModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.largeSection),
        ) {
            Text(
                text = "Choose lyrics result",
                style = typography.sectionHeading,
                color = colors.primaryText,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = trackTitle,
                style = typography.artistMetadata,
                color = colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(spacing.component))

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                                color = colors.accent,
                            )
                            Spacer(modifier = Modifier.height(spacing.standard))
                            Text(
                                text = "Searching enabled sources…",
                                style = typography.artistMetadata,
                                color = colors.secondaryText,
                            )
                        }
                    }
                }

                candidates.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.component),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = errorMessage ?: "No matching lyrics candidates found",
                            style = typography.body,
                            color = colors.secondaryText,
                        )
                        Spacer(modifier = Modifier.height(spacing.standard))
                        OutlinedButton(
                            onClick = onRetrySearch,
                            shape = shapes.smallButton,
                            modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                        ) {
                            Text("Search again", color = colors.primaryText)
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        items(
                            items = candidates,
                            key = { it.id },
                        ) { candidate ->
                            CandidateRow(
                                candidate = candidate,
                                onClick = {
                                    onSelectCandidate(candidate)
                                    onDismiss()
                                },
                            )
                            HorizontalDivider(color = colors.divider)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CandidateRow(
    candidate: LyricsCandidate,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = spacing.standard),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = candidate.title,
                style = typography.trackTitle,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(spacing.compact))
            val typeLabel = when {
                candidate.isInstrumental -> "Instrumental"
                candidate.isSynced -> "Synced"
                else -> "Plain"
            }
            Surface(
                shape = shapes.pill,
                color = if (candidate.isSynced) colors.accentContainer else colors.secondarySurface,
            ) {
                Text(
                    text = typeLabel,
                    style = typography.supportingLabel,
                    color = if (candidate.isSynced) colors.onAccentContainer else colors.secondaryText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
        val subtitle = buildString {
            append(candidate.artist)
            candidate.album?.takeIf { it.isNotBlank() }?.let {
                append(" · ")
                append(it)
            }
            candidate.durationMs?.takeIf { it > 0L }?.let {
                append(" · ")
                append(formatTime(it))
            }
        }
        Text(
            text = subtitle,
            style = typography.artistMetadata,
            color = colors.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${candidate.sourceLabel} · ${candidate.matchQuality.label}",
            style = typography.supportingLabel,
            color = colors.accent,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasteLyricsSheet(
    trackTitle: String,
    initialText: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    var lyricsText by remember(initialText) { mutableStateOf(initialText) }

    VayuModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.largeSection),
        ) {
            Text(
                text = "Paste lyrics",
                style = typography.sectionHeading,
                color = colors.primaryText,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$trackTitle · saved locally and never overwritten automatically",
                style = typography.artistMetadata,
                color = colors.secondaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(spacing.component))

            OutlinedTextField(
                value = lyricsText,
                onValueChange = { lyricsText = it },
                placeholder = {
                    Text(
                        text = "Paste plain lyrics or [mm:ss.xx] synced LRC lines…",
                        style = typography.body,
                        color = colors.secondaryText,
                    )
                },
                minLines = 6,
                maxLines = 12,
                shape = shapes.smallButton,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.divider,
                    focusedTextColor = colors.primaryText,
                    unfocusedTextColor = colors.primaryText,
                    cursorColor = colors.accent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(spacing.component))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                ) {
                    Text("Cancel", color = colors.secondaryText)
                }
                Spacer(modifier = Modifier.width(spacing.compact))
                Button(
                    onClick = {
                        onSave(lyricsText)
                        onDismiss()
                    },
                    enabled = lyricsText.isNotBlank(),
                    shape = shapes.smallButton,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                    modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                ) {
                    Text("Save lyrics", fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
