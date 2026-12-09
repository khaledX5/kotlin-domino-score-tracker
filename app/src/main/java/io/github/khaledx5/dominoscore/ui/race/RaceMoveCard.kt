package io.github.khaledx5.dominoscore.ui.race

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.domain.model.Player
import io.github.khaledx5.dominoscore.domain.model.PlayerId
import io.github.khaledx5.dominoscore.domain.race.MoveDetail
import io.github.khaledx5.dominoscore.domain.race.ScoreRace
import io.github.khaledx5.dominoscore.domain.race.detail
import io.github.khaledx5.dominoscore.ui.theme.DominoThemeExtras
import io.github.khaledx5.dominoscore.ui.theme.Spacing
import io.github.khaledx5.dominoscore.ui.theme.forNumbers
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * What the cursor is on, in words: one move of the followed player, the whole table after a move
 * when nobody is followed, or a hint before anything is touched. TalkBack reads every change.
 */
@Composable
fun RaceMoveCard(race: ScoreRace, selection: RaceSelection, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
            .padding(Spacing.m)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        val step = selection.step
        when {
            step == null || step !in 1..race.lastStep -> Text(
                text = stringResource(R.string.race_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            selection.selected == race.move(step).playerId -> MoveDetailContent(race, race.detail(step))

            else -> TableAtStep(race, step)
        }
    }
}

@Composable
private fun MoveDetailContent(race: ScoreRace, detail: MoveDetail) {
    val colors = DominoThemeExtras.gameColors
    val player = race.player(detail.move.playerId)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        MoveHeader(race, detail.move.step)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            PlayerDot(race, player.id)
            Text(player.name.value, style = MaterialTheme.typography.titleSmall)
            val points = detail.move.points
            Text(
                text = if (points >= 0) {
                    stringResource(R.string.score_delta_add, points)
                } else {
                    stringResource(R.string.score_delta_penalty, -points)
                },
                style = MaterialTheme.typography.titleSmall.forNumbers(),
                fontWeight = FontWeight.Bold,
                color = if (points >= 0) colors.add else colors.penalty,
            )
            Text(
                text = stringResource(R.string.race_score_change, detail.scoreBefore, detail.scoreAfter),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Text(rankLine(race, detail), style = MaterialTheme.typography.bodySmall)
        Text(
            text = if (detail.reachedTarget || detail.pointsToTarget == 0) {
                stringResource(R.string.race_reached_target)
            } else {
                pluralStringResource(
                    R.plurals.race_to_target,
                    detail.pointsToTarget,
                    detail.pointsToTarget,
                    detail.target,
                )
            },
            style = MaterialTheme.typography.bodySmall,
            color = colors.king,
        )
    }
}

@Composable
private fun rankLine(race: ScoreRace, detail: MoveDetail): String {
    val tookLeadFrom = detail.tookLeadFrom
    return when {
        tookLeadFrom != null -> stringResource(R.string.race_took_lead, race.player(tookLeadFrom).name.value)

        detail.rankAfter < detail.rankBefore ->
            stringResource(R.string.race_rank_up, detail.rankBefore, detail.rankAfter)

        detail.rankAfter > detail.rankBefore ->
            stringResource(R.string.race_rank_down, detail.rankBefore, detail.rankAfter)

        else -> stringResource(R.string.race_rank_same, detail.rankAfter)
    }
}

/** Everyone's score right after [step], highest first, for the cursor with nobody followed. */
@Composable
private fun TableAtStep(race: ScoreRace, step: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        MoveHeader(race, step)
        race.players.sortedByDescending { race.scoreOf(it.id, step) }.forEach { player ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                PlayerDot(race, player.id)
                Text(player.name.value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(
                    text = race.scoreOf(player.id, step).toString(),
                    style = MaterialTheme.typography.bodyMedium.forNumbers(),
                    fontWeight = if (race.move(step).playerId == player.id) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun MoveHeader(race: ScoreRace, step: Int) {
    val move = race.move(step)
    Text(
        text = stringResource(R.string.race_move_header, step, move.roundNumber, rememberTime(move.createdAt)),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun PlayerDot(race: ScoreRace, playerId: PlayerId, alpha: Float = 1f) {
    Box(
        Modifier
            .size(10.dp)
            .background(raceColor(race, playerId).copy(alpha = alpha), CircleShape),
    )
}

@Composable
internal fun raceColor(race: ScoreRace, playerId: PlayerId): Color {
    val colors = DominoThemeExtras.gameColors.players
    return colors[race.player(playerId).colorIndex % colors.size]
}

internal fun ScoreRace.player(playerId: PlayerId): Player = players.first { it.id == playerId }

/** The time of a move in the phone's time zone and the app language, like 9:41 PM. */
@Composable
private fun rememberTime(instant: Instant): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(instant, locale) {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
            .withLocale(locale)
            .withZone(ZoneId.systemDefault())
            .format(instant)
    }
}
