package com.example.vayu.core.model

import java.text.Normalizer
import java.util.Locale

/**
 * Shared symbol-ignoring, diacritic-insensitive alphabetical sort and grouping utilities.
 *
 * Rules:
 * - [sortKey] drops leading characters where `!Character.isLetterOrDigit`, preserving articles
 *   (such as "The") and middle characters.
 * - Comparison orders: (0) digits and symbols-only/empty keys, (1) Latin A–Z, (2) other scripts;
 *   case- and accent-insensitive within each bucket, breaking ties by original text then stable ID.
 * - [groupLetter] returns the uppercased accent-stripped initial letter if in A–Z, otherwise "#".
 */
object AlphabeticalSort {

    private const val BUCKET_DIGIT_OR_SYMBOL = 0
    private const val BUCKET_LATIN = 1
    private const val BUCKET_OTHER = 2

    fun sortKey(text: String): String {
        if (text.isEmpty()) return ""
        var index = 0
        while (index < text.length) {
            val cp = Character.codePointAt(text, index)
            if (Character.isLetterOrDigit(cp)) {
                return if (index == 0) text else text.substring(index)
            }
            index += Character.charCount(cp)
        }
        return ""
    }

    fun groupLetter(text: String): String {
        val key = sortKey(text)
        if (key.isEmpty()) return "#"
        val firstCp = Character.codePointAt(key, 0)
        val firstStr = String(Character.toChars(firstCp))
        val stripped = stripCombiningMarks(firstStr).uppercase(Locale.ROOT)
        val ch = stripped.firstOrNull() ?: return "#"
        return if (ch in 'A'..'Z') ch.toString() else "#"
    }

    fun compareText(aText: String, bText: String): Int {
        if (aText == bText) return 0
        val aStripped = sortKey(aText)
        val bStripped = sortKey(bText)

        val aEffective = aStripped.ifEmpty { aText }
        val bEffective = bStripped.ifEmpty { bText }

        val aNormalized = normalizeForComparison(aEffective)
        val bNormalized = normalizeForComparison(bEffective)

        val aBucket = classifyBucket(aStripped.isEmpty(), aNormalized)
        val bBucket = classifyBucket(bStripped.isEmpty(), bNormalized)
        if (aBucket != bBucket) return aBucket.compareTo(bBucket)

        val normCmp = aNormalized.compareTo(bNormalized)
        if (normCmp != 0) return normCmp

        return aText.compareTo(bText)
    }

    fun compare(aText: String, aId: Long, bText: String, bId: Long): Int {
        val textCmp = compareText(aText, bText)
        if (textCmp != 0) return textCmp
        return aId.compareTo(bId)
    }

    fun compare(aText: String, aId: String, bText: String, bId: String): Int {
        val textCmp = compareText(aText, bText)
        if (textCmp != 0) return textCmp
        return aId.compareTo(bId)
    }

    fun trackTitleComparator(ascending: Boolean = true): Comparator<Track> {
        val asc = Comparator<Track> { a, b ->
            val titleCmp = compareText(a.title, b.title)
            if (titleCmp != 0) return@Comparator titleCmp
            val artistCmp = compareText(a.artist, b.artist)
            if (artistCmp != 0) return@Comparator artistCmp
            a.mediaStoreId.compareTo(b.mediaStoreId)
        }
        return if (ascending) asc else asc.reversed()
    }

    fun trackArtistComparator(ascending: Boolean = true): Comparator<Track> {
        val asc = Comparator<Track> { a, b ->
            val artistCmp = compareText(a.artist, b.artist)
            if (artistCmp != 0) return@Comparator artistCmp
            val titleCmp = compareText(a.title, b.title)
            if (titleCmp != 0) return@Comparator titleCmp
            a.mediaStoreId.compareTo(b.mediaStoreId)
        }
        return if (ascending) asc else asc.reversed()
    }

    fun trackAlbumComparator(ascending: Boolean = true): Comparator<Track> {
        val asc = Comparator<Track> { a, b ->
            val albumCmp = compareText(a.album, b.album)
            if (albumCmp != 0) return@Comparator albumCmp
            val aNum = a.trackNumber.takeIf { it > 0 } ?: Int.MAX_VALUE
            val bNum = b.trackNumber.takeIf { it > 0 } ?: Int.MAX_VALUE
            val numCmp = aNum.compareTo(bNum)
            if (numCmp != 0) return@Comparator numCmp
            val titleCmp = compareText(a.title, b.title)
            if (titleCmp != 0) return@Comparator titleCmp
            a.mediaStoreId.compareTo(b.mediaStoreId)
        }
        return if (ascending) asc else asc.reversed()
    }

    fun albumTitleComparator(ascending: Boolean = true): Comparator<AlbumSummary> {
        val asc = Comparator<AlbumSummary> { a, b ->
            val titleCmp = compareText(a.title, b.title)
            if (titleCmp != 0) return@Comparator titleCmp
            val artistCmp = compareText(a.artist, b.artist)
            if (artistCmp != 0) return@Comparator artistCmp
            a.albumKey.compareTo(b.albumKey)
        }
        return if (ascending) asc else asc.reversed()
    }

    fun albumArtistComparator(ascending: Boolean = true): Comparator<AlbumSummary> {
        val asc = Comparator<AlbumSummary> { a, b ->
            val artistCmp = compareText(a.artist, b.artist)
            if (artistCmp != 0) return@Comparator artistCmp
            val titleCmp = compareText(a.title, b.title)
            if (titleCmp != 0) return@Comparator titleCmp
            a.albumKey.compareTo(b.albumKey)
        }
        return if (ascending) asc else asc.reversed()
    }

    fun playlistNameComparator(ascending: Boolean = true): Comparator<Playlist> {
        val asc = Comparator<Playlist> { a, b ->
            compare(a.name, a.id, b.name, b.id)
        }
        return if (ascending) asc else asc.reversed()
    }

    private fun classifyBucket(isEmptyAfterStrip: Boolean, normalizedKey: String): Int {
        if (isEmptyAfterStrip || normalizedKey.isEmpty()) return BUCKET_DIGIT_OR_SYMBOL
        val firstCp = Character.codePointAt(normalizedKey, 0)
        return when {
            Character.isDigit(firstCp) -> BUCKET_DIGIT_OR_SYMBOL
            firstCp in 'a'.code..'z'.code -> BUCKET_LATIN
            else -> BUCKET_OTHER
        }
    }

    private fun normalizeForComparison(text: String): String =
        stripCombiningMarks(text).lowercase(Locale.ROOT)

    private fun stripCombiningMarks(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        val sb = StringBuilder(decomposed.length)
        var index = 0
        while (index < decomposed.length) {
            val cp = Character.codePointAt(decomposed, index)
            if (Character.getType(cp) != Character.NON_SPACING_MARK.toInt()) {
                sb.appendCodePoint(cp)
            }
            index += Character.charCount(cp)
        }
        return sb.toString()
    }
}
