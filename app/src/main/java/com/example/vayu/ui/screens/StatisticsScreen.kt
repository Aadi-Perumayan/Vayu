package com.example.vayu.ui.screens

import android.text.format.DateFormat
import android.text.format.Formatter
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.R
import com.example.vayu.core.designsystem.LocalVayuDockOverlayMetrics
import com.example.vayu.core.designsystem.OklabColor
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuColors
import com.example.vayu.core.designsystem.VayuGlassContrast
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.toComposeColor
import com.example.vayu.core.designsystem.toOklab
import com.example.vayu.core.designsystem.vayuSurface
import com.example.vayu.core.designsystem.verticalEdgeFade
import com.example.vayu.core.model.AudioQualityBucket
import com.example.vayu.core.model.AudioQualitySegment
import com.example.vayu.core.model.AudioQualityStats
import com.example.vayu.core.model.DayTypeListeningStats
import com.example.vayu.core.model.ForgottenAgeUnit
import com.example.vayu.core.model.ForgottenGemsStats
import com.example.vayu.core.model.LengthExtremesStats
import com.example.vayu.core.model.LibraryStatistics
import com.example.vayu.core.model.ListeningHabitBlock
import com.example.vayu.core.model.ListeningStreaksStats
import com.example.vayu.core.model.MonthlyFreshAndDiscoveryStats
import com.example.vayu.core.model.MonthlyHeatmapData
import com.example.vayu.core.model.MonthlyListeningStats
import com.example.vayu.core.model.MonthlyMoverItem
import com.example.vayu.core.model.MonthlyMoverKind
import com.example.vayu.core.model.MonthlyObsessionStats
import com.example.vayu.core.model.MonthlyStatistics
import com.example.vayu.core.model.MonthlyWeekendAndMoversStats
import com.example.vayu.core.model.MusicalErasStats
import com.example.vayu.core.model.PeakListeningHoursStats
import com.example.vayu.core.model.PlaylistStatsRow
import com.example.vayu.core.model.SkipRateItem
import com.example.vayu.core.model.SkipRateStats
import com.example.vayu.core.model.StatsPlayHistoryRow
import com.example.vayu.core.model.StorageHeavyweightsStats
import com.example.vayu.core.model.TopRotationMetric
import com.example.vayu.core.model.TopRotationRange
import com.example.vayu.core.model.TopRotationRow
import com.example.vayu.core.model.TopRotationStats
import com.example.vayu.core.model.WeekendWeekdayVerdict
import com.example.vayu.core.model.canGoNextMonth
import com.example.vayu.core.model.canGoPrevMonth
import com.example.vayu.core.model.computeMonthlyHeatmap
import com.example.vayu.core.model.formatHourLabel
import com.example.vayu.core.model.formatMonthPickerLabel
import com.example.vayu.core.model.formatPlaylistStatsDuration
import com.example.vayu.core.model.formatRotationMinutes
import com.example.vayu.core.model.formatStatsMonthLabel
import com.example.vayu.core.model.splitTopPlaylists
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.ui.components.SettingsCard
import com.example.vayu.ui.components.VayuSegmentedSelector
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private const val DONUT_SWEEP_DURATION_MS = 420
private const val PEAK_BARS_DURATION_MS = 420
private const val DISCOVERY_BAR_DURATION_MS = 420
private const val CONTENT_FADE_DURATION_MS = 260
private const val TOP_ROTATION_CROSSFADE_MS = 200
private const val MONTHLY_CROSSFADE_MS = 200
private const val MONTH_BROWSER_CROSSFADE_MS = 150

@Composable
fun StatisticsScreen(
    contentPadding: PaddingValues,
    isTabVisible: Boolean,
    modifier: Modifier = Modifier,
    isRecapAvailable: Boolean = false,
    onOpenRecap: () -> Unit = {},
    onOpenPlaylist: (Long) -> Unit = {},
    viewModel: StatisticsViewModel = hiltViewModel(),
) {
    LaunchedEffect(isTabVisible) {
        viewModel.setTabVisible(isTabVisible)
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.setTabVisible(false) }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion
    val dockOverlayMetrics = LocalVayuDockOverlayMetrics.current

    var selectedSubTabName by rememberSaveable { mutableStateOf(StatsSubTab.LISTENING.name) }
    val effectiveSubTab = StatsSubTab.entries.firstOrNull { it.name == selectedSubTabName }
        ?: StatsSubTab.LISTENING
    LaunchedEffect(effectiveSubTab) {
        if (selectedSubTabName != effectiveSubTab.name) {
            selectedSubTabName = effectiveSubTab.name
        }
        viewModel.setSelectedSubTab(effectiveSubTab)
    }

    val hasLibraryStats = uiState.libraryStatistics != null
    val hasListeningStats = uiState.listeningStatistics != null
    val hasPeakHoursData = uiState.listeningStatistics?.peakHours?.hasEnoughData == true

    val libraryAlpha = remember { Animatable(if (motion.reducedMotion || hasLibraryStats) 1f else 0f) }
    val streaksAlpha = remember { Animatable(if (motion.reducedMotion || hasListeningStats) 1f else 0f) }
    val peakHoursAlpha = remember { Animatable(if (motion.reducedMotion || hasListeningStats) 1f else 0f) }
    val peakBarsGrowth = remember { Animatable(if (motion.reducedMotion || hasPeakHoursData) 1f else 0f) }

    LaunchedEffect(motion.reducedMotion, hasLibraryStats) {
        if (motion.reducedMotion) {
            libraryAlpha.snapTo(1f)
        } else if (hasLibraryStats && libraryAlpha.value < 1f) {
            libraryAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = CONTENT_FADE_DURATION_MS, easing = EaseOut),
            )
        }
    }

    LaunchedEffect(motion.reducedMotion, hasListeningStats) {
        if (motion.reducedMotion) {
            streaksAlpha.snapTo(1f)
            peakHoursAlpha.snapTo(1f)
        } else if (hasListeningStats) {
            if (streaksAlpha.value < 1f) {
                streaksAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = CONTENT_FADE_DURATION_MS, easing = EaseOut),
                )
            }
            if (peakHoursAlpha.value < 1f) {
                peakHoursAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = CONTENT_FADE_DURATION_MS, easing = EaseOut),
                )
            }
        }
    }

    LaunchedEffect(motion.reducedMotion, hasPeakHoursData) {
        if (motion.reducedMotion) {
            peakBarsGrowth.snapTo(1f)
        } else if (hasPeakHoursData && peakBarsGrowth.value < 1f) {
            peakBarsGrowth.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = PEAK_BARS_DURATION_MS, easing = EaseOut),
            )
        }
    }

    val titleStyle = remember(typography.screenTitle) {
        typography.screenTitle.copy(
            fontSize = 32.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.05).em,
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp)
                .padding(
                    start = spacing.screenHorizontal,
                    end = spacing.screenHorizontal,
                    top = spacing.component,
                    bottom = spacing.compact,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            VayuColorText(
                text = stringResource(R.string.stats_title),
                style = titleStyle,
                color = { colors.primaryText },
                modifier = Modifier.semantics { heading() },
            )
            if (isRecapAvailable) {
                val recapInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(colors.selectedFill)
                        .border(1.dp, colors.border, CircleShape)
                        .pressScale(interactionSource = recapInteraction)
                        .clickable(
                            interactionSource = recapInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onOpenRecap,
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    VayuTintedIcon(
                        imageVector = VayuIcons.Stats,
                        contentDescription = null,
                        tint = { colors.accentText },
                        modifier = Modifier.size(18.dp),
                    )
                    VayuColorText(
                        text = stringResource(R.string.stats_recap_button),
                        style = typography.trackTitle,
                        color = { colors.accentText },
                    )
                }
            }
        }

        MonthBrowserBar(
            selectedMonth = uiState.selectedMonth,
            earliestMonth = uiState.earliestMonth,
            currentMonth = uiState.currentMonth,
            onPreviousMonth = viewModel::selectPreviousMonth,
            onNextMonth = viewModel::selectNextMonth,
            onToggleAllTime = viewModel::toggleAllTime,
            modifier = Modifier
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.compact),
        )

        val subTabs = remember {
            listOf(StatsSubTab.LISTENING, StatsSubTab.LIBRARY)
        }
        val listeningLabel = stringResource(R.string.stats_section_listening)
        val libraryLabel = stringResource(R.string.stats_section_library)
        val subTabLabels = remember(listeningLabel, libraryLabel) {
            listOf(listeningLabel, libraryLabel)
        }
        val selectedSubTabIndex = subTabs.indexOf(effectiveSubTab).coerceAtLeast(0)

        VayuSegmentedSelector(
            options = subTabLabels,
            selectedIndex = selectedSubTabIndex,
            onSelect = { idx ->
                subTabs.getOrNull(idx)?.let { picked -> selectedSubTabName = picked.name }
            },
            optionRole = Role.Tab,
            modifier = Modifier
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.compact),
        )

        when (effectiveSubTab) {
            StatsSubTab.LIBRARY -> {
                val stats = uiState.libraryStatistics
                if (stats != null) {
                    key(StatsSubTab.LIBRARY) {
                        val subListState = rememberLazyListState()
                        LazyColumn(
                            state = subListState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalEdgeFade(
                                    listState = subListState,
                                    bottomEdgeInsetPx = { dockOverlayMetrics.bottomLineInsetPx(isTabScreen = true) },
                                ),
                            contentPadding = PaddingValues(
                                top = spacing.compact,
                                bottom = contentPadding.calculateBottomPadding() + spacing.component,
                            ),
                            verticalArrangement = Arrangement.spacedBy(spacing.component),
                        ) {
                            if (stats.isEmpty) {
                                item(key = "stats_empty", contentType = "stats_empty") {
                                    StatsCardContainer(
                                        title = stringResource(R.string.stats_title),
                                        showTitle = false,
                                        modifier = Modifier.graphicsLayer { alpha = libraryAlpha.value },
                                    ) {
                                        VayuColorText(
                                            text = stringResource(R.string.stats_empty_message),
                                            style = typography.body,
                                            color = { colors.secondaryText },
                                        )
                                    }
                                }
                            } else {
                                item(key = "stats_footprint", contentType = "stats_footprint") {
                                    FootprintCard(
                                        stats = stats,
                                        modifier = Modifier.graphicsLayer { alpha = libraryAlpha.value },
                                    )
                                }
                                item(key = "stats_playlists", contentType = "stats_playlists") {
                                    PlaylistsStatsCard(
                                        rows = uiState.playlistStatsRows,
                                        selectedMonth = uiState.selectedMonth,
                                        onOpenPlaylist = onOpenPlaylist,
                                        modifier = Modifier.graphicsLayer { alpha = libraryAlpha.value },
                                    )
                                }
                                item(key = "stats_audio_quality", contentType = "stats_audio_quality") {
                                    AudioQualityCard(
                                        stats = stats.audioQuality,
                                        modifier = Modifier.graphicsLayer { alpha = libraryAlpha.value },
                                    )
                                }
                                item(key = "stats_musical_eras", contentType = "stats_musical_eras") {
                                    MusicalErasCard(
                                        stats = stats.musicalEras,
                                        modifier = Modifier.graphicsLayer { alpha = libraryAlpha.value },
                                    )
                                }
                                item(key = "stats_length_extremes", contentType = "stats_length_extremes") {
                                    LengthExtremesCard(
                                        stats = stats.lengthExtremes,
                                        onOpenPostcard = viewModel::openSongPostcard,
                                        modifier = Modifier.graphicsLayer { alpha = libraryAlpha.value },
                                    )
                                }
                                item(key = "stats_storage_heavyweights", contentType = "stats_storage_heavyweights") {
                                    StorageHeavyweightsCard(
                                        stats = stats.storageHeavyweights,
                                        modifier = Modifier.graphicsLayer { alpha = libraryAlpha.value },
                                    )
                                }
                                item(key = "stats_added_this_month", contentType = "stats_added_this_month") {
                                    AddedThisMonthCard(
                                        addedCount = uiState.addedThisMonthCount,
                                        month = uiState.currentMonth,
                                        modifier = Modifier.graphicsLayer { alpha = libraryAlpha.value },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            StatsSubTab.LISTENING -> {
                val listeningStats = uiState.listeningStatistics
                if (listeningStats != null) {
                    key(StatsSubTab.LISTENING) {
                        val subListState = rememberLazyListState()
                        Crossfade(
                            targetState = uiState.selectedMonth,
                            animationSpec = if (motion.reducedMotion) {
                                snap()
                            } else {
                                tween(durationMillis = MONTH_BROWSER_CROSSFADE_MS, easing = EaseOut)
                            },
                            label = "stats_month_crossfade",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) { targetMonth ->
                            val isMonthEmpty = targetMonth != null && uiState.listeningSessions.isEmpty()
                            val heatmapMonth = targetMonth ?: uiState.currentMonth
                            LazyColumn(
                                state = subListState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalEdgeFade(
                                        listState = subListState,
                                        bottomEdgeInsetPx = { dockOverlayMetrics.bottomLineInsetPx(isTabScreen = true) },
                                    ),
                                contentPadding = PaddingValues(
                                    top = spacing.compact,
                                    bottom = contentPadding.calculateBottomPadding() + spacing.component,
                                ),
                                verticalArrangement = Arrangement.spacedBy(spacing.component),
                            ) {
                                if (!uiState.recordListeningHistory) {
                                    item(key = "stats_history_disabled_notice", contentType = "stats_notice") {
                                        VayuColorText(
                                            text = stringResource(R.string.stats_history_disabled_notice),
                                            style = typography.artistMetadata,
                                            color = { colors.secondaryText },
                                            modifier = Modifier
                                                .padding(horizontal = spacing.screenHorizontal)
                                                .graphicsLayer { alpha = streaksAlpha.value },
                                        )
                                    }
                                }
                                if (isMonthEmpty) {
                                    item(key = "stats_month_empty_notice", contentType = "stats_notice") {
                                        VayuColorText(
                                            text = stringResource(R.string.stats_no_data_for_month),
                                            style = typography.body,
                                            color = { colors.secondaryText },
                                            modifier = Modifier
                                                .padding(horizontal = spacing.screenHorizontal)
                                                .graphicsLayer { alpha = streaksAlpha.value },
                                        )
                                    }
                                }
                                item(key = "stats_listening_streaks", contentType = "stats_listening_streaks") {
                                    ListeningStreaksCard(
                                        stats = listeningStats.streaks,
                                        modifier = Modifier.graphicsLayer { alpha = streaksAlpha.value },
                                    )
                                }
                                item(key = "stats_listening_heatmap", contentType = "stats_listening_heatmap") {
                                    MonthlyHeatmapCard(
                                        month = heatmapMonth,
                                        sessions = uiState.listeningSessions,
                                        todayDate = uiState.todayDate,
                                        modifier = Modifier.graphicsLayer { alpha = streaksAlpha.value },
                                    )
                                }
                                item(key = "stats_peak_listening_hours", contentType = "stats_peak_listening_hours") {
                                    PeakListeningHoursCard(
                                        stats = listeningStats.peakHours,
                                        barGrowthFraction = { peakBarsGrowth.value },
                                        modifier = Modifier.graphicsLayer { alpha = peakHoursAlpha.value },
                                    )
                                }
                                item(key = "stats_skip_rate", contentType = "stats_skip_rate") {
                                    SkipRateCard(
                                        stats = listeningStats.skipRate,
                                        onOpenPostcard = viewModel::openSongPostcard,
                                        modifier = Modifier.graphicsLayer { alpha = streaksAlpha.value },
                                    )
                                }
                                val forgottenGems = listeningStats.forgottenGems
                                if (forgottenGems != null) {
                                    item(key = "stats_forgotten_gems", contentType = "stats_forgotten_gems") {
                                        ForgottenGemsCard(
                                            stats = forgottenGems,
                                            onOpenPostcard = viewModel::openSongPostcard,
                                            modifier = Modifier.graphicsLayer { alpha = streaksAlpha.value },
                                        )
                                    }
                                }
                                item(key = "stats_top_rotation", contentType = "stats_top_rotation") {
                                    TopRotationCard(
                                        stats = listeningStats.topRotation,
                                        selectedMetric = uiState.topRotationMetric,
                                        selectedRange = uiState.topRotationRange,
                                        onSelectMetric = viewModel::setTopRotationMetric,
                                        onSelectRange = viewModel::setTopRotationRange,
                                        onOpenPostcard = viewModel::openSongPostcard,
                                        modifier = Modifier.graphicsLayer { alpha = streaksAlpha.value },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    val activePostcard = uiState.activePostcard
    if (activePostcard != null) {
        SongPostcardSheet(
            state = activePostcard,
            onDismiss = viewModel::dismissSongPostcard,
            onSharingChanged = viewModel::setPostcardSharing,
        )
    }
}

@Composable
internal fun StatsCardContainer(
    title: String,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    val headingStyle = remember(typography.sectionHeading) {
        TextStyle(
            fontFamily = typography.sectionHeading.fontFamily,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
        )
    }

    SettingsCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.standard),
        ) {
            if (showTitle) {
                VayuColorText(
                    text = title,
                    style = headingStyle,
                    color = { colors.primaryText },
                    modifier = Modifier.semantics { heading() },
                )
            }
            content()
        }
    }
}

@Composable
private fun FootprintCard(
    stats: LibraryStatistics,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val intFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    val figureStyle = remember(typography.screenTitle) {
        TextStyle(
            fontFamily = typography.screenTitle.fontFamily,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val headlineStyle = remember(typography.body) {
        TextStyle(
            fontFamily = typography.body.fontFamily,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
    val secondaryStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    val tracksLabel = pluralStringResource(
        R.plurals.stats_tracks_count,
        stats.trackCount,
        intFmt.format(stats.trackCount),
    )
    val artistsLabel = pluralStringResource(
        R.plurals.stats_artists_count,
        stats.artistCount,
        intFmt.format(stats.artistCount),
    )

    StatsCardContainer(
        title = stringResource(R.string.stats_card_footprint),
        modifier = modifier,
    ) {
        VayuColorText(
            text = stats.playtime.headline,
            style = headlineStyle,
            color = { colors.primaryText },
        )
        VayuColorText(
            text = stats.playtime.detailedBreakdown,
            style = secondaryStyle,
            color = { colors.secondaryText },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {},
            ) {
                VayuColorText(
                    text = intFmt.format(stats.trackCount),
                    style = figureStyle,
                    color = { colors.accentText },
                )
                VayuColorText(
                    text = tracksLabel,
                    style = secondaryStyle,
                    color = { colors.secondaryText },
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {},
            ) {
                VayuColorText(
                    text = intFmt.format(stats.artistCount),
                    style = figureStyle,
                    color = { colors.accentText },
                )
                VayuColorText(
                    text = artistsLabel,
                    style = secondaryStyle,
                    color = { colors.secondaryText },
                )
            }
        }
    }
}

@Composable
private fun AudioQualityCard(
    stats: AudioQualityStats,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val motion = VayuThemeTokens.motion
    val intFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    val segmentColorMap = remember(
        colors.accent,
        colors.background,
        colors.primarySurface,
        colors.glassSurface,
        colors.isLight,
        colors.isDynamicPalette,
        colors.meshTopLeft,
        colors.meshTopRight,
        colors.meshBottomLeft,
        colors.meshBottomRight,
    ) {
        deriveDonutSegmentColorMap(colors)
    }

    val sweepProgress = remember { Animatable(if (motion.reducedMotion) 1f else 0f) }
    LaunchedEffect(motion.reducedMotion, stats.segments.isNotEmpty()) {
        if (motion.reducedMotion) {
            sweepProgress.snapTo(1f)
        } else if (stats.segments.isNotEmpty() && sweepProgress.value < 1f) {
            sweepProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = DONUT_SWEEP_DURATION_MS, easing = EaseOut),
            )
        }
    }

    val centerPercentStyle = remember(typography.sectionHeading) {
        TextStyle(
            fontFamily = typography.sectionHeading.fontFamily,
            fontSize = 20.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val labelStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val secondaryStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    val chartAccessibilitySummary = remember(stats) {
        val parts = stats.segments.joinToString(", ") { seg ->
            "${seg.bucket.label} ${seg.percentage}% (${seg.count})"
        }
        "${stats.losslessPercentage}% lossless. $parts"
    }

    StatsCardContainer(
        title = stringResource(R.string.stats_card_audio_quality),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .semantics { contentDescription = chartAccessibilitySummary },
                contentAlignment = Alignment.Center,
            ) {
                DonutRingCanvas(
                    segments = stats.segments,
                    segmentColors = segmentColorMap,
                    sweepFraction = { sweepProgress.value },
                    trackColor = colors.rail,
                    modifier = Modifier.fillMaxSize(),
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    VayuColorText(
                        text = "${intFmt.format(stats.losslessPercentage)}%",
                        style = centerPercentStyle,
                        color = { colors.primaryText },
                    )
                    VayuColorText(
                        text = "lossless",
                        style = secondaryStyle,
                        color = { colors.secondaryText },
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                stats.segments.forEach { seg ->
                    val segColor = segmentColorMap[seg.bucket] ?: colors.accent
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {},
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(segColor),
                        )
                        VayuColorText(
                            text = seg.bucket.label,
                            style = labelStyle,
                            color = { colors.primaryText },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        VayuColorText(
                            text = "${intFmt.format(seg.percentage)}% (${intFmt.format(seg.count)})",
                            style = secondaryStyle,
                            color = { colors.secondaryText },
                        )
                    }
                }
            }
        }

        val bitrateText = stats.averageBitrateKbps?.let { kbps ->
            "Average bitrate: ${intFmt.format(kbps)} kbps"
        } ?: "Average bitrate: -"
        VayuColorText(
            text = bitrateText,
            style = secondaryStyle,
            color = { colors.secondaryText },
        )

        if (stats.hasUnscannedBitrate) {
            VayuColorText(
                text = stringResource(R.string.stats_scanning_note),
                style = secondaryStyle,
                color = { colors.secondaryText },
            )
        }
    }
}

@Composable
private fun DonutRingCanvas(
    segments: List<AudioQualitySegment>,
    segmentColors: Map<AudioQualityBucket, Color>,
    sweepFraction: () -> Float,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val strokeWidthPx = 14.dp.toPx()
        val gapPx = 2.dp.toPx()
        val diameter = (minOf(size.width, size.height) - strokeWidthPx).coerceAtLeast(1f)
        val radius = diameter * 0.5f
        val topLeft = Offset(
            x = (size.width - diameter) * 0.5f,
            y = (size.height - diameter) * 0.5f,
        )
        val arcSize = Size(diameter, diameter)
        val stroke = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt)

        if (segments.isEmpty()) {
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke,
            )
            return@Canvas
        }

        val totalCount = segments.sumOf { it.count }.coerceAtLeast(1)
        val progress = sweepFraction().coerceIn(0f, 1f)
        val totalAnimatedSweep = 360f * progress
        val gapDeg = if (segments.size > 1 && radius > 0f) {
            Math.toDegrees((gapPx / radius).toDouble()).toFloat().coerceIn(0f, 6f)
        } else {
            0f
        }

        var cursorAngle = -90f
        for (segment in segments) {
            val rawSweep = (segment.count.toFloat() / totalCount.toFloat()) * totalAnimatedSweep
            val drawSweep = (rawSweep - gapDeg).coerceAtLeast(if (rawSweep > 0f) 1f else 0f)
            val segColor = segmentColors[segment.bucket] ?: trackColor
            if (drawSweep > 0f) {
                drawArc(
                    color = segColor,
                    startAngle = cursorAngle + gapDeg * 0.5f,
                    sweepAngle = drawSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke,
                )
            }
            cursorAngle += rawSweep
        }
    }
}

@Composable
private fun MusicalErasCard(
    stats: MusicalErasStats,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val intFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    val labelStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val secondaryStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    StatsCardContainer(
        title = stringResource(R.string.stats_card_musical_eras),
        modifier = modifier,
    ) {
        stats.topDecadeLabel?.let { topDecade ->
            VayuColorText(
                text = "Most of your music is from the $topDecade",
                style = labelStyle,
                color = { colors.accentText },
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            stats.rows.forEach { row ->
                val ratio = if (stats.maxCount > 0) {
                    (row.count.toFloat() / stats.maxCount.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                Column(
                    modifier = Modifier.semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VayuColorText(
                            text = row.label,
                            style = labelStyle,
                            color = { colors.primaryText },
                            modifier = Modifier.weight(1f),
                        )
                        VayuColorText(
                            text = "${intFmt.format(row.count)} (${intFmt.format(row.percentage)}%)",
                            style = secondaryStyle,
                            color = { colors.secondaryText },
                        )
                    }
                    StatsProportionBar(
                        fraction = ratio,
                        fillColor = if (row.decadeStart != null) colors.accent else colors.secondaryText,
                        trackColor = colors.rail,
                    )
                }
            }
        }

        if (stats.hasUnscannedYear) {
            VayuColorText(
                text = stringResource(R.string.stats_scanning_note),
                style = secondaryStyle,
                color = { colors.secondaryText },
            )
        }
    }
}

@Composable
private fun LengthExtremesCard(
    stats: LengthExtremesStats,
    onOpenPostcard: (trackId: Long, title: String, artist: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography

    val labelStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val valueStyle = remember(typography.body) {
        TextStyle(
            fontFamily = typography.body.fontFamily,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
    val secondaryStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    StatsCardContainer(
        title = stringResource(R.string.stats_card_length_extremes),
        modifier = modifier,
    ) {
        LengthStatRow(
            label = "Longest track",
            primaryValue = stats.longest?.title ?: "-",
            secondaryValue = stats.longest?.artist,
            duration = stats.longest?.formattedDuration,
            labelStyle = labelStyle,
            valueStyle = valueStyle,
            secondaryStyle = secondaryStyle,
            onPostcardClick = stats.longest?.let { track ->
                { onOpenPostcard(track.mediaStoreId, track.title, track.artist) }
            },
        )
        LengthStatRow(
            label = "Shortest track",
            primaryValue = stats.shortest?.title ?: "-",
            secondaryValue = stats.shortest?.artist,
            duration = stats.shortest?.formattedDuration,
            labelStyle = labelStyle,
            valueStyle = valueStyle,
            secondaryStyle = secondaryStyle,
            onPostcardClick = stats.shortest?.let { track ->
                { onOpenPostcard(track.mediaStoreId, track.title, track.artist) }
            },
        )
        LengthStatRow(
            label = "Average song length",
            primaryValue = stats.averageDurationFormatted ?: "-",
            secondaryValue = null,
            duration = null,
            labelStyle = labelStyle,
            valueStyle = valueStyle,
            secondaryStyle = secondaryStyle,
        )
        VayuColorText(
            text = "Tracks under 1 minute are ignored",
            style = secondaryStyle,
            color = { colors.secondaryText },
        )
    }
}

@Composable
private fun LengthStatRow(
    label: String,
    primaryValue: String,
    secondaryValue: String?,
    duration: String?,
    labelStyle: TextStyle,
    valueStyle: TextStyle,
    secondaryStyle: TextStyle,
    onPostcardClick: (() -> Unit)? = null,
) {
    val colors = VayuThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            VayuColorText(
                text = label,
                style = labelStyle,
                color = { colors.secondaryText },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    VayuColorText(
                        text = primaryValue,
                        style = valueStyle,
                        color = { colors.primaryText },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!secondaryValue.isNullOrBlank()) {
                        VayuColorText(
                            text = secondaryValue,
                            style = secondaryStyle,
                            color = { colors.secondaryText },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (!duration.isNullOrBlank()) {
                    VayuColorText(
                        text = duration,
                        style = valueStyle,
                        color = { colors.accentText },
                    )
                }
            }
        }
        if (onPostcardClick != null) {
            SongPostcardIconButton(onClick = onPostcardClick)
        }
    }
}

@Composable
private fun StorageHeavyweightsCard(
    stats: StorageHeavyweightsStats,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val intFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    val sectionLabelStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val rowTitleStyle = remember(typography.body) {
        TextStyle(
            fontFamily = typography.body.fontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val secondaryStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    val totalSizeFormatted = remember(stats.totalKnownSizeBytes, context) {
        Formatter.formatShortFileSize(context, stats.totalKnownSizeBytes)
    }

    StatsCardContainer(
        title = stringResource(R.string.stats_card_storage_heavyweights),
        modifier = modifier,
    ) {
        VayuColorText(
            text = "Total library size: $totalSizeFormatted",
            style = secondaryStyle,
            color = { colors.secondaryText },
        )

        if (stats.topArtists.isNotEmpty()) {
            VayuColorText(
                text = "Top artists",
                style = sectionLabelStyle,
                color = { colors.accentText },
            )
            val maxArtistSize = stats.topArtists.first().totalSizeBytes.coerceAtLeast(1L)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                stats.topArtists.forEach { artist ->
                    val sizeText = Formatter.formatShortFileSize(context, artist.totalSizeBytes)
                    val ratio = (artist.totalSizeBytes.toFloat() / maxArtistSize.toFloat()).coerceIn(0f, 1f)
                    StorageHeavyweightRow(
                        title = artist.name,
                        subtitle = null,
                        sizeAndShare = "$sizeText · ${intFmt.format(artist.sharePercentage)}%",
                        barFraction = ratio,
                        titleStyle = rowTitleStyle,
                        secondaryStyle = secondaryStyle,
                    )
                }
            }
        }

        if (stats.topAlbums.isNotEmpty()) {
            VayuColorText(
                text = "Top albums",
                style = sectionLabelStyle,
                color = { colors.accentText },
            )
            val maxAlbumSize = stats.topAlbums.first().totalSizeBytes.coerceAtLeast(1L)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                stats.topAlbums.forEach { album ->
                    val sizeText = Formatter.formatShortFileSize(context, album.totalSizeBytes)
                    val ratio = (album.totalSizeBytes.toFloat() / maxAlbumSize.toFloat()).coerceIn(0f, 1f)
                    StorageHeavyweightRow(
                        title = album.title,
                        subtitle = album.artist,
                        sizeAndShare = "$sizeText · ${intFmt.format(album.sharePercentage)}%",
                        barFraction = ratio,
                        titleStyle = rowTitleStyle,
                        secondaryStyle = secondaryStyle,
                    )
                }
            }
        }

        if (stats.hasUnknownSize) {
            VayuColorText(
                text = stringResource(R.string.stats_scanning_note),
                style = secondaryStyle,
                color = { colors.secondaryText },
            )
        }
    }
}

@Composable
private fun StorageHeavyweightRow(
    title: String,
    subtitle: String?,
    sizeAndShare: String,
    barFraction: Float,
    titleStyle: TextStyle,
    secondaryStyle: TextStyle,
) {
    val colors = VayuThemeTokens.colors
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                VayuColorText(
                    text = title,
                    style = titleStyle,
                    color = { colors.primaryText },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    VayuColorText(
                        text = subtitle,
                        style = secondaryStyle,
                        color = { colors.secondaryText },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            VayuColorText(
                text = sizeAndShare,
                style = secondaryStyle,
                color = { colors.secondaryText },
            )
        }
        StatsProportionBar(
            fraction = barFraction,
            fillColor = colors.accent,
            trackColor = colors.rail,
        )
    }
}

@Composable
private fun ListeningStreaksCard(
    stats: ListeningStreaksStats,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val intFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    val bigFigureStyle = remember(typography.screenTitle) {
        TextStyle(
            fontFamily = typography.screenTitle.fontFamily,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val subFigureStyle = remember(typography.sectionHeading) {
        TextStyle(
            fontFamily = typography.sectionHeading.fontFamily,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val secondaryStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }
    val initialStyle = remember(typography.supportingLabel) {
        TextStyle(
            fontFamily = typography.supportingLabel.fontFamily,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val initialTodayStyle = remember(typography.supportingLabel) {
        TextStyle(
            fontFamily = typography.supportingLabel.fontFamily,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Bold,
        )
    }

    StatsCardContainer(
        title = stringResource(R.string.stats_card_listening_streaks),
        modifier = modifier,
    ) {
        if (!stats.hasEnoughData) {
            VayuColorText(
                text = stringResource(R.string.stats_thin_data_placeholder),
                style = secondaryStyle,
                color = { colors.secondaryText },
            )
            return@StatsCardContainer
        }

        val currentStreakText = pluralStringResource(
            R.plurals.stats_streak_days,
            stats.currentStreak,
            intFmt.format(stats.currentStreak),
        )
        Column(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            VayuColorText(
                text = currentStreakText,
                style = bigFigureStyle,
                color = { colors.accentText },
            )
            VayuColorText(
                text = stringResource(R.string.stats_current_streak_caption),
                style = secondaryStyle,
                color = { colors.secondaryText },
            )
            if (stats.currentStreak == 0) {
                Spacer(modifier = Modifier.height(2.dp))
                VayuColorText(
                    text = stringResource(R.string.stats_zero_streak_prompt),
                    style = secondaryStyle,
                    color = { colors.secondaryText },
                )
            }
        }

        val bestStreakText = pluralStringResource(
            R.plurals.stats_streak_days,
            stats.bestStreak,
            intFmt.format(stats.bestStreak),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                VayuColorText(
                    text = bestStreakText,
                    style = subFigureStyle,
                    color = { colors.primaryText },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                VayuColorText(
                    text = stringResource(R.string.stats_best_streak_caption),
                    style = secondaryStyle,
                    color = { colors.secondaryText },
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                VayuColorText(
                    text = intFmt.format(stats.totalListeningDays),
                    style = subFigureStyle,
                    color = { colors.primaryText },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                VayuColorText(
                    text = stringResource(R.string.stats_total_listening_days_caption),
                    style = secondaryStyle,
                    color = { colors.secondaryText },
                )
            }
        }

        val last7Summary = pluralStringResource(
            R.plurals.stats_last_7_days_summary,
            stats.listenedDaysInLast7,
            intFmt.format(stats.listenedDaysInLast7),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VayuColorText(
                text = last7Summary,
                style = secondaryStyle,
                color = { colors.secondaryText },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics {},
                verticalAlignment = Alignment.CenterVertically,
            ) {
                stats.last7Days.forEach { day ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .then(
                                    if (day.isListeningDay) {
                                        Modifier.background(colors.accent)
                                    } else {
                                        Modifier.border(
                                            width = 1.5.dp,
                                            color = colors.secondaryText.copy(alpha = 0.55f),
                                            shape = CircleShape,
                                        )
                                    },
                                ),
                        )
                        VayuColorText(
                            text = day.weekdayInitial,
                            style = if (day.isToday) initialTodayStyle else initialStyle,
                            color = { if (day.isToday) colors.primaryText else colors.secondaryText },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PeakListeningHoursCard(
    stats: PeakListeningHoursStats,
    barGrowthFraction: () -> Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val is24Hour = DateFormat.is24HourFormat(context)
    val locale = Locale.getDefault()

    val habitTitleStyle = remember(typography.screenTitle) {
        TextStyle(
            fontFamily = typography.screenTitle.fontFamily,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val summaryStyle = remember(typography.body) {
        TextStyle(
            fontFamily = typography.body.fontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val secondaryStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }
    val axisLabelStyle = remember(typography.supportingLabel) {
        TextStyle(
            fontFamily = typography.supportingLabel.fontFamily,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    StatsCardContainer(
        title = stringResource(R.string.stats_card_peak_listening_hours),
        modifier = modifier,
    ) {
        if (!stats.hasEnoughData) {
            VayuColorText(
                text = stringResource(R.string.stats_thin_data_placeholder),
                style = secondaryStyle,
                color = { colors.secondaryText },
            )
            return@StatsCardContainer
        }

        val habitLabel = when (stats.habitBlock) {
            ListeningHabitBlock.EARLY_BIRD -> stringResource(R.string.stats_habit_early_bird)
            ListeningHabitBlock.DAYTIME_LISTENER -> stringResource(R.string.stats_habit_daytime_listener)
            ListeningHabitBlock.EVENING_LISTENER -> stringResource(R.string.stats_habit_evening_listener)
            ListeningHabitBlock.NIGHT_OWL -> stringResource(R.string.stats_habit_night_owl)
        }
        val peakHourLabel = remember(stats.peakHour, is24Hour, locale) {
            formatHourLabel(stats.peakHour, is24Hour, locale)
        }
        val axisLabels = remember(is24Hour, locale) {
            listOf(0, 6, 12, 18).map { formatHourLabel(it, is24Hour, locale) }
        }
        val peakSummaryText = stringResource(R.string.stats_peak_hour_summary, peakHourLabel)
        val chartDescription = stringResource(R.string.stats_peak_hours_chart_cd, peakHourLabel)

        Column(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            VayuColorText(
                text = habitLabel,
                style = habitTitleStyle,
                color = { colors.accentText },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            VayuColorText(
                text = peakSummaryText,
                style = summaryStyle,
                color = { colors.primaryText },
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .semantics { contentDescription = chartDescription },
            ) {
                val growth = barGrowthFraction().coerceIn(0f, 1f)
                val slotWidth = size.width / 24f
                val barWidth = (slotWidth * 0.54f).coerceIn(2.dp.toPx(), 10.dp.toPx())
                val minBarHeight = 3.dp.toPx()
                val maxBarHeight = size.height
                val corner = CornerRadius(barWidth * 0.5f, barWidth * 0.5f)
                val peakColor = colors.accent
                val dimmedColor = colors.accent.copy(alpha = 0.36f)
                val emptyColor = colors.rail
                val maxMinutes = stats.maxHourlyMinutes

                for (hour in 0 until 24) {
                    val minutes = stats.hourlyMinutes[hour]
                    val ratio = if (maxMinutes > 0.0) {
                        (minutes / maxMinutes).toFloat().coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val targetHeight = if (minutes > 0.0) {
                        minBarHeight + (maxBarHeight - minBarHeight) * ratio
                    } else {
                        minBarHeight
                    }
                    val barHeight = (targetHeight * growth).coerceAtLeast(minBarHeight)
                    val x = hour * slotWidth + (slotWidth - barWidth) * 0.5f
                    val y = maxBarHeight - barHeight
                    val barColor = when {
                        hour == stats.peakHour && minutes > 0.0 -> peakColor
                        minutes > 0.0 -> dimmedColor
                        else -> emptyColor
                    }
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = corner,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics {},
                verticalAlignment = Alignment.CenterVertically,
            ) {
                axisLabels.forEach { label ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        VayuColorText(
                            text = label,
                            style = axisLabelStyle,
                            color = { colors.secondaryText },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkipRateCard(
    stats: SkipRateStats,
    onOpenPostcard: (trackId: Long, title: String, artist: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val intFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    val bigFigureStyle = remember(typography.screenTitle) {
        TextStyle(
            fontFamily = typography.screenTitle.fontFamily,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val sectionLabelStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val rowTitleStyle = remember(typography.body) {
        TextStyle(
            fontFamily = typography.body.fontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val rowPercentStyle = remember(typography.body) {
        TextStyle(
            fontFamily = typography.body.fontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val secondaryStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    StatsCardContainer(
        title = stringResource(R.string.stats_card_skip_rate),
        modifier = modifier,
    ) {
        if (!stats.hasEnoughData) {
            VayuColorText(
                text = stringResource(R.string.stats_thin_data_placeholder),
                style = secondaryStyle,
                color = { colors.secondaryText },
            )
            return@StatsCardContainer
        }

        Column(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            VayuColorText(
                text = "${intFmt.format(stats.overallSkipPercentage)}%",
                style = bigFigureStyle,
                color = { colors.accentText },
            )
            VayuColorText(
                text = stringResource(
                    R.string.stats_skip_rate_summary,
                    intFmt.format(stats.skippedSessionCount),
                    intFmt.format(stats.totalSessionCount),
                ),
                style = secondaryStyle,
                color = { colors.secondaryText },
            )
        }

        SkipRateListSection(
            heading = stringResource(R.string.stats_most_skipped),
            items = stats.mostSkipped,
            intFmt = intFmt,
            sectionLabelStyle = sectionLabelStyle,
            rowTitleStyle = rowTitleStyle,
            rowPercentStyle = rowPercentStyle,
            secondaryStyle = secondaryStyle,
            onOpenPostcard = onOpenPostcard,
        )

        SkipRateListSection(
            heading = stringResource(R.string.stats_most_finished),
            items = stats.mostFinished,
            intFmt = intFmt,
            sectionLabelStyle = sectionLabelStyle,
            rowTitleStyle = rowTitleStyle,
            rowPercentStyle = rowPercentStyle,
            secondaryStyle = secondaryStyle,
            onOpenPostcard = onOpenPostcard,
        )
    }
}

@Composable
private fun SkipRateListSection(
    heading: String,
    items: List<SkipRateItem>,
    intFmt: NumberFormat,
    sectionLabelStyle: TextStyle,
    rowTitleStyle: TextStyle,
    rowPercentStyle: TextStyle,
    secondaryStyle: TextStyle,
    onOpenPostcard: (trackId: Long, title: String, artist: String) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        VayuColorText(
            text = heading,
            style = sectionLabelStyle,
            color = { colors.accentText },
        )
        if (items.isEmpty()) {
            VayuColorText(
                text = stringResource(R.string.stats_skip_rate_empty_list),
                style = secondaryStyle,
                color = { colors.secondaryText },
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.forEach { item ->
                    val trackId = item.trackId
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .semantics(mergeDescendants = true) {},
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                VayuColorText(
                                    text = item.title,
                                    style = rowTitleStyle,
                                    color = { colors.primaryText },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                VayuColorText(
                                    text = item.artist,
                                    style = secondaryStyle,
                                    color = { colors.secondaryText },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                VayuColorText(
                                    text = "${intFmt.format(item.percentage)}%",
                                    style = rowPercentStyle,
                                    color = { colors.accentText },
                                )
                                VayuColorText(
                                    text = pluralStringResource(
                                        R.plurals.stats_listens_count,
                                        item.sessionCount,
                                        intFmt.format(item.sessionCount),
                                    ),
                                    style = secondaryStyle,
                                    color = { colors.secondaryText },
                                )
                            }
                        }
                        if (trackId != null && trackId > 0L) {
                            SongPostcardIconButton(
                                onClick = { onOpenPostcard(trackId, item.title, item.artist) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForgottenGemsCard(
    stats: ForgottenGemsStats,
    onOpenPostcard: (trackId: Long, title: String, artist: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val intFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    val headlineStyle = remember(typography.screenTitle) {
        TextStyle(
            fontFamily = typography.screenTitle.fontFamily,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val rowTitleStyle = remember(typography.body) {
        TextStyle(
            fontFamily = typography.body.fontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val secondaryStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    StatsCardContainer(
        title = stringResource(R.string.stats_card_forgotten_gems),
        modifier = modifier,
    ) {
        if (!stats.hasEnoughData) {
            VayuColorText(
                text = stringResource(R.string.stats_thin_data_placeholder),
                style = secondaryStyle,
                color = { colors.secondaryText },
            )
            return@StatsCardContainer
        }

        if (stats.totalQualifyingCount == 0) {
            VayuColorText(
                text = stringResource(R.string.stats_forgotten_gems_none),
                style = rowTitleStyle,
                color = { colors.primaryText },
            )
        } else {
            VayuColorText(
                text = pluralStringResource(
                    R.plurals.stats_forgotten_songs_waiting,
                    stats.totalQualifyingCount,
                    intFmt.format(stats.totalQualifyingCount),
                ),
                style = headlineStyle,
                color = { colors.accentText },
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                stats.items.forEach { item ->
                    val addedAgoText = when (item.age.unit) {
                        ForgottenAgeUnit.DAYS -> pluralStringResource(
                            R.plurals.stats_added_days_ago,
                            item.age.count,
                            intFmt.format(item.age.count),
                        )
                        ForgottenAgeUnit.MONTHS -> pluralStringResource(
                            R.plurals.stats_added_months_ago,
                            item.age.count,
                            intFmt.format(item.age.count),
                        )
                        ForgottenAgeUnit.YEARS -> pluralStringResource(
                            R.plurals.stats_added_years_ago,
                            item.age.count,
                            intFmt.format(item.age.count),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .semantics(mergeDescendants = true) {},
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            VayuColorText(
                                text = item.title,
                                style = rowTitleStyle,
                                color = { colors.primaryText },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            VayuColorText(
                                text = item.artist,
                                style = secondaryStyle,
                                color = { colors.secondaryText },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            VayuColorText(
                                text = addedAgoText,
                                style = secondaryStyle,
                                color = { colors.secondaryText },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        SongPostcardIconButton(
                            onClick = { onOpenPostcard(item.mediaStoreId, item.title, item.artist) },
                        )
                    }
                }
            }
        }

        VayuColorText(
            text = stringResource(R.string.stats_forgotten_since, stats.listeningSinceDateFormatted),
            style = secondaryStyle,
            color = { colors.secondaryText },
        )
    }
}

@Composable
private fun TopRotationCard(
    stats: TopRotationStats,
    selectedMetric: TopRotationMetric,
    selectedRange: TopRotationRange,
    onSelectMetric: (TopRotationMetric) -> Unit,
    onSelectRange: (TopRotationRange) -> Unit,
    onOpenPostcard: (trackId: Long, title: String, artist: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val motion = VayuThemeTokens.motion

    val sectionLabelStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val rowTitleStyle = remember(typography.body) {
        TextStyle(
            fontFamily = typography.body.fontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val rankStyle = remember(typography.body) {
        TextStyle(
            fontFamily = typography.body.fontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val secondaryStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    StatsCardContainer(
        title = stringResource(R.string.stats_card_top_rotation),
        modifier = modifier,
    ) {
        if (!stats.hasEnoughData) {
            VayuColorText(
                text = stringResource(R.string.stats_thin_data_placeholder),
                style = secondaryStyle,
                color = { colors.secondaryText },
            )
            return@StatsCardContainer
        }

        val metricCd = stringResource(R.string.stats_rotation_metric_cd)
        val rangeCd = stringResource(R.string.stats_rotation_range_cd)
        val metricOptions = listOf(
            stringResource(R.string.stats_rotation_plays),
            stringResource(R.string.stats_rotation_minutes),
        )
        val rangeOptions = listOf(
            stringResource(R.string.stats_rotation_all_time),
            stringResource(R.string.stats_rotation_last_30_days),
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VayuSegmentedSelector(
                options = metricOptions,
                selectedIndex = if (selectedMetric == TopRotationMetric.PLAYS) 0 else 1,
                onSelect = { idx ->
                    onSelectMetric(if (idx == 0) TopRotationMetric.PLAYS else TopRotationMetric.MINUTES)
                },
                modifier = Modifier.semantics { contentDescription = metricCd },
            )
            VayuSegmentedSelector(
                options = rangeOptions,
                selectedIndex = if (selectedRange == TopRotationRange.ALL_TIME) 0 else 1,
                onSelect = { idx ->
                    onSelectRange(if (idx == 0) TopRotationRange.ALL_TIME else TopRotationRange.LAST_30_DAYS)
                },
                modifier = Modifier.semantics { contentDescription = rangeCd },
            )
        }

        Crossfade(
            targetState = stats,
            animationSpec = if (motion.reducedMotion) snap() else tween(durationMillis = TOP_ROTATION_CROSSFADE_MS),
            label = "topRotationCrossfade",
        ) { currentStats ->
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                TopRotationSection(
                    heading = stringResource(R.string.stats_rotation_tracks),
                    rows = currentStats.tracks,
                    sectionLabelStyle = sectionLabelStyle,
                    rankStyle = rankStyle,
                    rowTitleStyle = rowTitleStyle,
                    secondaryStyle = secondaryStyle,
                    onOpenPostcard = onOpenPostcard,
                )
                TopRotationSection(
                    heading = stringResource(R.string.stats_rotation_artists),
                    rows = currentStats.artists,
                    sectionLabelStyle = sectionLabelStyle,
                    rankStyle = rankStyle,
                    rowTitleStyle = rowTitleStyle,
                    secondaryStyle = secondaryStyle,
                )
                TopRotationSection(
                    heading = stringResource(R.string.stats_rotation_genres),
                    rows = currentStats.genres,
                    sectionLabelStyle = sectionLabelStyle,
                    rankStyle = rankStyle,
                    rowTitleStyle = rowTitleStyle,
                    secondaryStyle = secondaryStyle,
                )
            }
        }
    }
}

@Composable
private fun TopRotationSection(
    heading: String,
    rows: List<TopRotationRow>,
    sectionLabelStyle: TextStyle,
    rankStyle: TextStyle,
    rowTitleStyle: TextStyle,
    secondaryStyle: TextStyle,
    onOpenPostcard: ((trackId: Long, title: String, artist: String) -> Unit)? = null,
) {
    val colors = VayuThemeTokens.colors
    val intFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        VayuColorText(
            text = heading,
            style = sectionLabelStyle,
            color = { colors.accentText },
        )
        if (rows.isEmpty()) {
            VayuColorText(
                text = stringResource(R.string.stats_rotation_empty_list),
                style = secondaryStyle,
                color = { colors.secondaryText },
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { row ->
                    val barPercent = (row.fractionOfTop * 100f).roundToInt().coerceIn(0, 100)
                    val barCd = stringResource(R.string.stats_rotation_bar_cd, barPercent)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {},
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                VayuColorText(
                                    text = intFmt.format(row.rank),
                                    style = rankStyle,
                                    color = { colors.accentText },
                                    modifier = Modifier.widthIn(min = 20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    VayuColorText(
                                        text = row.name,
                                        style = rowTitleStyle,
                                        color = { colors.primaryText },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (!row.subtitle.isNullOrBlank()) {
                                        VayuColorText(
                                            text = row.subtitle,
                                            style = secondaryStyle,
                                            color = { colors.secondaryText },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                VayuColorText(
                                    text = row.formattedValue,
                                    style = secondaryStyle,
                                    color = { colors.secondaryText },
                                )
                            }
                            val trackId = row.trackId
                            if (onOpenPostcard != null && trackId != null && trackId > 0L) {
                                SongPostcardIconButton(
                                    onClick = { onOpenPostcard(trackId, row.name, row.subtitle.orEmpty()) },
                                )
                            }
                        }
                        StatsProportionBar(
                            fraction = row.fractionOfTop,
                            fillColor = colors.accent,
                            trackColor = colors.rail,
                            barDescription = barCd,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthPickerCard(
    monthlyStats: MonthlyStatistics,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val locale = Locale.getDefault()
    val canGoPrevious = monthlyStats.selectedMonth > monthlyStats.earliestMonth
    val canGoNext = monthlyStats.selectedMonth < monthlyStats.latestMonth
    val monthLabel = remember(monthlyStats.selectedMonth, locale) {
        formatMonthPickerLabel(monthlyStats.selectedMonth, locale)
    }

    val labelStyle = remember(typography.sectionHeading) {
        TextStyle(
            fontFamily = typography.sectionHeading.fontFamily,
            fontSize = 17.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }

    SettingsCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MonthPickerArrowButton(
                icon = VayuIcons.ChevronLeft,
                contentDescription = stringResource(R.string.stats_month_prev_cd),
                enabled = canGoPrevious,
                onClick = onPreviousMonth,
            )
            VayuColorText(
                text = monthLabel,
                style = labelStyle,
                color = { colors.primaryText },
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
            )
            MonthPickerArrowButton(
                icon = VayuIcons.ChevronRight,
                contentDescription = stringResource(R.string.stats_month_next_cd),
                enabled = canGoNext,
                onClick = onNextMonth,
            )
        }
    }
}

@Composable
private fun MonthPickerArrowButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .pressScale(interactionSource, enabled = enabled)
            .clip(CircleShape)
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        VayuTintedIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = { colors.primaryText },
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
internal fun MonthlyListeningCard(
    selectedMonth: YearMonth,
    stats: MonthlyListeningStats,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val motion = VayuThemeTokens.motion
    val intFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    val bigFigureStyle = remember(typography.screenTitle) {
        TextStyle(
            fontFamily = typography.screenTitle.fontFamily,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val labelStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val valueStyle = remember(typography.body) {
        TextStyle(
            fontFamily = typography.body.fontFamily,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
    val secondaryStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }
    val noteStyle = remember(typography.supportingLabel) {
        TextStyle(
            fontFamily = typography.supportingLabel.fontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    StatsCardContainer(
        title = stringResource(R.string.stats_card_monthly_listening),
        modifier = modifier,
    ) {
        Crossfade(
            targetState = selectedMonth to stats,
            animationSpec = if (motion.reducedMotion) snap() else tween(durationMillis = MONTHLY_CROSSFADE_MS),
            label = "monthlyListeningCrossfade",
        ) { (_, currentStats) ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!currentStats.hasData) {
                    VayuColorText(
                        text = stringResource(
                            if (currentStats.isCurrentMonth) {
                                R.string.stats_thin_data_placeholder
                            } else {
                                R.string.stats_monthly_empty_past
                            },
                        ),
                        style = secondaryStyle,
                        color = { colors.secondaryText },
                    )
                    return@Column
                }

                Column(
                    modifier = Modifier.semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    VayuColorText(
                        text = currentStats.formattedTotalTime,
                        style = bigFigureStyle,
                        color = { colors.accentText },
                    )
                    val delta = currentStats.comparisonPercent
                    if (delta != null) {
                        val comparisonText = when {
                            delta > 0 -> stringResource(
                                R.string.stats_monthly_compare_up,
                                intFmt.format(delta),
                            )
                            delta < 0 -> stringResource(
                                R.string.stats_monthly_compare_down,
                                intFmt.format(delta),
                            )
                            else -> stringResource(R.string.stats_monthly_compare_same)
                        }
                        VayuColorText(
                            text = comparisonText,
                            style = secondaryStyle,
                            color = { colors.secondaryText },
                        )
                        if (currentStats.isPreviousMonthPartlyRecorded) {
                            VayuColorText(
                                text = stringResource(R.string.stats_monthly_last_month_partly),
                                style = noteStyle,
                                color = { colors.secondaryText },
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    VayuColorText(
                        text = stringResource(R.string.stats_monthly_active_days_label),
                        style = labelStyle,
                        color = { colors.secondaryText },
                    )
                    val activeDaysText = pluralStringResource(
                        id = if (currentStats.isCurrentMonth) {
                            R.plurals.stats_monthly_active_days_current
                        } else {
                            R.plurals.stats_monthly_active_days_past
                        },
                        count = currentStats.activeDaysDenominator,
                        intFmt.format(currentStats.activeDaysCount),
                        intFmt.format(currentStats.activeDaysDenominator),
                    )
                    VayuColorText(
                        text = activeDaysText,
                        style = valueStyle,
                        color = { colors.primaryText },
                    )
                }

                val mostActive = currentStats.mostActiveDay
                if (mostActive != null) {
                    Column(
                        modifier = Modifier.semantics(mergeDescendants = true) {},
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        VayuColorText(
                            text = stringResource(R.string.stats_monthly_most_active_day_label),
                            style = labelStyle,
                            color = { colors.secondaryText },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            VayuColorText(
                                text = mostActive.formattedDate,
                                style = valueStyle,
                                color = { colors.primaryText },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            VayuColorText(
                                text = mostActive.formattedDuration,
                                style = valueStyle,
                                color = { colors.accentText },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MonthlyObsessionCard(
    selectedMonth: YearMonth,
    isCurrentMonth: Boolean,
    stats: MonthlyObsessionStats,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val motion = VayuThemeTokens.motion
    val intFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    val bigFigureStyle = remember(typography.screenTitle) {
        TextStyle(
            fontFamily = typography.screenTitle.fontFamily,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val labelStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val sectionLabelStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val valueStyle = remember(typography.body) {
        TextStyle(
            fontFamily = typography.body.fontFamily,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
    val secondaryStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    StatsCardContainer(
        title = stringResource(R.string.stats_card_monthly_obsession),
        modifier = modifier,
    ) {
        Crossfade(
            targetState = selectedMonth to stats,
            animationSpec = if (motion.reducedMotion) snap() else tween(durationMillis = MONTHLY_CROSSFADE_MS),
            label = "monthlyObsessionCrossfade",
        ) { (_, currentStats) ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!currentStats.hasData) {
                    VayuColorText(
                        text = stringResource(
                            if (isCurrentMonth) {
                                R.string.stats_thin_data_placeholder
                            } else {
                                R.string.stats_monthly_empty_past
                            },
                        ),
                        style = secondaryStyle,
                        color = { colors.secondaryText },
                    )
                    return@Column
                }

                MonthlyObsessionRow(
                    heading = stringResource(R.string.stats_monthly_most_played_day_label),
                    item = currentStats.mostPlayedInDay,
                    periodText = currentStats.mostPlayedInDay?.formattedPeriodLabel,
                    intFmt = intFmt,
                    labelStyle = labelStyle,
                    valueStyle = valueStyle,
                    secondaryStyle = secondaryStyle,
                )

                MonthlyObsessionRow(
                    heading = stringResource(R.string.stats_monthly_most_played_week_label),
                    item = currentStats.mostPlayedInWeek,
                    periodText = currentStats.mostPlayedInWeek?.let {
                        stringResource(R.string.stats_monthly_week_of, it.formattedPeriodLabel)
                    },
                    intFmt = intFmt,
                    labelStyle = labelStyle,
                    valueStyle = valueStyle,
                    secondaryStyle = secondaryStyle,
                )

                Column(
                    modifier = Modifier.semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    VayuColorText(
                        text = stringResource(R.string.stats_monthly_repeat_days_label),
                        style = sectionLabelStyle,
                        color = { colors.accentText },
                    )
                    VayuColorText(
                        text = pluralStringResource(
                            R.plurals.stats_monthly_repeats_count,
                            currentStats.totalRepeats,
                            intFmt.format(currentStats.totalRepeats),
                        ),
                        style = bigFigureStyle,
                        color = { colors.accentText },
                    )
                    if (currentStats.totalRepeats == 0) {
                        VayuColorText(
                            text = stringResource(R.string.stats_monthly_no_loops),
                            style = secondaryStyle,
                            color = { colors.secondaryText },
                        )
                    } else {
                        VayuColorText(
                            text = pluralStringResource(
                                R.plurals.stats_monthly_on_days,
                                currentStats.repeatDaysCount,
                                intFmt.format(currentStats.repeatDaysCount),
                            ),
                            style = valueStyle,
                            color = { colors.primaryText },
                        )
                        val mostLooped = currentStats.mostLooped
                        if (mostLooped != null) {
                            VayuColorText(
                                text = pluralStringResource(
                                    R.plurals.stats_monthly_most_looped,
                                    mostLooped.repeatCount,
                                    mostLooped.title,
                                    intFmt.format(mostLooped.repeatCount),
                                ),
                                style = secondaryStyle,
                                color = { colors.secondaryText },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyObsessionRow(
    heading: String,
    item: com.example.vayu.core.model.MonthlyObsessionItem?,
    periodText: String?,
    intFmt: NumberFormat,
    labelStyle: TextStyle,
    valueStyle: TextStyle,
    secondaryStyle: TextStyle,
) {
    val colors = VayuThemeTokens.colors
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        VayuColorText(
            text = heading,
            style = labelStyle,
            color = { colors.secondaryText },
        )
        if (item == null || periodText == null) {
            VayuColorText(
                text = stringResource(R.string.stats_monthly_nothing_stands_out),
                style = secondaryStyle,
                color = { colors.secondaryText },
            )
        } else {
            VayuColorText(
                text = item.title,
                style = valueStyle,
                color = { colors.primaryText },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            VayuColorText(
                text = item.artist,
                style = secondaryStyle,
                color = { colors.secondaryText },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val playsText = pluralStringResource(
                R.plurals.stats_monthly_plays_count,
                item.playCount,
                intFmt.format(item.playCount),
            )
            VayuColorText(
                text = "$periodText · $playsText",
                style = secondaryStyle,
                color = { colors.accentText },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun MonthlyFreshAndDiscoveryCard(
    selectedMonth: YearMonth,
    isCurrentMonth: Boolean,
    stats: MonthlyFreshAndDiscoveryStats,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val motion = VayuThemeTokens.motion
    val intFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    val (discoveryColor, comfortColor) = remember(
        colors.accent,
        colors.background,
        colors.primarySurface,
        colors.glassSurface,
        colors.isLight,
        colors.isDynamicPalette,
        colors.meshTopLeft,
        colors.meshTopRight,
        colors.meshBottomLeft,
        colors.meshBottomRight,
    ) {
        deriveDiscoveryComfortColors(colors)
    }

    val barGrowth = remember { Animatable(if (motion.reducedMotion || stats.discovery.hasEnoughData) 1f else 0f) }
    LaunchedEffect(motion.reducedMotion, stats.discovery.hasEnoughData) {
        if (motion.reducedMotion) {
            barGrowth.snapTo(1f)
        } else if (stats.discovery.hasEnoughData && barGrowth.value < 1f) {
            barGrowth.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = DISCOVERY_BAR_DURATION_MS, easing = EaseOut),
            )
        }
    }

    val bigFigureStyle = remember(typography.screenTitle) {
        TextStyle(
            fontFamily = typography.screenTitle.fontFamily,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val sectionLabelStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val labelStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val valueStyle = remember(typography.body) {
        TextStyle(
            fontFamily = typography.body.fontFamily,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
    val secondaryStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }
    val noteStyle = remember(typography.supportingLabel) {
        TextStyle(
            fontFamily = typography.supportingLabel.fontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    StatsCardContainer(
        title = stringResource(R.string.stats_card_monthly_fresh_discovery),
        modifier = modifier,
    ) {
        Crossfade(
            targetState = selectedMonth to stats,
            animationSpec = if (motion.reducedMotion) snap() else tween(durationMillis = MONTHLY_CROSSFADE_MS),
            label = "monthlyFreshDiscoveryCrossfade",
        ) { (_, currentStats) ->
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(
                    modifier = Modifier.semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    VayuColorText(
                        text = stringResource(R.string.stats_monthly_fresh_additions_label),
                        style = sectionLabelStyle,
                        color = { colors.accentText },
                    )
                    VayuColorText(
                        text = pluralStringResource(
                            R.plurals.stats_monthly_new_songs_count,
                            currentStats.freshCount,
                            intFmt.format(currentStats.freshCount),
                        ),
                        style = bigFigureStyle,
                        color = { colors.accentText },
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    VayuColorText(
                        text = stringResource(R.string.stats_monthly_most_played_new_song_label),
                        style = labelStyle,
                        color = { colors.secondaryText },
                    )
                    val topNew = currentStats.mostPlayedNewSong
                    if (topNew == null) {
                        VayuColorText(
                            text = stringResource(
                                if (isCurrentMonth) {
                                    R.string.stats_monthly_no_plays_new_current
                                } else {
                                    R.string.stats_monthly_no_plays_new_past
                                },
                            ),
                            style = secondaryStyle,
                            color = { colors.secondaryText },
                        )
                    } else {
                        VayuColorText(
                            text = topNew.title,
                            style = valueStyle,
                            color = { colors.primaryText },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        VayuColorText(
                            text = topNew.artist,
                            style = secondaryStyle,
                            color = { colors.secondaryText },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        VayuColorText(
                            text = pluralStringResource(
                                R.plurals.stats_monthly_plays_count,
                                topNew.playCount,
                                intFmt.format(topNew.playCount),
                            ),
                            style = secondaryStyle,
                            color = { colors.accentText },
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VayuColorText(
                        text = stringResource(R.string.stats_monthly_discovery_comfort_label),
                        style = sectionLabelStyle,
                        color = { colors.accentText },
                    )
                    val discovery = currentStats.discovery
                    if (!discovery.hasEnoughData) {
                        VayuColorText(
                            text = stringResource(
                                if (isCurrentMonth) {
                                    R.string.stats_thin_data_placeholder
                                } else {
                                    R.string.stats_monthly_not_enough_plays_past
                                },
                            ),
                            style = secondaryStyle,
                            color = { colors.secondaryText },
                        )
                    } else {
                        val barCd = stringResource(
                            R.string.stats_monthly_discovery_bar_cd,
                            intFmt.format(discovery.discoveryPercentage),
                            intFmt.format(discovery.comfortPercentage),
                        )
                        DiscoveryComfortBarCanvas(
                            discoveryPercentage = discovery.discoveryPercentage,
                            comfortPercentage = discovery.comfortPercentage,
                            discoveryColor = discoveryColor,
                            comfortColor = comfortColor,
                            trackColor = colors.rail,
                            growthFraction = { barGrowth.value },
                            barDescription = barCd,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {},
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(discoveryColor),
                                )
                                VayuColorText(
                                    text = stringResource(
                                        R.string.stats_monthly_discovery_label,
                                        intFmt.format(discovery.discoveryPercentage),
                                    ),
                                    style = labelStyle,
                                    color = { colors.primaryText },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(comfortColor),
                                )
                                VayuColorText(
                                    text = stringResource(
                                        R.string.stats_monthly_comfort_label,
                                        intFmt.format(discovery.comfortPercentage),
                                    ),
                                    style = labelStyle,
                                    color = { colors.primaryText },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        VayuColorText(
                            text = stringResource(R.string.stats_monthly_discovery_explainer),
                            style = noteStyle,
                            color = { colors.secondaryText },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoveryComfortBarCanvas(
    discoveryPercentage: Int,
    comfortPercentage: Int,
    discoveryColor: Color,
    comfortColor: Color,
    trackColor: Color,
    growthFraction: () -> Float,
    barDescription: String,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
            .semantics { contentDescription = barDescription },
    ) {
        val radius = size.height * 0.5f
        val corner = CornerRadius(radius, radius)
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = corner,
        )

        val growth = growthFraction().coerceIn(0f, 1f)
        val totalBarWidth = size.width * growth
        if (totalBarWidth <= 0f) return@Canvas

        val discPct = discoveryPercentage.coerceIn(0, 100)
        val comfPct = comfortPercentage.coerceIn(0, 100)
        when {
            discPct > 0 && comfPct > 0 -> {
                val gapPx = 2.dp.toPx().coerceAtMost(totalBarWidth * 0.1f)
                val usableWidth = (totalBarWidth - gapPx).coerceAtLeast(0f)
                val leftWidth = usableWidth * (discPct / 100f)
                val rightWidth = (usableWidth - leftWidth).coerceAtLeast(0f)
                val clipShape = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            rect = Rect(0f, 0f, totalBarWidth, size.height),
                            cornerRadius = corner,
                        ),
                    )
                }
                clipPath(clipShape) {
                    if (leftWidth > 0f) {
                        drawRect(
                            color = discoveryColor,
                            topLeft = Offset.Zero,
                            size = Size(leftWidth, size.height),
                        )
                    }
                    if (rightWidth > 0f) {
                        drawRect(
                            color = comfortColor,
                            topLeft = Offset(leftWidth + gapPx, 0f),
                            size = Size(rightWidth, size.height),
                        )
                    }
                }
            }
            discPct > 0 -> {
                drawRoundRect(
                    color = discoveryColor,
                    topLeft = Offset.Zero,
                    size = Size(totalBarWidth, size.height),
                    cornerRadius = corner,
                )
            }
            comfPct > 0 -> {
                drawRoundRect(
                    color = comfortColor,
                    topLeft = Offset.Zero,
                    size = Size(totalBarWidth, size.height),
                    cornerRadius = corner,
                )
            }
        }
    }
}

@Composable
internal fun MonthlyWeekendAndMoversCard(
    selectedMonth: YearMonth,
    isCurrentMonth: Boolean,
    stats: MonthlyWeekendAndMoversStats,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val motion = VayuThemeTokens.motion
    val intFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    val sectionLabelStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val labelStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val valueStyle = remember(typography.body) {
        TextStyle(
            fontFamily = typography.body.fontFamily,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
    val secondaryStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    StatsCardContainer(
        title = stringResource(R.string.stats_card_monthly_weekend_movers),
        modifier = modifier,
    ) {
        Crossfade(
            targetState = selectedMonth to stats,
            animationSpec = if (motion.reducedMotion) snap() else tween(durationMillis = MONTHLY_CROSSFADE_MS),
            label = "monthlyWeekendMoversCrossfade",
        ) { (_, currentStats) ->
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (!currentStats.hasData) {
                    VayuColorText(
                        text = stringResource(
                            if (isCurrentMonth) {
                                R.string.stats_thin_data_placeholder
                            } else {
                                R.string.stats_monthly_empty_past
                            },
                        ),
                        style = secondaryStyle,
                        color = { colors.secondaryText },
                    )
                    return@Column
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    VayuColorText(
                        text = stringResource(R.string.stats_monthly_weekend_weekday_label),
                        style = sectionLabelStyle,
                        color = { colors.accentText },
                    )

                    val ww = currentStats.weekendWeekday
                    WeekendWeekdayRow(
                        label = stringResource(R.string.stats_monthly_weekdays),
                        dayStats = ww.weekdays,
                        valueStyle = valueStyle,
                        secondaryStyle = secondaryStyle,
                    )
                    WeekendWeekdayRow(
                        label = stringResource(R.string.stats_monthly_weekends),
                        dayStats = ww.weekends,
                        valueStyle = valueStyle,
                        secondaryStyle = secondaryStyle,
                    )

                    val verdict = ww.verdict
                    if (verdict != null) {
                        val verdictText = when (verdict) {
                            WeekendWeekdayVerdict.MORE_ON_WEEKENDS ->
                                stringResource(R.string.stats_monthly_verdict_weekends)
                            WeekendWeekdayVerdict.MORE_ON_WEEKDAYS ->
                                stringResource(R.string.stats_monthly_verdict_weekdays)
                            WeekendWeekdayVerdict.EVENLY_SPLIT ->
                                stringResource(R.string.stats_monthly_verdict_evenly_split)
                        }
                        VayuColorText(
                            text = verdictText,
                            style = labelStyle,
                            color = { colors.primaryText },
                        )
                    }
                }

                MonthlyMoverSection(
                    mover = currentStats.mover,
                    intFmt = intFmt,
                    sectionLabelStyle = sectionLabelStyle,
                    valueStyle = valueStyle,
                    secondaryStyle = secondaryStyle,
                )
            }
        }
    }
}

@Composable
private fun WeekendWeekdayRow(
    label: String,
    dayStats: DayTypeListeningStats,
    valueStyle: TextStyle,
    secondaryStyle: TextStyle,
) {
    val colors = VayuThemeTokens.colors
    val valueText = dayStats.formattedAveragePerDay?.let { formatted ->
        stringResource(R.string.stats_monthly_per_day, formatted)
    } ?: stringResource(R.string.stats_monthly_value_dash)
    val barPercent = (dayStats.barFraction * 100f).roundToInt().coerceIn(0, 100)
    val barCd = stringResource(R.string.stats_monthly_weekend_bar_cd, label, barPercent)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VayuColorText(
                text = label,
                style = valueStyle,
                color = { colors.primaryText },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            VayuColorText(
                text = valueText,
                style = valueStyle,
                color = { if (dayStats.formattedAveragePerDay != null) colors.accentText else colors.secondaryText },
            )
        }
        StatsProportionBar(
            fraction = dayStats.barFraction,
            fillColor = colors.accent,
            trackColor = colors.rail,
            barDescription = barCd,
        )
        if (!dayStats.topArtist.isNullOrBlank()) {
            VayuColorText(
                text = stringResource(R.string.stats_monthly_top_artist, dayStats.topArtist),
                style = secondaryStyle,
                color = { colors.secondaryText },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MonthlyMoverSection(
    mover: MonthlyMoverItem,
    intFmt: NumberFormat,
    sectionLabelStyle: TextStyle,
    valueStyle: TextStyle,
    secondaryStyle: TextStyle,
) {
    val colors = VayuThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        VayuColorText(
            text = stringResource(R.string.stats_monthly_movers_label),
            style = sectionLabelStyle,
            color = { colors.accentText },
        )
        when (mover.kind) {
            MonthlyMoverKind.NO_PREVIOUS_MONTH -> {
                VayuColorText(
                    text = stringResource(R.string.stats_monthly_movers_no_prev),
                    style = secondaryStyle,
                    color = { colors.secondaryText },
                )
            }
            MonthlyMoverKind.NONE -> {
                VayuColorText(
                    text = stringResource(R.string.stats_monthly_movers_none),
                    style = secondaryStyle,
                    color = { colors.secondaryText },
                )
            }
            MonthlyMoverKind.CLIMBED -> {
                VayuColorText(
                    text = stringResource(
                        R.string.stats_monthly_movers_climbed,
                        intFmt.format(mover.currentRank ?: 0),
                        intFmt.format(mover.previousRank ?: 0),
                    ),
                    style = valueStyle,
                    color = { colors.accentText },
                )
                VayuColorText(
                    text = mover.title.orEmpty(),
                    style = valueStyle,
                    color = { colors.primaryText },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                VayuColorText(
                    text = mover.artist.orEmpty(),
                    style = secondaryStyle,
                    color = { colors.secondaryText },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            MonthlyMoverKind.NEW_ENTRY -> {
                VayuColorText(
                    text = stringResource(
                        R.string.stats_monthly_movers_new,
                        intFmt.format(mover.currentRank ?: 0),
                    ),
                    style = valueStyle,
                    color = { colors.accentText },
                )
                VayuColorText(
                    text = mover.title.orEmpty(),
                    style = valueStyle,
                    color = { colors.primaryText },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                VayuColorText(
                    text = mover.artist.orEmpty(),
                    style = secondaryStyle,
                    color = { colors.secondaryText },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StatsProportionBar(
    fraction: Float,
    fillColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    barDescription: String? = null,
) {
    val semanticsMod = if (barDescription != null) {
        modifier.semantics { contentDescription = barDescription }
    } else {
        modifier
    }
    Box(
        modifier = semanticsMod
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(trackColor),
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(fillColor),
            )
        }
    }
}

internal fun deriveDiscoveryComfortColors(colors: VayuColors): Pair<Color, Color> {
    val surfaces = buildCardContrastTargets(colors)
    val accentLab = colors.accent.toOklab()
    val accentChroma = hypot(accentLab.a, accentLab.b)
    val baseHueRad = if (accentChroma < 0.02f) 0.65f else atan2(accentLab.b, accentLab.a)
    val baseChroma = accentChroma.coerceIn(0.11f, 0.16f)

    val (discoveryL, comfortL) = if (colors.isLight) 0.48f to 0.54f else 0.78f to 0.68f
    val discoveryColor = enforceContrastInOklab(
        l = discoveryL,
        a = baseChroma * cos(baseHueRad),
        b = baseChroma * sin(baseHueRad),
        isLight = colors.isLight,
        targets = surfaces,
    )
    val comfortHueRad = baseHueRad + (150f * PI.toFloat() / 180f)
    val comfortChroma = baseChroma * 0.85f
    val comfortColor = enforceContrastInOklab(
        l = comfortL,
        a = comfortChroma * cos(comfortHueRad),
        b = comfortChroma * sin(comfortHueRad),
        isLight = colors.isLight,
        targets = surfaces,
    )
    return discoveryColor to comfortColor
}

internal fun deriveDonutSegmentColorMap(colors: VayuColors): Map<AudioQualityBucket, Color> {
    val surfaces = buildCardContrastTargets(colors)
    val accentLab = colors.accent.toOklab()
    val accentChroma = hypot(accentLab.a, accentLab.b)
    val baseHueRad = if (accentChroma < 0.02f) 0.65f else atan2(accentLab.b, accentLab.a)
    val baseChroma = accentChroma.coerceIn(0.11f, 0.16f)

    val specs = if (colors.isLight) {
        listOf(
            Triple(0f, 0.50f, baseChroma),
            Triple(72f, 0.56f, baseChroma * 0.88f),
            Triple(-72f, 0.44f, baseChroma * 0.96f),
            Triple(160f, 0.53f, baseChroma * 0.74f),
        )
    } else {
        listOf(
            Triple(0f, 0.78f, baseChroma),
            Triple(72f, 0.70f, baseChroma * 0.88f),
            Triple(-72f, 0.84f, baseChroma * 0.96f),
            Triple(160f, 0.66f, baseChroma * 0.74f),
        )
    }

    val buckets = AudioQualityBucket.entries
    return buildMap(buckets.size) {
        buckets.forEachIndexed { idx, bucket ->
            val (hueDeg, targetL, targetC) = specs[idx]
            val hueRad = baseHueRad + (hueDeg * PI.toFloat() / 180f)
            val adjusted = enforceContrastInOklab(
                l = targetL,
                a = targetC * cos(hueRad),
                b = targetC * sin(hueRad),
                isLight = colors.isLight,
                targets = surfaces,
            )
            put(bucket, adjusted)
        }
    }
}

private fun buildCardContrastTargets(colors: VayuColors): List<Color> {
    if (!colors.isDynamicPalette) {
        return listOf(
            colors.glassSurface.compositeOver(colors.background),
            colors.primarySurface,
            colors.background,
        )
    }
    val scrim = if (colors.isLight) {
        Color(CoverPalette.LIGHT_SCRIM_COLOR).copy(alpha = CoverPalette.SCRIM_OPACITY)
    } else {
        Color(CoverPalette.DARK_SCRIM_COLOR).copy(alpha = CoverPalette.SCRIM_OPACITY)
    }
    return buildList {
        add(colors.glassSurface.compositeOver(colors.background))
        add(colors.primarySurface)
        listOf(
            colors.meshTopLeft,
            colors.meshTopRight,
            colors.meshBottomLeft,
            colors.meshBottomRight,
        ).forEach { tile ->
            val scrimmed = scrim.compositeOver(tile)
            add(scrimmed)
            add(colors.glassSurface.compositeOver(scrimmed))
        }
    }
}

private fun enforceContrastInOklab(
    l: Float,
    a: Float,
    b: Float,
    isLight: Boolean,
    targets: List<Color>,
    minContrast: Float = 3.05f,
): Color {
    var currentL = l.coerceIn(0.20f, 0.95f)
    var candidate = OklabColor(l = currentL, a = a, b = b).toComposeColor()
    var attempts = 0
    while (attempts < 30 && targets.any { VayuGlassContrast.contrastRatio(candidate, it) < minContrast }) {
        currentL = if (isLight) {
            (currentL - 0.025f).coerceAtLeast(0.18f)
        } else {
            (currentL + 0.025f).coerceAtMost(0.96f)
        }
        candidate = OklabColor(l = currentL, a = a, b = b).toComposeColor()
        attempts++
    }
    return candidate
}

@Composable
internal fun AddedThisMonthCard(
    addedCount: Int,
    month: YearMonth,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val monthName = remember(month) {
        month.atDay(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    }
    StatsCardContainer(
        title = stringResource(R.string.stats_card_added_this_month),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VayuColorText(
                text = pluralStringResource(R.plurals.stats_added_this_month_count, addedCount, addedCount),
                style = typography.sectionHeading,
                color = { colors.primaryText },
            )
            VayuColorText(
                text = monthName,
                style = typography.artistMetadata,
                color = { colors.secondaryText },
            )
        }
        Spacer(modifier = Modifier.height(spacing.compact))
    }
}

@Composable
internal fun MonthlyHeatmapCard(
    month: YearMonth,
    sessions: List<StatsPlayHistoryRow>,
    todayDate: LocalDate,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val locale = Locale.getDefault()

    val heatmap by remember(month, sessions, todayDate, locale) {
        derivedStateOf {
            computeMonthlyHeatmap(
                sessions = sessions,
                month = month,
                todayDate = todayDate,
                locale = locale,
            )
        }
    }

    StatsCardContainer(
        title = stringResource(R.string.stats_card_heatmap_title),
        modifier = modifier,
    ) {
        VayuColorText(
            text = heatmap.monthLabel,
            style = typography.artistMetadata,
            color = { colors.secondaryText },
        )
        Spacer(modifier = Modifier.height(spacing.compact))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = heatmap.summaryDescription },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                heatmap.weekdayHeaders.forEach { header ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        VayuColorText(
                            text = header,
                            style = typography.artistMetadata,
                            color = { colors.secondaryText },
                        )
                    }
                }
            }

            val rows = heatmap.cells.chunked(7)
            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    week.forEach { cell ->
                        if (cell.date == null) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp),
                            )
                        } else {
                            val cellDesc = cell.contentDescription.orEmpty()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .drawBehind {
                                        if (!cell.isFuture) {
                                            val fillColor = if (cell.intensity > 0f) {
                                                colors.accent.copy(alpha = cell.intensity)
                                            } else {
                                                colors.secondarySurface.copy(alpha = 0.45f)
                                            }
                                            drawRoundRect(
                                                color = fillColor,
                                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                            )
                                        }
                                        if (cell.isToday) {
                                            drawRoundRect(
                                                color = colors.primaryText,
                                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                                style = Stroke(width = 1.5.dp.toPx()),
                                            )
                                        }
                                    }
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = cellDesc
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthBrowserBar(
    selectedMonth: YearMonth?,
    earliestMonth: YearMonth?,
    currentMonth: YearMonth,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleAllTime: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val shapes = VayuThemeTokens.shapes
    val locale = Locale.getDefault()

    val isAllTime = selectedMonth == null
    val canGoPrev = canGoPrevMonth(selectedMonth, earliestMonth)
    val canGoNext = canGoNextMonth(selectedMonth, currentMonth)
    val allTimeLabel = stringResource(R.string.stats_all_time)
    val label = remember(selectedMonth, locale, allTimeLabel) {
        if (selectedMonth == null) allTimeLabel else formatStatsMonthLabel(selectedMonth, locale)
    }
    val labelStyle = remember(typography.sectionHeading) {
        TextStyle(
            fontFamily = typography.sectionHeading.fontFamily,
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
    val chipStyle = remember(typography.supportingLabel) {
        TextStyle(
            fontFamily = typography.supportingLabel.fontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
    val chipInteraction = remember { MutableInteractionSource() }
    val chipCd = stringResource(R.string.stats_all_time_chip_cd)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .vayuSurface(shape = shapes.card, isFloatingOrControl = true)
            .clip(shapes.card)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MonthPickerArrowButton(
            icon = VayuIcons.ChevronLeft,
            contentDescription = stringResource(R.string.stats_month_prev_cd),
            enabled = canGoPrev,
            onClick = onPreviousMonth,
        )
        VayuColorText(
            text = label,
            style = labelStyle,
            color = { colors.primaryText },
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
        )
        MonthPickerArrowButton(
            icon = VayuIcons.ChevronRight,
            contentDescription = stringResource(R.string.stats_month_next_cd),
            enabled = canGoNext,
            onClick = onNextMonth,
        )
        Box(
            modifier = Modifier
                .padding(end = 6.dp)
                .heightIn(min = 48.dp)
                .pressScale(chipInteraction)
                .clickable(
                    interactionSource = chipInteraction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = chipCd,
                    onClick = onToggleAllTime,
                )
                .semantics { contentDescription = chipCd },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .vayuSurface(
                        shape = CircleShape,
                        isSelected = isAllTime,
                        selectedBorder = isAllTime,
                        isFloatingOrControl = true,
                    )
                    .clip(CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                VayuColorText(
                    text = allTimeLabel,
                    style = chipStyle,
                    color = { if (isAllTime) colors.accentText else colors.secondaryText },
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PlaylistsStatsCard(
    rows: List<PlaylistStatsRow>,
    selectedMonth: YearMonth?,
    onOpenPlaylist: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val motion = VayuThemeTokens.motion
    val locale = Locale.getDefault()
    val intFmt = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    val nameStyle = remember(typography.body) {
        TextStyle(
            fontFamily = typography.body.fontFamily,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
    val metaStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }
    val playsStyle = remember(typography.body) {
        TextStyle(
            fontFamily = typography.body.fontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
    val buttonStyle = remember(typography.trackTitle) {
        TextStyle(
            fontFamily = typography.trackTitle.fontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }

    StatsCardContainer(
        title = stringResource(R.string.stats_card_playlists),
        modifier = modifier,
    ) {
        if (rows.isEmpty()) {
            VayuColorText(
                text = stringResource(R.string.stats_playlists_empty),
                style = metaStyle,
                color = { colors.secondaryText },
            )
            return@StatsCardContainer
        }

        val partition = remember(rows, isExpanded) {
            splitTopPlaylists(rows = rows, expanded = isExpanded)
        }

        Crossfade(
            targetState = selectedMonth,
            animationSpec = if (motion.reducedMotion) {
                snap()
            } else {
                tween(durationMillis = MONTH_BROWSER_CROSSFADE_MS, easing = EaseOut)
            },
            label = "stats_playlists_month_crossfade",
        ) { _ ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                partition.visible.forEach { row ->
                    key(row.playlistId) {
                        val tracksLabel = pluralStringResource(
                            R.plurals.stats_tracks_count,
                            row.trackCount,
                            intFmt.format(row.trackCount),
                        )
                        val durationLabel = formatPlaylistStatsDuration(row.totalDurationMs, locale)
                        val playsLabel = pluralStringResource(
                            R.plurals.stats_playlists_plays_count,
                            row.playCount,
                            intFmt.format(row.playCount),
                        )
                        val rowCd = stringResource(
                            R.string.stats_playlists_row_cd,
                            row.name,
                            tracksLabel,
                            playsLabel,
                        )
                        val rowInteraction = remember { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .pressScale(rowInteraction)
                                .clickable(
                                    interactionSource = rowInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onOpenPlaylist(row.playlistId) },
                                )
                                .semantics(mergeDescendants = true) {
                                    contentDescription = rowCd
                                }
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                VayuColorText(
                                    text = row.name,
                                    style = nameStyle,
                                    color = { colors.primaryText },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                )
                                VayuColorText(
                                    text = playsLabel,
                                    style = playsStyle,
                                    color = { colors.accentText },
                                    maxLines = 1,
                                )
                            }
                            VayuColorText(
                                text = "$tracksLabel · $durationLabel",
                                style = metaStyle,
                                color = { colors.secondaryText },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val topTitle = row.topTrackTitle
                            if (row.playCount > 0 && topTitle != null) {
                                VayuColorText(
                                    text = topTitle,
                                    style = metaStyle,
                                    color = { colors.primaryText },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (partition.hasOverflow || (isExpanded && partition.totalCount > 5)) {
            val toggleInteraction = remember { MutableInteractionSource() }
            val toggleLabel = if (isExpanded) {
                stringResource(R.string.stats_playlists_show_less)
            } else {
                stringResource(R.string.stats_playlists_show_all, partition.totalCount)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .pressScale(toggleInteraction)
                    .clickable(
                        interactionSource = toggleInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = { isExpanded = !isExpanded },
                    )
                    .semantics { contentDescription = toggleLabel },
                contentAlignment = Alignment.CenterStart,
            ) {
                VayuColorText(
                    text = toggleLabel,
                    style = buttonStyle,
                    color = { colors.accentText },
                    maxLines = 1,
                )
            }
        }
    }
}
