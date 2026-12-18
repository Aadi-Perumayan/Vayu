package com.example.vayu.core.model

import androidx.compose.runtime.Immutable

@Immutable
data class TracksAlphabetIndex(
    val letters: List<String> = emptyList(),
    val letterToTrackIndex: Map<String, Int> = emptyMap(),
    val availableLetters: List<String> = emptyList(),
) {
    val isAvailable: Boolean
        get() = letters.isNotEmpty() && letterToTrackIndex.isNotEmpty()

    fun lazyListIndexFor(letter: String, headerItemCount: Int): Int? =
        letterToTrackIndex[letter]?.let { it + headerItemCount }
}

data class DisplayedStripSlot(
    val letter: String,
    val fullIndex: Int,
)

data class ResolvedStripJump(
    val letter: String,
    val fullIndex: Int,
    val trackIndex: Int,
)

object AlphabetIndexBuilder {

    val ASCENDING_LETTERS: List<String> =
        listOf("#") + ('A'..'Z').map { it.toString() }

    val DESCENDING_LETTERS: List<String> =
        ('Z' downTo 'A').map { it.toString() } + "#"

    fun isStripSupportedSort(option: TrackSortOption): Boolean =
        option == TrackSortOption.TITLE ||
            option == TrackSortOption.ARTIST ||
            option == TrackSortOption.ALBUM

    fun isAlphabetStripAvailable(
        sortOption: TrackSortOption,
        searchQuery: String,
        hasTracks: Boolean = true,
    ): Boolean = isStripSupportedSort(sortOption) && searchQuery.isBlank() && hasTracks

    fun buildIndex(
        tracks: List<Track>,
        sortSpec: TrackSortSpec,
        searchQuery: String = "",
    ): TracksAlphabetIndex {
        if (!isAlphabetStripAvailable(sortSpec.option, searchQuery, hasTracks = tracks.isNotEmpty())) {
            return TracksAlphabetIndex()
        }
        val letters = if (sortSpec.ascending) ASCENDING_LETTERS else DESCENDING_LETTERS
        val map = LinkedHashMap<String, Int>(letters.size)
        tracks.forEachIndexed { index, track ->
            val field = when (sortSpec.option) {
                TrackSortOption.TITLE -> track.title
                TrackSortOption.ARTIST -> track.artist
                TrackSortOption.ALBUM -> track.album
                else -> return TracksAlphabetIndex()
            }
            val letter = AlphabeticalSort.groupLetter(field)
            if (!map.containsKey(letter)) {
                map[letter] = index
            }
        }
        val available = letters.filter { it in map }
        return TracksAlphabetIndex(
            letters = letters,
            letterToTrackIndex = map,
            availableLetters = available,
        )
    }

    fun buildIndexForNames(names: List<String>): TracksAlphabetIndex {
        if (names.isEmpty()) return TracksAlphabetIndex()
        val letters = ASCENDING_LETTERS
        val map = LinkedHashMap<String, Int>(letters.size)
        names.forEachIndexed { index, name ->
            val letter = AlphabeticalSort.groupLetter(name)
            if (!map.containsKey(letter)) {
                map[letter] = index
            }
        }
        return TracksAlphabetIndex(
            letters = letters,
            letterToTrackIndex = map,
            availableLetters = letters.filter { it in map },
        )
    }

    fun resolveDisplayedSlots(
        fullLetters: List<String>,
        availableHeightPx: Float,
        minSlotHeightPx: Float,
    ): List<DisplayedStripSlot> {
        if (fullLetters.isEmpty()) return emptyList()
        val showAll = minSlotHeightPx <= 0f || availableHeightPx >= fullLetters.size * minSlotHeightPx
        return if (showAll) {
            fullLetters.mapIndexed { index, letter ->
                DisplayedStripSlot(letter = letter, fullIndex = index)
            }
        } else {
            fullLetters.mapIndexedNotNull { index, letter ->
                if (index % 2 == 0) {
                    DisplayedStripSlot(letter = letter, fullIndex = index)
                } else {
                    null
                }
            }
        }
    }

    fun touchYToFullLetterIndex(
        touchY: Float,
        stripHeightPx: Float,
        fullLetterCount: Int,
    ): Int {
        if (fullLetterCount <= 0) return -1
        if (stripHeightPx <= 0f) return 0
        return ((touchY / stripHeightPx) * fullLetterCount).toInt().coerceIn(0, fullLetterCount - 1)
    }

    fun resolveJump(
        rawFullIndex: Int,
        index: TracksAlphabetIndex,
    ): ResolvedStripJump? {
        if (index.letters.isEmpty() || index.letterToTrackIndex.isEmpty()) return null
        val clamped = rawFullIndex.coerceIn(0, index.letters.lastIndex)
        for (i in clamped..index.letters.lastIndex) {
            val letter = index.letters[i]
            val trackIdx = index.letterToTrackIndex[letter]
            if (trackIdx != null) {
                return ResolvedStripJump(
                    letter = letter,
                    fullIndex = i,
                    trackIndex = trackIdx,
                )
            }
        }
        for (i in (clamped - 1) downTo 0) {
            val letter = index.letters[i]
            val trackIdx = index.letterToTrackIndex[letter]
            if (trackIdx != null) {
                return ResolvedStripJump(
                    letter = letter,
                    fullIndex = i,
                    trackIndex = trackIdx,
                )
            }
        }
        return null
    }

    fun resolveStepJump(
        currentTrackIndex: Int,
        index: TracksAlphabetIndex,
        direction: Int,
    ): ResolvedStripJump? {
        val available = index.availableLetters
        if (available.isEmpty()) return null
        var activePos = 0
        for (i in available.indices) {
            val startIdx = index.letterToTrackIndex[available[i]] ?: continue
            if (startIdx <= currentTrackIndex) {
                activePos = i
            } else {
                break
            }
        }
        val targetPos = (activePos + direction).coerceIn(0, available.lastIndex)
        val targetLetter = available[targetPos]
        val targetTrackIdx = index.letterToTrackIndex[targetLetter] ?: return null
        val fullIndex = index.letters.indexOf(targetLetter).coerceAtLeast(0)
        return ResolvedStripJump(
            letter = targetLetter,
            fullIndex = fullIndex,
            trackIndex = targetTrackIdx,
        )
    }

    fun neighborScaleForDistance(distance: Int): Float = when {
        distance < 0 -> 1.0f
        distance == 0 -> 2.2f
        distance == 1 -> 1.8f
        distance == 2 -> 1.3f
        else -> 1.0f
    }
}
