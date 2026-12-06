package io.github.khaledx5.dominoscore.ui.credits

import io.github.khaledx5.dominoscore.credits.Contributor
import io.github.khaledx5.dominoscore.credits.CreditsSource
import io.github.khaledx5.dominoscore.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CreditsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun loadsTheContributorsInFileOrder() = runTest {
        val contributors = listOf(Contributor("Omar"), Contributor("Mona"))
        val viewModel = CreditsViewModel(CreditsSource { contributors })

        val state = viewModel.uiState.first { it is CreditsUiState.Ready }

        assertEquals(CreditsUiState.Ready(contributors), state)
    }
}
