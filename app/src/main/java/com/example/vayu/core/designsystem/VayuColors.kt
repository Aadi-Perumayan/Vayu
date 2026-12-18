package com.example.vayu.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * State-backed design token container exposed through [LocalVayuColors].
 *
 * Because each color property is backed by Compose [mutableStateOf] on a single stable
 * instance provided by [VayuTheme], draw-phase readers (e.g. `drawBehind`, `Canvas`)
 * invalidate only the Draw phase without recomposing parent screens or lazy lists.
 */
@Stable
class VayuColors(
    background: Color,
    primarySurface: Color,
    secondarySurface: Color,
    primaryText: Color,
    secondaryText: Color,
    accent: Color,
    accentContainer: Color,
    onAccent: Color,
    onAccentContainer: Color,
    divider: Color,
    error: Color,
    onError: Color,
    destructive: Color = error,
    onDestructive: Color = onError,
    isLight: Boolean,
    glassSurface: Color = primarySurface,
    selectedFill: Color = accentContainer,
    border: Color = divider,
    rim: Color = primarySurface,
    rimSubtle: Color = divider,
    veil: Color = primarySurface,
    glow: Color = accent.copy(alpha = 0.42f),
    accentText: Color = accent,
    rail: Color = primaryText.copy(alpha = 0.22f),
    switchOff: Color = rail,
    meshTopLeft: Color = background,
    meshTopRight: Color = background,
    meshBottomLeft: Color = background,
    meshBottomRight: Color = background,
    secondaryContainer: Color = accentContainer,
    tertiaryContainer: Color = accentContainer,
    isDynamicPalette: Boolean = false,
    isAmoledBlack: Boolean = false,
) {
    var background: Color by mutableStateOf(background)
        internal set
    var primarySurface: Color by mutableStateOf(primarySurface)
        internal set
    var secondarySurface: Color by mutableStateOf(secondarySurface)
        internal set
    var primaryText: Color by mutableStateOf(primaryText)
        internal set
    var secondaryText: Color by mutableStateOf(secondaryText)
        internal set
    var accent: Color by mutableStateOf(accent)
        internal set
    var accentContainer: Color by mutableStateOf(accentContainer)
        internal set
    var onAccent: Color by mutableStateOf(onAccent)
        internal set
    var onAccentContainer: Color by mutableStateOf(onAccentContainer)
        internal set
    var divider: Color by mutableStateOf(divider)
        internal set
    var error: Color by mutableStateOf(error)
        internal set
    var onError: Color by mutableStateOf(onError)
        internal set
    var destructive: Color by mutableStateOf(destructive)
        internal set
    var onDestructive: Color by mutableStateOf(onDestructive)
        internal set
    var isLight: Boolean by mutableStateOf(isLight)
        internal set
    var glassSurface: Color by mutableStateOf(glassSurface)
        internal set
    var selectedFill: Color by mutableStateOf(selectedFill)
        internal set
    var border: Color by mutableStateOf(border)
        internal set
    var rim: Color by mutableStateOf(rim)
        internal set
    var rimSubtle: Color by mutableStateOf(rimSubtle)
        internal set
    var veil: Color by mutableStateOf(veil)
        internal set
    var glow: Color by mutableStateOf(glow)
        internal set
    var accentText: Color by mutableStateOf(accentText)
        internal set
    var rail: Color by mutableStateOf(rail)
        internal set
    var switchOff: Color by mutableStateOf(switchOff)
        internal set
    var meshTopLeft: Color by mutableStateOf(meshTopLeft)
        internal set
    var meshTopRight: Color by mutableStateOf(meshTopRight)
        internal set
    var meshBottomLeft: Color by mutableStateOf(meshBottomLeft)
        internal set
    var meshBottomRight: Color by mutableStateOf(meshBottomRight)
        internal set
    var secondaryContainer: Color by mutableStateOf(secondaryContainer)
        internal set
    var tertiaryContainer: Color by mutableStateOf(tertiaryContainer)
        internal set
    var isDynamicPalette: Boolean by mutableStateOf(isDynamicPalette)
        internal set
    var isAmoledBlack: Boolean by mutableStateOf(isAmoledBlack)
        internal set

    fun copyOf(): VayuColors = VayuColors(
        background = background,
        primarySurface = primarySurface,
        secondarySurface = secondarySurface,
        primaryText = primaryText,
        secondaryText = secondaryText,
        accent = accent,
        accentContainer = accentContainer,
        onAccent = onAccent,
        onAccentContainer = onAccentContainer,
        divider = divider,
        error = error,
        onError = onError,
        destructive = destructive,
        onDestructive = onDestructive,
        isLight = isLight,
        glassSurface = glassSurface,
        selectedFill = selectedFill,
        border = border,
        rim = rim,
        rimSubtle = rimSubtle,
        veil = veil,
        glow = glow,
        accentText = accentText,
        rail = rail,
        switchOff = switchOff,
        meshTopLeft = meshTopLeft,
        meshTopRight = meshTopRight,
        meshBottomLeft = meshBottomLeft,
        meshBottomRight = meshBottomRight,
        secondaryContainer = secondaryContainer,
        tertiaryContainer = tertiaryContainer,
        isDynamicPalette = isDynamicPalette,
        isAmoledBlack = isAmoledBlack,
    )

    internal fun updateFrom(other: VayuColors) {
        if (background != other.background) background = other.background
        if (primarySurface != other.primarySurface) primarySurface = other.primarySurface
        if (secondarySurface != other.secondarySurface) secondarySurface = other.secondarySurface
        if (primaryText != other.primaryText) primaryText = other.primaryText
        if (secondaryText != other.secondaryText) secondaryText = other.secondaryText
        if (accent != other.accent) accent = other.accent
        if (accentContainer != other.accentContainer) accentContainer = other.accentContainer
        if (onAccent != other.onAccent) onAccent = other.onAccent
        if (onAccentContainer != other.onAccentContainer) onAccentContainer = other.onAccentContainer
        if (divider != other.divider) divider = other.divider
        if (error != other.error) error = other.error
        if (onError != other.onError) onError = other.onError
        if (destructive != other.destructive) destructive = other.destructive
        if (onDestructive != other.onDestructive) onDestructive = other.onDestructive
        if (isLight != other.isLight) isLight = other.isLight
        if (glassSurface != other.glassSurface) glassSurface = other.glassSurface
        if (selectedFill != other.selectedFill) selectedFill = other.selectedFill
        if (border != other.border) border = other.border
        if (rim != other.rim) rim = other.rim
        if (rimSubtle != other.rimSubtle) rimSubtle = other.rimSubtle
        if (veil != other.veil) veil = other.veil
        if (glow != other.glow) glow = other.glow
        if (accentText != other.accentText) accentText = other.accentText
        if (rail != other.rail) rail = other.rail
        if (switchOff != other.switchOff) switchOff = other.switchOff
        if (meshTopLeft != other.meshTopLeft) meshTopLeft = other.meshTopLeft
        if (meshTopRight != other.meshTopRight) meshTopRight = other.meshTopRight
        if (meshBottomLeft != other.meshBottomLeft) meshBottomLeft = other.meshBottomLeft
        if (meshBottomRight != other.meshBottomRight) meshBottomRight = other.meshBottomRight
        if (secondaryContainer != other.secondaryContainer) secondaryContainer = other.secondaryContainer
        if (tertiaryContainer != other.tertiaryContainer) tertiaryContainer = other.tertiaryContainer
        if (isDynamicPalette != other.isDynamicPalette) isDynamicPalette = other.isDynamicPalette
        if (isAmoledBlack != other.isAmoledBlack) isAmoledBlack = other.isAmoledBlack
    }

    internal fun matchesColors(other: VayuColors): Boolean =
        background == other.background &&
            primarySurface == other.primarySurface &&
            secondarySurface == other.secondarySurface &&
            primaryText == other.primaryText &&
            secondaryText == other.secondaryText &&
            accent == other.accent &&
            accentContainer == other.accentContainer &&
            onAccent == other.onAccent &&
            onAccentContainer == other.onAccentContainer &&
            divider == other.divider &&
            error == other.error &&
            onError == other.onError &&
            destructive == other.destructive &&
            onDestructive == other.onDestructive &&
            isLight == other.isLight &&
            glassSurface == other.glassSurface &&
            selectedFill == other.selectedFill &&
            border == other.border &&
            rim == other.rim &&
            rimSubtle == other.rimSubtle &&
            veil == other.veil &&
            glow == other.glow &&
            accentText == other.accentText &&
            rail == other.rail &&
            switchOff == other.switchOff &&
            meshTopLeft == other.meshTopLeft &&
            meshTopRight == other.meshTopRight &&
            meshBottomLeft == other.meshBottomLeft &&
            meshBottomRight == other.meshBottomRight &&
            secondaryContainer == other.secondaryContainer &&
            tertiaryContainer == other.tertiaryContainer &&
            isDynamicPalette == other.isDynamicPalette &&
            isAmoledBlack == other.isAmoledBlack

    internal fun toOklabSnapshot(): OklabPaletteSnapshot = OklabPaletteSnapshot(
        source = copyOf(),
        background = background.toOklab(),
        primarySurface = primarySurface.toOklab(),
        secondarySurface = secondarySurface.toOklab(),
        primaryText = primaryText.toOklab(),
        secondaryText = secondaryText.toOklab(),
        accent = accent.toOklab(),
        accentContainer = accentContainer.toOklab(),
        onAccent = onAccent.toOklab(),
        onAccentContainer = onAccentContainer.toOklab(),
        divider = divider.toOklab(),
        error = error.toOklab(),
        onError = onError.toOklab(),
        destructive = destructive.toOklab(),
        onDestructive = onDestructive.toOklab(),
        glassSurface = glassSurface.toOklab(),
        selectedFill = selectedFill.toOklab(),
        border = border.toOklab(),
        rim = rim.toOklab(),
        rimSubtle = rimSubtle.toOklab(),
        veil = veil.toOklab(),
        glow = glow.toOklab(),
        accentText = accentText.toOklab(),
        rail = rail.toOklab(),
        switchOff = switchOff.toOklab(),
        meshTopLeft = meshTopLeft.toOklab(),
        meshTopRight = meshTopRight.toOklab(),
        meshBottomLeft = meshBottomLeft.toOklab(),
        meshBottomRight = meshBottomRight.toOklab(),
        secondaryContainer = secondaryContainer.toOklab(),
        tertiaryContainer = tertiaryContainer.toOklab(),
    )

    internal fun interpolateOklabFrom(
        from: OklabPaletteSnapshot,
        to: OklabPaletteSnapshot,
        t: Float,
    ) {
        if (t <= 0f) {
            updateFrom(from.source)
            return
        }
        if (t >= 1f) {
            updateFrom(to.source)
            return
        }
        background = lerpOklab(from.background, to.background, t)
        primarySurface = lerpOklab(from.primarySurface, to.primarySurface, t)
        secondarySurface = lerpOklab(from.secondarySurface, to.secondarySurface, t)
        primaryText = lerpOklab(from.primaryText, to.primaryText, t)
        secondaryText = lerpOklab(from.secondaryText, to.secondaryText, t)
        accent = lerpOklab(from.accent, to.accent, t)
        accentContainer = lerpOklab(from.accentContainer, to.accentContainer, t)
        onAccent = lerpOklab(from.onAccent, to.onAccent, t)
        onAccentContainer = lerpOklab(from.onAccentContainer, to.onAccentContainer, t)
        divider = lerpOklab(from.divider, to.divider, t)
        error = lerpOklab(from.error, to.error, t)
        onError = lerpOklab(from.onError, to.onError, t)
        destructive = lerpOklab(from.destructive, to.destructive, t)
        onDestructive = lerpOklab(from.onDestructive, to.onDestructive, t)
        isLight = if (t >= 0.5f) to.source.isLight else from.source.isLight
        glassSurface = lerpOklab(from.glassSurface, to.glassSurface, t)
        selectedFill = lerpOklab(from.selectedFill, to.selectedFill, t)
        border = lerpOklab(from.border, to.border, t)
        rim = lerpOklab(from.rim, to.rim, t)
        rimSubtle = lerpOklab(from.rimSubtle, to.rimSubtle, t)
        veil = lerpOklab(from.veil, to.veil, t)
        glow = lerpOklab(from.glow, to.glow, t)
        accentText = lerpOklab(from.accentText, to.accentText, t)
        rail = lerpOklab(from.rail, to.rail, t)
        switchOff = lerpOklab(from.switchOff, to.switchOff, t)
        meshTopLeft = lerpOklab(from.meshTopLeft, to.meshTopLeft, t)
        meshTopRight = lerpOklab(from.meshTopRight, to.meshTopRight, t)
        meshBottomLeft = lerpOklab(from.meshBottomLeft, to.meshBottomLeft, t)
        meshBottomRight = lerpOklab(from.meshBottomRight, to.meshBottomRight, t)
        secondaryContainer = lerpOklab(from.secondaryContainer, to.secondaryContainer, t)
        tertiaryContainer = lerpOklab(from.tertiaryContainer, to.tertiaryContainer, t)
        isDynamicPalette = if (t >= 0.5f) to.source.isDynamicPalette else from.source.isDynamicPalette
        isAmoledBlack = if (t >= 0.5f) to.source.isAmoledBlack else from.source.isAmoledBlack
    }
}

internal class OklabPaletteSnapshot(
    val source: VayuColors,
    val background: OklabColor,
    val primarySurface: OklabColor,
    val secondarySurface: OklabColor,
    val primaryText: OklabColor,
    val secondaryText: OklabColor,
    val accent: OklabColor,
    val accentContainer: OklabColor,
    val onAccent: OklabColor,
    val onAccentContainer: OklabColor,
    val divider: OklabColor,
    val error: OklabColor,
    val onError: OklabColor,
    val destructive: OklabColor,
    val onDestructive: OklabColor,
    val glassSurface: OklabColor,
    val selectedFill: OklabColor,
    val border: OklabColor,
    val rim: OklabColor,
    val rimSubtle: OklabColor,
    val veil: OklabColor,
    val glow: OklabColor,
    val accentText: OklabColor,
    val rail: OklabColor,
    val switchOff: OklabColor,
    val meshTopLeft: OklabColor,
    val meshTopRight: OklabColor,
    val meshBottomLeft: OklabColor,
    val meshBottomRight: OklabColor,
    val secondaryContainer: OklabColor,
    val tertiaryContainer: OklabColor,
)

val LightVayuColors = VayuColors(
    background = Color(0xFFF5F1EA),
    primarySurface = Color(0xFFFFF9F2),
    secondarySurface = Color(0xFFEAE3D9),
    primaryText = Color(0xFF29201B),
    secondaryText = Color(0xFF665449),
    accent = Color(0xFFA77C61),
    accentContainer = Color(0xFFE9D7C7),
    onAccent = Color(0xFF171513),
    onAccentContainer = Color(0xFF29201B),
    divider = Color(0xFFDFD0C4),
    error = Color(0xFFA44536),
    onError = Color(0xFFFFFDF8),
    destructive = Color(0xFFA63A2C),
    onDestructive = Color(0xFFFFFDF8),
    isLight = true,
    glassSurface = Color(0xFFFFF9F2),
    selectedFill = Color(0xFFE9D7C7),
    border = Color(0xFFDFD0C4),
    rim = Color(0xFFFFFBF4),
    rimSubtle = Color(0xFFDFD0C4),
    veil = Color(0xFFFFF9F2).copy(alpha = 0.73f),
    glow = Color(0xFFA77C61).copy(alpha = 0.42f),
    accentText = Color(0xFF744E3A),
    rail = Color(0xFF29201B).copy(alpha = 0.22f),
    switchOff = Color(0xFF29201B).copy(alpha = 0.22f),
    meshTopLeft = Color(0xFFF5F1EA),
    meshTopRight = Color(0xFFF5F1EA),
    meshBottomLeft = Color(0xFFF5F1EA),
    meshBottomRight = Color(0xFFF5F1EA),
    isDynamicPalette = false,
)

val DarkVayuColors = VayuColors(
    background = Color(0xFF171513),
    primarySurface = Color(0xFF27211E),
    secondarySurface = Color(0xFF302B27),
    primaryText = Color(0xFFF5F1EA),
    secondaryText = Color(0xFFCFC1B5),
    accent = Color(0xFFC69A7D),
    accentContainer = Color(0xFF4B362D),
    onAccent = Color(0xFF171513),
    onAccentContainer = Color(0xFFF5F1EA),
    divider = Color(0xFF4A3B32),
    error = Color(0xFFD98070),
    onError = Color(0xFF171513),
    destructive = Color(0xFFFABBB3),
    onDestructive = Color(0xFF211610),
    isLight = false,
    glassSurface = Color(0xFF27211E),
    selectedFill = Color(0xFF4B362D),
    border = Color(0xFF4A3B32),
    rim = Color(0xFFFFF5E3),
    rimSubtle = Color(0xFF4A3B32),
    veil = Color(0xFF181416).copy(alpha = 0.73f),
    glow = Color(0xFFC69A7D).copy(alpha = 0.42f),
    accentText = Color(0xFFE2B69A),
    rail = Color(0xFFF5F1EA).copy(alpha = 0.22f),
    switchOff = Color(0xFFF5F1EA).copy(alpha = 0.22f),
    meshTopLeft = Color(0xFF171513),
    meshTopRight = Color(0xFF171513),
    meshBottomLeft = Color(0xFF171513),
    meshBottomRight = Color(0xFF171513),
    isDynamicPalette = false,
)

/**
 * Central neutral dark-grey surface tokens for AMOLED black mode (`#0A0A0A`–`#181818` range)
 * so cards, sheets, dialogs, menus, dock, and mini-player stay distinguishable from `#000000`.
 */
object AmoledSurfaceColors {
    val PrimarySurface = Color(0xFF0E0E0E)
    val SecondarySurface = Color(0xFF141414)
    val Veil = Color(0xFF101010).copy(alpha = 0.88f)
    val Border = Color(0xFF242424)
    val Divider = Color(0xFF222222)
}

/**
 * Applies true-black `#000000` backgrounds and neutral dark-grey elevated surfaces (`#0E0E0E`–`#141414`)
 * for dark themes while leaving light/cream themes untouched.
 */
fun VayuColors.withAmoledBlack(): VayuColors {
    if (isLight) return this
    return VayuColors(
        background = Color.Black,
        primarySurface = AmoledSurfaceColors.PrimarySurface,
        secondarySurface = AmoledSurfaceColors.SecondarySurface,
        primaryText = primaryText,
        secondaryText = secondaryText,
        accent = accent,
        accentContainer = accentContainer,
        onAccent = onAccent,
        onAccentContainer = onAccentContainer,
        divider = AmoledSurfaceColors.Divider,
        error = error,
        onError = onError,
        destructive = destructive,
        onDestructive = onDestructive,
        isLight = false,
        glassSurface = AmoledSurfaceColors.PrimarySurface,
        selectedFill = selectedFill,
        border = AmoledSurfaceColors.Border,
        rim = rim,
        rimSubtle = AmoledSurfaceColors.Border,
        veil = AmoledSurfaceColors.Veil,
        glow = glow,
        accentText = accentText,
        rail = rail,
        switchOff = switchOff,
        meshTopLeft = meshTopLeft,
        meshTopRight = meshTopRight,
        meshBottomLeft = meshBottomLeft,
        meshBottomRight = meshBottomRight,
        secondaryContainer = secondaryContainer,
        tertiaryContainer = tertiaryContainer,
        isDynamicPalette = isDynamicPalette,
        isAmoledBlack = true,
    )
}

/**
 * Applies fully opaque surface container fills and disables ambient glow for Flat surface style.
 */
fun VayuColors.withFlatSurfaceStyle(): VayuColors {
    val flatPrimary = if (isAmoledBlack && !isLight) {
        AmoledSurfaceColors.PrimarySurface
    } else {
        primarySurface.copy(alpha = 1f)
    }
    val flatSecondary = if (isAmoledBlack && !isLight) {
        AmoledSurfaceColors.SecondarySurface
    } else {
        secondarySurface.copy(alpha = 1f)
    }
    return VayuColors(
        background = background,
        primarySurface = flatPrimary,
        secondarySurface = flatSecondary,
        primaryText = primaryText,
        secondaryText = secondaryText,
        accent = accent,
        accentContainer = accentContainer,
        onAccent = onAccent,
        onAccentContainer = onAccentContainer,
        divider = divider,
        error = error,
        onError = onError,
        destructive = destructive,
        onDestructive = onDestructive,
        isLight = isLight,
        glassSurface = flatPrimary,
        selectedFill = selectedFill,
        border = border,
        rim = flatSecondary,
        rimSubtle = border,
        veil = flatSecondary,
        glow = Color.Transparent,
        accentText = accentText,
        rail = rail,
        switchOff = switchOff,
        meshTopLeft = background,
        meshTopRight = background,
        meshBottomLeft = background,
        meshBottomRight = background,
        secondaryContainer = secondaryContainer,
        tertiaryContainer = tertiaryContainer,
        isDynamicPalette = isDynamicPalette,
        isAmoledBlack = isAmoledBlack,
    )
}

private val NowPlayingPrimaryCream = Color(0xFFF5F1EA)
private val NowPlayingSecondaryCream = NowPlayingPrimaryCream.copy(alpha = 0.70f)
private val NowPlayingCanvasBlack = Color(0xFF0A0A0C)
private val NowPlayingDarkGlyph = Color(0xFF211610)
private val NowPlayingTrackRail = NowPlayingPrimaryCream.copy(alpha = 0.20f)
private val NowPlayingBorderCream = NowPlayingPrimaryCream.copy(alpha = 0.30f)

val NowPlayingDefaultDarkVayuColors = VayuColors(
    background = NowPlayingCanvasBlack,
    primarySurface = Color(0xFF181416),
    secondarySurface = Color(0xFF242022),
    primaryText = NowPlayingPrimaryCream,
    secondaryText = NowPlayingSecondaryCream,
    accent = DarkVayuColors.accent,
    accentContainer = DarkVayuColors.accentContainer,
    onAccent = NowPlayingDarkGlyph,
    onAccentContainer = NowPlayingPrimaryCream,
    divider = NowPlayingBorderCream,
    error = DarkVayuColors.error,
    onError = DarkVayuColors.onError,
    destructive = DarkVayuColors.destructive,
    onDestructive = NowPlayingDarkGlyph,
    isLight = false,
    glassSurface = Color.White.copy(alpha = 0.10f),
    selectedFill = DarkVayuColors.accent.copy(alpha = 0.25f),
    border = NowPlayingBorderCream,
    rim = DarkVayuColors.rim,
    rimSubtle = NowPlayingBorderCream,
    veil = Color(0xFF181416).copy(alpha = 0.73f),
    glow = DarkVayuColors.accent.copy(alpha = 0.42f),
    accentText = DarkVayuColors.accentText,
    rail = NowPlayingTrackRail,
    switchOff = NowPlayingTrackRail,
    meshTopLeft = NowPlayingCanvasBlack,
    meshTopRight = NowPlayingCanvasBlack,
    meshBottomLeft = NowPlayingCanvasBlack,
    meshBottomRight = NowPlayingCanvasBlack,
    isDynamicPalette = false,
)

/**
 * Resolves the always-dark [VayuColors] tokens for Now Playing from a dark-mode [CoverPalette],
 * falling back to [NowPlayingDefaultDarkVayuColors] when Dynamic artwork is off or unavailable.
 */
fun CoverPalette?.toNowPlayingDarkVayuColors(
    dynamicArtworkEnabled: Boolean,
    fallbackDarkColors: VayuColors = NowPlayingDefaultDarkVayuColors,
): VayuColors {
    if (!dynamicArtworkEnabled || this == null) {
        return fallbackDarkColors
    }
    val base = this.toVayuColors()
    val resolvedPrimaryText = ensureDarkPrimaryTextContrast(
        seed = NowPlayingPrimaryCream,
        base = base,
        fallback = base.primaryText,
    )
    val resolvedAccentText = if (!this.accentTextMeetsContrast) {
        resolvedPrimaryText
    } else {
        ensureDarkAccentTextContrast(
            candidate = base.accentText,
            accent = base.accent,
            base = base,
            fallback = resolvedPrimaryText,
        )
    }
    return VayuColors(
        background = base.background,
        primarySurface = base.primarySurface,
        secondarySurface = base.secondarySurface,
        primaryText = resolvedPrimaryText,
        secondaryText = resolvedPrimaryText.copy(alpha = 0.72f),
        accent = base.accent,
        accentContainer = base.accentContainer,
        onAccent = base.onAccent,
        onAccentContainer = resolvedPrimaryText,
        divider = NowPlayingBorderCream,
        error = base.error,
        onError = base.onError,
        destructive = base.destructive,
        onDestructive = NowPlayingDarkGlyph,
        isLight = false,
        glassSurface = Color.White.copy(alpha = 0.10f),
        selectedFill = base.selectedFill,
        border = NowPlayingBorderCream,
        rim = base.rim,
        rimSubtle = NowPlayingBorderCream,
        veil = base.veil,
        glow = base.glow,
        accentText = resolvedAccentText,
        rail = NowPlayingTrackRail,
        switchOff = NowPlayingTrackRail,
        meshTopLeft = base.meshTopLeft,
        meshTopRight = base.meshTopRight,
        meshBottomLeft = base.meshBottomLeft,
        meshBottomRight = base.meshBottomRight,
        isDynamicPalette = true,
    )
}

private fun ensureDarkPrimaryTextContrast(
    seed: Color,
    base: VayuColors,
    fallback: Color,
): Color {
    val targetContrast = CoverPalette.MIN_TEXT_CONTRAST_RATIO + 0.1f
    val targets = listOf(
        base.background,
        base.primarySurface,
        base.secondarySurface,
        base.accentContainer,
    )
    val seedContrast = targets.minOf { VayuGlassContrast.contrastRatio(seed, it) }
    if (seedContrast >= targetContrast) return seed
    val (h, s, initialL) = colorToHsl(seed)
    var l = initialL
    while (l < 0.98f) {
        l += 0.01f
        val candidate = hslToColor(h, s, l.coerceAtMost(0.98f))
        if (targets.minOf { VayuGlassContrast.contrastRatio(candidate, it) } >= targetContrast) {
            return candidate
        }
    }
    return fallback
}

private fun ensureDarkAccentTextContrast(
    candidate: Color,
    accent: Color,
    base: VayuColors,
    fallback: Color,
): Color {
    val scrim = Color(CoverPalette.DARK_SCRIM_COLOR).copy(alpha = CoverPalette.SCRIM_OPACITY)
    val scrimmedTiles = listOf(
        scrim.compositeOver(base.meshTopLeft),
        scrim.compositeOver(base.meshTopRight),
        scrim.compositeOver(base.meshBottomLeft),
        scrim.compositeOver(base.meshBottomRight),
    )
    val glassSurface = Color.White.copy(alpha = 0.10f)
    val sheenStops = listOf(
        VayuGlassSpec.SheenTopLeftColor,
        VayuGlassSpec.SheenMiddleColor,
        VayuGlassSpec.SheenBottomRightColor,
    )
    val targets = buildList {
        add(base.background)
        add(base.primarySurface)
        add(base.secondarySurface)
        add(base.accentContainer)
        for (tile in scrimmedTiles) {
            add(tile)
            val surface = glassSurface.compositeOver(tile)
            add(surface)
            add(base.selectedFill.compositeOver(surface))
            for (sheen in sheenStops) {
                val floatingGlass = VayuGlassContrast.compositeGlassSurface(tile, base.veil, sheen)
                add(floatingGlass)
                add(base.selectedFill.compositeOver(floatingGlass))
            }
        }
        val sheetVeil = base.veil.copy(alpha = VayuGlassSpec.SHEET_DIALOG_VEIL_ALPHA)
        for (backdrop in listOf(Color.White, Color.Black)) {
            val scrimmedBackdrop = VayuGlassSpec.OverlayScrimColor.compositeOver(backdrop)
            for (sheen in sheenStops) {
                val sheetGlass = VayuGlassContrast.compositeGlassSurface(scrimmedBackdrop, sheetVeil, sheen)
                add(sheetGlass)
                add(base.selectedFill.compositeOver(sheetGlass))
            }
        }
    }

    val targetContrast = CoverPalette.MIN_TEXT_CONTRAST_RATIO + 0.1f
    if (targets.all { VayuGlassContrast.contrastRatio(candidate, it) >= targetContrast }) {
        return candidate
    }
    val (h, s, initialL) = colorToHsl(accent)
    var l = initialL
    var stepped = hslToColor(h, s, l)
    while (l < 0.86f - 1e-5f && targets.any { VayuGlassContrast.contrastRatio(stepped, it) < targetContrast }) {
        l = min(0.86f, l + 0.01f)
        stepped = hslToColor(h, s, l)
    }
    return if (targets.all { VayuGlassContrast.contrastRatio(stepped, it) >= targetContrast }) {
        stepped
    } else {
        fallback
    }
}

/**
 * Maps an extracted [CoverPalette] into the shared [VayuColors] token model
 * per UI_SPEC.md Section 19.7, Section 4, and Section 7.
 */
fun CoverPalette.toVayuColors(): VayuColors {
    val light = appearance == CoverAppearance.LIGHT && !isFallback
    val tl = Color(meshTopLeft)
    val tr = Color(meshTopRight)
    val bl = Color(meshBottomLeft)
    val br = Color(meshBottomRight)

    val bgMean = Color(
        red = (tl.red + tr.red + bl.red + br.red) * 0.25f,
        green = (tl.green + tr.green + bl.green + br.green) * 0.25f,
        blue = (tl.blue + tr.blue + bl.blue + br.blue) * 0.25f,
        alpha = 1f,
    )

    val scrimOverlay = if (light) {
        Color(CoverPalette.LIGHT_SCRIM_COLOR).copy(alpha = CoverPalette.SCRIM_OPACITY)
    } else {
        Color(CoverPalette.DARK_SCRIM_COLOR).copy(alpha = CoverPalette.SCRIM_OPACITY)
    }
    val screenBackground = scrimOverlay.compositeOver(bgMean)

    val glassSurfaceFill = if (light) {
        Color.White.copy(alpha = 0.52f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }
    val primarySurfaceFill = glassSurfaceFill.compositeOver(screenBackground)
    val secondarySurfaceFill = if (light) {
        Color.White.copy(alpha = 0.66f).compositeOver(screenBackground)
    } else {
        Color.White.copy(alpha = 0.16f).compositeOver(screenBackground)
    }

    val accentColor = Color(accent)
    val accentTextColor = Color(accentText)
    val onAccentColor = Color(onAccent)
    val fgColor = Color(foreground)
    val secondaryFgColor = Color(secondaryForeground)

    val selectedFillColor = accentColor.copy(alpha = 0.25f)
    val accentContainerColor = selectedFillColor.compositeOver(primarySurfaceFill)

    val borderColor = if (light) {
        Color(CoverPalette.COLOR_DARK_INK).copy(alpha = 0.15f)
    } else {
        Color.White.copy(alpha = 0.15f)
    }

    val rimHighlight = Color.White.copy(alpha = 0.40f)
    val veilColor = if (light) {
        Color.White.copy(alpha = 0.73f)
    } else {
        withHslLightness(bgMean, targetLightness = 0.12f).copy(alpha = 0.70f)
    }
    val glowColor = shiftHslLightness(
        color = bgMean,
        delta = if (light) -0.06f else 0.08f,
    ).copy(alpha = 0.42f)

    val railColor = fgColor.copy(alpha = 0.22f)
    val textTargetSurfaces = listOf(screenBackground, primarySurfaceFill, secondarySurfaceFill)
    val baseError = if (light) Color(0xFFB3261E) else Color(0xFFF2B8B5)
    val baseOnError = if (light) Color.White else Color(0xFF601410)
    val resolvedError = ensureSemanticTextContrast(
        seed = baseError,
        onColor = baseOnError,
        isLight = light,
        surfaces = textTargetSurfaces,
        fallback = fgColor,
    )
    val baseDestructive = if (light) Color(0xFFA63A2C) else Color(0xFFFABBB3)
    val baseOnDestructive = if (light) Color(0xFFFFFDF8) else Color(0xFF211610)
    val resolvedDestructive = ensureSemanticTextContrast(
        seed = baseDestructive,
        onColor = baseOnDestructive,
        isLight = light,
        surfaces = textTargetSurfaces,
        fallback = fgColor,
    )

    return VayuColors(
        background = screenBackground,
        primarySurface = primarySurfaceFill,
        secondarySurface = secondarySurfaceFill,
        primaryText = fgColor,
        secondaryText = secondaryFgColor,
        accent = accentColor,
        accentContainer = accentContainerColor,
        onAccent = onAccentColor,
        onAccentContainer = fgColor,
        divider = borderColor,
        error = resolvedError,
        onError = baseOnError,
        destructive = resolvedDestructive,
        onDestructive = baseOnDestructive,
        isLight = light,
        glassSurface = glassSurfaceFill,
        selectedFill = selectedFillColor,
        border = borderColor,
        rim = rimHighlight,
        rimSubtle = borderColor,
        veil = veilColor,
        glow = glowColor,
        accentText = accentTextColor,
        rail = railColor,
        switchOff = railColor,
        meshTopLeft = tl,
        meshTopRight = tr,
        meshBottomLeft = bl,
        meshBottomRight = br,
        isDynamicPalette = true,
    )
}

fun VayuColors.toNowPlayingDarkColorsFromTheme(): VayuColors {
    if (this === DarkVayuColors) return NowPlayingDefaultDarkVayuColors
    return VayuColors(
        background = NowPlayingCanvasBlack,
        primarySurface = primarySurface,
        secondarySurface = secondarySurface,
        primaryText = Color.White,
        secondaryText = Color.White.copy(alpha = 0.72f),
        accent = accent,
        accentContainer = accentContainer,
        onAccent = onAccent,
        onAccentContainer = Color.White,
        divider = Color.White.copy(alpha = 0.28f),
        error = error,
        onError = onError,
        destructive = destructive,
        onDestructive = onDestructive,
        isLight = false,
        glassSurface = Color.White.copy(alpha = 0.10f),
        selectedFill = accent.copy(alpha = 0.25f),
        border = Color.White.copy(alpha = 0.28f),
        rim = rim,
        rimSubtle = Color.White.copy(alpha = 0.28f),
        veil = primarySurface.copy(alpha = 0.78f),
        glow = accent.copy(alpha = 0.42f),
        accentText = accentText,
        rail = Color.White.copy(alpha = 0.22f),
        switchOff = Color.White.copy(alpha = 0.22f),
        meshTopLeft = NowPlayingCanvasBlack,
        meshTopRight = NowPlayingCanvasBlack,
        meshBottomLeft = NowPlayingCanvasBlack,
        meshBottomRight = NowPlayingCanvasBlack,
        secondaryContainer = secondaryContainer,
        tertiaryContainer = tertiaryContainer,
        isDynamicPalette = false,
    )
}

internal fun VayuColors.toMaterialColorScheme(): ColorScheme =
    if (isLight) {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            secondary = secondarySurface,
            onSecondary = primaryText,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onAccentContainer,
            tertiary = tertiaryContainer,
            tertiaryContainer = tertiaryContainer,
            background = background,
            onBackground = primaryText,
            surface = primarySurface,
            onSurface = primaryText,
            surfaceVariant = secondarySurface,
            onSurfaceVariant = secondaryText,
            surfaceContainerLowest = primarySurface,
            surfaceContainerLow = primarySurface,
            surfaceContainer = secondarySurface,
            surfaceContainerHigh = secondarySurface,
            surfaceContainerHighest = divider,
            outline = border,
            outlineVariant = divider,
            error = error,
            onError = onError,
        )
    } else {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            secondary = secondarySurface,
            onSecondary = primaryText,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onAccentContainer,
            tertiary = tertiaryContainer,
            tertiaryContainer = tertiaryContainer,
            background = background,
            onBackground = primaryText,
            surface = primarySurface,
            onSurface = primaryText,
            surfaceVariant = secondarySurface,
            onSurfaceVariant = secondaryText,
            surfaceContainerLowest = background,
            surfaceContainerLow = primarySurface,
            surfaceContainer = primarySurface,
            surfaceContainerHigh = secondarySurface,
            surfaceContainerHighest = secondarySurface,
            outline = border,
            outlineVariant = divider,
            error = error,
            onError = onError,
        )
    }

private fun ensureSemanticTextContrast(
    seed: Color,
    onColor: Color,
    isLight: Boolean,
    surfaces: List<Color>,
    fallback: Color,
): Color {
    val targetContrast = CoverPalette.MIN_TEXT_CONTRAST_RATIO + 0.1f
    val minExistingContrast = minOf(
        surfaces.minOf { VayuGlassContrast.contrastRatio(seed, it) },
        VayuGlassContrast.contrastRatio(onColor, seed),
    )
    if (minExistingContrast >= targetContrast) return seed

    val (h, s, initialL) = colorToHsl(seed)
    val minL = 0.20f
    val maxL = 0.94f
    val step = 0.01f
    var l = initialL
    var bestColor = seed
    var bestScore = minExistingContrast

    if (!isLight) {
        while (l <= maxL + 1e-4f) {
            val candidate = hslToColor(h, s, l.coerceAtMost(maxL))
            val score = minOf(
                surfaces.minOf { VayuGlassContrast.contrastRatio(candidate, it) },
                VayuGlassContrast.contrastRatio(onColor, candidate),
            )
            if (score > bestScore) {
                bestScore = score
                bestColor = candidate
            }
            if (score >= targetContrast) return candidate
            l += step
        }
    } else {
        while (l >= minL - 1e-4f) {
            val candidate = hslToColor(h, s, l.coerceAtLeast(minL))
            val score = minOf(
                surfaces.minOf { VayuGlassContrast.contrastRatio(candidate, it) },
                VayuGlassContrast.contrastRatio(onColor, candidate),
            )
            if (score > bestScore) {
                bestScore = score
                bestColor = candidate
            }
            if (score >= targetContrast) return candidate
            l -= step
        }
    }

    return if (bestScore >= CoverPalette.MIN_TEXT_CONTRAST_RATIO) bestColor else fallback
}

private fun withHslLightness(color: Color, targetLightness: Float): Color {
    val (h, s, _) = colorToHsl(color)
    return hslToColor(h, s, targetLightness.coerceIn(0f, 1f))
}

private fun shiftHslLightness(color: Color, delta: Float): Color {
    val (h, s, l) = colorToHsl(color)
    return hslToColor(h, s, (l + delta).coerceIn(0f, 1f))
}

private fun colorToHsl(color: Color): Triple<Float, Float, Float> {
    val r = color.red.coerceIn(0f, 1f)
    val g = color.green.coerceIn(0f, 1f)
    val b = color.blue.coerceIn(0f, 1f)
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val l = (minC + maxC) * 0.5f
    if (maxC == minC) return Triple(0f, 0f, l)
    val d = maxC - minC
    val s = if (l <= 0.5f) d / (maxC + minC) else d / (2f - maxC - minC)
    val rawHue = when {
        r == maxC -> ((maxC - b) / d) - ((maxC - g) / d)
        g == maxC -> 2f + ((maxC - r) / d) - ((maxC - b) / d)
        else -> 4f + ((maxC - g) / d) - ((maxC - r) / d)
    }
    val h = (((rawHue / 6f) % 1f + 1f) % 1f) * 360f
    return Triple(h, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
}

private fun hslToColor(hDegrees: Float, s: Float, l: Float): Color {
    val hNorm = (((hDegrees % 360f) + 360f) % 360f) / 360f
    val sc = s.coerceIn(0f, 1f)
    val lc = l.coerceIn(0f, 1f)
    if (sc == 0f) return Color(lc, lc, lc, 1f)
    val m2 = if (lc <= 0.5f) lc * (1f + sc) else lc + sc - lc * sc
    val m1 = 2f * lc - m2
    fun chan(raw: Float): Float {
        val hue = ((raw % 1f) + 1f) % 1f
        return when {
            hue < 1f / 6f -> m1 + (m2 - m1) * hue * 6f
            hue < 0.5f -> m2
            hue < 2f / 3f -> m1 + (m2 - m1) * (2f / 3f - hue) * 6f
            else -> m1
        }
    }
    val r = (chan(hNorm + 1f / 3f) * 255f).roundToInt().coerceIn(0, 255)
    val g = (chan(hNorm) * 255f).roundToInt().coerceIn(0, 255)
    val b = (chan(hNorm - 1f / 3f) * 255f).roundToInt().coerceIn(0, 255)
    return Color(red = r / 255f, green = g / 255f, blue = b / 255f, alpha = 1f)
}

val LocalVayuColors = staticCompositionLocalOf { LightVayuColors }
