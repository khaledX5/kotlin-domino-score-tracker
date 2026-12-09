package io.github.khaledx5.dominoscore.ui.race

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import io.github.khaledx5.dominoscore.domain.model.PlayerId
import io.github.khaledx5.dominoscore.testing.designRace
import io.github.khaledx5.dominoscore.testing.racePlayer
import io.github.khaledx5.dominoscore.testing.scoreRace
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ScoreRaceChartTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun show(content: @androidx.compose.runtime.Composable () -> Unit) {
        composeRule.setContent { DominoTheme { content() } }
    }

    @Test
    fun theWholeGameDrawsWithItsDescription() {
        val race = designRace()
        show {
            ScoreRaceChart(race, race.allSteps, "Omar won with 55", Modifier.fillMaxWidth().height(220.dp))
        }

        composeRule.onNodeWithContentDescription("Omar won with 55").assertExists()
    }

    @Test
    fun aFollowedPlayerARoundAndTheReplayDrawToo() {
        val race = designRace()
        show {
            ScoreRaceChart(
                race = race,
                steps = race.stepsOf(2),
                description = "Round 2",
                focus = ChartFocus(selected = PlayerId(0), cursor = 8),
                upTo = 6,
                reveal = 0.5f,
                modifier = Modifier.fillMaxWidth().height(220.dp),
            )
        }

        composeRule.onNodeWithContentDescription("Round 2").assertExists()
    }

    @Test
    fun aGameWithoutMovesAndASingleMoveRoundStillDraw() {
        val empty = scoreRace(listOf(racePlayer(0, "Omar"), racePlayer(1, "Mona")), emptyList())
        val race = designRace()
        show {
            ScoreRaceChart(empty, empty.allSteps, "Empty", Modifier.fillMaxWidth().height(120.dp), compact = true)
            ScoreRaceChart(race, race.stepsOf(4), "Last round", Modifier.fillMaxWidth().height(120.dp))
        }

        composeRule.onNodeWithContentDescription("Empty").assertExists()
        composeRule.onNodeWithContentDescription("Last round").assertExists()
    }
}
