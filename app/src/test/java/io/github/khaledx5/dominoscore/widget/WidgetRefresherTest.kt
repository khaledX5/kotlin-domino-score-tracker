package io.github.khaledx5.dominoscore.widget

import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType
import io.github.khaledx5.dominoscore.domain.testing.FakeGameRepository
import io.github.khaledx5.dominoscore.domain.usecase.RecordScoreUseCase
import io.github.khaledx5.dominoscore.domain.usecase.StartGameUseCase
import io.github.khaledx5.dominoscore.testing.testClock
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetRefresherTest {

    private val games = FakeGameRepository()

    private class FakeHomeWidgets(var placed: Boolean) : HomeWidgets {
        var updates = 0

        override suspend fun anyPlaced(): Boolean = placed

        override suspend fun updateAll() {
            updates++
        }
    }

    /** Lets the refresher's short wait pass, so every pending redraw has happened. */
    private fun TestScope.settle() {
        advanceTimeBy(WidgetRefresher.SETTLE * 2)
        runCurrent()
    }

    private fun TestScope.refresher(widgets: HomeWidgets) =
        WidgetRefresher(WidgetStateSource(games), widgets, backgroundScope)

    @Test
    fun `redraws the placed widget after every new score`() = runTest {
        StartGameUseCase(games, testClock)(targetScore = 51, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()
        val widgets = FakeHomeWidgets(placed = true)

        refresher(widgets).start()
        settle()
        val afterStart = widgets.updates
        RecordScoreUseCase(games, testClock)(omar.id, ScoreOperationType.ADD, 6)
        settle()
        RecordScoreUseCase(games, testClock)(omar.id, ScoreOperationType.ADD, 4)
        settle()

        assertEquals(1, afterStart)
        assertEquals(afterStart + 2, widgets.updates)
    }

    @Test
    fun `does not follow the games when no widget is placed`() = runTest {
        StartGameUseCase(games, testClock)(targetScore = 51, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()
        val widgets = FakeHomeWidgets(placed = false)

        refresher(widgets).start()
        settle()
        RecordScoreUseCase(games, testClock)(omar.id, ScoreOperationType.ADD, 6)
        settle()

        assertEquals(0, widgets.updates)
    }

    @Test
    fun `starts following once a widget is added later`() = runTest {
        StartGameUseCase(games, testClock)(targetScore = 51, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()
        val widgets = FakeHomeWidgets(placed = false)
        val refresher = refresher(widgets)
        refresher.start()
        settle()

        widgets.placed = true
        refresher.start()
        settle()
        val afterAdded = widgets.updates
        RecordScoreUseCase(games, testClock)(omar.id, ScoreOperationType.ADD, 6)
        settle()

        assertEquals(afterAdded + 1, widgets.updates)
    }

    @Test
    fun `starting twice redraws once per change`() = runTest {
        StartGameUseCase(games, testClock)(targetScore = 51, playerNames = listOf("Omar", "Mona"))
        val omar = games.activeGame().players.first()
        val widgets = FakeHomeWidgets(placed = true)
        val refresher = refresher(widgets)

        refresher.start()
        refresher.start()
        settle()
        val afterStart = widgets.updates
        RecordScoreUseCase(games, testClock)(omar.id, ScoreOperationType.ADD, 6)
        settle()

        assertEquals(afterStart + 1, widgets.updates)
    }
}
