package com.example.vayu.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates a Baseline Profile covering Vayu's primary user journeys.
 * Run on a physical Android 13+ device (e.g., Galaxy A35) via:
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
            device.waitForIdle()

            // Switch across all five tabs and exercise key lists/grids
            tapTabAndWait("Tracks")
            scrollPrimaryContainer(Direction.DOWN)
            scrollPrimaryContainer(Direction.UP)

            // Play the first visible track if available so mini-player & Now Playing are exercised
            device.findObject(By.descContains("Track options for "))?.let { optionsIcon ->
                val bounds = optionsIcon.visibleBounds
                device.click(bounds.left - 120, bounds.centerY())
                device.waitForIdle()
            }

            tapTabAndWait("Albums")
            scrollPrimaryContainer(Direction.DOWN)
            scrollPrimaryContainer(Direction.UP)

            // Open first album if visible, then navigate back
            device.findObject(By.descContains("album artwork"))?.let { albumArt ->
                albumArt.click()
                device.waitForIdle()
                device.pressBack()
                device.waitForIdle()
            }

            tapTabAndWait("Folders")
            tapTabAndWait("Playlists")
            tapTabAndWait("Home")

            // Open Now Playing from mini-player (if loaded), open Queue, and collapse back
            device.findObject(By.desc("Next track"))?.let { nextBtn ->
                val miniBounds = nextBtn.visibleBounds
                device.click(miniBounds.left - 240, miniBounds.centerY())
                if (device.wait(Until.hasObject(By.text("NOW PLAYING")), 2_500)) {
                    device.findObject(By.desc("Open queue"))?.click()
                    device.wait(Until.hasObject(By.text("Queue")), 2_000)
                    device.pressBack()
                    device.waitForIdle()
                    device.pressBack()
                    device.waitForIdle()
                }
            }

            // Open Settings and scroll through sections
            device.findObject(By.desc("Settings"))?.let { settingsBtn ->
                settingsBtn.click()
                if (device.wait(Until.hasObject(By.text("Settings")), 2_500)) {
                    scrollPrimaryContainer(Direction.DOWN)
                    device.pressBack()
                    device.waitForIdle()
                }
            }
        }
    }

    private fun MacrobenchmarkScope.tapTabAndWait(label: String) {
        device.findObject(By.text(label))?.click()
        device.waitForIdle()
    }

    private fun MacrobenchmarkScope.scrollPrimaryContainer(direction: Direction) {
        val scrollable = device.findObject(By.scrollable(true)) ?: return
        scrollable.setGestureMargin(device.displayWidth / 5)
        scrollable.fling(direction)
        device.waitForIdle()
    }

    private companion object {
        const val TARGET_PACKAGE = "com.example.vayu"
    }
}
