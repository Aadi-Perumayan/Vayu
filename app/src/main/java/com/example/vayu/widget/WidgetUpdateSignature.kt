package com.example.vayu.widget

data class WidgetUpdateSignature(
    val trackId: Long?,
    val isPlaying: Boolean,
    val colorTheme: String,
    val coverShape: String,
    val themeMode: String,
    val amoledBlack: Boolean,
    val isDark: Boolean,
    val hasCover: Boolean,
)

object WidgetUpdateLogic {
    fun shouldUpdate(
        previous: WidgetUpdateSignature?,
        current: WidgetUpdateSignature,
    ): Boolean = previous != current
}
