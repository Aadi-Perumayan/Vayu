package com.example.vayu.ui.components

import androidx.compose.runtime.Immutable
import com.example.vayu.core.model.Track
import kotlin.random.Random

/**
 * The five fixed visual slots in the Home hero V stage.
 * Declared in priority fill and highlight rotation order.
 */
enum class HeroSlot {
    APEX,
    MID_LEFT,
    MID_RIGHT,
    TOP_LEFT,
    TOP_RIGHT,
}

internal const val HERO_BATCH_INTERVAL_MS: Long = 90_000L
internal const val HERO_HIGHLIGHT_INTERVAL_MS: Long = 20_000L

internal const val HERO_SCROLL_FLATTEN_END_P: Float = 0.6f
internal const val HERO_SCROLL_FADE_START_P: Float = 0.4f
internal const val HERO_SCROLL_MIN_SCALE: Float = 0.7f
internal const val HERO_SCROLL_PLAY_TRIANGLE_HIDE_P: Float = 0.5f
internal const val HERO_SCROLL_COVER_MIN_INTERACTIVE_ALPHA: Float = 0.2f

@Immutable
data class HeroCoverScrollTransform(
    val translationY: Float,
    val scale: Float,
    val alpha: Float,
)

/**
 * Pure scroll-flatten transform mapping for the Home hero V stage.
 * - Flatten (p 0..0.6): every cover's vertical centre moves linearly toward the apex centre line.
 * - Shrink & fade (p 0.4..1.0): cubic ease-out scale 1 -> 0.7 and alpha 1 -> 0.
 * - Reversible and deterministic; values of [p] outside 0..1 are clamped.
 */
object HeroScrollMotion {

    fun computeProgress(
        firstVisibleItemIndex: Int,
        firstVisibleItemScrollOffset: Int,
        collapseDistancePx: Float,
    ): Float {
        if (firstVisibleItemIndex > 0) return 1f
        if (firstVisibleItemIndex < 0) return 0f
        if (collapseDistancePx <= 0f) return if (firstVisibleItemScrollOffset > 0) 1f else 0f
        return (firstVisibleItemScrollOffset / collapseDistancePx).coerceIn(0f, 1f)
    }

    fun transform(
        p: Float,
        restOffsetFromApexCenter: Float,
    ): HeroCoverScrollTransform {
        val clamped = p.coerceIn(0f, 1f)
        val flattenT = (clamped / HERO_SCROLL_FLATTEN_END_P).coerceIn(0f, 1f)
        val translationY = -restOffsetFromApexCenter * flattenT

        val fadeLinear = ((clamped - HERO_SCROLL_FADE_START_P) / (1f - HERO_SCROLL_FADE_START_P))
            .coerceIn(0f, 1f)
        val inv = 1f - fadeLinear
        val fadeEased = 1f - inv * inv * inv

        val scale = 1f - (1f - HERO_SCROLL_MIN_SCALE) * fadeEased
        val alpha = 1f - fadeEased

        return HeroCoverScrollTransform(
            translationY = translationY,
            scale = scale,
            alpha = alpha,
        )
    }

    fun playTriangleAlphaFactor(p: Float): Float {
        val clamped = p.coerceIn(0f, 1f)
        return (1f - clamped / HERO_SCROLL_PLAY_TRIANGLE_HIDE_P).coerceIn(0f, 1f)
    }

    fun isPlayTriangleInteractive(p: Float): Boolean =
        p.coerceIn(0f, 1f) <= HERO_SCROLL_PLAY_TRIANGLE_HIDE_P

    fun isCoverInteractive(p: Float): Boolean =
        transform(p, 0f).alpha >= HERO_SCROLL_COVER_MIN_INTERACTIVE_ALPHA
}

@Immutable
data class HomeHeroSelection(
    val slots: Map<HeroSlot, Track> = emptyMap(),
    val highlightedSlot: HeroSlot? = null,
) {
    val isEmpty: Boolean get() = slots.isEmpty()

    val highlightedTrack: Track?
        get() = highlightedSlot?.let { slots[it] } ?: slots[HeroSlot.APEX]

    operator fun get(slot: HeroSlot): Track? = slots[slot]
}

/**
 * Process-scoped random seed so hero picks stay stable across recompositions
 * and ViewModel recreations within a session.
 */
internal object HomeHeroSessionSeed {
    val value: Long = Random.nextLong()
}

internal val HERO_SLOT_ORDER: List<HeroSlot> = listOf(
    HeroSlot.APEX,
    HeroSlot.MID_LEFT,
    HeroSlot.MID_RIGHT,
    HeroSlot.TOP_LEFT,
    HeroSlot.TOP_RIGHT,
)

/**
 * Selects up to 5 random distinct tracks from [allTracks] for the Home hero V stage:
 * - Never includes [excludedTrackId] (the currently playing or last-played track).
 * - Deduplicates by [Track.mediaStoreId] and sorts deterministically before shuffling with [seed]
 *   so the same seed always yields the same result regardless of input ordering.
 * - Assigns them in slot order: APEX, MID_LEFT, MID_RIGHT, TOP_LEFT, TOP_RIGHT.
 * - Leaves extra slots empty when 5 or fewer eligible tracks exist.
 * - Defaults [HomeHeroSelection.highlightedSlot] to APEX (or null if empty).
 */
fun selectHomeHeroVStage(
    allTracks: List<Track>,
    excludedTrackId: Long?,
    seed: Long,
): HomeHeroSelection {
    if (allTracks.isEmpty()) return HomeHeroSelection()

    val eligible = allTracks
        .asSequence()
        .filter { it.mediaStoreId != excludedTrackId }
        .distinctBy { it.mediaStoreId }
        .sortedBy { it.mediaStoreId }
        .toList()

    if (eligible.isEmpty()) return HomeHeroSelection()

    val picked = eligible
        .shuffled(Random(seed))
        .take(HERO_SLOT_ORDER.size)

    val slotMap = LinkedHashMap<HeroSlot, Track>(picked.size)
    for (i in picked.indices) {
        slotMap[HERO_SLOT_ORDER[i]] = picked[i]
    }

    return HomeHeroSelection(
        slots = slotMap,
        highlightedSlot = HERO_SLOT_ORDER.firstOrNull { it in slotMap },
    )
}

/**
 * Replaces only [slotToReplace] in [current] with a fresh random track from [allTracks]
 * that is neither [excludedTrackId] nor any track already shown in [current].
 * Leaves the other slots unchanged. If no fresh candidate exists, removes [slotToReplace].
 */
fun replaceHeroSlot(
    current: HomeHeroSelection,
    slotToReplace: HeroSlot,
    allTracks: List<Track>,
    excludedTrackId: Long?,
    random: Random,
    highlightSlotOverride: HeroSlot? = null,
): HomeHeroSelection {
    val existingIds = current.slots.values.mapTo(HashSet(current.slots.size * 2)) { it.mediaStoreId }
    val candidates = allTracks
        .asSequence()
        .filter { it.mediaStoreId != excludedTrackId && it.mediaStoreId !in existingIds }
        .distinctBy { it.mediaStoreId }
        .sortedBy { it.mediaStoreId }
        .toList()

    val updatedSlots = LinkedHashMap<HeroSlot, Track>(current.slots.size)
    for (slot in HERO_SLOT_ORDER) {
        if (slot == slotToReplace) {
            if (candidates.isNotEmpty()) {
                updatedSlots[slot] = candidates[random.nextInt(candidates.size)]
            }
        } else {
            current.slots[slot]?.let { updatedSlots[slot] = it }
        }
    }

    val desiredHighlight = highlightSlotOverride ?: current.highlightedSlot
    val resolvedHighlight = when {
        updatedSlots.isEmpty() -> null
        desiredHighlight != null && desiredHighlight in updatedSlots -> desiredHighlight
        else -> HERO_SLOT_ORDER.firstOrNull { it in updatedSlots }
    }

    return HomeHeroSelection(
        slots = updatedSlots,
        highlightedSlot = resolvedHighlight,
    )
}

/**
 * Advances the highlight to the next drawn slot in order:
 * APEX -> MID_LEFT -> MID_RIGHT -> TOP_LEFT -> TOP_RIGHT -> APEX, skipping empty slots.
 */
fun nextHighlightedHeroSlot(
    slots: Map<HeroSlot, Track>,
    currentSlot: HeroSlot?,
): HeroSlot? {
    val drawn = HERO_SLOT_ORDER.filter { it in slots }
    if (drawn.isEmpty()) return null
    val currentIndex = if (currentSlot != null) drawn.indexOf(currentSlot) else -1
    return if (currentIndex < 0) {
        drawn.first()
    } else {
        drawn[(currentIndex + 1) % drawn.size]
    }
}

/**
 * Returns true if a new hero batch should be picked based on elapsed realtime timestamps.
 */
fun shouldPickNewHeroBatch(
    lastBatchElapsedMs: Long?,
    nowElapsedMs: Long,
    intervalMs: Long = HERO_BATCH_INTERVAL_MS,
): Boolean {
    if (lastBatchElapsedMs == null) return true
    return (nowElapsedMs - lastBatchElapsedMs) >= intervalMs
}

/**
 * Picks one track at random from the currently drawn V stage [slots] using [random],
 * or returns null when no tracks are drawn. Iterates in [HERO_SLOT_ORDER] so the same
 * seed always yields the same track.
 */
fun pickRandomHeroTrack(
    slots: Map<HeroSlot, Track>,
    random: Random,
): Track? {
    val drawn = HERO_SLOT_ORDER.mapNotNull { slots[it] }
    if (drawn.isEmpty()) return null
    return drawn[random.nextInt(drawn.size)]
}

/**
 * Returns true when the Home hero play triangle should be visible and interactive:
 * at least one V stage track is drawn and playback is not currently playing.
 */
fun isHeroPlayTriangleVisible(
    hasDrawnTracks: Boolean,
    isPlaying: Boolean,
): Boolean = hasDrawnTracks && !isPlaying
