package com.example.vayu.ui.navigation

import android.util.LruCache
import androidx.activity.BackEventCompat
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import com.example.vayu.ui.navigation.VayuDestination
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.IntOffset
import coil3.memory.MemoryCache
import com.example.vayu.core.designsystem.VayuMotion
import com.example.vayu.core.designsystem.VayuThemeTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

internal enum class SharedCoverType {
    NOW_PLAYING,
    ALBUM,
    ARTIST,
    PLAYLIST,
    SMART_PLAYLIST,
}

internal fun buildSharedCoverKey(
    type: SharedCoverType,
    id: String = "",
): String = when (type) {
    SharedCoverType.NOW_PLAYING -> "cover:now_playing"
    SharedCoverType.ALBUM -> "cover:album:$id"
    SharedCoverType.ARTIST -> "cover:artist:$id"
    SharedCoverType.PLAYLIST -> "cover:playlist:$id"
    SharedCoverType.SMART_PLAYLIST -> "cover:smart_playlist:$id"
}

internal fun isFlyingCoverEnabled(
    reducedMotion: Boolean,
    hasSource: Boolean,
): Boolean = !reducedMotion && hasSource

internal enum class VayuDestinationType {
    TAB,
    DETAIL,
    NOW_PLAYING,
    OVERLAY_MODE,
}

internal enum class VayuTransitionKind {
    INSTANT,
    TAB_DEFAULT,
    TAB_SLIDE_FROM_RIGHT,
    TAB_SLIDE_FROM_LEFT,
    DETAIL_SLIDE_FADE,
    FLYING_COVER_FADE,
    NOW_PLAYING_BOTTOM_SLIDE,
    MODE_FADE_SCALE,
}

internal enum class TabSwitchDirection {
    NONE,
    LEFT,
    RIGHT,
}

internal fun tabIndexForRoute(
    route: String?,
    visibleDestinations: List<VayuDestination> = visibleVayuDestinations(TabVisibilityConfig()),
): Int = visibleDestinations.indexOfFirst { it.route == route }

/**
 * Pure tab-switch direction decision:
 * - [TabSwitchDirection.RIGHT]: switching to a higher tab index (new tab enters from right).
 * - [TabSwitchDirection.LEFT]: switching to a lower tab index (new tab enters from left).
 * - [TabSwitchDirection.NONE]: reduced motion enabled, same tab, or invalid index.
 */
internal fun resolveTabSwitchDirection(
    fromIndex: Int,
    toIndex: Int,
    reducedMotion: Boolean,
): TabSwitchDirection = when {
    reducedMotion || fromIndex < 0 || toIndex < 0 || fromIndex == toIndex -> TabSwitchDirection.NONE
    toIndex > fromIndex -> TabSwitchDirection.RIGHT
    else -> TabSwitchDirection.LEFT
}

internal fun selectTabTransitionKind(
    fromIndex: Int,
    toIndex: Int,
    reducedMotion: Boolean,
): VayuTransitionKind = when (resolveTabSwitchDirection(fromIndex, toIndex, reducedMotion)) {
    TabSwitchDirection.RIGHT -> VayuTransitionKind.TAB_SLIDE_FROM_RIGHT
    TabSwitchDirection.LEFT -> VayuTransitionKind.TAB_SLIDE_FROM_LEFT
    TabSwitchDirection.NONE -> VayuTransitionKind.INSTANT
}

/**
 * Gates shared-element cover modifiers on main tabs so duplicate keys are never active
 * simultaneously across two composed tabs during a switch, while preserving tab <-> detail
 * cover flights.
 */
internal fun shouldEnableTabSharedElement(
    tab: VayuDestination,
    selectedTabRoute: String?,
    isTabSettled: Boolean,
    isDetailTransitionForThisTab: Boolean,
    hasMultipleMainTabsComposed: Boolean,
): Boolean {
    if (hasMultipleMainTabsComposed) return false
    if (isDetailTransitionForThisTab) return true
    return tab.route == selectedTabRoute && isTabSettled
}

internal fun selectTransitionKind(
    destinationType: VayuDestinationType,
    reducedMotion: Boolean,
    flyingCoverActive: Boolean = false,
): VayuTransitionKind = when {
    reducedMotion -> VayuTransitionKind.INSTANT
    destinationType == VayuDestinationType.TAB -> VayuTransitionKind.TAB_DEFAULT
    destinationType == VayuDestinationType.DETAIL ->
        if (flyingCoverActive) VayuTransitionKind.FLYING_COVER_FADE else VayuTransitionKind.DETAIL_SLIDE_FADE
    destinationType == VayuDestinationType.NOW_PLAYING ->
        if (flyingCoverActive) VayuTransitionKind.FLYING_COVER_FADE else VayuTransitionKind.NOW_PLAYING_BOTTOM_SLIDE
    destinationType == VayuDestinationType.OVERLAY_MODE -> VayuTransitionKind.MODE_FADE_SCALE
    else -> VayuTransitionKind.INSTANT
}

internal enum class VayuBackTarget {
    DOCK_PANEL,
    OVERLAY_SHEET_OR_DIALOG,
    MULTI_SELECT,
    REORDER_MODE,
    LYRICS_OVERLAY,
    BEDSIDE_OVERLAY,
    FOCUS_OVERLAY,
    NOW_PLAYING_OVERLAY,
    NAV_BACK_STACK,
}

internal fun resolveBackTarget(
    isDockPanelOpen: Boolean = false,
    isModesPanelOpen: Boolean = false,
    hasOpenSheetOrDialog: Boolean = false,
    isMultiSelectActive: Boolean = false,
    isReorderModeActive: Boolean = false,
    isLyricsOpen: Boolean = false,
    isBedsideOpen: Boolean = false,
    isFocusOpen: Boolean = false,
    isNowPlayingOpen: Boolean = false,
    canPopNavBackStack: Boolean = false,
): VayuBackTarget? = when {
    isDockPanelOpen || isModesPanelOpen -> VayuBackTarget.DOCK_PANEL
    hasOpenSheetOrDialog -> VayuBackTarget.OVERLAY_SHEET_OR_DIALOG
    isMultiSelectActive -> VayuBackTarget.MULTI_SELECT
    isReorderModeActive -> VayuBackTarget.REORDER_MODE
    isLyricsOpen -> VayuBackTarget.LYRICS_OVERLAY
    isBedsideOpen -> VayuBackTarget.BEDSIDE_OVERLAY
    isFocusOpen -> VayuBackTarget.FOCUS_OVERLAY
    isNowPlayingOpen -> VayuBackTarget.NOW_PLAYING_OVERLAY
    canPopNavBackStack -> VayuBackTarget.NAV_BACK_STACK
    else -> null
}

internal data class VayuTransitionSpec(
    val enter: EnterTransition,
    val exit: ExitTransition,
    val popEnter: EnterTransition = enter,
    val popExit: ExitTransition = exit,
)

internal fun buildTransitionSpecTable(
    motion: VayuMotion,
    tabEnter: EnterTransition,
    tabExit: ExitTransition,
): Map<VayuTransitionKind, VayuTransitionSpec> {
    val standardFadeIn = fadeIn(
        animationSpec = tween(durationMillis = TRANSITION_FADE_MS, easing = FastOutSlowInEasing),
    )
    val standardFadeOut = fadeOut(
        animationSpec = tween(durationMillis = TRANSITION_FADE_MS, easing = FastOutSlowInEasing),
    )
    val quickFadeIn = fadeIn(
        animationSpec = tween(durationMillis = FLYING_COVER_FADE_MS, easing = FastOutSlowInEasing),
    )
    val quickFadeOut = fadeOut(
        animationSpec = tween(durationMillis = FLYING_COVER_FADE_MS, easing = FastOutSlowInEasing),
    )
    val detailEnter = slideInHorizontally(
        animationSpec = motion.intOffsetSpring(),
        initialOffsetX = { (it * DETAIL_SLIDE_FRACTION).toInt() },
    ) + standardFadeIn
    val detailPopExit = slideOutHorizontally(
        animationSpec = motion.intOffsetSpring(),
        targetOffsetX = { (it * DETAIL_SLIDE_FRACTION).toInt() },
    ) + standardFadeOut
    val underDetailExit = slideOutHorizontally(
        animationSpec = motion.intOffsetSpring(),
        targetOffsetX = { -(it * UNDER_DETAIL_SHIFT_FRACTION).toInt() },
    ) + standardFadeOut
    val underDetailPopEnter = slideInHorizontally(
        animationSpec = motion.intOffsetSpring(),
        initialOffsetX = { -(it * UNDER_DETAIL_SHIFT_FRACTION).toInt() },
    ) + standardFadeIn
    val tabSlideTween = tween<IntOffset>(
        durationMillis = TAB_SWITCH_DURATION_MS,
        easing = FastOutSlowInEasing,
    )
    val tabFadeIn = fadeIn(
        animationSpec = tween(durationMillis = TAB_SWITCH_DURATION_MS, easing = FastOutSlowInEasing),
    )
    val tabFadeOut = fadeOut(
        animationSpec = tween(durationMillis = TAB_SWITCH_DURATION_MS, easing = FastOutSlowInEasing),
    )
    val tabForwardEnter = slideInHorizontally(
        animationSpec = tabSlideTween,
        initialOffsetX = { (it * TAB_SWITCH_SLIDE_FRACTION).roundToInt() },
    ) + tabFadeIn
    val tabForwardExit = slideOutHorizontally(
        animationSpec = tabSlideTween,
        targetOffsetX = { -(it * TAB_SWITCH_SLIDE_FRACTION).roundToInt() },
    ) + tabFadeOut
    val tabBackwardEnter = slideInHorizontally(
        animationSpec = tabSlideTween,
        initialOffsetX = { -(it * TAB_SWITCH_SLIDE_FRACTION).roundToInt() },
    ) + tabFadeIn
    val tabBackwardExit = slideOutHorizontally(
        animationSpec = tabSlideTween,
        targetOffsetX = { (it * TAB_SWITCH_SLIDE_FRACTION).roundToInt() },
    ) + tabFadeOut

    return mapOf(
        VayuTransitionKind.INSTANT to VayuTransitionSpec(
            enter = EnterTransition.None,
            exit = ExitTransition.None,
            popEnter = EnterTransition.None,
            popExit = ExitTransition.None,
        ),
        VayuTransitionKind.TAB_DEFAULT to VayuTransitionSpec(
            enter = tabEnter,
            exit = tabExit,
            popEnter = tabEnter,
            popExit = tabExit,
        ),
        VayuTransitionKind.TAB_SLIDE_FROM_RIGHT to VayuTransitionSpec(
            enter = tabForwardEnter,
            exit = tabForwardExit,
            popEnter = tabForwardEnter,
            popExit = tabForwardExit,
        ),
        VayuTransitionKind.TAB_SLIDE_FROM_LEFT to VayuTransitionSpec(
            enter = tabBackwardEnter,
            exit = tabBackwardExit,
            popEnter = tabBackwardEnter,
            popExit = tabBackwardExit,
        ),
        VayuTransitionKind.DETAIL_SLIDE_FADE to VayuTransitionSpec(
            enter = detailEnter,
            exit = underDetailExit,
            popEnter = underDetailPopEnter,
            popExit = detailPopExit,
        ),
        VayuTransitionKind.FLYING_COVER_FADE to VayuTransitionSpec(
            enter = quickFadeIn,
            exit = quickFadeOut,
            popEnter = quickFadeIn,
            popExit = quickFadeOut,
        ),
        VayuTransitionKind.NOW_PLAYING_BOTTOM_SLIDE to VayuTransitionSpec(
            enter = slideInVertically(
                animationSpec = motion.intOffsetSpring(),
                initialOffsetY = { (it * NOW_PLAYING_SLIDE_FRACTION).toInt() },
            ) + standardFadeIn,
            exit = slideOutVertically(
                animationSpec = motion.intOffsetSpring(),
                targetOffsetY = { (it * NOW_PLAYING_SLIDE_FRACTION).toInt() },
            ) + standardFadeOut,
        ),
        VayuTransitionKind.MODE_FADE_SCALE to VayuTransitionSpec(
            enter = standardFadeIn + scaleIn(
                initialScale = OVERLAY_MODE_SCALE_FROM,
                animationSpec = motion.floatSpring(),
            ),
            exit = standardFadeOut + scaleOut(
                targetScale = OVERLAY_MODE_SCALE_FROM,
                animationSpec = motion.floatSpring(),
            ),
        ),
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

val LocalAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

internal object SharedCoverMemoryKeyRegistry {
    private const val MAX_ENTRIES = 64
    private data class Entry(
        val contentSignature: String,
        val memoryCacheKey: MemoryCache.Key,
    )

    private val cache = LruCache<String, Entry>(MAX_ENTRIES)

    fun put(
        sharedKey: String?,
        contentSignature: String,
        memoryCacheKey: MemoryCache.Key?,
    ) {
        if (sharedKey == null || memoryCacheKey == null) return
        cache.put(sharedKey, Entry(contentSignature = contentSignature, memoryCacheKey = memoryCacheKey))
    }

    fun get(
        sharedKey: String?,
        contentSignature: String,
    ): MemoryCache.Key? {
        if (sharedKey == null) return null
        val entry = cache.get(sharedKey) ?: return null
        return if (entry.contentSignature == contentSignature) entry.memoryCacheKey else null
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun Modifier.sharedCoverBounds(
    sharedKey: String?,
    shape: Shape,
    zIndexInOverlay: Float = 0f,
    sharedTransitionScopeOverride: SharedTransitionScope? = null,
    animatedVisibilityScopeOverride: AnimatedVisibilityScope? = null,
): Modifier {
    if (sharedKey == null) return this
    val motion = VayuThemeTokens.motion
    val sharedScope = sharedTransitionScopeOverride ?: LocalSharedTransitionScope.current
    val visibilityScope = animatedVisibilityScopeOverride ?: LocalAnimatedVisibilityScope.current
    if (!isFlyingCoverEnabled(motion.reducedMotion, sharedScope != null && visibilityScope != null)) {
        return this
    }
    val scope = sharedScope ?: return this
    val animScope = visibilityScope ?: return this
    return with(scope) {
        this@sharedCoverBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = sharedKey),
            animatedVisibilityScope = animScope,
            boundsTransform = { _, _ -> motion.sharedArtworkSpring() },
            zIndexInOverlay = zIndexInOverlay,
            clipInOverlayDuringTransition = OverlayClip(shape),
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun Modifier.renderChromeInSharedOverlay(
    zIndexInOverlay: Float,
    sharedTransitionScopeOverride: SharedTransitionScope? = null,
): Modifier {
    val motion = VayuThemeTokens.motion
    if (motion.reducedMotion) return this
    val scope = sharedTransitionScopeOverride ?: LocalSharedTransitionScope.current ?: return this
    return with(scope) {
        this@renderChromeInSharedOverlay.renderInSharedTransitionScopeOverlay(
            zIndexInOverlay = zIndexInOverlay,
        )
    }
}

@Composable
internal fun rememberPredictiveBackProgress(
    enabled: Boolean,
    reducedMotion: Boolean,
    onCommit: () -> Unit,
): State<Float> {
    val progress = remember { Animatable(0f) }
    val latestOnCommit by rememberUpdatedState(onCommit)
    val latestReducedMotion by rememberUpdatedState(reducedMotion)

    LaunchedEffect(enabled) {
        if (enabled && progress.value != 0f) {
            progress.snapTo(0f)
        }
    }

    if (LocalOnBackPressedDispatcherOwner.current != null) {
        PredictiveBackHandler(enabled = enabled) { backEvents: Flow<BackEventCompat> ->
            try {
                backEvents.collect { event ->
                    if (!latestReducedMotion) {
                        progress.snapTo(event.progress.coerceIn(0f, 1f))
                    }
                }
                if (latestReducedMotion) {
                    progress.snapTo(0f)
                }
                latestOnCommit()
            } catch (e: CancellationException) {
                withContext(NonCancellable) {
                    if (latestReducedMotion) {
                        progress.snapTo(0f)
                    } else {
                        progress.animateTo(0f, animationSpec = VayuMotion.SpringFloat)
                    }
                }
                throw e
            }
        }
    }

    return progress.asState()
}

private const val TRANSITION_FADE_MS = 260
private const val TAB_SWITCH_DURATION_MS = 280
private const val TAB_SWITCH_SLIDE_FRACTION = 0.25f
private const val FLYING_COVER_FADE_MS = 250
private const val DETAIL_SLIDE_FRACTION = 0.30f
private const val UNDER_DETAIL_SHIFT_FRACTION = 0.08f
private const val NOW_PLAYING_SLIDE_FRACTION = 0.24f
private const val OVERLAY_MODE_SCALE_FROM = 0.96f
