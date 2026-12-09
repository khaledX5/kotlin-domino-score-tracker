package io.github.khaledx5.dominoscore.testing

import io.github.khaledx5.dominoscore.domain.history.ScoreMove
import io.github.khaledx5.dominoscore.domain.model.Player
import io.github.khaledx5.dominoscore.domain.model.PlayerId
import io.github.khaledx5.dominoscore.domain.model.PlayerName
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType
import io.github.khaledx5.dominoscore.domain.model.getOrNull
import io.github.khaledx5.dominoscore.domain.race.ScoreRace
import io.github.khaledx5.dominoscore.domain.race.buildScoreRace
import java.time.Instant
import kotlin.math.abs

val RACE_START: Instant = Instant.parse("2026-12-09T19:20:00Z")

fun racePlayer(seat: Int, name: String) =
    Player(PlayerId(seat.toLong()), seat, PlayerName.of(name).getOrNull()!!, score = 0, colorIndex = seat)

/** (seat, round, signed points) one minute apart. */
fun scoreRace(
    players: List<Player>,
    plays: List<Triple<Int, Int, Int>>,
    target: Int = 51,
    winnerSeat: Int? = null,
): ScoreRace {
    val scores = IntArray(players.size)
    val moves = plays.mapIndexed { index, (seat, round, points) ->
        scores[seat] += points
        ScoreMove(
            id = index + 1L,
            roundNumber = round,
            playerId = players[seat].id,
            type = if (points < 0) ScoreOperationType.PENALTY else ScoreOperationType.ADD,
            amount = abs(points),
            newScore = scores[seat],
            createdAt = RACE_START.plusSeconds(60L * (index + 1)),
        )
    }
    return buildScoreRace(players, moves, target, winnerId = winnerSeat?.let { players[it].id })
}

/** The game of the approved design: Ahmed, Omar and Mona; Omar wins with 55 on move 13 of round 4. */
fun designRace(): ScoreRace = scoreRace(
    listOf(racePlayer(0, "Ahmed"), racePlayer(1, "Omar"), racePlayer(2, "Mona")),
    listOf(
        Triple(0, 1, 10), Triple(1, 1, 6), Triple(2, 1, -3), Triple(1, 1, 12),
        Triple(0, 2, 12), Triple(2, 2, 9), Triple(1, 2, -5), Triple(0, 2, 16),
        Triple(2, 3, 14), Triple(1, 3, 20), Triple(0, 3, -5), Triple(2, 3, 18),
        Triple(1, 4, 22),
    ),
    winnerSeat = 1,
)
