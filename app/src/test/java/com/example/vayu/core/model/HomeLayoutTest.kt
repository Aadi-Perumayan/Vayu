package com.example.vayu.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutTest {

    @Test
    fun mergeHomeLayout_emptyStore_returnsDefaultOrderAndNoHiddenSections() {
        val merged = mergeHomeLayout(
            storedOrder = emptyList(),
            storedHiddenIds = emptySet(),
        )

        assertEquals(HomeSectionId.DEFAULT_ORDER, merged.order)
        assertTrue(merged.hiddenIds.isEmpty())
        assertEquals(HomeSectionId.entries, merged.visibleSections())
    }

    @Test
    fun mergeHomeLayout_unknownIds_ignoredFromOrderAndHidden() {
        val merged = mergeHomeLayout(
            storedOrder = listOf("unknown_top", "recently_added", "bogus", "hero"),
            storedHiddenIds = setOf("unknown_hidden", "on_repeat"),
        )

        assertEquals(
            listOf("recently_added", "hero", "quick_actions", "on_repeat", "recently_played"),
            merged.order,
        )
        assertEquals(setOf("on_repeat"), merged.hiddenIds)
    }

    @Test
    fun mergeHomeLayout_missingIds_appendedInDefaultPositionOrder() {
        val merged = mergeHomeLayout(
            storedOrder = listOf("recently_played", "hero"),
            storedHiddenIds = emptySet(),
        )

        assertEquals(
            listOf("recently_played", "hero", "quick_actions", "recently_added", "on_repeat"),
            merged.order,
        )
    }

    @Test
    fun mergeHomeLayout_duplicates_removedKeepingFirstOccurrence() {
        val merged = mergeHomeLayout(
            storedOrder = listOf("on_repeat", "hero", "on_repeat", "recently_added", "hero"),
            storedHiddenIds = emptySet(),
        )

        assertEquals(
            listOf("on_repeat", "hero", "recently_added", "quick_actions", "recently_played"),
            merged.order,
        )
    }

    @Test
    fun mergeHomeLayout_heroCannotBeHiddenEvenIfStoredInHiddenSet() {
        val merged = mergeHomeLayout(
            storedOrder = HomeSectionId.DEFAULT_ORDER,
            storedHiddenIds = setOf(
                HomeSectionId.HERO.id,
                HomeSectionId.QUICK_ACTIONS.id,
                HomeSectionId.RECENTLY_ADDED.id,
                HomeSectionId.ON_REPEAT.id,
                HomeSectionId.RECENTLY_PLAYED.id,
                "ghost_section",
            ),
        )

        assertFalse(HomeSectionId.HERO.id in merged.hiddenIds)
        assertEquals(listOf(HomeSectionId.HERO), merged.visibleSections())
    }
}
