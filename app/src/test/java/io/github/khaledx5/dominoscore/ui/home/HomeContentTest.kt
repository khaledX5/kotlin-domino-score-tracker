package io.github.khaledx5.dominoscore.ui.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.khaledx5.dominoscore.ui.components.StandingUi
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsTheGameInProgressWithItsStandings() {
        val game = ActiveGameUi(
            roundNumber = 2,
            target = 150,
            standings = listOf(
                StandingUi(
                    playerId = 1,
                    rank = 1,
                    name = "Omar",
                    score = 160,
                    colorIndex = 0,
                    qualified = true,
                    isKing = true,
                ),
                StandingUi(
                    playerId = 2,
                    rank = 2,
                    name = "Mona",
                    score = -20,
                    colorIndex = 1,
                    qualified = false,
                    isKooz = true,
                ),
            ),
        )

        composeRule.setContent {
            DominoTheme {
                HomeContent(state = HomeUiState.Ready(game), onNewGame = {}, onContinueGame = {}, onOpenSettings = {})
            }
        }

        composeRule.onNodeWithText("Game in progress").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Round 2 · Target 150").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Omar").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Qualified").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("-20").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("👑 KING", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("🪣 KOOZ", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun hidesTheCardWhenNoGameIsInProgress() {
        composeRule.setContent {
            DominoTheme {
                HomeContent(state = HomeUiState.Ready(activeGame = null), onNewGame = {
                }, onContinueGame = {}, onOpenSettings = {})
            }
        }

        composeRule.onNodeWithText("Domino Score Tracker").assertIsDisplayed()
        composeRule.onNodeWithText("Game in progress").assertDoesNotExist()
    }

    @Test
    fun theTopLeftShortcutOpensGameHistory() {
        var opened = false
        composeRule.setContent {
            DominoTheme {
                HomeContent(
                    state = HomeUiState.Ready(activeGame = null),
                    onNewGame = {},
                    onContinueGame = {},
                    onOpenSettings = {},
                    onOpenHistory = { opened = true },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Game history").assertIsDisplayed().performClick()
        assertTrue(opened)
        composeRule.onNodeWithText("Past games").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Settings").assertIsDisplayed()
    }

    @Test
    fun theSpecialThanksLinkStaysUnderNewGameDuringAGame() {
        var opened = false
        val game = ActiveGameUi(
            roundNumber = 1,
            target = 51,
            standings = listOf(
                StandingUi(playerId = 1, rank = 1, name = "Omar", score = 0, colorIndex = 0, qualified = false),
            ),
        )
        composeRule.setContent {
            DominoTheme {
                HomeContent(
                    state = HomeUiState.Ready(game),
                    onNewGame = {},
                    onContinueGame = {},
                    onOpenSettings = {},
                    onOpenCredits = { opened = true },
                )
            }
        }

        composeRule.onNodeWithText("Special thanks 💚").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(opened)
    }
}
