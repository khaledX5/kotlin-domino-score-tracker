package io.github.khaledx5.dominoscore.domain.history

import io.github.khaledx5.dominoscore.domain.model.ProfileId
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType
import io.github.khaledx5.dominoscore.domain.repository.GameRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * One person's record in the finished games of one table size, like the leaderboard: games of
 * another size never count. [recentResults] are newest first, true for a win.
 */
data class PlayerCard(
    val position: Int,
    val playerCount: Int,
    val statistics: PlayerStatistics,
    val bestScore: Int,
    /** The most games won in a row, in the order they were finished. */
    val longestWinStreak: Int,
    /** The largest single penalty the person took, or null when they never took one. */
    val biggestPenalty: Int?,
    /** The largest single add the person got, or null when they never got one. */
    val biggestAdd: Int?,
    val recentResults: List<Boolean>,
) {
    companion object {
        const val RECENT_RESULTS = 5
    }
}

/** Every finished game of [history] the person played, newest first, with their own result in it. */
fun PlayerCountHistory.resultsOf(profileId: ProfileId): List<Pair<CompletedGame, FinalStanding>> =
    games.mapNotNull { game -> game.standings.firstOrNull { it.profile.id == profileId }?.let { game to it } }

/** The biggest single move of each kind a person made, from the score logs of their games. */
data class BiggestMoves(val add: Int? = null, val penalty: Int? = null)

/** The card of [profileId], or null when the person played no finished game of this size. */
fun playerCardFor(profileId: ProfileId, history: PlayerCountHistory, biggest: BiggestMoves): PlayerCard? {
    val entry = history.leaderboard.firstOrNull { it.statistics.profile.id == profileId } ?: return null
    val wins = history.resultsOf(profileId).map { (game, standing) -> game.winnerId == standing.playerId }
    return PlayerCard(
        position = entry.position,
        playerCount = history.playerCount,
        statistics = entry.statistics,
        bestScore = history.resultsOf(profileId).maxOf { (_, standing) -> standing.score },
        longestWinStreak = wins.longestRunOfTrue(),
        biggestPenalty = biggest.penalty,
        biggestAdd = biggest.add,
        recentResults = wins.take(PlayerCard.RECENT_RESULTS),
    )
}

private fun List<Boolean>.longestRunOfTrue(): Int =
    fold(0 to 0) { (best, current), won -> if (won) maxOf(best, current + 1) to current + 1 else best to 0 }.first

class GetPlayerCardUseCase @Inject constructor(private val repository: GameRepository) {
    /**
     * Reads the finished games once. The biggest add and penalty come from the score logs of the
     * person's games, so they count every move, not only how the game ended.
     */
    suspend operator fun invoke(profileId: ProfileId, playerCount: Int): PlayerCard? {
        val history = historyFor(playerCount, repository.observeCompletedGames().first())
        val moves = history.resultsOf(profileId).flatMap { (game, standing) ->
            repository.findScoreLog(game.id).operations.filter { it.playerId == standing.playerId }
        }
        val biggest = BiggestMoves(
            add = moves.filter { it.type == ScoreOperationType.ADD }.maxOfOrNull { it.amount.value },
            penalty = moves.filter { it.type == ScoreOperationType.PENALTY }.maxOfOrNull { it.amount.value },
        )
        return playerCardFor(profileId, history, biggest)
    }
}
