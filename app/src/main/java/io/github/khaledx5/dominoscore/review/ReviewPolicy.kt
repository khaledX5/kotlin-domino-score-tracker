package io.github.khaledx5.dominoscore.review

import java.time.Duration
import java.time.Instant

/**
 * When the app may ask for a Google Play review: only after the table finished a few games, so
 * the person knows the app, and never again for a while after it asked. Google still decides
 * whether its dialog really shows; this only keeps the app from asking too early or too often.
 */
object ReviewPolicy {
    const val MIN_COMPLETED_GAMES = 2
    val INTERVAL: Duration = Duration.ofDays(30)

    fun isDue(completedGames: Int, lastAskedAt: Instant?, now: Instant): Boolean =
        completedGames >= MIN_COMPLETED_GAMES && (lastAskedAt == null || !now.isBefore(lastAskedAt.plus(INTERVAL)))
}
