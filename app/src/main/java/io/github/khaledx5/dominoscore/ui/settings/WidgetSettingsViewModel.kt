package io.github.khaledx5.dominoscore.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.khaledx5.dominoscore.widget.WidgetPinning
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the settings can offer for the home screen widget. */
enum class HomeWidgetStatus {
    /** The launcher can add it: show the "Add to home screen" button. */
    CAN_ADD,

    /** Already on the home screen: say so and how to remove it. */
    PLACED,

    /** The launcher cannot add it for us: explain how to add it by hand. */
    ADD_BY_HAND,
}

@HiltViewModel
class WidgetSettingsViewModel @Inject constructor(private val pinning: WidgetPinning) : ViewModel() {

    private val _status = MutableStateFlow(HomeWidgetStatus.CAN_ADD)
    val status: StateFlow<HomeWidgetStatus> = _status.asStateFlow()

    /** Called whenever the settings come back on screen, e.g. after the launcher's "Add" dialog. */
    fun refresh() {
        viewModelScope.launch {
            _status.value = when {
                pinning.isPlaced() -> HomeWidgetStatus.PLACED
                pinning.isSupported() -> HomeWidgetStatus.CAN_ADD
                else -> HomeWidgetStatus.ADD_BY_HAND
            }
        }
    }

    fun addToHomeScreen() {
        viewModelScope.launch {
            if (!pinning.requestPin()) _status.value = HomeWidgetStatus.ADD_BY_HAND
        }
    }
}
