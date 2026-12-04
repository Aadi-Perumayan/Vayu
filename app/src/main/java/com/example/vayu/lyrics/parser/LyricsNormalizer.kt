package com.example.vayu.lyrics.parser

import com.example.vayu.lyrics.model.MatchQuality
import java.text.Normalizer
import kotlin.math.abs

data class SearchVariant(
    val title: String,
    val artist: String,
    val album: String?,
    val qualityHint: MatchQuality,
)

object LyricsNormalizer {
    const val DEFAULT_DURATION_TOLERANCE_MS = 2_000L

    private val BRACKETED_FEAT_REGEX = Regex(
        """[\(\[\{]\s*(?:feat\.?|ft\.?|featuring)\s+[^\)\]\}]+[\)\]\}]""",
        RegexOption.IGNORE_CASE,
    )
    private val TRAILING_FEAT_REGEX = Regex(
        """(?:\s+[-–—]\s*|\s+)(?:feat\.?|ft\.?|featuring)\s+.+$""",
        RegexOption.IGNORE_CASE,
    )
    private val BRACKETED_METADATA_REGEX = Regex(
        """[\(\[\{][^)\]}]*(?:remaster(?:ed)?|live|deluxe|expanded|anniversary|edition|version|remix|mix|acoustic|mono|stereo|explicit|clean|bonus|radio\s+edit|single|ost|soundtrack|instrumental|audio|official|lyric|hd|hq|\d{4})[^)\]}]*[\)\]\}]""",
        RegexOption.IGNORE_CASE,
    )
    private val DASH_METADATA_REGEX = Regex(
        """\s+[-–—]\s*(?:remaster(?:ed)?|live|deluxe|expanded|anniversary|edition|radio\s+edit|single\s+version|album\s+version|bonus\s+track|acoustic|mono|stereo|instrumental).*$""",
        RegexOption.IGNORE_CASE,
    )
    private val ARTIST_SPLIT_REGEX = Regex(
        """\s*(?:,|;|&|\bfeat\.?\b|\bft\.?\b|\bfeaturing\b|\bwith\b|\bx\b|\bvs\.?\b|/)\s*""",
        RegexOption.IGNORE_CASE,
    )
    private val DIACRITICS_REGEX = Regex("""\p{Mn}+""")
    private val NON_ALNUM_REGEX = Regex("""[^\p{L}\p{N}\s]""")
    private val MULTISPACE_REGEX = Regex("""\s+""")

    fun cleanTitleForSearch(rawTitle: String): String {
        val stripped = rawTitle
            .replace(BRACKETED_FEAT_REGEX, " ")
            .replace(TRAILING_FEAT_REGEX, " ")
            .replace(BRACKETED_METADATA_REGEX, " ")
            .replace(DASH_METADATA_REGEX, " ")
            .replace(MULTISPACE_REGEX, " ")
            .trim()
        return stripped.ifBlank { rawTitle.trim() }
    }

    fun cleanArtistForSearch(rawArtist: String): String {
        val stripped = rawArtist
            .replace(BRACKETED_FEAT_REGEX, " ")
            .replace(TRAILING_FEAT_REGEX, " ")
            .replace(MULTISPACE_REGEX, " ")
            .trim()
        return stripped.ifBlank { rawArtist.trim() }
    }

    fun extractPrimaryArtist(rawArtist: String): String {
        val cleaned = cleanArtistForSearch(rawArtist)
        val first = cleaned.split(ARTIST_SPLIT_REGEX)
            .firstOrNull { it.isNotBlank() }
            ?.trim()
        return first?.ifBlank { cleaned } ?: cleaned
    }

    fun normalizeForComparison(raw: String): String {
        if (raw.isBlank()) return ""
        val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFKD)
        val withoutMarks = DIACRITICS_REGEX.replace(decomposed, "")
        val folded = withoutMarks
            .lowercase()
            .replace("'", "")
            .replace("’", "")
            .replace("&", " and ")
        return NON_ALNUM_REGEX.replace(folded, " ")
            .replace(MULTISPACE_REGEX, " ")
            .trim()
    }

    fun normalizeTitleForMatch(rawTitle: String): String =
        normalizeForComparison(cleanTitleForSearch(rawTitle))

    fun normalizeArtistForMatch(rawArtist: String): String =
        normalizeForComparison(cleanArtistForSearch(rawArtist))

    fun buildSearchVariants(
        rawTitle: String,
        rawArtist: String,
        rawAlbum: String?,
    ): List<SearchVariant> {
        val cleanTitle = cleanTitleForSearch(rawTitle)
        val cleanArtist = cleanArtistForSearch(rawArtist)
        val primaryArtist = extractPrimaryArtist(rawArtist)
        val cleanAlbum = rawAlbum
            ?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("Unknown Album", ignoreCase = true) }
            ?.let(::cleanTitleForSearch)

        val candidates = buildList {
            add(
                SearchVariant(
                    title = rawTitle.trim(),
                    artist = rawArtist.trim(),
                    album = rawAlbum?.trim()?.takeIf {
                        it.isNotEmpty() && !it.equals("Unknown Album", ignoreCase = true)
                    },
                    qualityHint = MatchQuality.EXACT,
                ),
            )
            add(
                SearchVariant(
                    title = cleanTitle,
                    artist = cleanArtist,
                    album = cleanAlbum,
                    qualityHint = MatchQuality.NORMALIZED,
                ),
            )
            add(
                SearchVariant(
                    title = cleanTitle,
                    artist = primaryArtist,
                    album = cleanAlbum,
                    qualityHint = MatchQuality.NORMALIZED,
                ),
            )
            add(
                SearchVariant(
                    title = cleanTitle,
                    artist = primaryArtist,
                    album = null,
                    qualityHint = MatchQuality.FALLBACK,
                ),
            )
        }

        val seen = HashSet<Triple<String, String, String?>>()
        return candidates.filter { variant ->
            variant.title.isNotBlank() &&
                variant.artist.isNotBlank() &&
                !variant.artist.equals("Unknown Artist", ignoreCase = true) &&
                seen.add(
                    Triple(
                        variant.title.lowercase(),
                        variant.artist.lowercase(),
                        variant.album?.lowercase(),
                    ),
                )
        }
    }

    fun evaluateMatch(
        queryTitle: String,
        queryArtist: String,
        queryDurationMs: Long,
        candidateTitle: String,
        candidateArtist: String,
        candidateDurationMs: Long?,
        durationToleranceMs: Long = DEFAULT_DURATION_TOLERANCE_MS,
        requireDurationWhenPresent: Boolean = true,
    ): MatchQuality? {
        if (requireDurationWhenPresent &&
            queryDurationMs > 0L &&
            candidateDurationMs != null &&
            candidateDurationMs > 0L
        ) {
            if (abs(queryDurationMs - candidateDurationMs) > durationToleranceMs) {
                return null
            }
        }

        val rawQueryTitleNorm = normalizeForComparison(queryTitle)
        val rawCandidateTitleNorm = normalizeForComparison(candidateTitle)
        val cleanQueryTitleNorm = normalizeTitleForMatch(queryTitle)
        val cleanCandidateTitleNorm = normalizeTitleForMatch(candidateTitle)

        if (cleanQueryTitleNorm.isBlank() || cleanCandidateTitleNorm.isBlank()) return null

        val exactTitleMatch = rawQueryTitleNorm.isNotEmpty() && rawQueryTitleNorm == rawCandidateTitleNorm
        val normalizedTitleMatch = cleanQueryTitleNorm == cleanCandidateTitleNorm
        if (!exactTitleMatch && !normalizedTitleMatch) {
            return null
        }

        val rawQueryArtistNorm = normalizeForComparison(queryArtist)
        val rawCandidateArtistNorm = normalizeForComparison(candidateArtist)
        val cleanQueryArtistNorm = normalizeArtistForMatch(queryArtist)
        val cleanCandidateArtistNorm = normalizeArtistForMatch(candidateArtist)
        val primaryQueryArtistNorm = normalizeForComparison(extractPrimaryArtist(queryArtist))
        val primaryCandidateArtistNorm = normalizeForComparison(extractPrimaryArtist(candidateArtist))

        if (cleanQueryArtistNorm.isBlank() || cleanCandidateArtistNorm.isBlank()) return null

        val exactArtistMatch = rawQueryArtistNorm.isNotEmpty() && rawQueryArtistNorm == rawCandidateArtistNorm
        val normalizedArtistMatch = cleanQueryArtistNorm == cleanCandidateArtistNorm
        val primaryArtistMatch = primaryQueryArtistNorm.isNotEmpty() &&
            primaryQueryArtistNorm == primaryCandidateArtistNorm

        val artistTokensMatch = if (!exactArtistMatch && !normalizedArtistMatch && !primaryArtistMatch) {
            val queryTokens = splitNormalizedArtists(queryArtist)
            val candidateTokens = splitNormalizedArtists(candidateArtist)
            queryTokens.isNotEmpty() && candidateTokens.isNotEmpty() &&
                (queryTokens.any { it in candidateTokens } &&
                    (primaryQueryArtistNorm in candidateTokens || primaryCandidateArtistNorm in queryTokens))
        } else {
            false
        }

        if (!exactArtistMatch && !normalizedArtistMatch && !primaryArtistMatch && !artistTokensMatch) {
            return null
        }

        return when {
            exactTitleMatch && exactArtistMatch -> MatchQuality.EXACT
            normalizedTitleMatch && (normalizedArtistMatch || primaryArtistMatch) -> MatchQuality.NORMALIZED
            else -> MatchQuality.FALLBACK
        }
    }

    private fun splitNormalizedArtists(rawArtist: String): Set<String> =
        cleanArtistForSearch(rawArtist)
            .split(ARTIST_SPLIT_REGEX)
            .map(::normalizeForComparison)
            .filter { it.isNotBlank() }
            .toSet()
}
