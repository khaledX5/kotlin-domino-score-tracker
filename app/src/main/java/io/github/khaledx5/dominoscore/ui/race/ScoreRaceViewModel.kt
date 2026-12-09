package io.github.khaledx5.dominoscore.ui.race

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.khaledx5.dominoscore.audio.ReplayTicks
import io.github.khaledx5.dominoscore.domain.model.GameId
import io.github.khaledx5.dominoscore.domain.race.ObserveScoreRaceUseCase
import io.github.khaledx5.dominoscore.domain.race.RaceSummary
import io.github.khaledx5.dominoscore.domain.race.ScoreRace
import io.github.khaledx5.dominoscore.domain.race.summarize
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

sealed interface ScoreRaceUiState {
    data object Loading : ScoreRaceUiState

    /** The game is gone (it was never saved, or the route is stale): the screen closes. */
    data object Missing : ScoreRaceUiState

    /**
     * The race and what the table picked under it: [round] is null for the whole game. [steps]
     * and [summary] follow that pick, and [selection] is always one that fits it.
     */
    @Immutable
    data class Ready(val race: ScoreRace, val round: Int?, val selection: RaceSelection) : ScoreRaceUiState {
        val steps: IntRange = round?.let(race::stepsOf) ?: race.allSteps
        val summary: RaceSummary = race.summarize(steps)
        val hasMoves: Boolean get() = race.lastStep > 0
    }
}

/**
 * The race of the game in its route, live: a new score, an undo, a rename or a new target shows
 * at once while the screen is open. The round filter and the followed player survive all of them.
 */
@HiltViewModel
class ScoreRaceViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeRace: ObserveScoreRaceUseCase,
    private val ticks: ReplayTicks,
) : ViewModel() {

    private val gameId = GameId(checkNotNull(savedStateHandle.get<Long>(GAME_ID_ARG)) { "The route has a game id" })
    private val round = MutableStateFlow(savedStateHandle.get<Int>(ROUND_ARG))
    private val selection = MutableStateFlow(RaceSelection())

    val uiState: StateFlow<ScoreRaceUiState> =
        combine(observeRace(gameId), round, selection) { race, round, selection ->
            if (race == null) {
                ScoreRaceUiState.Missing
            } else {
                // An undo can take away the last round's only move: show the whole game then.
                val shownRound = round?.takeIf { it in race.rounds }
                val steps = shownRound?.let(race::stepsOf) ?: race.allSteps
                ScoreRaceUiState.Ready(race, shownRound, selection.fitTo(race, steps))
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ScoreRaceUiState.Loading)

    /** Shows one round, or the whole game for null. */
    fun showRound(roundNumber: Int?) {
        round.value = roundNumber
    }

    fun select(newSelection: RaceSelection) {
        selection.value = newSelection
    }

    /** The replay screen opened: its clicks load now, so the first move already has one. */
    fun prepareTicks() = ticks.prepare()

    /** The replay showed a move of [points] while playing. */
    fun onReplayMove(points: Int) = ticks.play(points)

    companion object {
        const val GAME_ID_ARG = "gameId"

        /** The round the replay opens on; none means the whole game. */
        const val ROUND_ARG = "round"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
