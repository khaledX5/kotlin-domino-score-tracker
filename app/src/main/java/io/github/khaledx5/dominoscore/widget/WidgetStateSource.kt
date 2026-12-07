package io.github.khaledx5.dominoscore.widget

import io.github.khaledx5.dominoscore.domain.repository.GameRepository
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/** Reads the widget's state from the stored games, again after every change to them. */
class WidgetStateSource @Inject constructor(private val repository: GameRepository) {

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<WidgetState> = repository.observeActiveGame()
        .flatMapLatest { game ->
            if (game == null) {
                repository.observeCompletedGames().map { completed ->
                    WidgetState.of(activeGame = null, latestMove = null, latestCompleted = completed.firstOrNull())
                }
            } else {
                repository.observeMoves(game.id).map { moves -> WidgetState.of(game, moves.firstOrNull()) }
            }
        }
        .distinctUntilChanged()
}
