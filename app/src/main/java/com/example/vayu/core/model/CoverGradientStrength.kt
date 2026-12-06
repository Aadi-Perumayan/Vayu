package com.example.vayu.core.model

enum class CoverGradientStrength(
    val chromaMultiplier: Float,
) {
    SOFT(chromaMultiplier = 1.0f),
    NORMAL(chromaMultiplier = 1.25f),
    VIVID(chromaMultiplier = 1.5f),
    ;

    companion object {
        fun fromStoredValue(raw: String?): CoverGradientStrength {
            if (raw.isNullOrBlank()) return NORMAL
            return entries.firstOrNull { it.name == raw.trim() } ?: NORMAL
        }
    }
}
