package io.github.khaledx5.dominoscore.domain.usecase

import io.github.khaledx5.dominoscore.domain.model.Outcome
import io.github.khaledx5.dominoscore.domain.model.ScoreOperation
import io.github.khaledx5.dominoscore.domain.repository.GameRepository
import io.github.khaledx5.dominoscore.domain.repository.PlayerMessageRepository
import javax.inject.Inject

/**
 * Takes back a move the table just saved, as if it never happened: the player's score
 * goes back, the move leaves the score log and the messages it caused are removed. Only the newest
 * move of the round in progress can be taken back, and only while its player still has the score
 * it left, so an undo can never rewrite anything the table already moved past.
 */
class UndoScoreUseCase @Inject constructor(
    private val games: GameRepository,
    private val messages: PlayerMessageRepository,
) {
    suspend operator fun invoke(operation: ScoreOperation): Outcome<Unit, UndoScoreError> {
        val game = games.findActiveGame() ?: return Outcome.Failure(NoActiveGame)
        val newest = games.findScoreLog(game.id).operations.lastOrNull() ?: return Outcome.Failure(NothingToUndo)
        val stillUndoable = newest.isSameMoveAs(operation) &&
            newest.roundId == game.currentRound?.id &&
            game.player(newest.playerId)?.score == newest.newScore
        if (!stillUndoable) return Outcome.Failure(NothingToUndo)

        games.undoScore(game.id, newest)
        messages.removeSince(game.id, newest.createdAt)
        return Outcome.Success(Unit)
    }
}

/** The same move, whatever precision the storage keeps its time in. */
private fun ScoreOperation.isSameMoveAs(other: ScoreOperation): Boolean = copy(createdAt = other.createdAt) == other
