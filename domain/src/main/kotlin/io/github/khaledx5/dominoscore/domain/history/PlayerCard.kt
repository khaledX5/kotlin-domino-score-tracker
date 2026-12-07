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
    val recentResults: List<Boolean>,
) {
    companion object {
        const val RECENT_RESULTS = 5
    }
}

/** Every finished game of [history] the person played, newest first, with their own result in it. */
fun PlayerCountHistory.resultsOf(profileId: ProfileId): List<Pair<CompletedGame, FinalStanding>> =
    games.mapNotNull { game -> game.standings.firstOrNull { it.profile.id == profileId }?.let { game to it } }

/** The card of [profileId], or null when the person played no finished game of this size. */
fun playerCardFor(profileId: ProfileId, history: PlayerCountHistory, biggestPenalty: Int?): PlayerCard? {
    val entry = history.leaderboard.firstOrNull { it.statistics.profile.id == profileId } ?: return null
    val wins = history.resultsOf(profileId).map { (game, standing) -> game.winnerId == standing.playerId }
    return PlayerCard(
        position = entry.position,
        playerCount = history.playerCount,
        statistics = entry.statistics,
        bestScore = history.resultsOf(profileId).maxOf { (_, standing) -> standing.score },
        longestWinStreak = wins.longestRunOfTrue(),
        biggestPenalty = biggestPenalty,
        recentResults = wins.take(PlayerCard.RECENT_RESULTS),
    )
}

private fun List<Boolean>.longestRunOfTrue(): Int =
    fold(0 to 0) { (best, current), won -> if (won) maxOf(best, current + 1) to current + 1 else best to 0 }.first

class GetPlayerCardUseCase @Inject constructor(private val repository: GameRepository) {
    /**
     * Reads the finished games once. The biggest penalty comes from the score logs of the person's
     * games, so it counts every penalty they took, not only how the game ended.
     */
    suspend operator fun invoke(profileId: ProfileId, playerCount: Int): PlayerCard? {
        val history = historyFor(playerCount, repository.observeCompletedGames().first())
        val biggestPenalty = history.resultsOf(profileId)
            .mapNotNull { (game, standing) ->
                repository.findScoreLog(game.id).operations
                    .filter { it.playerId == standing.playerId && it.type == ScoreOperationType.PENALTY }
                    .maxOfOrNull { it.amount.value }
            }
            .maxOrNull()
        return playerCardFor(profileId, history, biggestPenalty)
    }
}
