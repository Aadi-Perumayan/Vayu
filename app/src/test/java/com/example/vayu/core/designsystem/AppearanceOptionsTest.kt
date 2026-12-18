package com.example.vayu.core.designsystem

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.vayu.core.model.CardRoundness
import com.example.vayu.core.model.CoverShape
import com.example.vayu.core.model.DockLabelsMode
import com.example.vayu.core.model.ListDensity
import com.example.vayu.core.model.LyricsTextSize
import com.example.vayu.core.model.ProgressBarStyle
import com.example.vayu.data.preferences.AppPreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AppearanceOptionsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun enums_parseValidAndUnknownValuesFallBackToDefault() {
        assertEquals(ListDensity.COMFORTABLE, ListDensity.fromStoredValue(null))
        assertEquals(ListDensity.COMFORTABLE, ListDensity.fromStoredValue("INVALID"))
        assertEquals(ListDensity.COMPACT, ListDensity.fromStoredValue("COMPACT"))

        assertEquals(CardRoundness.NORMAL, CardRoundness.fromStoredValue(null))
        assertEquals(CardRoundness.NORMAL, CardRoundness.fromStoredValue("INVALID"))
        assertEquals(CardRoundness.SHARP, CardRoundness.fromStoredValue("SHARP"))
        assertEquals(CardRoundness.ROUND, CardRoundness.fromStoredValue("ROUND"))

        assertEquals(CoverShape.ROUNDED, CoverShape.fromStoredValue(null))
        assertEquals(CoverShape.ROUNDED, CoverShape.fromStoredValue("INVALID"))
        assertEquals(CoverShape.SQUARE, CoverShape.fromStoredValue("SQUARE"))
        assertEquals(CoverShape.CIRCLE, CoverShape.fromStoredValue("CIRCLE"))

        assertEquals(DockLabelsMode.ALWAYS, DockLabelsMode.fromStoredValue(null))
        assertEquals(DockLabelsMode.ALWAYS, DockLabelsMode.fromStoredValue("INVALID"))
        assertEquals(DockLabelsMode.SELECTED_ONLY, DockLabelsMode.fromStoredValue("SELECTED_ONLY"))
        assertEquals(DockLabelsMode.NONE, DockLabelsMode.fromStoredValue("NONE"))

        assertEquals(ProgressBarStyle.STRAIGHT, ProgressBarStyle.fromStoredValue(null))
        assertEquals(ProgressBarStyle.STRAIGHT, ProgressBarStyle.fromStoredValue("INVALID"))
        assertEquals(ProgressBarStyle.WAVY, ProgressBarStyle.fromStoredValue("WAVY"))

        assertEquals(LyricsTextSize.MEDIUM, LyricsTextSize.fromStoredValue(null))
        assertEquals(LyricsTextSize.MEDIUM, LyricsTextSize.fromStoredValue("INVALID"))
        assertEquals(LyricsTextSize.SMALL, LyricsTextSize.fromStoredValue("SMALL"))
        assertEquals(LyricsTextSize.LARGE, LyricsTextSize.fromStoredValue("LARGE"))
        assertEquals(LyricsTextSize.EXTRA_LARGE, LyricsTextSize.fromStoredValue("EXTRA_LARGE"))
    }

    @Test
    fun datastore_persistsAllAppearanceOptionsAndFallsBackSafely() = runBlocking {
        val file = File(tempFolder.root, "appearance_options.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { file })
        val prefs = AppPreferencesDataStore(dataStore)

        assertEquals(ListDensity.COMFORTABLE, prefs.listDensity.first())
        assertEquals(CardRoundness.NORMAL, prefs.cardRoundness.first())
        assertEquals(CoverShape.ROUNDED, prefs.coverShape.first())
        assertEquals(DockLabelsMode.ALWAYS, prefs.dockLabelsMode.first())
        assertEquals(ProgressBarStyle.STRAIGHT, prefs.progressBarStyle.first())
        assertEquals(LyricsTextSize.MEDIUM, prefs.lyricsTextSize.first())

        prefs.setListDensity(ListDensity.COMPACT)
        prefs.setCardRoundness(CardRoundness.ROUND)
        prefs.setCoverShape(CoverShape.CIRCLE)
        prefs.setDockLabelsMode(DockLabelsMode.NONE)
        prefs.setProgressBarStyle(ProgressBarStyle.WAVY)
        prefs.setLyricsTextSize(LyricsTextSize.EXTRA_LARGE)

        assertEquals(ListDensity.COMPACT, prefs.listDensity.first())
        assertEquals(CardRoundness.ROUND, prefs.cardRoundness.first())
        assertEquals(CoverShape.CIRCLE, prefs.coverShape.first())
        assertEquals(DockLabelsMode.NONE, prefs.dockLabelsMode.first())
        assertEquals(ProgressBarStyle.WAVY, prefs.progressBarStyle.first())
        assertEquals(LyricsTextSize.EXTRA_LARGE, prefs.lyricsTextSize.first())

        dataStore.edit { mutable ->
            mutable[stringPreferencesKey("list_density")] = "BAD"
            mutable[stringPreferencesKey("card_roundness")] = "BAD"
            mutable[stringPreferencesKey("cover_shape")] = "BAD"
            mutable[stringPreferencesKey("dock_labels")] = "BAD"
            mutable[stringPreferencesKey("progress_bar_style")] = "BAD"
            mutable[stringPreferencesKey("lyrics_text_size")] = "BAD"
        }

        assertEquals(ListDensity.COMFORTABLE, prefs.listDensity.first())
        assertEquals(CardRoundness.NORMAL, prefs.cardRoundness.first())
        assertEquals(CoverShape.ROUNDED, prefs.coverShape.first())
        assertEquals(DockLabelsMode.ALWAYS, prefs.dockLabelsMode.first())
        assertEquals(ProgressBarStyle.STRAIGHT, prefs.progressBarStyle.first())
        assertEquals(LyricsTextSize.MEDIUM, prefs.lyricsTextSize.first())
    }

    @Test
    fun listDensity_compactReducesDimensionsBy15To20PercentAndKeepsTouchTargets() {
        val comfortable = listDensityDimensionsFor(ListDensity.COMFORTABLE)
        val compact = listDensityDimensionsFor(ListDensity.COMPACT)

        assertTrue(compact.trackRowMinHeight >= 48.dp)
        assertTrue(compact.albumPillRowMinHeight >= 48.dp)
        assertTrue(compact.folderRowMinHeight >= 48.dp)
        assertTrue(compact.queueRowMinHeight >= 48.dp)

        assertTrue(compact.trackRowMinHeight < comfortable.trackRowMinHeight)
        assertTrue(compact.trackRowThumbnailSize < comfortable.trackRowThumbnailSize)
        assertTrue(compact.trackRowVerticalPadding < comfortable.trackRowVerticalPadding)
        assertTrue(compact.albumPillRowMinHeight < comfortable.albumPillRowMinHeight)
        assertTrue(compact.albumPillThumbnailSize < comfortable.albumPillThumbnailSize)
        assertTrue(compact.playlistRowMinHeight < comfortable.playlistRowMinHeight)
        assertTrue(compact.playlistRowCoverSize < comfortable.playlistRowCoverSize)

        val ratio = compact.trackRowMinHeight.value / comfortable.trackRowMinHeight.value
        assertTrue("Expected ~0.80..0.85 ratio, got $ratio", ratio in 0.78f..0.86f)
    }

    @Test
    fun cardRoundness_mapsSharpNormalRoundWhileKeepingDockAndPillUnchanged() {
        val normal = vayuShapesForRoundness(CardRoundness.NORMAL)
        val sharp = vayuShapesForRoundness(CardRoundness.SHARP)
        val round = vayuShapesForRoundness(CardRoundness.ROUND)

        assertEquals(4.dp, sharp.cardRadiusDp)
        assertEquals(4.dp, sharp.dialogRadiusDp)
        assertEquals(4.dp, sharp.bottomSheetRadiusDp)
        assertEquals(4.dp, sharp.smallCardRadiusDp)

        assertEquals(24.dp, normal.cardRadiusDp)
        assertEquals(28.dp, normal.dialogRadiusDp)
        assertEquals(32.dp, normal.bottomSheetRadiusDp)
        assertEquals(14.dp, normal.smallCardRadiusDp)

        assertEquals(normal.cardRadiusDp * 1.5f, round.cardRadiusDp)
        assertEquals(normal.dialogRadiusDp * 1.5f, round.dialogRadiusDp)
        assertEquals(normal.bottomSheetRadiusDp * 1.5f, round.bottomSheetRadiusDp)
        assertEquals(normal.smallCardRadiusDp * 1.5f, round.smallCardRadiusDp)

        assertEquals(normal.navigationDock, sharp.navigationDock)
        assertEquals(normal.navigationDock, round.navigationDock)
        assertEquals(normal.pill, sharp.pill)
        assertEquals(normal.pill, round.pill)
        assertEquals(normal.playButton, sharp.playButton)
        assertEquals(normal.playButton, round.playButton)
    }

    @Test
    fun coverShapeAndLyricsTextSize_mapExpectedShapesAndMultipliers() {
        val roundedDefault = RoundedCornerShape(12.dp)
        assertEquals(roundedDefault, resolveCoverShape(CoverShape.ROUNDED, roundedDefault))
        assertEquals(RectangleShape, resolveCoverShape(CoverShape.SQUARE, roundedDefault))
        assertEquals(CircleShape, resolveCoverShape(CoverShape.CIRCLE, roundedDefault))

        assertEquals(0.85f, LyricsTextSize.SMALL.multiplier, 0.001f)
        assertEquals(1.0f, LyricsTextSize.MEDIUM.multiplier, 0.001f)
        assertEquals(1.2f, LyricsTextSize.LARGE.multiplier, 0.001f)
        assertEquals(1.4f, LyricsTextSize.EXTRA_LARGE.multiplier, 0.001f)
    }
}
