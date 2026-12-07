package io.github.khaledx5.dominoscore.widget

import app.cash.turbine.test
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType
import io.github.khaledx5.dominoscore.domain.testing.FakeGameRepository
import io.github.khaledx5.dominoscore.domain.usecase.RecordScoreUseCase
import io.github.khaledx5.dominoscore.domain.usecase.StartGameUseCase
import io.github.khaledx5.dominoscore.testing.testClock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetStateSourceTest {

    private val games = FakeGameRepository()
    private val source = WidgetStateSource(games)

    @Test
    fun `is idle when no game is in progress`() = runTest {
        source.observe().test {
            assertEquals(WidgetState.Idle, awaitItem())
        }
    }

    @Test
    fun `a new game on zero lists every seat with no title and no move`() = runTest {
        StartGameUseCase(games, testClock)(targetScore = 51, playerNames = listOf("Omar", "Mona"))

        source.observe().test {
            val state = awaitItem() as WidgetState.InProgress
            assertEquals(51, state.target)
            assertEquals(listOf("Omar", "Mona"), state.rows.map { it.name })
            assertEquals(listOf(false, false), state.rows.map { it.isKing || it.isKooz })
            assertEquals(null, state.lastMove)
        }
    }

    @Test
    fun `ranks the seats best first with the titles and the newest move`() = runTest {
        StartGameUseCase(games, testClock)(targetScore = 51, playerNames = listOf("Omar", "Mona", "Ali"))
        val (omar, mona, ali) = games.activeGame().players
        RecordScoreUseCase(games, testClock)(omar.id, ScoreOperationType.ADD, 6)
        RecordScoreUseCase(games, testClock)(mona.id, ScoreOperationType.PENALTY, 3)

        source.observe().test {
            val state = awaitItem() as WidgetState.InProgress
            assertEquals(
                listOf(
                    WidgetRow(name = "Omar", score = 6, colorIndex = omar.colorIndex, isKing = true, isKooz = false),
                    WidgetRow(name = "Ali", score = 0, colorIndex = ali.colorIndex, isKing = false, isKooz = false),
                    WidgetRow(name = "Mona", score = -3, colorIndex = mona.colorIndex, isKing = false, isKooz = true),
                ),
                state.rows,
            )
            assertEquals(WidgetMove(name = "Mona", points = -3), state.lastMove)
        }
    }

    @Test
    fun `follows every new score`() = runTest {
        StartGameUseCase(games, testClock)(targetScore = 51, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()

        source.observe().test {
            assertEquals(null, (awaitItem() as WidgetState.InProgress).lastMove)

            RecordScoreUseCase(games, testClock)(omar.id, ScoreOperationType.ADD, 10)

            assertEquals(
                WidgetMove(name = "Omar", points = 10),
                (expectMostRecentItem() as WidgetState.InProgress).lastMove,
            )
        }
    }
}
