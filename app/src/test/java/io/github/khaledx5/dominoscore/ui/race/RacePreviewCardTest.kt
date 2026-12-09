package io.github.khaledx5.dominoscore.ui.race

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.khaledx5.dominoscore.testing.designRace
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RacePreviewCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var opened = 0
    private var replayed = 0

    private fun show() {
        composeRule.setContent {
            DominoTheme {
                RacePreviewCard(race = designRace(), onOpen = { opened++ }, onReplay = { replayed++ })
            }
        }
    }

    @Test
    fun itSaysHowLongTheRaceWasAndHowOftenTheLeadChanged() {
        show()

        composeRule.onNodeWithText("Score race 📈").assertExists()
        composeRule.onNodeWithText("13 moves · ${designRace().leadChanges.size} lead changes").assertExists()
    }

    @Test
    fun theChartShowsTheFinalScores() {
        show()

        composeRule.onNodeWithContentDescription(
            "Score race: ${standingsText(designRace(), designRace().lastStep)}",
        ).assertExists()
    }

    @Test
    fun theButtonsOpenTheRaceAndItsReplay() {
        show()

        composeRule.onNodeWithText("Open the race").performClick()
        composeRule.onNodeWithText("Replay the race").performClick()

        assertEquals(1, opened)
        assertEquals(1, replayed)
    }
}
