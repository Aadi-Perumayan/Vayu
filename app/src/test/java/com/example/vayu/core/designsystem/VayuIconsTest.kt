package com.example.vayu.core.designsystem

import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class VayuIconsTest {

    @Test
    fun allIconsHave24GridAndNonEmptyPaths() {
        val allIcons = listOf(
            "Home" to VayuIcons.Home,
            "Tracks" to VayuIcons.Tracks,
            "Albums" to VayuIcons.Albums,
            "Folders" to VayuIcons.Folders,
            "Playlists" to VayuIcons.Playlists,
            "Settings" to VayuIcons.Settings,
            "Lyrics" to VayuIcons.Lyrics,
            "Queue" to VayuIcons.Queue,
            "Modes" to VayuIcons.Modes,
            "ChevronUp" to VayuIcons.ChevronUp,
            "ChevronDown" to VayuIcons.ChevronDown,
            "Expand" to VayuIcons.Expand,
            "Moon" to VayuIcons.Moon,
            "Search" to VayuIcons.Search,
            "Filters" to VayuIcons.Filters,
            "Sort" to VayuIcons.Sort,
            "Close" to VayuIcons.Close,
            "Back" to VayuIcons.Back,
            "Check" to VayuIcons.Check,
            "FavoriteOutline" to VayuIcons.FavoriteOutline,
            "Favorite" to VayuIcons.Favorite,
            "Play" to VayuIcons.Play,
            "Pause" to VayuIcons.Pause,
            "Next" to VayuIcons.Next,
            "Previous" to VayuIcons.Previous,
            "Rewind10" to VayuIcons.Rewind10,
            "Forward10" to VayuIcons.Forward10,
            "More" to VayuIcons.More,
            "ChevronRight" to VayuIcons.ChevronRight,
            "Add" to VayuIcons.Add,
            "Shuffle" to VayuIcons.Shuffle,
            "Repeat" to VayuIcons.Repeat,
            "RepeatOne" to VayuIcons.RepeatOne,
            "PlayNext" to VayuIcons.PlayNext,
            "PlaylistAdd" to VayuIcons.PlaylistAdd,
            "Person" to VayuIcons.Person,
            "Info" to VayuIcons.Info,
            "Share" to VayuIcons.Share,
            "Delete" to VayuIcons.Delete,
            "Equalizer" to VayuIcons.Equalizer,
            "Focus" to VayuIcons.Focus,
            "Bedside" to VayuIcons.Bedside,
            "Edit" to VayuIcons.Edit,
            "Image" to VayuIcons.Image,
            "DragHandle" to VayuIcons.DragHandle,
            "Refresh" to VayuIcons.Refresh,
            "ImportFile" to VayuIcons.ImportFile,
            "Paste" to VayuIcons.Paste,
            "Reorder" to VayuIcons.Reorder,
            "Contrast" to VayuIcons.Contrast,
            "Palette" to VayuIcons.Palette,
            "PlayCircle" to VayuIcons.PlayCircle,
            "Volume" to VayuIcons.Volume,
            "Bell" to VayuIcons.Bell,
            "Battery" to VayuIcons.Battery,
            "BatteryEmpty" to VayuIcons.BatteryEmpty,
            "BatteryLow" to VayuIcons.BatteryLow,
            "BatteryMedium" to VayuIcons.BatteryMedium,
            "BatteryFull" to VayuIcons.BatteryFull,
            "Shield" to VayuIcons.Shield,
            "ExternalLink" to VayuIcons.ExternalLink,
            "Document" to VayuIcons.Document,
            "Restore" to VayuIcons.Restore,
            "Rebuild" to VayuIcons.Rebuild,
        )

        assertEquals(64, allIcons.size)

        allIcons.forEach { (name, vector) ->
            assertEquals("$name defaultWidth", 24.dp, vector.defaultWidth)
            assertEquals("$name defaultHeight", 24.dp, vector.defaultHeight)
            assertEquals("$name viewportWidth", 24f, vector.viewportWidth)
            assertEquals("$name viewportHeight", 24f, vector.viewportHeight)
            val pathCount = countVectorPaths(vector.root)
            assertTrue("$name should have at least one VectorPath", pathCount > 0)
        }
    }

    @Test
    fun iconsAreLazilyCachedSingletons() {
        assertSame(VayuIcons.Home, VayuIcons.Home)
        assertSame(VayuIcons.Tracks, VayuIcons.Tracks)
        assertSame(VayuIcons.Albums, VayuIcons.Albums)
        assertSame(VayuIcons.Folders, VayuIcons.Folders)
        assertSame(VayuIcons.Playlists, VayuIcons.Playlists)
        assertSame(VayuIcons.Play, VayuIcons.Play)
        assertSame(VayuIcons.Pause, VayuIcons.Pause)
        assertSame(VayuIcons.Favorite, VayuIcons.Favorite)
        assertSame(VayuIcons.FavoriteOutline, VayuIcons.FavoriteOutline)
        assertSame(VayuIcons.Rewind10, VayuIcons.Rewind10)
        assertSame(VayuIcons.Forward10, VayuIcons.Forward10)
    }

    private fun countVectorPaths(group: VectorGroup): Int {
        var count = 0
        for (i in 0 until group.size) {
            when (val node = group[i]) {
                is VectorPath -> if (node.pathData.isNotEmpty()) count++
                is VectorGroup -> count += countVectorPaths(node)
            }
        }
        return count
    }
}
