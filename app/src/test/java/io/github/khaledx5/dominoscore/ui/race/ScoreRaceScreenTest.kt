package io.github.khaledx5.dominoscore.ui.race

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.khaledx5.dominoscore.testing.designRace
import io.github.khaledx5.dominoscore.testing.racePlayer
import io.github.khaledx5.dominoscore.testing.scoreRace
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ScoreRaceScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun show(state: ScoreRaceUiState.Ready, onShowRound: (Int?) -> Unit = {}) {
        composeRule.setContent { DominoTheme { ScoreRaceContent(state, onShowRound = onShowRound, onSelect = {}) } }
    }

    @Test
    fun withoutMovesTheRaceHasNotStarted() {
        val empty = scoreRace(listOf(racePlayer(0, "Omar"), racePlayer(1, "Mona")), emptyList())

        show(ScoreRaceUiState.Ready(empty, round = null, selection = RaceSelection()))

        composeRule.onNodeWithText("the race hasn't started", substring = true).assertExists()
        composeRule.onNodeWithText("All").assertDoesNotExist()
    }

    @Test
    fun theWholeGameShowsEveryRoundToPickAndItsHighlights() {
        val picked = mutableListOf<Int?>()
        show(ScoreRaceUiState.Ready(designRace(), round = null, selection = RaceSelection()), onShowRound = {
            picked +=
                it
        })

        composeRule.onNodeWithText("R3").performClick()
        composeRule.onNodeWithText("All").performClick()

        assertEquals(listOf(3, null), picked)
        composeRule.onNodeWithText("Lead changes").assertExists()
        composeRule.onNodeWithText("+22").assertExists()
        composeRule.onNodeWithText("Longest lead").assertExists()
        composeRule.onNodeWithText("6 moves").assertExists()
        composeRule.onNodeWithText("Top scorer of the round").assertDoesNotExist()
    }

    @Test
    fun aRoundShowsItsTopScorer() {
        show(ScoreRaceUiState.Ready(designRace(), round = 3, selection = RaceSelection()))

        composeRule.onNodeWithText("Top scorer of the round").assertExists()
        composeRule.onNodeWithText("+32").assertExists()
    }
}
