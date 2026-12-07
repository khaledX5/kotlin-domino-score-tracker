package io.github.khaledx5.dominoscore.ui.summary

import android.app.Activity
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
import io.github.khaledx5.dominoscore.domain.history.GetNewAchievementsUseCase
import io.github.khaledx5.dominoscore.domain.messages.MessageLibrary
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType
import io.github.khaledx5.dominoscore.domain.testing.FakeGameRepository
import io.github.khaledx5.dominoscore.domain.testing.FakePlayerMessageRepository
import io.github.khaledx5.dominoscore.domain.usecase.ConfirmWinnerUseCase
import io.github.khaledx5.dominoscore.domain.usecase.CountCompletedGamesUseCase
import io.github.khaledx5.dominoscore.domain.usecase.GetGameUseCase
import io.github.khaledx5.dominoscore.domain.usecase.ObservePlayerMessagesUseCase
import io.github.khaledx5.dominoscore.domain.usecase.RecordScoreUseCase
import io.github.khaledx5.dominoscore.domain.usecase.StartGameUseCase
import io.github.khaledx5.dominoscore.review.ReviewPolicy
import io.github.khaledx5.dominoscore.review.ReviewPrompt
import io.github.khaledx5.dominoscore.review.ReviewPromptStore
import io.github.khaledx5.dominoscore.share.CardTitle
import io.github.khaledx5.dominoscore.share.ResultCard
import io.github.khaledx5.dominoscore.share.ResultImageExporter
import io.github.khaledx5.dominoscore.testing.MainDispatcherRule
import io.github.khaledx5.dominoscore.testing.testClock
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import java.io.File
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SummaryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeRule = createComposeRule()

    private val games = FakeGameRepository()

    private val messages = FakePlayerMessageRepository()

    private fun viewModel(gameId: Long) = SummaryViewModel(
        SavedStateHandle(mapOf(SummaryViewModel.GAME_ID_ARG to gameId)),
        GetGameUseCase(games),
        ObservePlayerMessagesUseCase(messages) { MessageLibrary.EMPTY },
        StartGameUseCase(games, testClock),
        exporter,
        ReviewPrompt(reviewStore, CountCompletedGamesUseCase(games), { launchedReviews++ }, testClock),
        GetNewAchievementsUseCase(games),
    )

    private val reviewStore = object : ReviewPromptStore {
        var lastAsked: Instant? = null

        override suspend fun lastAskedAt(): Instant? = lastAsked

        override suspend fun markAsked(at: Instant) {
            lastAsked = at
        }
    }
    private var launchedReviews = 0

    private val exported = mutableListOf<ResultCard>()
    private var exportFails = false
    private val exporter = ResultImageExporter { card ->
        if (exportFails) throw IOException("disk full")
        exported += card
        File("result.png")
    }

    private suspend fun finishedGame(): Long {
        StartGameUseCase(games, testClock)(targetScore = 50, playerNames = listOf("Omar", "Mona"))
        val (omar, mona) = games.activeGame().players
        RecordScoreUseCase(games, testClock)(omar.id, ScoreOperationType.ADD, 70)
        RecordScoreUseCase(games, testClock)(mona.id, ScoreOperationType.ADD, 20)
        val gameId = games.activeGame().id.value
        ConfirmWinnerUseCase(games, testClock)(omar.id)
        return gameId
    }

    @Test
    fun showsTheConfirmedWinner() = runTest {
        val ready = viewModel(finishedGame()).uiState.value as SummaryUiState.Ready

        assertEquals("Omar", ready.winner.name)
        assertEquals(70, ready.winner.score)
        assertEquals(listOf("Omar", "Mona"), ready.standings.map { it.name })
    }

    @Test
    fun theFirstFinishedGameDoesNotAskForAReview() = runTest {
        val ready = viewModel(finishedGame()).uiState.value as SummaryUiState.Ready

        assertFalse(ready.askReview)
    }

    @Test
    fun theSecondFinishedGameAsksForAReviewOnce() = runTest {
        finishedGame()
        val viewModel = viewModel(finishedGame())
        assertTrue((viewModel.uiState.value as SummaryUiState.Ready).askReview)
        val activity = Robolectric.buildActivity(Activity::class.java).get()

        viewModel.askForReview(activity)
        viewModel.askForReview(activity)

        assertEquals(1, launchedReviews)
        assertEquals(testClock.instant(), reviewStore.lastAsked)
        assertFalse((viewModel.uiState.value as SummaryUiState.Ready).askReview)
    }

    @Test
    fun noReviewIsAskedWithinThirtyDaysOfTheLastOne() = runTest {
        reviewStore.lastAsked = testClock.instant().minus(ReviewPolicy.INTERVAL).plusSeconds(1)
        finishedGame()

        assertFalse((viewModel(finishedGame()).uiState.value as SummaryUiState.Ready).askReview)
    }

    @Test
    fun theWinnerScreenAnnouncesWhatThisGameEarned() = runTest {
        val ready = viewModel(finishedGame()).uiState.value as SummaryUiState.Ready

        val omar = ready.newAchievements.filter { it.playerName == "Omar" }.map { it.achievement }
        assertTrue(Achievement.FIRST_WIN in omar)
        assertTrue(Achievement.KNOCKOUT in omar)
        composeRule.setContent {
            DominoTheme { SummaryContent(summary = ready, onClose = {}, onPlayAgain = {}, onNewGame = {}) }
        }
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("🏅 New achievements"))
        composeRule.onNodeWithText("First win").assertExists()
    }

    @Test
    fun aMissingGameClosesTheScreen() = runTest {
        assertEquals(SummaryUiState.Unavailable, viewModel(gameId = 42).uiState.value)
    }

    @Test
    fun theWinnerScreenNamesTheWinner() = runTest {
        val ready = viewModel(finishedGame()).uiState.value as SummaryUiState.Ready
        composeRule.setContent {
            DominoTheme { SummaryContent(summary = ready, onClose = {}, onPlayAgain = {}, onNewGame = {}) }
        }

        composeRule.onNodeWithText("Omar wins!").assertIsDisplayed()
        composeRule.onNodeWithText("70 pts").assertIsDisplayed()
        composeRule.onNodeWithText("Final ranking").assertIsDisplayed()
        composeRule.onNodeWithText("👑 KING", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("🪣 KOOZ", useUnmergedTree = true).assertExists()
    }

    @Test
    fun playAgainStartsTheSameTableFromZero() = runTest {
        val finishedId = finishedGame()
        val viewModel = viewModel(finishedId)

        viewModel.playAgain()

        assertEquals(true, (viewModel.uiState.value as SummaryUiState.Ready).replayStarted)
        val replay = games.activeGame()
        assertNotEquals(finishedId, replay.id.value)
        assertEquals(listOf("Omar", "Mona"), replay.players.map { it.name.value })
        assertEquals(listOf(0, 0), replay.players.map { it.score })
        assertEquals(50, replay.target.value)
    }

    @Test
    fun playAgainKeepsEveryPlayersColor() = runTest {
        StartGameUseCase(games, testClock)(50, listOf("Omar", "Mona"), colorIndexes = listOf(7, 4))
        val (omar, mona) = games.activeGame().players
        RecordScoreUseCase(games, testClock)(omar.id, ScoreOperationType.ADD, 60)
        val finishedId = games.activeGame().id.value
        ConfirmWinnerUseCase(games, testClock)(omar.id)

        viewModel(finishedId).playAgain()

        assertEquals(listOf(7, 4), games.activeGame().players.map { it.colorIndex })
        assertNotEquals(mona.id, games.activeGame().players[1].id)
    }

    @Test
    fun theShareButtonHandsTheCardWithTitlesToTheExporter() = runTest {
        val viewModel = viewModel(finishedGame())
        val ready = viewModel.uiState.value as SummaryUiState.Ready
        composeRule.setContent {
            DominoTheme {
                SummaryContent(
                    summary = ready,
                    onClose = {},
                    onPlayAgain = {},
                    onNewGame = {},
                    onShare = viewModel::share,
                )
            }
        }

        composeRule.onNodeWithContentDescription("Share result").performClick()

        val card = exported.single()
        assertEquals("Omar wins!", card.winnerLine)
        assertEquals("70 pts", card.scoreLine)
        assertEquals(listOf("👑", "🪣"), card.rows.map { it.mark })
        assertEquals(listOf(CardTitle.KING, CardTitle.KOOZ), card.rows.map { it.title })
        assertEquals(false, card.rtl)
        assertEquals("Get it on Google Play", card.storeLine)
        assertEquals(File("result.png"), (viewModel.uiState.value as SummaryUiState.Ready).pendingShare)
    }

    @Test
    fun aHandledShareClearsTheFileAndAFailedOneSaysSo() = runTest {
        val viewModel = viewModel(finishedGame())
        val card = ResultCard("", "", "", "", emptyList(), "", storeLine = "", rtl = false)

        viewModel.share(card)
        viewModel.onShareHandled()
        assertNull((viewModel.uiState.value as SummaryUiState.Ready).pendingShare)

        exportFails = true
        viewModel.share(card)
        val failed = viewModel.uiState.value as SummaryUiState.Ready
        assertTrue(failed.shareFailed)
        assertNull(failed.pendingShare)
        assertEquals(false, failed.isSharing)
    }
}
