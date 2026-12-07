package io.github.khaledx5.dominoscore.domain.history

import io.github.khaledx5.dominoscore.domain.model.GameId
import io.github.khaledx5.dominoscore.domain.model.PlayerName
import io.github.khaledx5.dominoscore.domain.repository.GameRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** An achievement a player earned in one particular game. */
data class EarnedAchievement(val name: PlayerName, val achievement: Achievement)

class GetNewAchievementsUseCase @Inject constructor(private val repository: GameRepository) {
    /**
     * What each player of the finished game [gameId] earned in that very game, best player first. Empty
     * for a game that is missing or not finished. Worked out again from the history every time, so
     * opening the winner screen twice never announces anything twice and nothing is stored.
     */
    suspend operator fun invoke(gameId: GameId): List<EarnedAchievement> {
        val games = repository.observeCompletedGames().first()
        val game = games.firstOrNull { it.id == gameId } ?: return emptyList()
        val history = historyFor(game.playerCount, games)
        return game.standings.flatMap { standing ->
            achievementsFrom(repository.factsOf(standing.profile.id, history).reversed())
                .filterValues { it == gameId }
                .keys
                .map { EarnedAchievement(standing.name, it) }
        }
    }
}
