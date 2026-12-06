package io.github.khaledx5.dominoscore.ui.credits

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.khaledx5.dominoscore.credits.Contributor
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CreditsContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var backClicked = false

    private fun show(state: CreditsUiState) = composeRule.setContent {
        DominoTheme { CreditsContent(state = state, onBack = { backClicked = true }) }
    }

    @Test
    fun showsEveryNameWithItsRoleAndTheClosingLine() {
        show(
            CreditsUiState.Ready(
                listOf(Contributor("Omar", "عمر", roleEn = "Game ideas"), Contributor("Mona", "منى")),
            ),
        )

        composeRule.onNodeWithText("Special thanks").assertIsDisplayed()
        composeRule.onNodeWithText("Omar").assertIsDisplayed()
        composeRule.onNodeWithText("Game ideas").assertIsDisplayed()
        composeRule.onNodeWithText("Mona").assertIsDisplayed()
        composeRule.onNodeWithText("And every tester who played with us 💚").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun anEmptyListStillThanksTheTesters() {
        show(CreditsUiState.Ready(emptyList()))

        composeRule.onNodeWithText("And every tester who played with us 💚").assertIsDisplayed()
    }

    @Test
    fun theBackArrowLeavesTheScreen() {
        show(CreditsUiState.Loading)

        composeRule.onNodeWithContentDescription("Back").performClick()

        assertTrue(backClicked)
    }
}
