package io.github.khaledx5.dominoscore.widget

import io.github.khaledx5.dominoscore.domain.history.CompletedGame
import io.github.khaledx5.dominoscore.domain.history.ScoreMove
import io.github.khaledx5.dominoscore.domain.model.Game
import io.github.khaledx5.dominoscore.domain.rules.rankPlayers
import java.time.Instant

/** One seat as the widget shows it. [isWinner] marks the confirmed winner of a finished game. */
data class WidgetRow(
    val name: String,
    val score: Int,
    val colorIndex: Int,
    val isKing: Boolean,
    val isKooz: Boolean,
    val isWinner: Boolean = false,
)

/** The newest Add or Penalty of the game in progress: who made it and the signed points. */
data class WidgetMove(val name: String, val points: Int)

/**
 * What the home screen widget shows. It is worked out from the stored games alone, so it can be
 * tested without a launcher and the widget itself only draws it.
 */
sealed interface WidgetState {

    /** No game in progress and none finished yet. */
    data object Idle : WidgetState

    /** The game at the table: its target, the seats best first, and the newest move if there is one. */
    data class InProgress(val target: Int, val rows: List<WidgetRow>, val lastMove: WidgetMove?) : WidgetState

    /**
     * No game in progress: the newest finished game with its frozen standings best first and its
     * winner marked, so the table still sees who won last time.
     */
    data class LastResult(val rows: List<WidgetRow>, val completedAt: Instant) : WidgetState

    companion object {
        /**
         * [latestMove] is the newest move of [activeGame], or null before the first score.
         * [latestCompleted] is only shown when no game is in progress.
         */
        fun of(activeGame: Game?, latestMove: ScoreMove?, latestCompleted: CompletedGame? = null): WidgetState = when {
            activeGame != null -> inProgress(activeGame, latestMove)
            latestCompleted != null -> lastResult(latestCompleted)
            else -> Idle
        }

        private fun inProgress(game: Game, latestMove: ScoreMove?): InProgress {
            val rows = rankPlayers(game.players).map { ranked ->
                WidgetRow(
                    name = ranked.player.name.value,
                    score = ranked.player.score,
                    colorIndex = ranked.player.colorIndex,
                    isKing = ranked.isKing,
                    isKooz = ranked.isKooz,
                )
            }
            val lastMove = latestMove?.let { move ->
                game.player(move.playerId)?.let { player -> WidgetMove(player.name.value, move.points) }
            }
            return InProgress(target = game.target.value, rows = rows, lastMove = lastMove)
        }

        private fun lastResult(game: CompletedGame): LastResult = LastResult(
            rows = game.standings.map { standing ->
                WidgetRow(
                    name = standing.name.value,
                    score = standing.score,
                    colorIndex = standing.colorIndex,
                    isKing = standing.isKing,
                    isKooz = standing.isKooz,
                    isWinner = standing.playerId == game.winnerId,
                )
            },
            completedAt = game.completedAt,
        )
    }
}
