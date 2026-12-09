package io.github.khaledx5.dominoscore.domain.race

import io.github.khaledx5.dominoscore.domain.model.GameId
import io.github.khaledx5.dominoscore.domain.repository.GameRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ObserveScoreRaceUseCase @Inject constructor(private val repository: GameRepository) {
    /**
     * The race of [gameId], built again after every score, undo, rename or target change, so the
     * live screen follows the table. Null when the game does not exist.
     */
    operator fun invoke(gameId: GameId): Flow<ScoreRace?> = combine(
        repository.observeGame(gameId),
        repository.observeMoves(gameId),
        repository.observeTargetChanges(gameId),
    ) { game, moves, changes ->
        game?.let { buildScoreRace(it.players, moves, it.target.value, changes, it.winnerId) }
    }
}
