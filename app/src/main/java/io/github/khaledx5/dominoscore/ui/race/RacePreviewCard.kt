package io.github.khaledx5.dominoscore.ui.race

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.domain.race.ScoreRace
import io.github.khaledx5.dominoscore.ui.theme.Spacing

/**
 * The race of the game in the current route, as a card for a screen about that game. Nothing
 * shows while it loads or when nobody scored, so a game without moves keeps its old look.
 */
@Composable
fun GameRaceCard(
    onOpen: () -> Unit,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScoreRaceViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ready = state as? ScoreRaceUiState.Ready ?: return
    if (!ready.hasMoves) return
    RacePreviewCard(race = ready.race, onOpen = onOpen, onReplay = onReplay, modifier = modifier)
}

/**
 * The whole race small: how many moves and lead changes, the chart drawing itself in, and the
 * two ways in, the full race to touch or the replay to watch.
 */
@Composable
fun RacePreviewCard(race: ScoreRace, onOpen: () -> Unit, onReplay: () -> Unit, modifier: Modifier = Modifier) {
    RaceCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(stringResource(R.string.race_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(
                        R.string.race_preview_line,
                        pluralStringResource(R.plurals.race_moves_count, race.lastStep, race.lastStep),
                        pluralStringResource(
                            R.plurals.race_lead_changes_count,
                            race.leadChanges.size,
                            race.leadChanges.size,
                        ),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ScoreRaceChart(
                race = race,
                steps = race.allSteps,
                description = stringResource(R.string.race_chart_description, standingsText(race, race.lastStep)),
                reveal = rememberDrawIn(race.lastStep),
                compact = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(PREVIEW_HEIGHT),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                OutlinedButton(onClick = onOpen, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.race_open_full))
                }
                FilledTonalButton(onClick = onReplay, modifier = Modifier.weight(1f)) {
                    Icon(painterResource(R.drawable.ic_play), contentDescription = null)
                    Text(stringResource(R.string.race_replay), modifier = Modifier.padding(start = Spacing.xs))
                }
            }
        }
    }
}

private val PREVIEW_HEIGHT = 160.dp
