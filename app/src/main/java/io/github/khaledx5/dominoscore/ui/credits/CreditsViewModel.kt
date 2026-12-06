package io.github.khaledx5.dominoscore.ui.credits

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.khaledx5.dominoscore.credits.Contributor
import io.github.khaledx5.dominoscore.credits.CreditsSource
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

sealed interface CreditsUiState {
    data object Loading : CreditsUiState

    /** Contributors in the order of the file; an empty list still shows the intro and closing line. */
    @Immutable
    data class Ready(val contributors: List<Contributor>) : CreditsUiState
}

@HiltViewModel
class CreditsViewModel @Inject constructor(source: CreditsSource) : ViewModel() {

    val uiState: StateFlow<CreditsUiState> = flow { emit(CreditsUiState.Ready(source.load())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CreditsUiState.Loading)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
