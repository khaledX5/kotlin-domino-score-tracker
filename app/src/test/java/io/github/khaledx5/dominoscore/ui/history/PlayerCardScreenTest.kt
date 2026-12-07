package io.github.khaledx5.dominoscore.ui.history

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.SavedStateHandle
import io.github.khaledx5.dominoscore.domain.history.Achievement
import io.github.khaledx5.dominoscore.domain.history.GetPlayerCardUseCase
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType
import io.github.khaledx5.dominoscore.domain.testing.FakeGameRepository
import io.github.khaledx5.dominoscore.domain.usecase.ConfirmWinnerUseCase
import io.github.khaledx5.dominoscore.domain.usecase.RecordScoreUseCase
import io.github.khaledx5.dominoscore.domain.usecase.StartGameUseCase
import io.github.khaledx5.dominoscore.testing.MainDispatcherRule
import io.github.khaledx5.dominoscore.testing.testClock
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import java.math.BigDecimal
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlayerCardScreenTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeRule = createComposeRule()

    private val games = FakeGameRepository()

    /** Omar wins after taking a 9 point penalty; returns Omar's profile id. */
    private suspend fun omarWinsAGame(): Long {
        StartGameUseCase(games, testClock)(targetScore = 50, playerNames = listOf("Omar", "Mona"))
        val (omar, mona) = games.activeGame().players
        RecordScoreUseCase(games, testClock)(omar.id, ScoreOperationType.PENALTY, 9)
        RecordScoreUseCase(games, testClock)(omar.id, ScoreOperationType.ADD, 70)
        RecordScoreUseCase(games, testClock)(mona.id, ScoreOperationType.ADD, 20)
        ConfirmWinnerUseCase(games, testClock)(omar.id)
        return games.profileOf(omar.id).value
    }

    private fun viewModel(profileId: Long, playerCount: Int) = PlayerCardViewModel(
        SavedStateHandle(
            mapOf(PlayerCardViewModel.PROFILE_ID_ARG to profileId, PlayerCardViewModel.PLAYER_COUNT_ARG to playerCount),
        ),
        GetPlayerCardUseCase(games),
    )

    @Test
    fun theCardShowsThePersonsRecordAtThatTableSize() = runTest {
        val omar = omarWinsAGame()

        val card = (viewModel(omar, playerCount = 2).uiState.value as PlayerCardUiState.Ready).card

        assertEquals("Omar", card.name)
        assertEquals(1, card.wins)
        assertEquals(61, card.bestScore)
        assertEquals(9, card.biggestPenalty)
        assertEquals(70, card.biggestAdd)
        assertEquals(listOf(true), card.recentResults)
    }

    @Test
    fun aTableSizeThePersonNeverFinishedClosesTheCard() = runTest {
        val omar = omarWinsAGame()

        assertEquals(PlayerCardUiState.Missing, viewModel(omar, playerCount = 4).uiState.value)
    }

    @Test
    fun theScreenShowsTheFactsAndTheLastGames() {
        val card = PlayerCardUi(
            name = "Sara",
            playerCount = 3,
            position = 2,
            medal = null,
            games = 4,
            wins = 3,
            winRatePercent = 75,
            averageScore = BigDecimal("88.5"),
            bestScore = 131,
            longestWinStreak = 2,
            kingFinishes = 3,
            koozFinishes = 1,
            biggestPenalty = null,
            biggestAdd = 45,
            recentResults = listOf(true, false),
            achievements = setOf(Achievement.KNOCKOUT),
        )
        composeRule.setContent { DominoTheme { PlayerCardContent(PlayerCardUiState.Ready(card), onBack = {}) } }

        composeRule.onNodeWithText("Sara").assertIsDisplayed()
        composeRule.onNodeWithText("Games with 3 players").assertIsDisplayed()
        composeRule.onNodeWithText("131").assertIsDisplayed()
        composeRule.onNodeWithText("+45").assertIsDisplayed()
        composeRule.onNodeWithText("—").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Won"))
        composeRule.onNodeWithText("Won").assertExists()
        composeRule.onNodeWithText("Longest win streak: 2").assertExists()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Achievements 1/10"))
        composeRule.onNodeWithContentDescription("Knockout, earned").assertExists()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Hat trick"))
        composeRule.onNodeWithText("Win 3 games in a row", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Lost").assertExists()
    }

    @Test
    fun tappingALeaderboardRowOpensThatPersonsCard() {
        var opened: Long? = null
        val statistics = StatisticsUi(
            totalGames = 1,
            totalPlayers = 1,
            leaderboard = listOf(
                LeaderboardRowUi(7, 1, null, "Mona", 1, 1, 100, BigDecimal("60.0"), 1, 0),
            ),
        )
        composeRule.setContent {
            DominoTheme { StatisticsList(statistics = statistics, playerCount = 2, onOpenPlayer = { opened = it }) }
        }

        composeRule.onNodeWithText("Mona").performClick()

        assertEquals(7L, opened)
    }
}
