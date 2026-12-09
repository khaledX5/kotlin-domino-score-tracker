package io.github.khaledx5.dominoscore.domain.race

import io.github.khaledx5.dominoscore.domain.T0
import io.github.khaledx5.dominoscore.domain.history.ScoreMove
import io.github.khaledx5.dominoscore.domain.model.Player
import io.github.khaledx5.dominoscore.domain.model.PlayerId
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType
import io.github.khaledx5.dominoscore.domain.player
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Plays moves one minute apart: each one is (seat, round, signed points). */
internal class RaceScript(private val players: List<Player>) {
    private val scores = players.associate { it.id to 0 }.toMutableMap()
    val moves = mutableListOf<ScoreMove>()

    fun at(minute: Int): Instant = T0.plusSeconds(60L * minute)

    fun play(vararg plays: Triple<Int, Int, Int>): RaceScript = apply {
        plays.forEach { (seat, round, points) ->
            val id = PlayerId(seat.toLong())
            scores[id] = scores.getValue(id) + points
            moves += ScoreMove(
                id = moves.size + 1L,
                roundNumber = round,
                playerId = id,
                type = if (points < 0) ScoreOperationType.PENALTY else ScoreOperationType.ADD,
                amount = kotlin.math.abs(points),
                newScore = scores.getValue(id),
                createdAt = at(moves.size + 1),
            )
        }
    }

    fun race(target: Int = 51, changes: List<TargetChange> = emptyList(), winner: Int? = null) =
        buildScoreRace(players, moves.shuffled(), target, changes, winner?.let { PlayerId(it.toLong()) })
}

class ScoreRaceTest {

    private val ahmed = player(0, name = "Ahmed")
    private val omar = player(1, name = "Omar")
    private val mona = player(2, name = "Mona")

    private fun threePlayers() = RaceScript(listOf(ahmed, omar, mona))

    @Test
    fun everyStepKeepsTheScoresOfTheWholeTable() {
        val race = threePlayers().play(Triple(0, 1, 10), Triple(1, 1, 6), Triple(2, 1, -3)).race()

        assertEquals(3, race.lastStep)
        assertEquals(mapOf(ahmed.id to 0, omar.id to 0, mona.id to 0), race.scoresAt(0))
        assertEquals(mapOf(ahmed.id to 10, omar.id to 6, mona.id to -3), race.scoresAt(3))
        assertEquals(10, race.scoreOf(ahmed.id, 1))
    }

    @Test
    fun movesFollowTheOrderTheyWereWrittenWhateverTheyArriveIn() {
        val race = threePlayers().play(Triple(0, 1, 10), Triple(1, 1, 6), Triple(2, 2, 4)).race()

        assertEquals(listOf(1, 2, 3), race.moves.map { it.step })
        assertEquals(listOf(ahmed.id, omar.id, mona.id), race.moves.map { it.playerId })
        assertEquals(listOf(10, 6, 4), race.moves.map { it.points })
    }

    @Test
    fun penaltiesTakeAScoreBelowZero() {
        val race = threePlayers().play(Triple(2, 1, -8)).race()

        assertEquals(-8, race.scoreOf(mona.id, 1))
        assertEquals(-8, race.move(1).points)
    }

    @Test
    fun theLeaderIsWhoeverIsAloneOnTop() {
        val race = threePlayers().play(Triple(0, 1, 10), Triple(1, 1, 10)).race()

        assertNull(race.leaderAt(0))
        assertEquals(ahmed.id, race.leaderAt(1))
        assertNull(race.leaderAt(2))
    }

    @Test
    fun aLeadChangeIsSomeoneTakingTheLeadFromSomeoneElse() {
        val race = threePlayers().play(
            Triple(0, 1, 10),
            Triple(1, 1, 18),
            Triple(0, 2, 8),
            Triple(0, 2, 4),
            Triple(2, 2, 40),
        ).race()

        // Step 1 is the first lead (no change), step 3 ties at 18, step 4 takes it from Omar, step 5 Mona.
        assertEquals(listOf(2, 4, 5), race.leadChanges)
    }

    @Test
    fun anOvertakeAfterATieAtTheTopIsAChange() {
        val race = threePlayers().play(Triple(0, 1, 10), Triple(1, 1, 10), Triple(1, 1, 1)).race()

        assertEquals(listOf(3), race.leadChanges)
    }

    @Test
    fun ranksAreSharedOnEqualScores() {
        val race = threePlayers().play(Triple(0, 1, 10), Triple(1, 1, 10)).race()

        assertEquals(1, race.rankAt(ahmed.id, 2))
        assertEquals(1, race.rankAt(omar.id, 2))
        assertEquals(3, race.rankAt(mona.id, 2))
    }

    @Test
    fun theWinningStepIsWhenTheWinnerReachedTheTarget() {
        val race = threePlayers().play(
            Triple(1, 1, 30),
            Triple(1, 1, 25),
            Triple(1, 2, -10),
            Triple(0, 2, 5),
            Triple(1, 2, 20),
        ).race(target = 51, winner = 1)

        // Omar reached 55, fell to 45 and reached 65: the last crossing won it.
        assertEquals(5, race.winningStep)
    }

    @Test
    fun aGameWithoutAWinnerHasNoWinningStep() {
        val race = threePlayers().play(Triple(1, 1, 60)).race()

        assertNull(race.winningStep)
    }

    @Test
    fun theTargetStepsUpFromTheFirstMoveAfterTheTableRaisedIt() {
        val script = threePlayers().play(Triple(0, 1, 10), Triple(1, 1, 10))
        script.play(Triple(2, 2, 10), Triple(0, 2, 10))
        val raisedBetweenMoves2And3 = TargetChange(script.at(2).plusSeconds(30), from = 51, to = 71)

        val race = script.race(target = 71, changes = listOf(raisedBetweenMoves2And3))

        assertEquals(listOf(51, 51, 51, 71, 71), race.allSteps.map(race::targetAt))
    }

    @Test
    fun aTargetChangedAfterTheLastMoveShowsAtTheEnd() {
        val script = threePlayers().play(Triple(0, 1, 10))
        val raised = TargetChange(script.at(5), from = 51, to = 101)

        val race = script.race(target = 101, changes = listOf(raised))

        assertEquals(listOf(51, 101), race.allSteps.map(race::targetAt))
    }

    @Test
    fun roundsAndTheirStepsComeFromTheMoves() {
        val race = threePlayers().play(
            Triple(0, 1, 10),
            Triple(1, 1, 6),
            Triple(2, 2, 9),
            Triple(0, 3, 4),
            Triple(1, 3, 2),
        ).race()

        assertEquals(listOf(1, 2, 3), race.rounds)
        assertEquals(0..2, race.stepsOf(1))
        assertEquals(2..3, race.stepsOf(2))
        assertEquals(3..5, race.stepsOf(3))
        assertEquals(listOf(1, 4), race.movesOf(ahmed.id).map { it.step })
    }

    @Test
    fun aGameWithoutMovesIsAllZerosOnTheCurrentTarget() {
        val race = threePlayers().race(target = 71)

        assertEquals(0, race.lastStep)
        assertEquals(emptyList<Int>(), race.rounds)
        assertEquals(71, race.targetAt(0))
        assertNull(race.leaderAt(0))
        assertEquals(emptyList<Int>(), race.leadChanges)
    }

    @Test
    fun twoAndFourPlayersRaceTheSameWay() {
        val two = RaceScript(listOf(ahmed, omar)).play(Triple(1, 1, 5)).race()
        val four = RaceScript(listOf(ahmed, omar, mona, player(3, name = "Ali"))).play(Triple(3, 1, 5)).race()

        assertEquals(2, two.scoresAt(1).size)
        assertEquals(PlayerId(1), two.leaderAt(1))
        assertEquals(4, four.scoresAt(1).size)
        assertEquals(PlayerId(3), four.leaderAt(1))
    }
}
