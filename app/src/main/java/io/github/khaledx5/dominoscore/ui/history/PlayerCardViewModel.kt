package io.github.khaledx5.dominoscore.ui.history

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.khaledx5.dominoscore.domain.history.Achievement
import io.github.khaledx5.dominoscore.domain.history.GetPlayerCardUseCase
import io.github.khaledx5.dominoscore.domain.history.Medal
import io.github.khaledx5.dominoscore.domain.history.PlayerCard
import io.github.khaledx5.dominoscore.domain.model.ProfileId
import java.math.BigDecimal
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the player card shows; [recentResults] are newest first, true for a win. */
@Immutable
data class PlayerCardUi(
    val name: String,
    val playerCount: Int,
    val position: Int,
    val medal: Medal?,
    val games: Int,
    val wins: Int,
    val winRatePercent: Int,
    val averageScore: BigDecimal,
    val bestScore: Int,
    val longestWinStreak: Int,
    val kingFinishes: Int,
    val koozFinishes: Int,
    val biggestPenalty: Int?,
    val biggestAdd: Int?,
    val recentResults: List<Boolean>,
    val achievements: Set<Achievement> = emptySet(),
)

internal fun PlayerCard.toUi() = PlayerCardUi(
    name = statistics.profile.name.value,
    playerCount = playerCount,
    position = position,
    medal = Medal.entries.getOrNull(position - 1),
    games = statistics.games,
    wins = statistics.wins,
    winRatePercent = statistics.winRatePercent,
    averageScore = statistics.averageScore,
    bestScore = bestScore,
    longestWinStreak = longestWinStreak,
    kingFinishes = statistics.kingFinishes,
    koozFinishes = statistics.koozFinishes,
    biggestPenalty = biggestPenalty,
    biggestAdd = biggestAdd,
    recentResults = recentResults,
    achievements = achievements,
)

sealed interface PlayerCardUiState {
    data object Loading : PlayerCardUiState

    /** The person has no finished game of this size any more: the screen closes. */
    data object Missing : PlayerCardUiState

    @Immutable
    data class Ready(val card: PlayerCardUi) : PlayerCardUiState
}

/** Reads the card by the ids in its route, so it comes back the same after a process death. */
@HiltViewModel
class PlayerCardViewModel @Inject constructor(savedStateHandle: SavedStateHandle, getCard: GetPlayerCardUseCase) :
    ViewModel() {

    private val profileId =
        ProfileId(checkNotNull(savedStateHandle.get<Long>(PROFILE_ID_ARG)) { "The route has a profile id" })
    private val playerCount =
        checkNotNull(savedStateHandle.get<Int>(PLAYER_COUNT_ARG)) { "The route has a player count" }

    private val _uiState = MutableStateFlow<PlayerCardUiState>(PlayerCardUiState.Loading)
    val uiState: StateFlow<PlayerCardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.value = getCard(profileId, playerCount)?.let { PlayerCardUiState.Ready(it.toUi()) }
                ?: PlayerCardUiState.Missing
        }
    }

    internal companion object {
        /** Property names in PlayerCardDestination: type-safe routes store each argument under its name. */
        const val PROFILE_ID_ARG = "profileId"
        const val PLAYER_COUNT_ARG = "playerCount"
    }
}
