package io.github.khaledx5.dominoscore.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

/** The app under test: the release build the profile is made for. */
const val TARGET_PACKAGE = "io.github.khaledx5.dominoscore"

/** The animated loading screen plays on every launch, so Home can take a few seconds to appear. */
private const val SCREEN_TIMEOUT_MS = 10_000L

/** The device runs in English: the journeys find buttons by their English text and descriptions. */
fun MacrobenchmarkScope.waitForHome() {
    check(device.wait(Until.hasObject(By.text("New game")), SCREEN_TIMEOUT_MS)) { "Home did not appear" }
}

fun MacrobenchmarkScope.openHistoryAndStatistics() {
    device.findObject(By.desc("Game history")).click()
    check(device.wait(Until.hasObject(By.text("Statistics")), SCREEN_TIMEOUT_MS)) { "History did not open" }
    device.findObject(By.text("Statistics")).click()
    device.waitForIdle()
    device.pressBack()
    waitForHome()
}

fun MacrobenchmarkScope.openNewGameSetup() {
    device.findObject(By.text("New game")).click()
    check(device.wait(Until.hasObject(By.text("Start game")), SCREEN_TIMEOUT_MS)) { "Setup did not open" }
    device.pressBack()
    waitForHome()
}
