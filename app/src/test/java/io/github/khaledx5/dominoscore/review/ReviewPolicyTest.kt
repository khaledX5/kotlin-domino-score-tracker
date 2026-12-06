package io.github.khaledx5.dominoscore.review

import java.time.Instant
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewPolicyTest {

    private val now = Instant.parse("2026-12-07T20:00:00Z")

    @Test
    fun notBeforeTheSecondFinishedGame() {
        assertFalse(ReviewPolicy.isDue(completedGames = 1, lastAskedAt = null, now = now))
        assertTrue(ReviewPolicy.isDue(completedGames = 2, lastAskedAt = null, now = now))
    }

    @Test
    fun notAgainUntilThirtyDaysPassed() {
        val asked = now.minus(ReviewPolicy.INTERVAL)

        assertFalse(ReviewPolicy.isDue(completedGames = 9, lastAskedAt = asked.plusSeconds(1), now = now))
        assertTrue(ReviewPolicy.isDue(completedGames = 9, lastAskedAt = asked, now = now))
    }
}
