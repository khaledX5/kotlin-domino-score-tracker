package io.github.khaledx5.dominoscore.ui.game

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ScoreConfirmDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var confirmed = 0
    private var cancelled = 0

    private fun show(type: ScoreOperationType, amount: Int, currentScore: Int?) = composeRule.setContent {
        DominoTheme {
            ScoreConfirmDialog(
                playerName = "Sara",
                type = type,
                amount = amount,
                currentScore = currentScore,
                onConfirm = { confirmed++ },
                onCancel = { cancelled++ },
            )
        }
    }

    @Test
    fun anAddShowsTheAmountAndTheScoreBeforeAndAfter() {
        show(ScoreOperationType.ADD, amount = 5, currentScore = 2)

        composeRule.onNodeWithText("Add to Sara?").assertIsDisplayed()
        composeRule.onNodeWithText("+5").assertIsDisplayed()
        composeRule.onNodeWithText("2 → 7").assertIsDisplayed()
    }

    @Test
    fun aPenaltyCanGoBelowZero() {
        show(ScoreOperationType.PENALTY, amount = 10, currentScore = 4)

        composeRule.onNodeWithText("Penalty for Sara?").assertIsDisplayed()
        composeRule.onNodeWithText("-10").assertIsDisplayed()
        composeRule.onNodeWithText("4 → -6").assertIsDisplayed()
    }

    @Test
    fun confirmAndCancelReportBackOnce() {
        show(ScoreOperationType.ADD, amount = 3, currentScore = 0)

        composeRule.onNodeWithText("Confirm").performClick()
        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals(1, confirmed)
        assertEquals(1, cancelled)
    }
}
