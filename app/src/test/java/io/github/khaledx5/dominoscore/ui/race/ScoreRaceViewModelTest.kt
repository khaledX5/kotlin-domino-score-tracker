package io.github.khaledx5.dominoscore.ui.race

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import io.github.khaledx5.dominoscore.audio.MusicController
import io.github.khaledx5.dominoscore.audio.ReplayTicks
import io.github.khaledx5.dominoscore.audio.Tick
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType
import io.github.khaledx5.dominoscore.domain.race.ObserveScoreRaceUseCase
import io.github.khaledx5.dominoscore.domain.testing.FakeGameRepository
import io.github.khaledx5.dominoscore.domain.usecase.EndRoundUseCase
import io.github.khaledx5.dominoscore.domain.usecase.ObserveActiveGameUseCase
import io.github.khaledx5.dominoscore.domain.usecase.RecordScoreUseCase
import io.github.khaledx5.dominoscore.domain.usecase.StartGameUseCase
import io.github.khaledx5.dominoscore.testing.FakeMusicSettingsStore
import io.github.khaledx5.dominoscore.testing.MainDispatcherRule
import io.github.khaledx5.dominoscore.testing.RecordingAudio
import io.github.khaledx5.dominoscore.testing.RecordingTicks
import io.github.khaledx5.dominoscore.testing.testClock
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ScoreRaceViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val games = FakeGameRepository()
    private val startGame = StartGameUseCase(games, testClock)
    private val recordScore = RecordScoreUseCase(games, testClock)
    private val endRound = EndRoundUseCase(games, testClock)
    private val ticks = RecordingTicks()
    private val settings = FakeMusicSettingsStore()
    private val music = MusicController(
        RecordingAudio().manager,
        settings,
        ObserveActiveGameUseCase(games),
        TestScope(mainDispatcherRule.dispatcher),
    )

    private fun viewModel(gameId: Long, round: Int? = null) = ScoreRaceViewModel(
        SavedStateHandle(mapOf(ScoreRaceViewModel.GAME_ID_ARG to gameId, ScoreRaceViewModel.ROUND_ARG to round)),
        ObserveScoreRaceUseCase(games),
        ReplayTicks(ticks, music),
    )

    private suspend fun startTwoRounds(): Long {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        val (omar, mona) = games.activeGame().players
        recordScore(omar.id, ScoreOperationType.ADD, 20)
        recordScore(mona.id, ScoreOperationType.ADD, 30)
        endRound()
        recordScore(omar.id, ScoreOperationType.PENALTY, 5)
        return games.activeGame().id.value
    }

    @Test
    fun anUnknownGameClosesTheScreen() = runTest {
        viewModel(gameId = 404).uiState.test {
            assertEquals(ScoreRaceUiState.Missing, expectMostRecentItem())
        }
    }

    @Test
    fun aGameWithoutMovesSaysTheRaceHasNotStarted() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))

        viewModel(games.activeGame().id.value).uiState.test {
            assertFalse((expectMostRecentItem() as ScoreRaceUiState.Ready).hasMoves)
        }
    }

    @Test
    fun theRaceGrowsWithEveryNewScore() = runTest {
        val gameId = startTwoRounds()

        viewModel(gameId).uiState.test {
            assertEquals(3, (expectMostRecentItem() as ScoreRaceUiState.Ready).race.lastStep)
            recordScore(games.activeGame().players[1].id, ScoreOperationType.ADD, 10)

            val ready = expectMostRecentItem() as ScoreRaceUiState.Ready
            assertEquals(4, ready.race.lastStep)
            assertEquals(40, ready.race.scoreOf(games.activeGame().players[1].id, 4))
        }
    }

    @Test
    fun pickingARoundShowsOnlyItsMoves() = runTest {
        val viewModel = viewModel(startTwoRounds())

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.showRound(1)
            assertEquals(0..2, (expectMostRecentItem() as ScoreRaceUiState.Ready).steps)

            viewModel.showRound(null)
            assertEquals(0..3, (expectMostRecentItem() as ScoreRaceUiState.Ready).steps)
        }
    }

    @Test
    fun aRoundThatNoLongerHasMovesFallsBackToTheWholeGame() = runTest {
        val viewModel = viewModel(startTwoRounds())
        viewModel.showRound(7)

        viewModel.uiState.test {
            val ready = expectMostRecentItem() as ScoreRaceUiState.Ready
            assertNull(ready.round)
            assertEquals(0..3, ready.steps)
        }
    }

    @Test
    fun theFollowedPlayerStaysWhenTheRoundChanges() = runTest {
        val viewModel = viewModel(startTwoRounds())
        val omar = games.activeGame().players[0].id

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.select(RaceSelection(omar, 3))
            viewModel.showRound(1)

            assertEquals(RaceSelection(omar, 1), (expectMostRecentItem() as ScoreRaceUiState.Ready).selection)
        }
    }

    @Test
    fun theReplayOpensOnTheRoundItWasAskedFor() = runTest {
        val gameId = startTwoRounds()

        viewModel(gameId, round = 2).uiState.test {
            val ready = expectMostRecentItem() as ScoreRaceUiState.Ready
            assertEquals(2, ready.round)
            assertEquals(2..3, ready.steps)
        }
    }

    @Test
    fun aReplayedAddTicksAndAPenaltyTocks() = runTest {
        val viewModel = viewModel(startTwoRounds())

        viewModel.prepareTicks()
        viewModel.onReplayMove(20)
        viewModel.onReplayMove(-5)

        assertEquals(1, ticks.prepared)
        assertEquals(listOf(Tick.ADD, Tick.PENALTY), ticks.played)
    }

    @Test
    fun noClicksWhenTheGameSoundsAreOff() = runTest {
        val viewModel = viewModel(startTwoRounds())
        settings.setEventSoundsEnabled(false)

        viewModel.prepareTicks()
        viewModel.onReplayMove(20)

        assertEquals(0, ticks.prepared)
        assertEquals(emptyList<Tick>(), ticks.played)
    }
}
