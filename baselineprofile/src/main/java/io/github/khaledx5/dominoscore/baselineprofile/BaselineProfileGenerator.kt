package io.github.khaledx5.dominoscore.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the code a person runs first: a cold start to Home, then the screens most opened from it.
 * Run with ./gradlew :app:generateBaselineProfile; the result is saved in app/src/release/generated.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startupAndMainScreens() = rule.collect(packageName = TARGET_PACKAGE, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        waitForHome()
        openHistoryAndStatistics()
        openNewGameSetup()
    }
}
