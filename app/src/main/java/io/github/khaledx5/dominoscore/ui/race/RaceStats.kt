package io.github.khaledx5.dominoscore.ui.race

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.domain.model.PlayerId
import io.github.khaledx5.dominoscore.domain.race.RaceSummary
import io.github.khaledx5.dominoscore.domain.race.ScoreRace
import io.github.khaledx5.dominoscore.ui.theme.DominoThemeExtras
import io.github.khaledx5.dominoscore.ui.theme.Spacing
import io.github.khaledx5.dominoscore.ui.theme.forNumbers

/** "All", then one chip per round; the chart under it changes as soon as one is picked. */
@Composable
fun RoundFilter(rounds: List<Int>, selected: Int?, onSelect: (Int?) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.race_all)) },
        )
        rounds.forEach { round ->
            FilterChip(
                selected = selected == round,
                onClick = { onSelect(round) },
                label = { Text(stringResource(R.string.race_round_short, round)) },
            )
        }
    }
}

/** The numbers under the chart, for the whole game or the round picked above it. */
@Composable
fun RaceStats(race: ScoreRace, summary: RaceSummary, isRound: Boolean, modifier: Modifier = Modifier) {
    val colors = DominoThemeExtras.gameColors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(stringResource(R.string.race_stats_title), style = MaterialTheme.typography.titleMedium)
        if (isRound) {
            summary.topScorer?.let { id ->
                val gain = summary.gains.getValue(id)
                StatRow(stringResource(R.string.race_stat_top_scorer), signed(gain), race, id, colors.add)
            }
        }
        StatRow(
            label = stringResource(R.string.race_stat_lead_changes),
            value = summary.leadChanges.toString(),
        )
        summary.biggestAdd?.let {
            StatRow(stringResource(R.string.race_stat_biggest_add), signed(it.points), race, it.playerId, colors.add)
        }
        summary.biggestPenalty?.let {
            StatRow(
                stringResource(R.string.race_stat_biggest_penalty),
                signed(it.points),
                race,
                it.playerId,
                colors.penalty,
            )
        }
        summary.longestLead?.let {
            StatRow(
                label = stringResource(R.string.race_stat_longest_lead),
                race = race,
                playerId = it.playerId,
                value = pluralStringResource(R.plurals.race_moves_count, it.moves, it.moves),
                isNumber = false,
            )
        }
    }
}

@Composable
private fun StatRow(
    label: String,
    value: String,
    race: ScoreRace? = null,
    playerId: PlayerId? = null,
    valueColor: Color = Color.Unspecified,
    isNumber: Boolean = true,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (race != null && playerId != null) {
            PlayerDot(race, playerId)
            Text(race.player(playerId).name.value, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            text = value,
            // A bare score reads left to right; words like "6 moves" follow the app language.
            style = MaterialTheme.typography.bodyMedium.let { if (isNumber) it.forNumbers() else it },
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
    }
}

private fun signed(points: Int): String = if (points > 0) "+$points" else points.toString()
