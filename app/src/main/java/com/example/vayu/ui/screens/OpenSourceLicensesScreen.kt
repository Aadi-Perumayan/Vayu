package com.example.vayu.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.ui.components.DetailFloatingTopBar
import com.example.vayu.ui.components.SettingsCard
import com.example.vayu.ui.components.normalizeGitHubRemoteUrl

private data class OpenSourceLibraryEntry(
    val name: String,
    val license: String,
    val url: String,
)

private val VAYU_OPEN_SOURCE_LIBRARIES = listOf(
    OpenSourceLibraryEntry(
        name = "Jetpack Compose",
        license = "Apache License 2.0",
        url = "https://developer.android.com/jetpack/compose",
    ),
    OpenSourceLibraryEntry(
        name = "Material 3",
        license = "Apache License 2.0",
        url = "https://m3.material.io/",
    ),
    OpenSourceLibraryEntry(
        name = "AndroidX Navigation",
        license = "Apache License 2.0",
        url = "https://developer.android.com/jetpack/androidx/releases/navigation",
    ),
    OpenSourceLibraryEntry(
        name = "AndroidX Media3 (ExoPlayer & MediaSession)",
        license = "Apache License 2.0",
        url = "https://developer.android.com/media/media3",
    ),
    OpenSourceLibraryEntry(
        name = "AndroidX Room",
        license = "Apache License 2.0",
        url = "https://developer.android.com/jetpack/androidx/releases/room",
    ),
    OpenSourceLibraryEntry(
        name = "AndroidX DataStore",
        license = "Apache License 2.0",
        url = "https://developer.android.com/jetpack/androidx/releases/datastore",
    ),
    OpenSourceLibraryEntry(
        name = "AndroidX WorkManager",
        license = "Apache License 2.0",
        url = "https://developer.android.com/jetpack/androidx/releases/work",
    ),
    OpenSourceLibraryEntry(
        name = "AndroidX Glance",
        license = "Apache License 2.0",
        url = "https://developer.android.com/jetpack/androidx/releases/glance",
    ),
    OpenSourceLibraryEntry(
        name = "Coil",
        license = "Apache License 2.0",
        url = "https://coil-kt.github.io/coil/",
    ),
    OpenSourceLibraryEntry(
        name = "Kotlin & kotlinx.coroutines",
        license = "Apache License 2.0",
        url = "https://kotlinlang.org/",
    ),
    OpenSourceLibraryEntry(
        name = "Dagger Hilt",
        license = "Apache License 2.0",
        url = "https://dagger.dev/hilt/",
    ),
    OpenSourceLibraryEntry(
        name = "OkHttp",
        license = "Apache License 2.0",
        url = "https://square.github.io/okhttp/",
    ),
)

@Composable
fun OpenSourceLicensesScreen(
    contentPadding: PaddingValues,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val context = LocalContext.current
    val title = stringResource(R.string.settings_about_licenses_title)
    val rawGitHubUrl = stringResource(R.string.settings_about_github_url)
    val githubUrl = remember(rawGitHubUrl) { normalizeGitHubRemoteUrl(rawGitHubUrl) }
    val noBrowserMessage = stringResource(R.string.settings_about_github_no_browser)

    val openUrl: (String) -> Unit = { url ->
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        val launched = runCatching {
            context.startActivity(intent)
        }.isSuccess
        if (!launched) {
            Toast.makeText(context, noBrowserMessage, Toast.LENGTH_SHORT).show()
        }
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomPadding = maxOf(
        navBarBottom + 24.dp,
        contentPadding.calculateBottomPadding() + 24.dp,
    )

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            DetailFloatingTopBar(
                title = title,
                showCompactBar = true,
                showBackButton = true,
                onBackClick = onNavigateBack,
                moreContentDescription = "",
                showMoreButton = false,
                useThemeSurfaceButtons = true,
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    top = 12.dp,
                    bottom = listBottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item(key = "gpl_header") {
                    SettingsCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_about_licenses_gpl_note),
                                style = typography.trackTitle,
                                color = colors.primaryText,
                                modifier = Modifier.semantics { heading() },
                            )
                            if (githubUrl != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button) { openUrl(githubUrl) }
                                        .padding(vertical = 4.dp)
                                        .semantics {
                                            contentDescription = "$githubUrl"
                                        },
                                ) {
                                    Text(
                                        text = githubUrl,
                                        style = typography.artistMetadata,
                                        color = colors.accent,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = VayuIcons.ExternalLink,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.settings_about_licenses_intro),
                                style = typography.artistMetadata,
                                color = colors.secondaryText,
                            )
                        }
                    }
                }

                item(key = "libraries_list") {
                    SettingsCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            VAYU_OPEN_SOURCE_LIBRARIES.forEachIndexed { index, entry ->
                                if (index > 0) {
                                    androidx.compose.material3.HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 20.dp),
                                        color = colors.border,
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button) { openUrl(entry.url) }
                                        .padding(horizontal = 20.dp, vertical = 14.dp)
                                        .semantics(mergeDescendants = true) {
                                            contentDescription = "${entry.name}, ${entry.license}, ${entry.url}"
                                        },
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = entry.name,
                                        style = typography.trackTitle,
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        text = entry.license,
                                        style = typography.artistMetadata,
                                        color = colors.secondaryText,
                                    )
                                    Text(
                                        text = entry.url,
                                        style = typography.artistMetadata,
                                        color = colors.accent,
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
