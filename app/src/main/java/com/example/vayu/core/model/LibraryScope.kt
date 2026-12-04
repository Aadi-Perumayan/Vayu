package com.example.vayu.core.model

import androidx.compose.runtime.Immutable
import com.example.vayu.data.mediastore.NonMusicAudioFilter

enum class LibraryScopeMode {
    ALL,
    WHITELIST,
    BLACKLIST,
}

@Immutable
data class FolderScopeRule(
    val path: String,
    val includeSubfolders: Boolean = true,
)

@Immutable
data class LibraryScopeConfig(
    val mode: LibraryScopeMode = LibraryScopeMode.ALL,
    val whitelistFolders: List<FolderScopeRule> = emptyList(),
    val blacklistFolders: List<FolderScopeRule> = emptyList(),
    val disabledDefaultExclusions: Set<String> = emptySet(),
) {
    val activeRules: List<FolderScopeRule>
        get() = when (mode) {
            LibraryScopeMode.ALL -> emptyList()
            LibraryScopeMode.WHITELIST -> whitelistFolders
            LibraryScopeMode.BLACKLIST -> blacklistFolders
        }

    val isFilterActive: Boolean
        get() = mode != LibraryScopeMode.ALL

    fun activeFilterSummary(): String = when (mode) {
        LibraryScopeMode.ALL -> "All music"
        LibraryScopeMode.WHITELIST -> {
            val count = whitelistFolders.size
            when (count) {
                0 -> "Only selected folders: none selected"
                1 -> "Only selected folders: 1 folder"
                else -> "Only selected folders: $count folders"
            }
        }
        LibraryScopeMode.BLACKLIST -> {
            val count = blacklistFolders.size
            when (count) {
                0 -> "Exclude folders: none excluded"
                1 -> "Exclude folders: 1 folder"
                else -> "Exclude folders: $count folders"
            }
        }
    }
}

@Immutable
data class LibraryFilterBannerState(
    val scopeConfig: LibraryScopeConfig = LibraryScopeConfig(),
    val isDismissed: Boolean = false,
) {
    val shouldShow: Boolean
        get() = LibraryScopeFilter.shouldShowFilterBanner(scopeConfig, isDismissed)
}

@Immutable
data class DefaultExclusionItem(
    val name: String,
    val isEnabled: Boolean,
)

@Immutable
data class DeviceFolderNode(
    val path: String,
    val name: String,
    val directTrackCount: Int,
    val totalTrackCount: Int,
    val hasSubfolders: Boolean,
)

object LibraryScopeFilter {

    fun normalizePath(rawRelativePath: String): String =
        FolderHierarchyBuilder.normalizePath(rawRelativePath)

    fun matchesFolderRule(trackRelativePath: String, rule: FolderScopeRule): Boolean {
        val normalizedTrack = normalizePath(trackRelativePath)
        val normalizedRule = normalizePath(rule.path)
        if (normalizedRule.isEmpty()) {
            return if (rule.includeSubfolders) true else normalizedTrack.isEmpty()
        }
        if (normalizedTrack.equals(normalizedRule, ignoreCase = true)) {
            return true
        }
        if (!rule.includeSubfolders) {
            return false
        }
        return normalizedTrack.startsWith("$normalizedRule/", ignoreCase = true)
    }

    fun isScopeIncluded(relativePath: String, config: LibraryScopeConfig): Boolean =
        when (config.mode) {
            LibraryScopeMode.ALL -> true
            LibraryScopeMode.WHITELIST -> config.whitelistFolders.any { rule ->
                matchesFolderRule(relativePath, rule)
            }
            LibraryScopeMode.BLACKLIST -> config.blacklistFolders.none { rule ->
                matchesFolderRule(relativePath, rule)
            }
        }

    fun isTrackVisible(
        relativePath: String,
        displayName: String = "",
        config: LibraryScopeConfig,
    ): Boolean {
        if (NonMusicAudioFilter.isExcludedByFolderPath(
                relativePath = relativePath,
                displayName = displayName,
                disabledExclusions = config.disabledDefaultExclusions,
            )
        ) {
            return false
        }
        return isScopeIncluded(relativePath, config)
    }

    fun shouldShowFilterBanner(
        scopeConfig: LibraryScopeConfig,
        isDismissed: Boolean,
    ): Boolean = scopeConfig.isFilterActive && !isDismissed
}

object FolderPickerTreeBuilder {

    fun buildLevel(
        folderTrackCounts: Map<String, Int>,
        currentPath: String,
    ): List<DeviceFolderNode> {
        val normalizedCurrent = LibraryScopeFilter.normalizePath(currentPath)
        val prefix = if (normalizedCurrent.isEmpty()) "" else "$normalizedCurrent/"

        val directByChild = linkedMapOf<String, Int>()
        val totalByChild = linkedMapOf<String, Int>()
        val hasSubfoldersByChild = linkedMapOf<String, Boolean>()
        var rootDirectCount = 0

        for ((rawPath, count) in folderTrackCounts) {
            if (count <= 0) continue
            val trackPath = LibraryScopeFilter.normalizePath(rawPath)
            if (normalizedCurrent.isEmpty()) {
                if (trackPath.isEmpty()) {
                    rootDirectCount += count
                } else {
                    val firstSegment = trackPath.substringBefore('/')
                    val hasChildSubfolders = trackPath.contains('/')
                    if (!hasChildSubfolders) {
                        directByChild[firstSegment] = (directByChild[firstSegment] ?: 0) + count
                    } else {
                        hasSubfoldersByChild[firstSegment] = true
                    }
                    totalByChild[firstSegment] = (totalByChild[firstSegment] ?: 0) + count
                }
            } else if (trackPath.startsWith("$prefix", ignoreCase = true)) {
                val remainder = trackPath.substring(prefix.length)
                if (remainder.isNotEmpty()) {
                    val nextSegment = remainder.substringBefore('/')
                    val childPath = "$normalizedCurrent/$nextSegment"
                    val hasChildSubfolders = remainder.contains('/')
                    if (!hasChildSubfolders) {
                        directByChild[childPath] = (directByChild[childPath] ?: 0) + count
                    } else {
                        hasSubfoldersByChild[childPath] = true
                    }
                    totalByChild[childPath] = (totalByChild[childPath] ?: 0) + count
                }
            }
        }

        val children = totalByChild.entries.map { (path, totalCount) ->
            DeviceFolderNode(
                path = path,
                name = path.substringAfterLast('/'),
                directTrackCount = directByChild[path] ?: 0,
                totalTrackCount = totalCount,
                hasSubfolders = hasSubfoldersByChild[path] == true,
            )
        }.sortedBy { it.name.lowercase() }

        return if (normalizedCurrent.isEmpty() && rootDirectCount > 0) {
            listOf(
                DeviceFolderNode(
                    path = "",
                    name = "Device root",
                    directTrackCount = rootDirectCount,
                    totalTrackCount = rootDirectCount,
                    hasSubfolders = false,
                ),
            ) + children
        } else {
            children
        }
    }
}

object FolderScopeRuleCodec {

    fun encode(rules: List<FolderScopeRule>): String {
        if (rules.isEmpty()) return ""
        return rules.joinToString(separator = "\n") { rule ->
            val normalized = LibraryScopeFilter.normalizePath(rule.path)
            val escapedPath = encodeToken(normalized)
            val flag = if (rule.includeSubfolders) "1" else "0"
            "$escapedPath|$flag"
        }
    }

    fun decode(raw: String?): List<FolderScopeRule> {
        if (raw.isNullOrBlank()) return emptyList()
        val seen = LinkedHashMap<String, FolderScopeRule>()
        for (line in raw.split('\n')) {
            if (line.isBlank()) continue
            val sepIdx = line.lastIndexOf('|')
            if (sepIdx < 0) continue
            val path = LibraryScopeFilter.normalizePath(decodeToken(line.substring(0, sepIdx)))
            val includeSubfolders = line.substring(sepIdx + 1) != "0"
            val key = path.lowercase()
            if (key !in seen) {
                seen[key] = FolderScopeRule(path = path, includeSubfolders = includeSubfolders)
            }
        }
        return seen.values.toList()
    }

    private fun encodeToken(value: String): String {
        val sb = StringBuilder(value.length)
        for (ch in value) {
            when (ch) {
                '%' -> sb.append("%25")
                '|' -> sb.append("%7C")
                '\n' -> sb.append("%0A")
                '\r' -> sb.append("%0D")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun decodeToken(value: String): String {
        val sb = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            if (value[i] == '%' && i + 2 < value.length) {
                val hex = value.substring(i + 1, i + 3)
                when (hex.uppercase()) {
                    "25" -> {
                        sb.append('%')
                        i += 3
                        continue
                    }
                    "7C" -> {
                        sb.append('|')
                        i += 3
                        continue
                    }
                    "0A" -> {
                        sb.append('\n')
                        i += 3
                        continue
                    }
                    "0D" -> {
                        sb.append('\r')
                        i += 3
                        continue
                    }
                }
            }
            sb.append(value[i])
            i++
        }
        return sb.toString()
    }
}
