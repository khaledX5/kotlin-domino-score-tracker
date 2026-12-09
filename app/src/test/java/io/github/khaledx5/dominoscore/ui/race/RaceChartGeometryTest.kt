package io.github.khaledx5.dominoscore.ui.race

import io.github.khaledx5.dominoscore.domain.model.PlayerId
import io.github.khaledx5.dominoscore.testing.designRace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RaceChartGeometryTest {

    private val race = designRace()
    private val insets = ChartInsets(left = 20f, top = 10f, right = 30f, bottom = 10f)

    private fun geometry(steps: IntRange = race.allSteps) = RaceChartGeometry(race, steps, 350f, 220f, insets)

    @Test
    fun stepsRunLeftToRightAcrossThePlot() {
        val chart = geometry()

        assertEquals(20f, chart.x(0), 0.01f)
        assertEquals(320f, chart.x(13), 0.01f)
        assertTrue(chart.x(5) < chart.x(6))
    }

    @Test
    fun higherScoresSitHigherAndTheWholeGameIncludesZeroAndTheTarget() {
        val chart = geometry()

        assertTrue(chart.y(55) < chart.y(0))
        assertTrue(chart.lowestScore < -3f)
        assertTrue(chart.highestScore > 55f)
        assertTrue(chart.showsTarget)
    }

    @Test
    fun aRoundZoomsOnItsOwnScores() {
        val round2 = geometry(race.stepsOf(2))

        assertEquals(20f, round2.x(4), 0.01f)
        assertEquals(320f, round2.x(8), 0.01f)
        // Round 2 runs from -3 to 38, so 0 is inside but the target (51) is too far to show.
        assertFalse(round2.showsTarget)
        assertTrue(round2.highestScore < 51f)
    }

    @Test
    fun theLastRoundShowsTheTargetItWasWonOn() {
        assertTrue(geometry(race.stepsOf(4)).showsTarget)
    }

    @Test
    fun theFingerSnapsToTheClosestCandidateStep() {
        val chart = geometry()
        val ahmedMoves = race.movesOf(PlayerId(0)).map { it.step }

        assertEquals(8, chart.nearestStep(chart.x(9) - 1f, ahmedMoves))
        assertEquals(11, chart.nearestStep(chart.x(10) + 5f, ahmedMoves))
        assertNull(chart.nearestStep(100f, emptyList()))
    }

    @Test
    fun aTouchPicksTheLineUnderTheFinger() {
        val chart = geometry()
        val step = 13

        assertEquals(PlayerId(1), chart.playerAt(chart.x(step), chart.y(55) + 3f, tolerance = 12f))
        assertEquals(PlayerId(2), chart.playerAt(chart.x(step), chart.y(38), tolerance = 12f))
        assertNull(chart.playerAt(chart.x(step), chart.y(10), tolerance = 12f))
    }
}

class SpreadLabelsTest {

    @Test
    fun closeLabelsMoveApartAndFarOnesStay() {
        assertEquals(listOf(100f, 113f, 40f), spreadLabels(listOf(100f, 104f, 40f), gap = 13f))
        assertEquals(listOf(10f, 50f), spreadLabels(listOf(10f, 50f), gap = 13f))
    }

    @Test
    fun equalScoresStackInsteadOfHiding() {
        assertEquals(listOf(80f, 93f, 106f), spreadLabels(listOf(80f, 80f, 80f), gap = 13f))
    }

    @Test
    fun aScoreOnTheTargetPrintsUnderTheTargetNumber() {
        val (scores, target) = spreadEndLabels(listOf(50f, 200f), targetY = 50f, gap = 13f)

        assertEquals(50f, target)
        assertEquals(listOf(63f, 200f), scores)
    }

    @Test
    fun withoutATargetOnlyTheScoresAreSpread() {
        assertEquals(listOf(80f, 93f) to null, spreadEndLabels(listOf(80f, 80f), targetY = null, gap = 13f))
    }
}
