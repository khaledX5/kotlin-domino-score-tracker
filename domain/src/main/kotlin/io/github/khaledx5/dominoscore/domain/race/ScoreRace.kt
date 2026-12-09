package io.github.khaledx5.dominoscore.domain.race

import io.github.khaledx5.dominoscore.domain.history.ScoreMove
import io.github.khaledx5.dominoscore.domain.model.Player
import io.github.khaledx5.dominoscore.domain.model.PlayerId
import java.time.Instant

/** The table raised (or lowered) the target at [changedAt], from [from] to [to]. */
data class TargetChange(val changedAt: Instant, val from: Int, val to: Int)

/** One Add or Penalty in the race. [step] counts the moves from 1, in the order the table played them. */
data class RaceMove(
    val step: Int,
    val roundNumber: Int,
    val playerId: PlayerId,
    val points: Int,
    val createdAt: Instant,
)

/**
 * How the scores of a game moved, step by step: step 0 is the all-zero start and step N is the
 * table right after move N. Everything is read from the stored moves, so old games have a race
 * too and nothing new is saved for it.
 */
class ScoreRace internal constructor(
    /** In seat order. Names and colors are the current ones, so a rename shows everywhere. */
    val players: List<Player>,
    /** Oldest first. */
    val moves: List<RaceMove>,
    private val scoreSteps: List<Map<PlayerId, Int>>,
    private val targetSteps: List<Int>,
    val winnerId: PlayerId?,
) {
    val lastStep: Int get() = moves.size

    val allSteps: IntRange get() = 0..lastStep

    fun scoresAt(step: Int): Map<PlayerId, Int> = scoreSteps[step]

    fun scoreOf(playerId: PlayerId, step: Int): Int = scoreSteps[step].getValue(playerId)

    /** The target in effect right after [step]. */
    fun targetAt(step: Int): Int = targetSteps[step]

    /** Competition ranking at [step]: equal scores share a place (1, 2, 2, 4). */
    fun rankAt(playerId: PlayerId, step: Int): Int {
        val scores = scoreSteps[step]
        val mine = scores.getValue(playerId)
        return 1 + scores.values.count { it > mine }
    }

    /** The one player alone on the highest score at [step], or null on a tie at the top. */
    fun leaderAt(step: Int): PlayerId? {
        val scores = scoreSteps[step]
        val highest = scores.values.max()
        return scores.filterValues { it == highest }.keys.singleOrNull()
    }

    /**
     * Steps where someone took the lead from someone else. The very first leader of the game
     * didn't take it from anybody, and a tie at the top only ends a lead, it doesn't change it.
     */
    val leadChanges: List<Int> by lazy {
        var lastLeader: PlayerId? = null
        allSteps.filter { step ->
            val leader = leaderAt(step) ?: return@filter false
            val changed = lastLeader != null && leader != lastLeader
            lastLeader = leader
            changed
        }
    }

    /** The move that won the game: the winner's last move that took them from below the target to it. */
    val winningStep: Int? by lazy {
        val winner = winnerId ?: return@lazy null
        moves.lastOrNull { move ->
            move.playerId == winner &&
                scoreOf(winner, move.step - 1) < targetAt(move.step) &&
                scoreOf(winner, move.step) >= targetAt(move.step)
        }?.step
    }

    /** Round numbers that have at least one move, in order. */
    val rounds: List<Int> get() = moves.map { it.roundNumber }.distinct()

    /** From the table as the round started (the step before its first move) to its last move. */
    fun stepsOf(roundNumber: Int): IntRange {
        val inRound = moves.filter { it.roundNumber == roundNumber }
        require(inRound.isNotEmpty()) { "Round $roundNumber has no moves" }
        return inRound.first().step - 1..inRound.last().step
    }

    fun movesOf(playerId: PlayerId): List<RaceMove> = moves.filter { it.playerId == playerId }

    fun move(step: Int): RaceMove = moves[step - 1]
}

/**
 * Builds the race of a game. [moves] may come in any order (they are sorted by id, the order they
 * were written). The target at the start is the old value of the first change, or [currentTarget]
 * when the table never changed it; each change applies from the first move made after it.
 */
fun buildScoreRace(
    players: List<Player>,
    moves: List<ScoreMove>,
    currentTarget: Int,
    targetChanges: List<TargetChange> = emptyList(),
    winnerId: PlayerId? = null,
): ScoreRace {
    val ordered = moves.sortedBy { it.id }
    val changes = targetChanges.sortedBy { it.changedAt }
    val startTarget = changes.firstOrNull()?.from ?: currentTarget

    fun targetAfter(time: Instant): Int = changes.lastOrNull { !it.changedAt.isAfter(time) }?.to ?: startTarget

    val scores = mutableListOf(players.associate { it.id to 0 })
    val targets = mutableListOf(ordered.firstOrNull()?.let { targetAfter(it.createdAt.minusNanos(1)) } ?: currentTarget)
    val raceMoves = ordered.mapIndexed { index, move ->
        scores += scores.last() + (move.playerId to move.newScore)
        targets += targetAfter(move.createdAt)
        RaceMove(index + 1, move.roundNumber, move.playerId, move.points, move.createdAt)
    }
    // The table may change the target after the last move (nobody scored since): the race ends on the game's target.
    targets[targets.lastIndex] = currentTarget
    return ScoreRace(players.sortedBy { it.seat }, raceMoves, scores, targets, winnerId)
}
