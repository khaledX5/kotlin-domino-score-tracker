package io.github.khaledx5.dominoscore.review

import android.app.Activity
import io.github.khaledx5.dominoscore.domain.usecase.CountCompletedGamesUseCase
import java.time.Clock
import javax.inject.Inject

/** Decides whether to ask for a review after a finished game, and asks. */
class ReviewPrompt @Inject constructor(
    private val store: ReviewPromptStore,
    private val countCompletedGames: CountCompletedGamesUseCase,
    private val launcher: ReviewLauncher,
    private val clock: Clock,
) {
    suspend fun isDue(): Boolean = ReviewPolicy.isDue(countCompletedGames(), store.lastAskedAt(), clock.instant())

    /** Saved as asked before the dialog opens, so a failing dialog can never make the app ask again and again. */
    suspend fun ask(activity: Activity) {
        store.markAsked(clock.instant())
        launcher.launch(activity)
    }
}
