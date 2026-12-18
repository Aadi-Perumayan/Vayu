package com.example.vayu.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.vayu.core.model.ListDensity

@Immutable
data class VayuListDensityDimensions(
    val density: ListDensity = ListDensity.COMFORTABLE,
    val trackRowMinHeight: Dp = 60.dp,
    val trackRowThumbnailSize: Dp = 44.dp,
    val trackRowVerticalPadding: Dp = 8.dp,
    val albumPillRowMinHeight: Dp = 64.dp,
    val albumPillThumbnailSize: Dp = 52.dp,
    val albumPillVerticalPadding: Dp = 6.dp,
    val folderRowMinHeight: Dp = 64.dp,
    val folderRowVerticalPadding: Dp = 12.dp,
    val queueRowMinHeight: Dp = 60.dp,
    val queueRowThumbnailSize: Dp = 44.dp,
    val queueRowVerticalPadding: Dp = 8.dp,
    val smartListRowMinHeight: Dp = 72.dp,
    val smartListRowCoverSize: Dp = 56.dp,
    val playlistRowMinHeight: Dp = 96.dp,
    val playlistRowCoverSize: Dp = 80.dp,
    val playlistCardInnerPadding: Dp = 8.dp,
)

private val ComfortableListDensityDimensions = VayuListDensityDimensions()

private val CompactListDensityDimensions = VayuListDensityDimensions(
    density = ListDensity.COMPACT,
    trackRowMinHeight = 50.dp,
    trackRowThumbnailSize = 36.dp,
    trackRowVerticalPadding = 6.dp,
    albumPillRowMinHeight = 52.dp,
    albumPillThumbnailSize = 42.dp,
    albumPillVerticalPadding = 4.dp,
    folderRowMinHeight = 52.dp,
    folderRowVerticalPadding = 8.dp,
    queueRowMinHeight = 50.dp,
    queueRowThumbnailSize = 36.dp,
    queueRowVerticalPadding = 6.dp,
    smartListRowMinHeight = 60.dp,
    smartListRowCoverSize = 46.dp,
    playlistRowMinHeight = 78.dp,
    playlistRowCoverSize = 64.dp,
    playlistCardInnerPadding = 6.dp,
)

fun listDensityDimensionsFor(density: ListDensity): VayuListDensityDimensions = when (density) {
    ListDensity.COMFORTABLE -> ComfortableListDensityDimensions
    ListDensity.COMPACT -> CompactListDensityDimensions
}

val LocalVayuListDensity = staticCompositionLocalOf { ComfortableListDensityDimensions }
