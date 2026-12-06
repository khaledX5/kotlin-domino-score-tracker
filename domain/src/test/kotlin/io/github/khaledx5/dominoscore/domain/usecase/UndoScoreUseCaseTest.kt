package io.github.khaledx5.dominoscore.domain.usecase

import io.github.khaledx5.dominoscore.domain.T0
import io.github.khaledx5.dominoscore.domain.amount
import io.github.khaledx5.dominoscore.domain.fixedClock
import io.github.khaledx5.dominoscore.domain.game
import io.github.khaledx5.dominoscore.domain.messages.MessageCategory
import io.github.khaledx5.dominoscore.domain.messages.MessageTrigger
import io.github.khaledx5.dominoscore.domain.messages.PlayerMessageRecord
import io.github.khaledx5.dominoscore.domain.model.Outcome
import io.github.khaledx5.dominoscore.domain.model.PlayerId
import io.github.khaledx5.dominoscore.domain.model.RoundId
import io.github.khaledx5.dominoscore.domain.model.ScoreOperation
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType.ADD
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType.PENALTY
import io.github.khaledx5.dominoscore.domain.name
import io.github.khaledx5.dominoscore.domain.repository.NewGame
import io.github.khaledx5.dominoscore.domain.scores
import io.github.khaledx5.dominoscore.domain.target
import io.github.khaledx5.dominoscore.domain.testing.FakeGameRepository
import io.github.khaledx5.dominoscore.domain.testing.FakePlayerMessageRepository
import io.github.khaledx5.dominoscore.domain.valueOrFail
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class UndoScoreUseCaseTest {

    private val games = FakeGameRepository()
    private val messages = FakePlayerMessageRepository()
    private val recordScore = RecordScoreUseCase(games, fixedClock)
    private val endRound = EndRoundUseCase(games, fixedClock)
    private val undo = UndoScoreUseCase(games, messages)

    private val first = PlayerId(0)
    private val second = PlayerId(1)

    private fun message(player: PlayerId, secondsAfterT0: Long) = PlayerMessageRecord(
        gameId = games.activeGame().id,
        playerId = player,
        roundId = checkNotNull(games.activeGame().currentRound).id,
        messageId = "still_king_00$secondsAfterT0",
        category = MessageCategory.STILL_KING,
        trigger = MessageTrigger.SCORE_CHANGE,
        createdAt = T0.plusSeconds(secondsAfterT0),
    )

    @Test
    fun undoPutsTheScoreBackAndRemovesTheMove() = runTest {
        games.seed(game(scores(40, 10)))
        val operation = recordScore(first, ADD, 25).valueOrFail()

        assertEquals(Outcome.Success(Unit), undo(operation))

        assertEquals(40, games.activeGame().player(first)?.score)
        assertEquals(emptyList<Any>(), games.findScoreLog(games.activeGame().id).operations)
        assertEquals(emptyList<Any>(), games.observeMoves(games.activeGame().id).first())
    }

    @Test
    fun undoRemovesTheMessagesTheMoveCausedAndKeepsOlderOnes() = runTest {
        games.seed(game(scores(40, 10)))
        val older = message(second, secondsAfterT0 = -30)
        messages.save(listOf(older))
        val operation = recordScore(first, PENALTY, 5).valueOrFail()
        messages.save(listOf(message(first, secondsAfterT0 = 0)))

        undo(operation).valueOrFail()

        assertEquals(listOf(older), messages.all)
    }

    @Test
    fun onlyTheNewestMoveCanBeUndone() = runTest {
        games.seed(game(scores(0, 0)))
        val earlier = recordScore(first, ADD, 5).valueOrFail()
        recordScore(second, ADD, 7).valueOrFail()

        assertEquals(Outcome.Failure(NothingToUndo), undo(earlier))
        assertEquals(5, games.activeGame().player(first)?.score)
    }

    @Test
    fun aMoveOfAnEndedRoundCannotBeUndone() = runTest {
        games.seed(game(scores(0, 0)))
        val operation = recordScore(first, ADD, 5).valueOrFail()
        endRound().valueOrFail()

        assertEquals(Outcome.Failure(NothingToUndo), undo(operation))
        assertEquals(5, games.activeGame().player(first)?.score)
    }

    @Test
    fun theSameMoveCannotBeUndoneTwice() = runTest {
        games.seed(game(scores(0, 0)))
        val operation = recordScore(first, ADD, 5).valueOrFail()
        undo(operation).valueOrFail()

        assertEquals(Outcome.Failure(NothingToUndo), undo(operation))
        assertEquals(0, games.activeGame().player(first)?.score)
    }

    @Test
    fun aMoveOfAReplacedGameCannotBeUndone() = runTest {
        games.seed(game(scores(0, 0)))
        val operation = recordScore(first, ADD, 5).valueOrFail()
        games.startGame(NewGame(target = target(100), playerNames = listOf(name("Sara"), name("Omar")), startedAt = T0))

        assertEquals(Outcome.Failure(NothingToUndo), undo(operation))
    }

    @Test
    fun failsWithoutAnActiveGame() = runTest {
        val operation = ScoreOperation(RoundId(1), first, ADD, amount(5), 0, 5, T0)

        assertEquals(Outcome.Failure(NoActiveGame), undo(operation))
    }
}
