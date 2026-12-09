package io.github.khaledx5.dominoscore.ui.race

import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayStepsTest {

    @Test
    fun oneMoveShowsEveryIntervalUntilTheLast() = runTest {
        val shown = mutableListOf<Int>()

        val replay = launch { playSteps(from = 0, last = 3, intervalMs = MOVE_MS) { shown += it } }
        advanceTimeBy(MOVE_MS + 1)
        assertEquals(listOf(1), shown)

        advanceTimeBy(MOVE_MS * 2)
        runCurrent()
        assertEquals(listOf(1, 2, 3), shown)
        assertEquals(true, replay.isCompleted)
    }

    @Test
    fun itGoesOnFromWhereTheReplayWasPaused() = runTest {
        val shown = mutableListOf<Int>()

        playSteps(from = 5, last = 7, intervalMs = FAST_MOVE_MS) { shown += it }

        assertEquals(listOf(6, 7), shown)
        assertEquals(FAST_MOVE_MS * 2, testScheduler.currentTime)
    }

    @Test
    fun pausingStopsIt() = runTest {
        val shown = mutableListOf<Int>()

        val replay = launch { playSteps(from = 0, last = 13, intervalMs = MOVE_MS) { shown += it } }
        advanceTimeBy(MOVE_MS * 2 + 1)
        replay.cancel()
        advanceTimeBy(MOVE_MS * 10)

        assertEquals(listOf(1, 2), shown)
    }

    @Test
    fun nothingPlaysOnTheLastMove() = runTest {
        val shown = mutableListOf<Int>()

        playSteps(from = 13, last = 13, intervalMs = MOVE_MS) { shown += it }

        assertEquals(emptyList<Int>(), shown)
    }
}
