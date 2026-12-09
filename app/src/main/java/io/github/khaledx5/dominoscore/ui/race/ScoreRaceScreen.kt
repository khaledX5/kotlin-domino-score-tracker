package io.github.khaledx5.dominoscore.ui.race

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.ui.history.Loading
import io.github.khaledx5.dominoscore.ui.history.ScreenScaffold
import io.github.khaledx5.dominoscore.ui.theme.Spacing
import io.github.khaledx5.dominoscore.ui.theme.rememberReducedMotion

/** The score race of one game, live while it is played and the same afterwards. */
@Composable
fun ScoreRaceScreen(
    onBack: () -> Unit,
    onReplay: (round: Int?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScoreRaceViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)
    ScreenScaffold(title = stringResource(R.string.race_title), onBack = onBack, modifier = modifier) { padding ->
        when (val current = state) {
            ScoreRaceUiState.Loading -> Loading(padding)

            ScoreRaceUiState.Missing -> LaunchedEffect(Unit) { currentOnBack() }

            is ScoreRaceUiState.Ready -> ScoreRaceContent(
                state = current,
                onShowRound = viewModel::showRound,
                onSelect = viewModel::select,
                onReplay = { onReplay(current.round) },
                contentPadding = padding,
            )
        }
    }
}

@Composable
fun ScoreRaceContent(
    state: ScoreRaceUiState.Ready,
    onShowRound: (Int?) -> Unit,
    onSelect: (RaceSelection) -> Unit,
    modifier: Modifier = Modifier,
    onReplay: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(),
) {
    if (!state.hasMoves) {
        Box(modifier.fillMaxSize().padding(contentPadding).padding(Spacing.xl), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.race_empty),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
        return
    }
    val reveal = rememberDrawIn(key = state.round)
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.l,
            end = Spacing.l,
            top = contentPadding.calculateTopPadding() + Spacing.xs,
            bottom = contentPadding.calculateBottomPadding() + Spacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        if (state.race.rounds.size > 1) {
            item(key = "rounds") { RoundFilter(state.race.rounds, state.round, onShowRound) }
        }
        item(key = "replay") {
            FilledTonalButton(onClick = onReplay, modifier = Modifier.fillMaxWidth()) {
                Icon(painterResource(R.drawable.ic_play), contentDescription = null)
                Text(stringResource(R.string.race_replay), modifier = Modifier.padding(start = Spacing.s))
            }
        }
        item(key = "chart") {
            RaceCard {
                ScoreRacePanel(
                    race = state.race,
                    steps = state.steps,
                    selection = state.selection,
                    onSelectionChange = onSelect,
                    reveal = reveal,
                )
            }
        }
        item(key = "stats") {
            RaceCard { RaceStats(state.race, state.summary, isRound = state.round != null) }
        }
    }
}

@Composable
internal fun RaceCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Box(Modifier.padding(Spacing.l)) { content() }
    }
}

/**
 * The lines draw themselves from the left when the chart opens or the round changes; with
 * animations off in the system settings the chart is simply there.
 */
@Composable
internal fun rememberDrawIn(key: Any?): Float {
    val reducedMotion = rememberReducedMotion()
    val progress = remember(key) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(progress) {
        progress.animateTo(1f, tween(DRAW_IN_MS, easing = FastOutSlowInEasing))
    }
    return progress.value
}

private const val DRAW_IN_MS = 900
