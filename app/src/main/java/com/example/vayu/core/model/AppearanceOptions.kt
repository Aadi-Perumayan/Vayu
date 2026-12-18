package com.example.vayu.core.model

enum class ListDensity(val storedValue: String) {
    COMFORTABLE("COMFORTABLE"),
    COMPACT("COMPACT"),
    ;

    companion object {
        val DEFAULT: ListDensity = COMFORTABLE

        fun fromStoredValue(raw: String?): ListDensity =
            entries.firstOrNull { it.storedValue == raw } ?: DEFAULT
    }
}

enum class CardRoundness(val storedValue: String) {
    NORMAL("NORMAL"),
    SHARP("SHARP"),
    ROUND("ROUND"),
    ;

    companion object {
        val DEFAULT: CardRoundness = NORMAL

        fun fromStoredValue(raw: String?): CardRoundness =
            entries.firstOrNull { it.storedValue == raw } ?: DEFAULT
    }
}

enum class CoverShape(val storedValue: String) {
    ROUNDED("ROUNDED"),
    SQUARE("SQUARE"),
    CIRCLE("CIRCLE"),
    ;

    companion object {
        val DEFAULT: CoverShape = ROUNDED

        fun fromStoredValue(raw: String?): CoverShape =
            entries.firstOrNull { it.storedValue == raw } ?: DEFAULT
    }
}

enum class DockLabelsMode(val storedValue: String) {
    ALWAYS("ALWAYS"),
    SELECTED_ONLY("SELECTED_ONLY"),
    NONE("NONE"),
    ;

    companion object {
        val DEFAULT: DockLabelsMode = ALWAYS

        fun fromStoredValue(raw: String?): DockLabelsMode =
            entries.firstOrNull { it.storedValue == raw } ?: DEFAULT
    }
}

enum class ProgressBarStyle(val storedValue: String) {
    STRAIGHT("STRAIGHT"),
    WAVY("WAVY"),
    ;

    companion object {
        val DEFAULT: ProgressBarStyle = STRAIGHT

        fun fromStoredValue(raw: String?): ProgressBarStyle =
            entries.firstOrNull { it.storedValue == raw } ?: DEFAULT
    }
}

enum class LyricsTextSize(
    val storedValue: String,
    val multiplier: Float,
) {
    SMALL("SMALL", 0.85f),
    MEDIUM("MEDIUM", 1.0f),
    LARGE("LARGE", 1.2f),
    EXTRA_LARGE("EXTRA_LARGE", 1.4f),
    ;

    companion object {
        val DEFAULT: LyricsTextSize = MEDIUM

        fun fromStoredValue(raw: String?): LyricsTextSize =
            entries.firstOrNull { it.storedValue == raw } ?: DEFAULT
    }
}
