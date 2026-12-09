package io.github.khaledx5.dominoscore.domain.race

import io.github.khaledx5.dominoscore.domain.player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RaceDetailsTest {

    private val ahmed = player(0, name = "Ahmed")
    private val omar = player(1, name = "Omar")
    private val mona = player(2, name = "Mona")

    /** The game from the approved design: Omar wins with 55 on move 13. */
    private val race = RaceScript(listOf(ahmed, omar, mona)).play(
        Triple(0, 1, 10),
        Triple(1, 1, 6),
        Triple(2, 1, -3),
        Triple(1, 1, 12),
        Triple(0, 2, 12),
        Triple(2, 2, 9),
        Triple(1, 2, -5),
        Triple(0, 2, 16),
        Triple(2, 3, 14),
        Triple(1, 3, 20),
        Triple(0, 3, -5),
        Triple(2, 3, 18),
        Triple(1, 4, 22),
    ).race(target = 51, winner = 1)

    @Test
    fun aMoveSaysFromWhereToWhereAndHowFarTheTargetIs() {
        val detail = race.detail(8)

        assertEquals(ahmed.id, detail.move.playerId)
        assertEquals(16, detail.move.points)
        assertEquals(2, detail.move.roundNumber)
        assertEquals(22, detail.scoreBefore)
        assertEquals(38, detail.scoreAfter)
        assertEquals(1, detail.rankBefore)
        assertEquals(1, detail.rankAfter)
        assertTrue(detail.leads)
        assertNull(detail.tookLeadFrom)
        assertEquals(13, detail.pointsToTarget)
        assertFalse(detail.reachedTarget)
    }

    @Test
    fun takingTheLeadNamesWhoHadIt() {
        val detail = race.detail(4)

        assertEquals(omar.id, detail.move.playerId)
        assertEquals(2, detail.rankBefore)
        assertEquals(1, detail.rankAfter)
        assertEquals(ahmed.id, detail.tookLeadFrom)
    }

    @Test
    fun takingTheLeadAfterATieNamesTheLastOneWhoLedAlone() {
        // Ahmed led alone on 38 at step 10, step 11 ties him with Omar on 33, and at step 12 Mona
        // goes to 38: she took it from Ahmed, the last one who led alone.
        val detail = race.detail(12)

        assertEquals(mona.id, detail.move.playerId)
        assertEquals(ahmed.id, detail.tookLeadFrom)
        assertEquals(3, detail.rankBefore)
        assertEquals(1, detail.rankAfter)
    }

    @Test
    fun aPenaltyThatDropsAPlaceSaysSo() {
        val detail = race.detail(11)

        assertEquals(-5, detail.move.points)
        assertEquals(38, detail.scoreBefore)
        assertEquals(33, detail.scoreAfter)
        assertEquals(1, detail.rankBefore)
        assertEquals(1, detail.rankAfter)
        assertFalse(detail.leads)
    }

    @Test
    fun theWinningMoveReachesTheTarget() {
        val detail = race.detail(13)

        assertTrue(detail.reachedTarget)
        assertEquals(0, detail.pointsToTarget)
        assertEquals(13, race.winningStep)
    }

    @Test
    fun totalsSplitAddsFromPenalties() {
        assertEquals(PlayerTotals(added = 60, penalized = -5, moveCount = 5), race.totalsOf(omar.id))
        assertEquals(PlayerTotals(added = 28, penalized = 0, moveCount = 2), race.totalsOf(ahmed.id, race.stepsOf(2)))
    }

    @Test
    fun theWholeGameSummary() {
        val summary = race.summarize()

        assertEquals(mapOf(ahmed.id to 33, omar.id to 55, mona.id to 38), summary.gains)
        assertEquals(omar.id, summary.topScorer)
        assertEquals(race.leadChanges.size, summary.leadChanges)
        assertEquals(22, summary.biggestAdd?.points)
        assertEquals(13, summary.biggestAdd?.step)
        assertEquals(-5, summary.biggestPenalty?.points)
        assertEquals(7, summary.biggestPenalty?.step)
        assertEquals(LeadSpell(ahmed.id, 6), summary.longestLead)
    }

    @Test
    fun aRoundSummaryOnlyCountsThatRound() {
        val summary = race.summarize(race.stepsOf(3))

        assertEquals(mapOf(ahmed.id to -5, omar.id to 20, mona.id to 32), summary.gains)
        assertEquals(mona.id, summary.topScorer)
        assertEquals(1, summary.leadChanges)
        assertEquals(20, summary.biggestAdd?.points)
        assertEquals(-5, summary.biggestPenalty?.points)
    }

    @Test
    fun anEqualBestGainHasNoTopScorer() {
        val tied = RaceScript(listOf(ahmed, omar)).play(Triple(0, 1, 5), Triple(1, 1, 5)).race()

        assertNull(tied.summarize().topScorer)
    }

    @Test
    fun aRaceWithoutMovesHasAnEmptySummary() {
        val empty = RaceScript(listOf(ahmed, omar)).race()

        val summary = empty.summarize()

        assertNull(summary.topScorer)
        assertNull(summary.biggestAdd)
        assertNull(summary.biggestPenalty)
        assertNull(summary.longestLead)
        assertEquals(0, summary.leadChanges)
    }
}
