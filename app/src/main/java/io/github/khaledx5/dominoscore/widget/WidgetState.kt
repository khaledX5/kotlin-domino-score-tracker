package io.github.khaledx5.dominoscore.widget

import io.github.khaledx5.dominoscore.domain.history.ScoreMove
import io.github.khaledx5.dominoscore.domain.model.Game
import io.github.khaledx5.dominoscore.domain.rules.rankPlayers

/** One seat as the widget shows it. */
data class WidgetRow(val name: String, val score: Int, val colorIndex: Int, val isKing: Boolean, val isKooz: Boolean)

/** The newest Add or Penalty of the game in progress: who made it and the signed points. */
data class WidgetMove(val name: String, val points: Int)

/**
 * What the home screen widget shows. It is worked out from the stored games alone, so it can be
 * tested without a launcher and the widget itself only draws it.
 */
sealed interface WidgetState {

    /** No game in progress. */
    data object Idle : WidgetState

    /** The game at the table: its target, the seats best first, and the newest move if there is one. */
    data class InProgress(val target: Int, val rows: List<WidgetRow>, val lastMove: WidgetMove?) : WidgetState

    companion object {
        /** [latestMove] is the newest move of [activeGame], or null before the first score. */
        fun of(activeGame: Game?, latestMove: ScoreMove?): WidgetState {
            if (activeGame == null) return Idle
            val rows = rankPlayers(activeGame.players).map { ranked ->
                WidgetRow(
                    name = ranked.player.name.value,
                    score = ranked.player.score,
                    colorIndex = ranked.player.colorIndex,
                    isKing = ranked.isKing,
                    isKooz = ranked.isKooz,
                )
            }
            val lastMove = latestMove?.let { move ->
                activeGame.player(move.playerId)?.let { player -> WidgetMove(player.name.value, move.points) }
            }
            return InProgress(target = activeGame.target.value, rows = rows, lastMove = lastMove)
        }
    }
}
