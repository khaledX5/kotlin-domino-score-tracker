package io.github.khaledx5.dominoscore.ui.race

import io.github.khaledx5.dominoscore.domain.model.PlayerId
import io.github.khaledx5.dominoscore.testing.designRace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RaceSelectionTest {

    private val race = designRace()
    private val ahmed = PlayerId(0)
    private val omar = PlayerId(1)

    @Test
    fun withNobodyFollowedEveryMoveIsAStop() {
        assertEquals((1..13).toList(), race.stops(null, race.allSteps))
        assertEquals(listOf(5, 6, 7, 8), race.stops(null, race.stepsOf(2)))
    }

    @Test
    fun aFollowedPlayerStopsOnlyOnTheirOwnMoves() {
        assertEquals(listOf(1, 5, 8, 11), race.stops(ahmed, race.allSteps))
        assertEquals(listOf(5, 8), race.stops(ahmed, race.stepsOf(2)))
    }

    @Test
    fun followingPutsTheCursorOnTheirLastMoveAndTappingAgainLetsGo() {
        val following = RaceSelection().follow(omar, race, race.allSteps)

        assertEquals(RaceSelection(omar, 13), following)
        assertEquals(RaceSelection(), following.follow(omar, race, race.allSteps))
        assertEquals(RaceSelection(ahmed, 11), following.follow(ahmed, race, race.allSteps))
    }

    @Test
    fun theArrowsWalkTheStopsAndHoldAtTheEnds() {
        val onEight = RaceSelection(ahmed, 8)

        assertEquals(11, onEight.moveBy(1, race, race.allSteps).step)
        assertEquals(5, onEight.moveBy(-1, race, race.allSteps).step)
        assertEquals(11, RaceSelection(ahmed, 11).moveBy(1, race, race.allSteps).step)
        assertEquals(1, RaceSelection(ahmed, 1).moveBy(-1, race, race.allSteps).step)
    }

    @Test
    fun theArrowsStartFromAnEndWhenNothingIsUnderTheCursor() {
        assertEquals(1, RaceSelection().moveBy(1, race, race.allSteps).step)
        assertEquals(13, RaceSelection().moveBy(-1, race, race.allSteps).step)
    }

    @Test
    fun aPlayerWithoutMovesInARoundHasNoStop() {
        val round4 = race.stepsOf(4)

        assertNull(RaceSelection(ahmed).moveBy(1, race, round4).step)
        assertNull(RaceSelection().follow(ahmed, race, round4).step)
    }

    @Test
    fun aSelectionFitsIntoARound() {
        assertEquals(RaceSelection(ahmed, 8), RaceSelection(ahmed, 11).fitTo(race, race.stepsOf(2)))
        assertEquals(RaceSelection(ahmed, 5), RaceSelection(ahmed, 5).fitTo(race, race.stepsOf(2)))
        assertEquals(RaceSelection(), RaceSelection(step = 11).fitTo(race, race.stepsOf(2)))
    }
}
