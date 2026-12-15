package com.example.vayu.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.verticalEdgeFade
import com.example.vayu.core.model.RecapPeriod
import com.example.vayu.core.model.RecapRankedItem
import com.example.vayu.core.model.RecapStatistics
import com.example.vayu.ui.screens.MonthlyFreshAndDiscoveryCard
import com.example.vayu.ui.screens.MonthlyHeatmapCard
import com.example.vayu.ui.screens.MonthlyListeningCard
import com.example.vayu.ui.screens.MonthlyObsessionCard
import com.example.vayu.ui.screens.MonthlyWeekendAndMoversCard
import com.example.vayu.ui.screens.StatsCardContainer
import kotlinx.coroutines.delay
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val RECAP_BANNER_DURATION_MS = 6_000L

@Composable
fun RecapOverlayHost(
    activeRecap: RecapStatistics?,
    bannerPeriod: RecapPeriod?,
    isBlockedByImmersiveMode: Boolean,
    onTapBanner: () -> Unit,
    onDismissBanner: () -> Unit,
    onCloseRecap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = VayuThemeTokens.motion

    LaunchedEffect(bannerPeriod, isBlockedByImmersiveMode) {
        if (bannerPeriod != null && !isBlockedByImmersiveMode) {
            delay(RECAP_BANNER_DURATION_MS)
            onDismissBanner()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = bannerPeriod != null && !isBlockedByImmersiveMode && activeRecap == null,
            enter = if (motion.reducedMotion) {
                fadeIn(motion.shortFade())
            } else {
                slideInVertically(motion.intOffsetSpring()) { -it } + fadeIn(motion.shortFade())
            },
            exit = if (motion.reducedMotion) {
                fadeOut(motion.shortFade())
            } else {
                slideOutVertically(motion.intOffsetSpring()) { -it } + fadeOut(motion.shortFade())
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            bannerPeriod?.let { period ->
                RecapReadyBanner(
                    period = period,
                    onTap = onTapBanner,
                )
            }
        }

        AnimatedVisibility(
            visible = activeRecap != null && !isBlockedByImmersiveMode,
            enter = motion.sheetEnterTransition(),
            exit = motion.sheetExitTransition(),
        ) {
            activeRecap?.let { stats ->
                RecapFullScreenSheet(
                    stats = stats,
                    onClose = onCloseRecap,
                )
            }
        }
    }
}

@Composable
private fun RecapReadyBanner(
    period: RecapPeriod,
    onTap: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val interaction = remember { MutableInteractionSource() }
    val bannerText = formatRecapBannerText(period)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(colors.primarySurface)
            .border(1.dp, colors.border, RoundedCornerShape(999.dp))
            .pressScale(interactionSource = interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onTap,
            )
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        VayuTintedIcon(
            imageVector = VayuIcons.Stats,
            contentDescription = null,
            tint = { colors.accentText },
            modifier = Modifier.size(20.dp),
        )
        VayuColorText(
            text = bannerText,
            style = typography.trackTitle,
            color = { colors.primaryText },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        VayuTintedIcon(
            imageVector = VayuIcons.ChevronRight,
            contentDescription = null,
            tint = { colors.secondaryText },
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun RecapFullScreenSheet(
    stats: RecapStatistics,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val listState = rememberLazyListState()
    val headerTitle = formatRecapSheetTitle(stats.period)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background.copy(alpha = 0.96f))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.compact),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            VayuColorText(
                text = headerTitle,
                style = typography.screenTitle.copy(fontSize = 26.sp, lineHeight = 32.sp),
                color = { colors.primaryText },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            Spacer(modifier = Modifier.width(12.dp))
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.glassSurface)
                    .border(1.dp, colors.border, CircleShape),
            ) {
                VayuTintedIcon(
                    imageVector = VayuIcons.Close,
                    contentDescription = stringResource(R.string.recap_close),
                    tint = { colors.primaryText },
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalEdgeFade(listState = listState),
            contentPadding = PaddingValues(
                top = spacing.compact,
                bottom = spacing.largeSection,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.component),
        ) {
            item(key = "recap_summary", contentType = "recap_summary") {
                RecapSummaryCard(stats = stats)
            }

            if (stats.period is RecapPeriod.Year) {
                item(key = "recap_yearly_highlights", contentType = "recap_yearly_highlights") {
                    RecapYearlyHighlightsCard(stats = stats)
                }
            }

            if (stats.topTracks.isNotEmpty()) {
                item(key = "recap_top_tracks", contentType = "recap_top_tracks") {
                    RecapRankedListCard(
                        title = stringResource(R.string.recap_top_tracks_title),
                        items = stats.topTracks,
                    )
                }
            }

            if (stats.topArtists.isNotEmpty()) {
                item(key = "recap_top_artists", contentType = "recap_top_artists") {
                    RecapRankedListCard(
                        title = stringResource(R.string.recap_top_artists_title),
                        items = stats.topArtists,
                    )
                }
            }

            if (stats.period is RecapPeriod.Month) {
                val month = stats.period.yearMonth
                item(key = "recap_heatmap", contentType = "recap_heatmap") {
                    MonthlyHeatmapCard(
                        month = month,
                        sessions = stats.periodSessions,
                        todayDate = stats.referenceTodayDate,
                    )
                }
                item(key = "recap_monthly_listening", contentType = "recap_monthly_listening") {
                    MonthlyListeningCard(
                        selectedMonth = month,
                        stats = stats.listening,
                    )
                }
                item(key = "recap_monthly_obsession", contentType = "recap_monthly_obsession") {
                    MonthlyObsessionCard(
                        selectedMonth = month,
                        isCurrentMonth = stats.isPreview,
                        stats = stats.obsession,
                    )
                }
                item(key = "recap_monthly_fresh", contentType = "recap_monthly_fresh") {
                    MonthlyFreshAndDiscoveryCard(
                        selectedMonth = month,
                        isCurrentMonth = stats.isPreview,
                        stats = stats.freshAndDiscovery,
                    )
                }
                item(key = "recap_monthly_weekend", contentType = "recap_monthly_weekend") {
                    MonthlyWeekendAndMoversCard(
                        selectedMonth = month,
                        isCurrentMonth = stats.isPreview,
                        stats = stats.weekendAndMovers,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecapSummaryCard(stats: RecapStatistics) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    StatsCardContainer(title = stringResource(R.string.recap_summary_title)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.component),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                VayuColorText(
                    text = stats.formattedTotalTime,
                    style = typography.sectionHeading,
                    color = { colors.accentText },
                )
                VayuColorText(
                    text = stringResource(R.string.recap_total_time_label),
                    style = typography.artistMetadata,
                    color = { colors.secondaryText },
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                VayuColorText(
                    text = stats.countedPlaysCount.toString(),
                    style = typography.sectionHeading,
                    color = { colors.primaryText },
                )
                VayuColorText(
                    text = stringResource(R.string.recap_counted_plays_label),
                    style = typography.artistMetadata,
                    color = { colors.secondaryText },
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                VayuColorText(
                    text = stats.songsAddedCount.toString(),
                    style = typography.sectionHeading,
                    color = { colors.primaryText },
                )
                VayuColorText(
                    text = stringResource(R.string.recap_songs_added_label),
                    style = typography.artistMetadata,
                    color = { colors.secondaryText },
                )
            }
        }
    }
}

@Composable
private fun RecapYearlyHighlightsCard(stats: RecapStatistics) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    StatsCardContainer(title = stringResource(R.string.recap_yearly_highlights_title)) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.compact)) {
            stats.mostActiveMonth?.let { active ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VayuColorText(
                        text = stringResource(R.string.recap_most_active_month_label),
                        style = typography.artistMetadata,
                        color = { colors.secondaryText },
                    )
                    VayuColorText(
                        text = "${active.formattedMonth} (${active.formattedDuration})",
                        style = typography.trackTitle,
                        color = { colors.primaryText },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VayuColorText(
                    text = stringResource(R.string.recap_best_streak_label),
                    style = typography.artistMetadata,
                    color = { colors.secondaryText },
                )
                VayuColorText(
                    text = pluralStringResource(
                        R.plurals.recap_streak_days,
                        stats.bestStreakDays,
                        stats.bestStreakDays,
                    ),
                    style = typography.trackTitle,
                    color = { colors.primaryText },
                )
            }
        }
    }
}

@Composable
private fun RecapRankedListCard(
    title: String,
    items: List<RecapRankedItem>,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    StatsCardContainer(title = title) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.compact)) {
            items.forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.standard),
                ) {
                    VayuColorText(
                        text = "${idx + 1}",
                        style = typography.trackTitle.copy(fontWeight = FontWeight.Bold),
                        color = { colors.accentText },
                        modifier = Modifier.width(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        VayuColorText(
                            text = item.title,
                            style = typography.trackTitle,
                            color = { colors.primaryText },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        item.subtitle?.let { sub ->
                            VayuColorText(
                                text = sub,
                                style = typography.artistMetadata,
                                color = { colors.secondaryText },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    VayuColorText(
                        text = "${item.playCount}",
                        style = typography.artistMetadata,
                        color = { colors.secondaryText },
                    )
                }
            }
        }
    }
}

@Composable
private fun formatRecapSheetTitle(period: RecapPeriod): String = when (period) {
    is RecapPeriod.Month -> {
        val monthName = period.yearMonth.atDay(1)
            .format(DateTimeFormatter.ofPattern("MMMM", Locale.getDefault()))
        stringResource(R.string.recap_monthly_title, monthName)
    }
    is RecapPeriod.Year -> stringResource(R.string.recap_yearly_title, period.year)
}

@Composable
private fun formatRecapBannerText(period: RecapPeriod): String = when (period) {
    is RecapPeriod.Month -> {
        val monthName = period.yearMonth.atDay(1)
            .format(DateTimeFormatter.ofPattern("MMMM", Locale.getDefault()))
        stringResource(R.string.recap_banner_monthly, monthName)
    }
    is RecapPeriod.Year -> stringResource(R.string.recap_banner_yearly, period.year)
}
