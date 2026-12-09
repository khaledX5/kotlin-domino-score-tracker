package io.github.khaledx5.dominoscore.ui.race

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.domain.model.PlayerId
import io.github.khaledx5.dominoscore.domain.race.ScoreRace
import io.github.khaledx5.dominoscore.ui.theme.Spacing
import io.github.khaledx5.dominoscore.ui.theme.forNumbers

/**
 * The race you can touch: names to follow a player, the chart (tap a line, slide a finger to
 * go through the moves with a tick on each), ◀ ▶ for one move at a time, and the card that says
 * what the cursor is on. The selection lives with the caller so a replay can drive it too.
 */
@Composable
fun ScoreRacePanel(
    race: ScoreRace,
    steps: IntRange,
    selection: RaceSelection,
    onSelectionChange: (RaceSelection) -> Unit,
    modifier: Modifier = Modifier,
    upTo: Int = steps.last,
    reveal: Float = 1f,
    chartHeight: Dp = 220.dp,
) {
    val appDirection = LocalLayoutDirection.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        RaceLegend(race, upTo, selection) { onSelectionChange(selection.follow(it, race, steps)) }
        TouchableChart(race, steps, selection, onSelectionChange, upTo, reveal, chartHeight)
        // The arrows follow the chart, which runs left to right in every language.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val previous = stringResource(R.string.race_previous_move)
                val next = stringResource(R.string.race_next_move)
                TextButton(
                    onClick = { onSelectionChange(selection.moveBy(-1, race, steps)) },
                    enabled = race.stops(selection.selected, steps).isNotEmpty(),
                    modifier = Modifier.semantics { contentDescription = previous },
                ) { Text("◀") }
                CompositionLocalProvider(LocalLayoutDirection provides appDirection) {
                    RaceMoveCard(race, selection, Modifier.weight(1f))
                }
                TextButton(
                    onClick = { onSelectionChange(selection.moveBy(1, race, steps)) },
                    enabled = race.stops(selection.selected, steps).isNotEmpty(),
                    modifier = Modifier.semantics { contentDescription = next },
                ) { Text("▶") }
            }
        }
    }
}

@Composable
private fun TouchableChart(
    race: ScoreRace,
    steps: IntRange,
    selection: RaceSelection,
    onSelectionChange: (RaceSelection) -> Unit,
    upTo: Int,
    reveal: Float,
    chartHeight: Dp,
) {
    val haptics = LocalHapticFeedback.current
    val currentSelection by rememberUpdatedState(selection)
    val currentOnChange by rememberUpdatedState(onSelectionChange)
    val description = stringResource(
        R.string.race_chart_description,
        race.players.sortedByDescending { race.scoreOf(it.id, upTo) }
            .joinToString { "${it.name.value} ${race.scoreOf(it.id, upTo)}" },
    )
    ScoreRaceChart(
        race = race,
        steps = steps,
        description = description,
        focus = selection.focus,
        upTo = upTo,
        reveal = reveal,
        modifier = Modifier
            .fillMaxWidth()
            .height(chartHeight)
            .pointerInput(race, steps) {
                detectTapGestures { offset ->
                    val geometry =
                        RaceChartGeometry(race, steps, size.width.toFloat(), size.height.toFloat(), chartInsets(false))
                    val selected = currentSelection
                    val player = geometry.playerAt(offset.x, offset.y, TOUCH_TOLERANCE.toPx())
                    currentOnChange(
                        if (player != null) {
                            selected.follow(player, race, steps)
                        } else {
                            selected.copy(step = geometry.nearestStep(offset.x, race.stops(selected.selected, steps)))
                        },
                    )
                }
            }
            .pointerInput(race, steps) {
                fun snap(x: Float) {
                    val geometry =
                        RaceChartGeometry(race, steps, size.width.toFloat(), size.height.toFloat(), chartInsets(false))
                    val selected = currentSelection
                    val step = geometry.nearestStep(x, race.stops(selected.selected, steps)) ?: return
                    if (step == selected.step) return
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                    currentOnChange(selected.copy(step = step))
                }
                detectHorizontalDragGestures(onDragStart = { snap(it.x) }) { change, _ ->
                    change.consume()
                    snap(change.position.x)
                }
            },
    )
}

/** One chip per player with their score at [upTo]; tapping follows them, tapping again lets go. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RaceLegend(race: ScoreRace, upTo: Int, selection: RaceSelection, onFollow: (PlayerId) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        race.players.forEach { player ->
            val followed = selection.selected == player.id
            val faded = selection.selected != null && !followed
            val label = stringResource(
                if (followed) R.string.race_stop_following else R.string.race_follow,
                player.name.value,
            )
            FilterChip(
                selected = followed,
                onClick = { onFollow(player.id) },
                leadingIcon = { PlayerDot(race, player.id, alpha = if (faded) FADED else 1f) },
                label = {
                    val color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (faded) FADED else 1f)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        Text(player.name.value, style = MaterialTheme.typography.labelLarge, color = color)
                        Text(
                            text = race.scoreOf(player.id, upTo).toString(),
                            style = MaterialTheme.typography.labelLarge.forNumbers(),
                            color = color,
                        )
                    }
                },
                modifier = Modifier.semantics { contentDescription = label },
            )
        }
    }
}

private val TOUCH_TOLERANCE = 24.dp
private const val FADED = 0.45f
