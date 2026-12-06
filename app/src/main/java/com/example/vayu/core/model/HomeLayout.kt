package com.example.vayu.core.model

import androidx.compose.runtime.Immutable

enum class HomeSectionId(
    val id: String,
    val canHide: Boolean = true,
) {
    HERO(id = "hero", canHide = false),
    QUICK_ACTIONS(id = "quick_actions", canHide = true),
    RECENTLY_ADDED(id = "recently_added", canHide = true),
    ON_REPEAT(id = "on_repeat", canHide = true),
    RECENTLY_PLAYED(id = "recently_played", canHide = true),
    ;

    companion object {
        val DEFAULT_ORDER: List<String> = entries.map { it.id }
        private val BY_ID: Map<String, HomeSectionId> = entries.associateBy { it.id }

        fun fromId(id: String): HomeSectionId? = BY_ID[id]
    }
}

@Immutable
data class HomeLayoutConfig(
    val order: List<String> = HomeSectionId.DEFAULT_ORDER,
    val hiddenIds: Set<String> = emptySet(),
) {
    fun isVisible(sectionId: String): Boolean {
        val section = HomeSectionId.fromId(sectionId) ?: return false
        return !section.canHide || sectionId !in hiddenIds
    }

    fun visibleSections(): List<HomeSectionId> = order.mapNotNull { id ->
        val section = HomeSectionId.fromId(id) ?: return@mapNotNull null
        if (!section.canHide || id !in hiddenIds) section else null
    }
}

/**
 * Pure merge helper for persisted Home section order and hidden set:
 * - Unknown IDs are ignored.
 * - Duplicate IDs keep their first occurrence.
 * - Any default sections missing from [storedOrder] are appended in default order.
 * - Non-hideable sections (such as `hero`) and unknown IDs are stripped from [storedHiddenIds].
 */
fun mergeHomeLayout(
    storedOrder: List<String>,
    storedHiddenIds: Set<String>,
): HomeLayoutConfig {
    val seen = LinkedHashSet<String>(HomeSectionId.entries.size)
    for (rawId in storedOrder) {
        val id = rawId.trim()
        if (HomeSectionId.fromId(id) != null) {
            seen.add(id)
        }
    }
    for (defaultId in HomeSectionId.DEFAULT_ORDER) {
        seen.add(defaultId)
    }

    val normalizedHidden = storedHiddenIds
        .asSequence()
        .map { it.trim() }
        .filter { id -> HomeSectionId.fromId(id)?.canHide == true }
        .toSet()

    return HomeLayoutConfig(
        order = seen.toList(),
        hiddenIds = normalizedHidden,
    )
}
