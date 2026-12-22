package com.example.vayu.widget

enum class WidgetLayoutMode {
    FULL,
    STRIP,
}

data class WidgetLayoutConfig(
    val mode: WidgetLayoutMode,
    val showArtist: Boolean,
    val showPrevious: Boolean,
)

object WidgetLayoutLogic {
    const val FULL_MIN_HEIGHT_DP: Float = 90f
    const val DROP_ARTIST_WIDTH_DP: Float = 250f
    const val DROP_PREVIOUS_FULL_WIDTH_DP: Float = 210f

    fun resolve(widthDp: Float, heightDp: Float): WidgetLayoutConfig {
        val mode = if (heightDp >= FULL_MIN_HEIGHT_DP) {
            WidgetLayoutMode.FULL
        } else {
            WidgetLayoutMode.STRIP
        }
        val showArtist = widthDp >= DROP_ARTIST_WIDTH_DP
        val showPrevious = if (mode == WidgetLayoutMode.STRIP) {
            widthDp >= DROP_ARTIST_WIDTH_DP
        } else {
            widthDp >= DROP_PREVIOUS_FULL_WIDTH_DP
        }
        return WidgetLayoutConfig(
            mode = mode,
            showArtist = showArtist,
            showPrevious = showPrevious,
        )
    }

    fun pillCornerRadiusDp(heightDp: Float): Float = (heightDp / 2f).coerceAtLeast(0f)

    /** Side length of the square inscribed in a circle of [diameterDp]. */
    fun circleInscribedSquareDp(diameterDp: Float): Float = (diameterDp * 0.70f).coerceAtLeast(0f)

    /** Margin from the circle edge to the inscribed square on each side. */
    fun circleInscribedMarginDp(diameterDp: Float): Float = (diameterDp * 0.15f).coerceAtLeast(0f)

    /** Stepped font size (sp) so Glance text stays inside the circular widget's inscribed square. */
    fun circleTextSizeSp(text: String, isTitle: Boolean): Float {
        val len = text.length
        return if (isTitle) {
            when {
                len <= 12 -> 13f
                len <= 18 -> 11f
                else -> 9.5f
            }
        } else {
            when {
                len <= 12 -> 11f
                len <= 18 -> 10f
                else -> 9f
            }
        }
    }
}
