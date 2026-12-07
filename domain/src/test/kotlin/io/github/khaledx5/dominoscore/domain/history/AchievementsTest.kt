package io.github.khaledx5.dominoscore.domain.history

import io.github.khaledx5.dominoscore.domain.fixedClock
import io.github.khaledx5.dominoscore.domain.model.GameId
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType.ADD
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType.PENALTY
import io.github.khaledx5.dominoscore.domain.testing.FakeGameRepository
import io.github.khaledx5.dominoscore.domain.usecase.ConfirmWinnerUseCase
import io.github.khaledx5.dominoscore.domain.usecase.EndRoundUseCase
import io.github.khaledx5.dominoscore.domain.usecase.RecordScoreUseCase
import io.github.khaledx5.dominoscore.domain.usecase.StartGameUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementsTest {

    private var nextGame = 1L

    private fun facts(
        won: Boolean = false,
        king: Boolean = false,
        kooz: Boolean = false,
        koozAtARoundEnd: Boolean = false,
        add: Int? = null,
        penalty: Int? = null,
        crushing: Boolean = false,
    ) = GameFacts(GameId(nextGame++), won, king, kooz, koozAtARoundEnd, add, penalty, crushing)

    @Test
    fun eachAchievementIsEarnedInTheGameThatFirstMetIt() {
        val games = listOf(
            facts(kooz = true, penalty = 8),
            facts(won = true, king = true, add = 5, penalty = 2),
            facts(won = true, king = true, add = 6),
            facts(won = true, king = true),
        )

        val earned = achievementsFrom(games)

        assertEquals(games[0].gameId, earned[Achievement.ROASTED])
        assertEquals(games[1].gameId, earned[Achievement.FIRST_WIN])
        assertEquals(games[2].gameId, earned[Achievement.KNOCKOUT])
        assertEquals(games[2].gameId, earned[Achievement.CLEAN_WIN])
        assertEquals(games[3].gameId, earned[Achievement.HAT_TRICK])
        assertFalse(Achievement.TABLE_KING in earned)
        assertFalse(Achievement.VETERAN in earned)
    }

    @Test
    fun thresholdsAreExactlyTheAgreedOnes() {
        val below = achievementsFrom(listOf(facts(add = 5, penalty = 7)))
        val at = achievementsFrom(listOf(facts(add = 6, penalty = 8)))

        assertFalse(Achievement.KNOCKOUT in below)
        assertFalse(Achievement.ROASTED in below)
        assertTrue(Achievement.KNOCKOUT in at)
        assertTrue(Achievement.ROASTED in at)
    }

    @Test
    fun streaksMustBeInARow() {
        val broken = achievementsFrom(
            listOf(
                facts(won = true),
                facts(won = true),
                facts(),
                facts(won = true),
                facts(kooz = true),
                facts(kooz = true),
                facts(),
                facts(kooz = true),
            ),
        )

        assertFalse(Achievement.HAT_TRICK in broken)
        assertFalse(Achievement.OFFICIAL_KOOZ in broken)
        assertTrue(Achievement.OFFICIAL_KOOZ in achievementsFrom(List(3) { facts(kooz = true) }))
    }

    @Test
    fun kingFinishesAndGamesAddUpOverTime() {
        val games = List(10) { facts(king = it % 2 == 0) }

        val earned = achievementsFrom(games)

        assertEquals(games[8].gameId, earned[Achievement.TABLE_KING])
        assertEquals(games[9].gameId, earned[Achievement.VETERAN])
    }

    @Test
    fun aComebackIsAWinAfterBeingKoozAtARoundEnd() {
        assertTrue(Achievement.COMEBACK in achievementsFrom(listOf(facts(won = true, koozAtARoundEnd = true))))
        assertFalse(Achievement.COMEBACK in achievementsFrom(listOf(facts(koozAtARoundEnd = true))))
    }

    /** Omar is last after round 1, then wins 60 to 25: a comeback and a crushing win (60 is at least 2 x 25). */
    @Test
    fun theFactsOfAGameComeFromItsStandingsAndScoreLog() = runTest {
        val games = FakeGameRepository()
        StartGameUseCase(games, fixedClock)(targetScore = 50, playerNames = listOf("Omar", "Mona"))
        val (omar, mona) = games.activeGame().players
        val record = RecordScoreUseCase(games, fixedClock)
        record(mona.id, ADD, 10)
        EndRoundUseCase(games, fixedClock)()
        record(omar.id, ADD, 60)
        record(mona.id, ADD, 15)
        val gameId = games.activeGame().id
        ConfirmWinnerUseCase(games, fixedClock)(omar.id)

        val earned = GetNewAchievementsUseCase(games)(gameId)

        val omarEarned = earned.filter { it.name.value == "Omar" }.map { it.achievement }.toSet()
        assertTrue(Achievement.COMEBACK in omarEarned)
        assertTrue(Achievement.CRUSHING_WIN in omarEarned)
        assertTrue(Achievement.CLEAN_WIN in omarEarned)
        assertTrue(Achievement.KNOCKOUT in omarEarned)
        assertEquals(
            setOf(Achievement.KNOCKOUT),
            earned.filter {
                it.name.value == "Mona"
            }.map { it.achievement }.toSet(),
        )
        assertEquals(emptyList<EarnedAchievement>(), GetNewAchievementsUseCase(games)(GameId(999)))
    }

    @Test
    fun aWinBelowDoubleTheSecondIsNotCrushing() = runTest {
        val games = FakeGameRepository()
        StartGameUseCase(games, fixedClock)(targetScore = 50, playerNames = listOf("Omar", "Mona", "Ali"))
        val (omar, mona, ali) = games.activeGame().players
        val record = RecordScoreUseCase(games, fixedClock)
        record(omar.id, ADD, 59)
        record(mona.id, ADD, 30)
        record(ali.id, PENALTY, 4)
        val gameId = games.activeGame().id
        ConfirmWinnerUseCase(games, fixedClock)(omar.id)

        val omarEarned = GetNewAchievementsUseCase(games)(gameId).filter {
            it.name.value == "Omar"
        }.map { it.achievement }

        assertFalse(Achievement.CRUSHING_WIN in omarEarned)
        assertFalse(Achievement.COMEBACK in omarEarned)
        assertTrue(Achievement.FIRST_WIN in omarEarned)
    }

    @Test
    fun theCardListsTheAchievementsOfThatTableSize() = runTest {
        val games = FakeGameRepository()
        StartGameUseCase(games, fixedClock)(targetScore = 50, playerNames = listOf("Omar", "Mona"))
        val (omar, _) = games.activeGame().players
        RecordScoreUseCase(games, fixedClock)(omar.id, ADD, 60)
        ConfirmWinnerUseCase(games, fixedClock)(omar.id)

        val card = GetPlayerCardUseCase(games)(games.profileOf(omar.id), playerCount = 2)!!

        assertTrue(Achievement.FIRST_WIN in card.achievements)
        assertFalse(Achievement.ROASTED in card.achievements)
    }
}
