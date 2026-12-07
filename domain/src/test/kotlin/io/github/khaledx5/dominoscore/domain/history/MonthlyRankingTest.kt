package io.github.khaledx5.dominoscore.domain.history

import io.github.khaledx5.dominoscore.domain.model.GameId
import io.github.khaledx5.dominoscore.domain.model.PlayerId
import io.github.khaledx5.dominoscore.domain.model.Profile
import io.github.khaledx5.dominoscore.domain.model.ProfileId
import io.github.khaledx5.dominoscore.domain.name
import io.github.khaledx5.dominoscore.domain.target
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MonthlyRankingTest {

    private val cairo = ZoneId.of("Africa/Cairo")
    private val omar = Profile(ProfileId(1), name("Omar"))
    private val mona = Profile(ProfileId(2), name("Mona"))
    private val ali = Profile(ProfileId(3), name("Ali"))
    private var nextId = 1L

    /** A finished game: [results] best first, the first one won and is KING, the last one is KOOZ. */
    private fun game(finishedAt: String, vararg results: Profile) = CompletedGame(
        id = GameId(nextId++),
        target = target(100),
        startedAt = Instant.parse(finishedAt).minusSeconds(600),
        completedAt = Instant.parse(finishedAt),
        roundCount = 2,
        winnerId = PlayerId(nextId),
        standings = results.mapIndexed { index, person ->
            FinalStanding(
                PlayerId(nextId + index),
                person,
                person.name,
                100 - index * 10,
                index,
                index + 1,
                isKing = index == 0,
                isKooz = index == results.lastIndex,
            )
        },
    ).also { nextId += results.size }

    private fun history(vararg games: CompletedGame) = historyFor(3, games.sortedByDescending { it.completedAt })

    @Test
    fun eachMonthIsRankedOnItsOwn() {
        val history = history(
            game("2026-11-20T18:00:00Z", omar, mona, ali),
            game("2026-11-21T18:00:00Z", omar, ali, mona),
            game("2026-12-02T18:00:00Z", mona, omar, ali),
            game("2026-12-03T18:00:00Z", mona, ali, omar),
            game("2026-12-04T18:00:00Z", ali, mona, omar),
        )

        val december = history.rankMonth(YearMonth.of(2026, 12), cairo)
        val november = history.rankMonth(YearMonth.of(2026, 11), cairo)

        assertEquals(3, december.history.totalGames)
        assertEquals(mona, december.king?.profile)
        assertEquals(omar, december.kooz?.profile)
        assertEquals(omar, november.king?.profile)
        assertEquals(listOf(YearMonth.of(2026, 12), YearMonth.of(2026, 11)), history.months(cairo))
    }

    @Test
    fun theMonthFollowsLocalTimeNotUtc() {
        // 23:30 UTC on 30 November is already 1 December in Cairo.
        val history = history(game("2026-11-30T23:30:00Z", omar, mona, ali))

        assertEquals(listOf(YearMonth.of(2026, 12)), history.months(cairo))
        assertEquals(1, history.rankMonth(YearMonth.of(2026, 12), cairo).history.totalGames)
    }

    @Test
    fun theKingIsNeverAlsoTheKooz() {
        val twoPlayers = historyFor(2, listOf(game("2026-12-02T18:00:00Z", omar, mona)))

        val month = twoPlayers.rankMonth(YearMonth.of(2026, 12), cairo)

        assertEquals(omar, month.king?.profile)
        assertEquals(mona, month.kooz?.profile)
    }

    @Test
    fun anEmptyMonthHasNoKingAndNoKooz() {
        val month = history(game("2026-12-02T18:00:00Z", omar, mona, ali)).rankMonth(YearMonth.of(2026, 10), cairo)

        assertEquals(0, month.history.totalGames)
        assertNull(month.king)
        assertNull(month.kooz)
    }
}
