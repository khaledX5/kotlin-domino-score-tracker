package io.github.khaledx5.dominoscore.domain.history

import io.github.khaledx5.dominoscore.domain.T0
import io.github.khaledx5.dominoscore.domain.fixedClock
import io.github.khaledx5.dominoscore.domain.model.GameId
import io.github.khaledx5.dominoscore.domain.model.PlayerId
import io.github.khaledx5.dominoscore.domain.model.Profile
import io.github.khaledx5.dominoscore.domain.model.ProfileId
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType.ADD
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType.PENALTY
import io.github.khaledx5.dominoscore.domain.name
import io.github.khaledx5.dominoscore.domain.target
import io.github.khaledx5.dominoscore.domain.testing.FakeGameRepository
import io.github.khaledx5.dominoscore.domain.usecase.ConfirmWinnerUseCase
import io.github.khaledx5.dominoscore.domain.usecase.RecordScoreUseCase
import io.github.khaledx5.dominoscore.domain.usecase.StartGameUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerCardTest {

    private val omar = Profile(ProfileId(1), name("Omar"))
    private val mona = Profile(ProfileId(2), name("Mona"))
    private val ali = Profile(ProfileId(3), name("Ali"))
    private var nextId = 1L
    private var minute = 0L

    /** A finished game: [results] are (person, final score) best first; the first one won. Each game ends later. */
    private fun game(vararg results: Pair<Profile, Int>) = CompletedGame(
        id = GameId(nextId++),
        target = target(100),
        startedAt = T0,
        completedAt = T0.plusSeconds(60 * ++minute),
        roundCount = 3,
        winnerId = PlayerId(nextId),
        standings = results.mapIndexed { index, (person, score) ->
            FinalStanding(PlayerId(nextId + index), person, person.name, score, index, index + 1, index == 0, false)
        },
    ).also { nextId += results.size }

    /** Newest first, as the repository gives them. */
    private fun history(vararg oldestFirst: CompletedGame) = historyFor(2, oldestFirst.reversed())

    @Test
    fun theCardSumsUpThePersonsGamesOfThatSize() {
        val history = history(
            game(omar to 110, mona to 40),
            game(omar to 130, mona to 90),
            game(mona to 105, omar to 70),
            game(omar to 101, mona to 60),
        )

        val card = playerCardFor(omar.id, history, BiggestMoves(add = 40, penalty = 25))!!

        assertEquals(1, card.position)
        assertEquals(4, card.statistics.games)
        assertEquals(3, card.statistics.wins)
        assertEquals(130, card.bestScore)
        assertEquals(2, card.longestWinStreak)
        assertEquals(25, card.biggestPenalty)
        assertEquals(40, card.biggestAdd)
        assertEquals(listOf(true, false, true, true), card.recentResults)
    }

    @Test
    fun onlyTheLastFiveResultsAreShown() {
        val history = history(*Array(7) { game(omar to 100, mona to 10) }, game(mona to 100, omar to 10))

        val card = playerCardFor(omar.id, history, BiggestMoves())!!

        assertEquals(listOf(false, true, true, true, true), card.recentResults)
        assertEquals(7, card.longestWinStreak)
    }

    @Test
    fun someoneWhoNeverPlayedThisSizeHasNoCard() {
        assertNull(playerCardFor(ali.id, history(game(omar to 110, mona to 40)), BiggestMoves()))
    }

    @Test
    fun theBiggestAddAndPenaltyComeFromTheScoreLogsOfThePersonsGames() = runTest {
        val games = FakeGameRepository()
        StartGameUseCase(games, fixedClock)(targetScore = 50, playerNames = listOf("Omar", "Mona"))
        val (first, second) = games.activeGame().players
        val record = RecordScoreUseCase(games, fixedClock)
        record(first.id, PENALTY, 7)
        record(first.id, PENALTY, 12)
        record(second.id, PENALTY, 30)
        record(second.id, ADD, 45)
        record(first.id, ADD, 30)
        record(first.id, ADD, 50)
        ConfirmWinnerUseCase(games, fixedClock)(first.id)

        val card = GetPlayerCardUseCase(games)(games.profileOf(first.id), playerCount = 2)!!

        assertEquals(12, card.biggestPenalty)
        assertEquals(50, card.biggestAdd)
        assertEquals(1, card.statistics.wins)
        assertNull(GetPlayerCardUseCase(games)(games.profileOf(first.id), playerCount = 3))
    }
}
