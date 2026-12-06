package io.github.khaledx5.dominoscore.ui.settings

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ThemeSettingsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val folder = TemporaryFolder()

    private val testScope = TestScope(UnconfinedTestDispatcher())

    private val store = DataStoreThemeSettingsStore(
        PreferenceDataStoreFactory.create(scope = testScope.backgroundScope) {
            folder.root.resolve("settings.preferences_pb")
        },
    )

    @Test
    fun systemFollowsThePhoneAndTheOthersAreFixed() {
        assertTrue(ThemeMode.SYSTEM.isDark(systemIsDark = true))
        assertFalse(ThemeMode.SYSTEM.isDark(systemIsDark = false))
        assertFalse(ThemeMode.LIGHT.isDark(systemIsDark = true))
        assertTrue(ThemeMode.DARK.isDark(systemIsDark = false))
    }

    @Test
    fun thePhoneDecidesUntilAThemeIsPicked() = testScope.runTest {
        assertEquals(ThemeMode.SYSTEM, store.mode.first())
    }

    @Test
    fun remembersThePickedTheme() = testScope.runTest {
        store.setMode(ThemeMode.DARK)

        assertEquals(ThemeMode.DARK, store.mode.first())
    }

    @Test
    fun theTilesShowTheChoiceAndReportTheTap() {
        var picked: ThemeMode? = null
        composeRule.setContent {
            DominoTheme { ThemeOptions(selected = ThemeMode.LIGHT, onSelect = { picked = it }) }
        }

        composeRule.onNodeWithText("Light").assertIsSelected()
        composeRule.onNodeWithText("Dark", useUnmergedTree = true).performClick()

        assertEquals(ThemeMode.DARK, picked)
    }
}
