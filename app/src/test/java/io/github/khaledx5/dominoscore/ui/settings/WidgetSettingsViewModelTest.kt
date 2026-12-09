package io.github.khaledx5.dominoscore.ui.settings

import io.github.khaledx5.dominoscore.testing.MainDispatcherRule
import io.github.khaledx5.dominoscore.widget.WidgetPinning
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class WidgetSettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeWidgetPinning(
        var supported: Boolean = true,
        var placed: Boolean = false,
        var launcherShowsDialog: Boolean = true,
    ) : WidgetPinning {
        var requests = 0

        override fun isSupported(): Boolean = supported

        override suspend fun isPlaced(): Boolean = placed

        override suspend fun requestPin(): Boolean {
            requests++
            return launcherShowsDialog
        }
    }

    @Test
    fun offersTheButtonWhenTheLauncherCanAddTheWidget() {
        val viewModel = WidgetSettingsViewModel(FakeWidgetPinning())

        viewModel.refresh()

        assertEquals(HomeWidgetStatus.CAN_ADD, viewModel.status.value)
    }

    @Test
    fun saysTheWidgetIsPlacedOnceItIsOnTheHomeScreen() {
        val pinning = FakeWidgetPinning()
        val viewModel = WidgetSettingsViewModel(pinning)
        viewModel.addToHomeScreen()

        pinning.placed = true
        viewModel.refresh()

        assertEquals(1, pinning.requests)
        assertEquals(HomeWidgetStatus.PLACED, viewModel.status.value)
    }

    @Test
    fun aPlacedWidgetCountsEvenWhenTheLauncherCannotPin() {
        val viewModel = WidgetSettingsViewModel(FakeWidgetPinning(supported = false, placed = true))

        viewModel.refresh()

        assertEquals(HomeWidgetStatus.PLACED, viewModel.status.value)
    }

    @Test
    fun explainsTheManualWayWhenTheLauncherCannotPin() {
        val viewModel = WidgetSettingsViewModel(FakeWidgetPinning(supported = false))

        viewModel.refresh()

        assertEquals(HomeWidgetStatus.ADD_BY_HAND, viewModel.status.value)
    }

    @Test
    fun explainsTheManualWayWhenTheLauncherRefusesTheRequest() {
        val viewModel = WidgetSettingsViewModel(FakeWidgetPinning(launcherShowsDialog = false))

        viewModel.addToHomeScreen()

        assertEquals(HomeWidgetStatus.ADD_BY_HAND, viewModel.status.value)
    }

    @Test
    fun aRemovedWidgetBringsTheButtonBack() {
        val pinning = FakeWidgetPinning(placed = true)
        val viewModel = WidgetSettingsViewModel(pinning)
        viewModel.refresh()

        pinning.placed = false
        viewModel.refresh()

        assertEquals(HomeWidgetStatus.CAN_ADD, viewModel.status.value)
    }
}
