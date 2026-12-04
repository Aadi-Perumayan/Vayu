package com.example.vayu.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuThemeTokens

@Composable
fun WelcomePermissionScreen(
    isDeniedState: Boolean,
    showOpenSettingsAction: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(horizontal = spacing.screenHorizontal),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                shape = shapes.artwork,
                color = colors.accentContainer,
                modifier = Modifier.size(84.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isDeniedState) Icons.Rounded.LockOpen else Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = colors.onAccentContainer,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.section))

            Text(
                text = if (isDeniedState) {
                    "Audio permission needed"
                } else {
                    "Welcome to Vayu"
                },
                style = typography.screenTitle,
                color = colors.primaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )

            Spacer(modifier = Modifier.height(spacing.standard))

            Text(
                text = if (isDeniedState) {
                    "Vayu needs permission to read audio files stored on your device so it can index your local music library. Nothing is uploaded or shared."
                } else {
                    "A calm, offline home for your local music collection—with FLAC as a first-class format. Allow audio access so Vayu can index the tracks on your device."
                },
                style = typography.body,
                color = colors.secondaryText,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(spacing.largeSection))

            Button(
                onClick = onRequestPermission,
                shape = shapes.smallButton,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = spacing.minTouchTarget),
            ) {
                Text(
                    text = if (isDeniedState) "Try again" else "Allow audio access",
                    style = typography.trackTitle,
                )
            }

            if (isDeniedState && showOpenSettingsAction) {
                Spacer(modifier = Modifier.height(spacing.standard))

                OutlinedButton(
                    onClick = onOpenSettings,
                    shape = shapes.smallButton,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = colors.primaryText,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = spacing.minTouchTarget),
                ) {
                    Text(
                        text = "Open app settings",
                        style = typography.trackTitle,
                    )
                }
            }
        }
    }
}
