package com.example.vayu.playback

import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import com.example.vayu.core.model.RepeatMode
import kotlin.random.Random

internal object ShuffleQueueOrder {

    /**
     * Builds the ordered list of upcoming queue window indices from [timeline] starting after
     * [currentIndex]. When [shuffleEnabled] is false, returns the natural sequential tail
     * `[currentIndex + 1 .. itemCount - 1]`. When [shuffleEnabled] is true, walks
     * [Timeline.getNextWindowIndex] using the player's real shuffle order; with [RepeatMode.ALL],
     * stops right before wrapping back to [currentIndex].
     */
    fun buildUpNextIndices(
        timeline: Timeline,
        itemCount: Int,
        currentIndex: Int,
        shuffleEnabled: Boolean,
        repeatMode: RepeatMode,
    ): List<Int> {
        val effectiveCount = minOf(itemCount, timeline.windowCount)
        return buildUpNextIndices(
            itemCount = effectiveCount,
            currentIndex = currentIndex,
            shuffleEnabled = shuffleEnabled,
            repeatAll = repeatMode == RepeatMode.ALL,
            nextWindow = { windowIdx, media3Repeat, shuffle ->
                timeline.getNextWindowIndex(windowIdx, media3Repeat, shuffle)
            },
        )
    }

    /**
     * Pure, testable core for deriving upcoming queue indices from any window-order function.
     */
    fun buildUpNextIndices(
        itemCount: Int,
        currentIndex: Int,
        shuffleEnabled: Boolean,
        repeatAll: Boolean,
        nextWindow: (windowIndex: Int, repeatMode: Int, shuffleEnabled: Boolean) -> Int,
    ): List<Int> {
        if (itemCount <= 1 || currentIndex !in 0 until itemCount) {
            return emptyList()
        }
        if (!shuffleEnabled) {
            if (currentIndex >= itemCount - 1) return emptyList()
            return List(itemCount - 1 - currentIndex) { offset -> currentIndex + 1 + offset }
        }

        val traversalRepeat = if (repeatAll) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
        val result = ArrayList<Int>(itemCount - 1)
        val visited = BooleanArray(itemCount)
        visited[currentIndex] = true

        var cursor = currentIndex
        while (result.size < itemCount - 1) {
            val next = nextWindow(cursor, traversalRepeat, true)
            if (next == C.INDEX_UNSET || next !in 0 until itemCount || next == currentIndex || visited[next]) {
                break
            }
            visited[next] = true
            result.add(next)
            cursor = next
        }
        return result
    }

    /**
     * Builds a permutation of `0 until itemCount` where [currentIndex] is placed at index 0
     * and all other indices are randomly shuffled. When at least 2 other items exist and
     * [previousUpcoming] is provided, guarantees the new upcoming tail differs from
     * [previousUpcoming] when possible.
     */
    fun buildCurrentFirstShuffleOrder(
        itemCount: Int,
        currentIndex: Int,
        previousUpcoming: List<Int> = emptyList(),
        random: Random = Random.Default,
    ): IntArray {
        if (itemCount <= 0) return IntArray(0)
        val safeCurrent = currentIndex.coerceIn(0, itemCount - 1)
        val result = IntArray(itemCount)
        result[0] = safeCurrent
        if (itemCount == 1) return result

        var pos = 1
        for (i in 0 until itemCount) {
            if (i != safeCurrent) {
                result[pos++] = i
            }
        }

        // Fisher-Yates shuffle on result[1 .. itemCount - 1]
        for (i in itemCount - 1 downTo 2) {
            val j = random.nextInt(1, i + 1)
            val tmp = result[i]
            result[i] = result[j]
            result[j] = tmp
        }

        if (itemCount >= 3 && previousUpcoming.size == itemCount - 1) {
            var matchesPrevious = true
            for (k in 0 until previousUpcoming.size) {
                if (result[k + 1] != previousUpcoming[k]) {
                    matchesPrevious = false
                    break
                }
            }
            if (matchesPrevious) {
                val tmp = result[1]
                result[1] = result[2]
                result[2] = tmp
            }
        }

        return result
    }

    /**
     * Returns a shuffled copy of the entire [items] list so every track is enqueued exactly once
     * in random order rather than picking a single random item.
     */
    fun <T> shuffledQueue(
        items: List<T>,
        random: Random = Random.Default,
    ): List<T> {
        if (items.size <= 1) return items.toList()
        return items.shuffled(random)
    }
}
