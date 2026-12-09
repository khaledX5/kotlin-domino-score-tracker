package io.github.khaledx5.dominoscore.ui.settings

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WidgetOptionsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun show(status: HomeWidgetStatus, onAdd: () -> Unit = {}) {
        composeRule.setContent { DominoTheme { WidgetOptions(status = status, onAdd = onAdd) } }
    }

    @Test
    fun theButtonAsksTheLauncherToAddTheWidget() {
        var adds = 0
        show(HomeWidgetStatus.CAN_ADD) { adds++ }

        composeRule.onNodeWithText("Add to home screen").performClick()

        assertEquals(1, adds)
    }

    @Test
    fun aPlacedWidgetSaysHowToRemoveItAndHidesTheButton() {
        show(HomeWidgetStatus.PLACED)

        composeRule.onNodeWithText("On your home screen ✓").assertExists()
        composeRule.onNodeWithText("then choose Remove", substring = true).assertExists()
        composeRule.onNodeWithText("Add to home screen").assertDoesNotExist()
    }

    @Test
    fun withoutLauncherSupportItExplainsTheManualWay() {
        show(HomeWidgetStatus.ADD_BY_HAND)

        composeRule.onNodeWithText("tap Widgets, then pick \"Game score\"", substring = true).assertExists()
        composeRule.onNodeWithText("Add to home screen").assertDoesNotExist()
    }
}
