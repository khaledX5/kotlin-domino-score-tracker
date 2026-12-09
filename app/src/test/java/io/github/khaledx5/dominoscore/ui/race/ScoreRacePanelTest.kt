package io.github.khaledx5.dominoscore.ui.race

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.khaledx5.dominoscore.testing.designRace
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ScoreRacePanelTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val race = designRace()

    private fun show(steps: IntRange = race.allSteps) {
        composeRule.setContent {
            DominoTheme {
                var selection by remember { mutableStateOf(RaceSelection()) }
                ScoreRacePanel(race, steps, selection, onSelectionChange = { selection = it })
            }
        }
    }

    @Test
    fun beforeAnyTouchTheCardExplainsWhatToDo() {
        show()

        composeRule.onNodeWithText("Tap a line or a name", substring = true).assertExists()
        composeRule.onNodeWithContentDescription("Score race: Omar 55, Mona 38, Ahmed 33").assertExists()
    }

    @Test
    fun followingAPlayerShowsTheirLastMove() {
        show()

        composeRule.onNodeWithContentDescription("Follow Omar").performClick()

        composeRule.onNodeWithText("Move 13 · Round 4", substring = true).assertExists()
        composeRule.onNodeWithText("+22").assertExists()
        composeRule.onNodeWithText("From 33 → 55").assertExists()
        composeRule.onNodeWithText("Reached the target").assertExists()
        composeRule.onNodeWithContentDescription("Stop following Omar").assertExists()
    }

    @Test
    fun theArrowsGoThroughTheFollowedPlayersMoves() {
        show()
        composeRule.onNodeWithContentDescription("Follow Ahmed").performClick()

        composeRule.onNodeWithContentDescription("Previous move").performClick()

        composeRule.onNodeWithText("Move 8 · Round 2", substring = true).assertExists()
        composeRule.onNodeWithText("From 22 → 38").assertExists()
        composeRule.onNodeWithText("13 more points to reach 51").assertExists()
        composeRule.onNodeWithText("Still #1").assertExists()
    }

    @Test
    fun takingTheLeadNamesWhoLostIt() {
        show()
        composeRule.onNodeWithContentDescription("Follow Omar").performClick()
        repeat(3) { composeRule.onNodeWithContentDescription("Previous move").performClick() }

        composeRule.onNodeWithText("Move 4 · Round 1", substring = true).assertExists()
        composeRule.onNodeWithText("Took the lead from Ahmed 👑").assertExists()
    }

    @Test
    fun withNobodyFollowedTheArrowsShowTheWholeTable() {
        show()

        composeRule.onNodeWithContentDescription("Next move").performClick()

        composeRule.onNodeWithText("Move 1 · Round 1", substring = true).assertExists()
        composeRule.onNodeWithText("10").assertExists()
    }

    @Test
    fun tappingTheFollowedNameAgainLetsGo() {
        show()
        composeRule.onNodeWithContentDescription("Follow Mona").performClick()

        composeRule.onNodeWithContentDescription("Stop following Mona").performClick()

        composeRule.onNodeWithText("Tap a line or a name", substring = true).assertExists()
    }
}
