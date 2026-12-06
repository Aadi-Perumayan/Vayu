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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vayu.R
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

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = "Choose lyrics result",
        scrollable = false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.compact),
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
                            contentType = { "lyrics_candidate" },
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
            color = colors.accentText,
        )
    }
}

@Composable
fun PasteLyricsDialog(
    trackTitle: String,
    initialText: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var lyricsText by remember(initialText) { mutableStateOf(initialText) }

    VayuDialog(
        title = stringResource(R.string.dialog_paste_lyrics_title),
        body = "$trackTitle · saved locally and never overwritten automatically",
        confirmLabel = stringResource(R.string.dialog_paste_lyrics_save),
        confirmEnabled = lyricsText.isNotBlank(),
        dismissLabel = stringResource(R.string.action_cancel),
        onDismissRequest = onDismiss,
        onConfirm = {
            onSave(lyricsText)
            onDismiss()
        },
    ) {
        VayuTextField(
            value = lyricsText,
            onValueChange = { lyricsText = it },
            placeholder = stringResource(R.string.dialog_paste_lyrics_placeholder),
            singleLine = false,
            minLines = 6,
            maxLines = 12,
        )
    }
}
