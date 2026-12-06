package io.github.khaledx5.dominoscore.domain.usecase

import io.github.khaledx5.dominoscore.domain.repository.GameRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** How many games ended with a confirmed winner, over the whole history on this phone. */
class CountCompletedGamesUseCase @Inject constructor(private val repository: GameRepository) {
    suspend operator fun invoke(): Int = repository.observeCompletedGames().first().size
}
