package com.example.vayu.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates a Baseline Profile covering Vayu's Stage 7 user journeys.
 * Run on a connected Android 13+ device via:
 *   ./gradlew :app:generateBaselineProfile
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() {
        rule.collect(
            packageName = TARGET_PACKAGE,
            includeInStartupProfile = true,
        ) {
            pressHome()
            startActivityAndWait()
            waitForFirst(
                By.res("home_settings_button"),
                By.text("Home"),
                timeoutMs = 5_000,
            )

            // Cold start on Home and scroll Home shelves
            scrollPrimaryContainer(Direction.DOWN)
            scrollPrimaryContainer(Direction.UP)

            // Switch through all five tabs and exercise key lists/grids
            tapTabAndWait(tag = "nav_tab_tracks", label = "Tracks")
            scrollPrimaryContainer(Direction.DOWN)
            scrollPrimaryContainer(Direction.UP)

            // Start playback if a track is present so mini-player, Now Playing & Modes are exercised
            device.findObject(By.res("track_row"))?.let { row ->
                row.click()
                device.wait(Until.hasObject(By.res("mini_player_open")), 2_500)
            }

            tapTabAndWait(tag = "nav_tab_albums", label = "Albums")
            scrollPrimaryContainer(Direction.DOWN)
            scrollPrimaryContainer(Direction.UP)

            // Open an album detail if present and navigate back
            findFirst(
                By.res("album_card"),
                By.descContains("album artwork"),
            )?.let { albumCard ->
                albumCard.click()
                device.waitForIdle()
                device.pressBack()
                device.waitForIdle()
            }

            tapTabAndWait(tag = "nav_tab_folders", label = "Folders")
            tapTabAndWait(tag = "nav_tab_playlists", label = "Playlists")
            tapTabAndWait(tag = "nav_tab_home", label = "Home")

            // Open Now Playing, open & close the Modes panel, and return
            findFirst(
                By.res("mini_player_open"),
                By.descContains("Now playing:"),
            )?.let { miniPlayer ->
                miniPlayer.click()
                if (waitForFirst(
                        By.res("now_playing_modes_button"),
                        By.text("Modes"),
                        timeoutMs = 2_500,
                    ) != null
                ) {
                    findFirst(
                        By.res("now_playing_modes_button"),
                        By.text("Modes"),
                    )?.let { modesButton ->
                        modesButton.click()
                        device.wait(Until.hasObject(By.res("modes_panel")), 2_000)
                        device.pressBack()
                        device.waitForIdle()
                    }
                    device.pressBack()
                    device.waitForIdle()
                }
            }

            // Open Settings, scroll, and return
            findFirst(
                By.res("home_settings_button"),
                By.desc("Settings"),
            )?.let { settingsBtn ->
                settingsBtn.click()
                if (device.wait(Until.hasObject(By.text("Settings")), 2_500)) {
                    scrollPrimaryContainer(Direction.DOWN)
                    device.pressBack()
                    device.waitForIdle()
                }
            }
        }
    }

    private fun MacrobenchmarkScope.tapTabAndWait(tag: String, label: String) {
        findFirst(By.res(tag), By.text(label))?.click()
        device.waitForIdle()
    }

    private fun MacrobenchmarkScope.findFirst(
        primary: BySelector,
        fallback: BySelector,
    ): UiObject2? = device.findObject(primary) ?: device.findObject(fallback)

    private fun MacrobenchmarkScope.waitForFirst(
        primary: BySelector,
        fallback: BySelector,
        timeoutMs: Long,
    ): UiObject2? {
        if (device.wait(Until.hasObject(primary), timeoutMs)) {
            return device.findObject(primary)
        }
        if (device.wait(Until.hasObject(fallback), 500)) {
            return device.findObject(fallback)
        }
        return null
    }

    private fun MacrobenchmarkScope.scrollPrimaryContainer(direction: Direction) {
        val scrollable = device.findObject(By.scrollable(true)) ?: return
        scrollable.setGestureMargin(device.displayWidth / 5)
        scrollable.fling(direction)
        device.waitForIdle()
    }

    private companion object {
        const val TARGET_PACKAGE = "io.github.aadiperumayan.vayu"
    }
}
