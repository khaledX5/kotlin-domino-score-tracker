package io.github.khaledx5.dominoscore.domain.race

import app.cash.turbine.test
import io.github.khaledx5.dominoscore.domain.T0
import io.github.khaledx5.dominoscore.domain.amount
import io.github.khaledx5.dominoscore.domain.model.Game
import io.github.khaledx5.dominoscore.domain.model.GameId
import io.github.khaledx5.dominoscore.domain.model.ScoreOperation
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType
import io.github.khaledx5.dominoscore.domain.name
import io.github.khaledx5.dominoscore.domain.repository.NewGame
import io.github.khaledx5.dominoscore.domain.target
import io.github.khaledx5.dominoscore.domain.testing.FakeGameRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ObserveScoreRaceUseCaseTest {

    private val repository = FakeGameRepository()
    private val observeRace = ObserveScoreRaceUseCase(repository)

    private suspend fun start(): Game {
        val id = repository.startGame(NewGame(target(51), listOf(name("Omar"), name("Mona")), T0))
        return repository.game(id)
    }

    private suspend fun add(game: Game, seat: Int, points: Int, minute: Long): ScoreOperation {
        val current = repository.game(game.id)
        val player = current.players[seat]
        val operation = ScoreOperation(
            roundId = checkNotNull(current.currentRound).id,
            playerId = player.id,
            type = ScoreOperationType.ADD,
            amount = amount(points),
            previousScore = player.score,
            newScore = player.score + points,
            createdAt = T0.plusSeconds(60 * minute),
        )
        repository.recordScore(game.id, operation)
        return operation
    }

    @Test
    fun anUnknownGameHasNoRace() = runTest {
        observeRace(GameId(99)).test {
            assertNull(awaitItem())
        }
    }

    @Test
    fun theRaceFollowsEveryScoreAndUndo() = runTest {
        val game = start()

        observeRace(game.id).test {
            assertEquals(0, awaitItem()?.lastStep)
            add(game, seat = 0, points = 10, minute = 1)
            assertEquals(10, expectMostRecentItem()?.scoreOf(game.players[0].id, 1))
            val second = add(game, seat = 1, points = 6, minute = 2)
            assertEquals(2, expectMostRecentItem()?.lastStep)

            repository.undoScore(game.id, second)

            assertEquals(1, expectMostRecentItem()?.lastStep)
        }
    }

    @Test
    fun aRenameShowsTheNewNameInTheRace() = runTest {
        val game = start()
        add(game, seat = 0, points = 10, minute = 1)

        observeRace(game.id).test {
            awaitItem()
            repository.renamePlayer(game.id, game.players[0].id, name("Ahmed"), T0)

            assertEquals("Ahmed", expectMostRecentItem()?.players?.first()?.name?.value)
        }
    }

    @Test
    fun aRaisedTargetStepsUpFromTheNextMove() = runTest {
        val game = start()
        add(game, seat = 0, points = 10, minute = 1)
        repository.changeTarget(game.id, target(71), T0.plusSeconds(90))
        add(game, seat = 1, points = 5, minute = 2)

        observeRace(game.id).test {
            val race = awaitItem()!!

            assertEquals(listOf(51, 51, 71), race.allSteps.map(race::targetAt))
        }
    }
}
