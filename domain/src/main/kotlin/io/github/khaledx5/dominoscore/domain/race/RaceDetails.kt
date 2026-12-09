package io.github.khaledx5.dominoscore.domain.race

import io.github.khaledx5.dominoscore.domain.model.PlayerId

/** Everything the table wants to know about one move, for the card under the chart and the replay. */
data class MoveDetail(
    val move: RaceMove,
    val scoreBefore: Int,
    val scoreAfter: Int,
    val rankBefore: Int,
    val rankAfter: Int,
    /** Alone on the highest score after the move. */
    val leads: Boolean,
    /** Who led alone before the move, when this move took the lead from them; null otherwise. */
    val tookLeadFrom: PlayerId?,
    val target: Int,
    /** Points still missing to reach the target after the move; 0 once it is reached. */
    val pointsToTarget: Int,
    /** This move took the player from below the target to it. */
    val reachedTarget: Boolean,
)

/** What one player did between two steps. */
data class PlayerTotals(val added: Int, val penalized: Int, val moveCount: Int)

/** The longest run of moves one player spent alone in the lead. */
data class LeadSpell(val playerId: PlayerId, val moves: Int)

/** The numbers under the chart, for the whole game or one round. */
data class RaceSummary(
    val steps: IntRange,
    /** Score change of every player over [steps]; negative when penalties outweighed the adds. */
    val gains: Map<PlayerId, Int>,
    /** Alone on the biggest gain; null when nobody moved or the best gain is shared. */
    val topScorer: PlayerId?,
    val leadChanges: Int,
    val biggestAdd: RaceMove?,
    val biggestPenalty: RaceMove?,
    val longestLead: LeadSpell?,
)

fun ScoreRace.detail(step: Int): MoveDetail {
    val move = move(step)
    val player = move.playerId
    val before = scoreOf(player, step - 1)
    val after = scoreOf(player, step)
    val target = targetAt(step)
    val leads = leaderAt(step) == player
    val previousLeader = (step - 1 downTo 0).firstNotNullOfOrNull(::leaderAt)
    return MoveDetail(
        move = move,
        scoreBefore = before,
        scoreAfter = after,
        rankBefore = rankAt(player, step - 1),
        rankAfter = rankAt(player, step),
        leads = leads,
        tookLeadFrom = previousLeader?.takeIf { leads && step in leadChanges && it != player },
        target = target,
        pointsToTarget = (target - after).coerceAtLeast(0),
        reachedTarget = before < target && after >= target,
    )
}

/** The moves made inside [steps]: the first step is the table before them. */
fun ScoreRace.movesIn(steps: IntRange): List<RaceMove> = moves.filter { it.step > steps.first && it.step <= steps.last }

fun ScoreRace.totalsOf(playerId: PlayerId, steps: IntRange = allSteps): PlayerTotals {
    val mine = movesIn(steps).filter { it.playerId == playerId }
    return PlayerTotals(
        added = mine.filter { it.points > 0 }.sumOf { it.points },
        penalized = mine.filter { it.points < 0 }.sumOf { it.points },
        moveCount = mine.size,
    )
}

fun ScoreRace.summarize(steps: IntRange = allSteps): RaceSummary {
    val inside = movesIn(steps)
    val gains = players.associate { it.id to scoreOf(it.id, steps.last) - scoreOf(it.id, steps.first) }
    val bestGain = gains.values.maxOrNull()
    return RaceSummary(
        steps = steps,
        gains = gains,
        topScorer = gains.filterValues { it == bestGain }.keys.singleOrNull()?.takeIf { inside.isNotEmpty() },
        leadChanges = leadChanges.count { it > steps.first && it <= steps.last },
        biggestAdd = inside.filter { it.points > 0 }.maxByOrNull { it.points },
        biggestPenalty = inside.filter { it.points < 0 }.minByOrNull { it.points },
        longestLead = longestLeadIn(steps),
    )
}

private fun ScoreRace.longestLeadIn(steps: IntRange): LeadSpell? {
    var best: LeadSpell? = null
    var current: LeadSpell? = null
    for (step in steps.first + 1..steps.last) {
        val leader = leaderAt(step)
        current = when {
            leader == null -> null
            leader == current?.playerId -> current.copy(moves = current.moves + 1)
            else -> LeadSpell(leader, 1)
        }
        if (current != null && current.moves > (best?.moves ?: 0)) best = current
    }
    return best
}
