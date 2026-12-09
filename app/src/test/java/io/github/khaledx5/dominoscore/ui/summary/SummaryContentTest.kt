package io.github.khaledx5.dominoscore.ui.summary

import androidx.compose.material3.Text
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import io.github.khaledx5.dominoscore.domain.history.Achievement
import io.github.khaledx5.dominoscore.ui.components.StandingUi
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
// Tall enough to hold the whole summary, so every section is laid out at once.
@Config(qualifiers = "w411dp-h2400dp")
class SummaryContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val omar = StandingUi(1, rank = 1, name = "Omar", score = 55, colorIndex = 0, qualified = true)
    private val mona = StandingUi(2, rank = 2, name = "Mona", score = 38, colorIndex = 1, qualified = false)

    @Test
    fun theScoreRaceIsTheLastSectionAfterTheRankingAndTheAchievements() {
        composeRule.setContent {
            DominoTheme {
                SummaryContent(
                    summary = SummaryUiState.Ready(
                        winner = omar,
                        standings = listOf(omar, mona),
                        newAchievements = listOf(NewAchievementUi("Omar", Achievement.FIRST_WIN)),
                    ),
                    onClose = {},
                    onPlayAgain = {},
                    onNewGame = {},
                    raceCard = { Text("race card") },
                )
            }
        }
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("race card"))

        val race = composeRule.onNodeWithText("race card").getUnclippedBoundsInRoot().top
        val achievements = composeRule.onNodeWithText("🏅 New achievements").getUnclippedBoundsInRoot().top
        val lastPlayer = composeRule.onNodeWithText("Mona").getUnclippedBoundsInRoot().top

        assertTrue(race > achievements)
        assertTrue(race > lastPlayer)
    }
}
