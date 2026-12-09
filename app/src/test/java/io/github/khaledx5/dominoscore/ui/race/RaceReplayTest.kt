package io.github.khaledx5.dominoscore.ui.race

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import io.github.khaledx5.dominoscore.testing.designRace
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RaceReplayTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val race = designRace()

    /**
     * The controls sit below the chart, off the small test screen. Their click action runs
     * without scrolling, which would never settle while the test holds the clock.
     */
    private fun click(label: String) {
        composeRule.onNodeWithContentDescription(label).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun show(steps: IntRange = race.allSteps) {
        composeRule.setContent { DominoTheme { RaceReplayContent(race, steps) } }
    }

    @Test
    fun itWaitsAtTheStartWithEveryoneOnZero() {
        show()

        composeRule.onNodeWithText("13 moves to watch. Press play!").assertExists()
        composeRule.onNodeWithContentDescription("Score race: Ahmed 0, Omar 0, Mona 0").assertExists()
    }

    @Test
    fun playTurnsIntoPauseAndBack() {
        show()

        click("Play")
        composeRule.onNodeWithContentDescription("Pause").assertExists()

        click("Pause")
        composeRule.onNodeWithContentDescription("Play").assertExists()
    }

    @Test
    fun playOnTheLastMoveStartsAgainFromTheTop() {
        show()
        repeat(13) { click("Next move") }
        composeRule.onNodeWithText("Move 13 of 13").assertExists()

        click("Play")

        composeRule.onNodeWithText("13 moves to watch. Press play!").assertExists()
    }

    @Test
    fun theSpeedButtonSwitchesToDoubleAndBack() {
        show()

        click("Speed")
        composeRule.onNodeWithText("2×").assertExists()
        click("Speed")
        composeRule.onNodeWithText("1×").assertExists()
    }

    @Test
    fun theButtonsStepThroughTheMovesAndBackToTheStart() {
        show()

        repeat(4) { click("Next move") }
        composeRule.onNodeWithText("Move 4 of 13").assertExists()
        composeRule.onNodeWithText("Took the lead from Ahmed 👑").assertExists()

        click("Previous move")
        composeRule.onNodeWithText("Move 3 of 13").assertExists()

        click("From the start")
        composeRule.onNodeWithText("13 moves to watch. Press play!").assertExists()
    }

    @Test
    fun aRoundReplaysOnlyItsOwnMoves() {
        show(race.stepsOf(2))

        composeRule.onNodeWithText("4 moves to watch. Press play!").assertExists()
        click("Next move")
        composeRule.onNodeWithText("Move 1 of 4").assertExists()
        composeRule.onNodeWithText("Move 5 · Round 2", substring = true).assertExists()
    }

    @Test
    fun aGoldLineSaysWhoTookTheLead() {
        show()

        repeat(3) { click("Next move") }
        composeRule.onNodeWithText("Omar takes the lead 👑").assertDoesNotExist()

        click("Next move")
        composeRule.onNodeWithText("Omar takes the lead 👑").assertExists()
    }

    @Test
    fun theWinningMoveSaysWhoWon() {
        show()

        repeat(13) { click("Next move") }

        composeRule.onNodeWithText("Omar crossed the target and won 🏆").assertExists()
    }
}
