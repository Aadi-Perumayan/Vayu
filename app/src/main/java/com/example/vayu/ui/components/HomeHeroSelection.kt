package com.example.vayu.ui.components

import androidx.compose.runtime.Immutable
import com.example.vayu.core.model.Track
import kotlin.random.Random

/**
 * The five fixed visual slots in the Home hero V stage.
 * Declared in priority fill order: apex = most recent, then mid-left, mid-right, top-left, top-right.
 */
enum class HeroSlot {
    APEX,
    MID_LEFT,
    MID_RIGHT,
    TOP_LEFT,
    TOP_RIGHT,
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
 * Process-scoped random seed so the hero's random fill stays stable for the entire app session,
 * including across recompositions and ViewModel recreations when returning to Home.
 */
internal object HomeHeroSessionSeed {
    val value: Long = Random.nextLong()
}

private val HERO_SLOT_ORDER: List<HeroSlot> = listOf(
    HeroSlot.APEX,
    HeroSlot.MID_LEFT,
    HeroSlot.MID_RIGHT,
    HeroSlot.TOP_LEFT,
    HeroSlot.TOP_RIGHT,
)

/**
 * Selects up to 5 distinct tracks for the Home hero V stage:
 * - Takes the most recently played distinct tracks that still exist in [allTracks], newest first.
 * - Fills any remaining slots with a seeded, stable random sample from the rest of [allTracks].
 * - Assigns them in order: APEX, MID_LEFT, MID_RIGHT, TOP_LEFT, TOP_RIGHT.
 * - Leaves extra slots empty when the library has fewer than 5 tracks.
 * - Highlights the slot holding [currentTrackId] if present, otherwise APEX.
 */
fun selectHomeHeroVStage(
    allTracks: List<Track>,
    recentTracks: List<Track>,
    currentTrackId: Long?,
    seed: Long,
): HomeHeroSelection {
    if (allTracks.isEmpty()) return HomeHeroSelection()

    val tracksById = LinkedHashMap<Long, Track>(allTracks.size)
    for (track in allTracks) {
        tracksById.putIfAbsent(track.mediaStoreId, track)
    }

    val chosen = ArrayList<Track>(HERO_SLOT_ORDER.size)
    val chosenIds = HashSet<Long>(HERO_SLOT_ORDER.size * 2)

    for (recent in recentTracks) {
        if (chosen.size >= HERO_SLOT_ORDER.size) break
        val liveTrack = tracksById[recent.mediaStoreId] ?: continue
        if (chosenIds.add(liveTrack.mediaStoreId)) {
            chosen.add(liveTrack)
        }
    }

    if (chosen.size < HERO_SLOT_ORDER.size) {
        val remaining = tracksById.values
            .filter { it.mediaStoreId !in chosenIds }
            .sortedBy { it.mediaStoreId }
        if (remaining.isNotEmpty()) {
            val shuffled = remaining.shuffled(Random(seed))
            val needed = HERO_SLOT_ORDER.size - chosen.size
            for (i in 0 until minOf(needed, shuffled.size)) {
                val track = shuffled[i]
                if (chosenIds.add(track.mediaStoreId)) {
                    chosen.add(track)
                }
            }
        }
    }

    val slotMap = LinkedHashMap<HeroSlot, Track>(chosen.size)
    for (i in chosen.indices) {
        slotMap[HERO_SLOT_ORDER[i]] = chosen[i]
    }

    val highlightedSlot = if (slotMap.isEmpty()) {
        null
    } else if (currentTrackId != null) {
        slotMap.entries.firstOrNull { it.value.mediaStoreId == currentTrackId }?.key
            ?: HeroSlot.APEX
    } else {
        HeroSlot.APEX
    }

    return HomeHeroSelection(
        slots = slotMap,
        highlightedSlot = highlightedSlot,
    )
}
