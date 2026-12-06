package io.github.khaledx5.dominoscore.ui.game

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.ui.components.AnimatedScore
import io.github.khaledx5.dominoscore.ui.components.BucketDrop
import io.github.khaledx5.dominoscore.ui.components.CrownEntrance
import io.github.khaledx5.dominoscore.ui.components.KingBadge
import io.github.khaledx5.dominoscore.ui.components.KoozBadge
import io.github.khaledx5.dominoscore.ui.components.PlayerMessageLine
import io.github.khaledx5.dominoscore.ui.components.StandingUi
import io.github.khaledx5.dominoscore.ui.components.rememberSettled
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import io.github.khaledx5.dominoscore.ui.theme.DominoThemeExtras
import io.github.khaledx5.dominoscore.ui.theme.Spacing

/**
 * A player's card on the game screen, kept short so four players fit on one phone screen without
 * scrolling: avatar, name, score and the score buttons on one line; the title and the latest
 * message on the line under the name. A KING or KOOZ title won while the card is on screen arrives
 * with its own animation.
 */
@Composable
fun PlayerCard(
    player: StandingUi,
    modifier: Modifier = Modifier,
    onRename: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val gameColors = DominoThemeExtras.gameColors
    val settled = rememberSettled()
    val border by animateColorAsState(
        targetValue = if (player.isKing) gameColors.king else Color.Transparent,
        label = "kingCardBorder",
    )
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(2.dp, border),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                val renameLabel = stringResource(R.string.rename_action)
                Row(
                    modifier = Modifier
                        .widthIn(max = NAME_MAX_WIDTH)
                        .then(
                            if (onRename == null) {
                                Modifier
                            } else {
                                Modifier.clickable(onClickLabel = renameLabel, onClick = onRename)
                            },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    PlayerAvatar(
                        name = player.name,
                        color = gameColors.players[player.colorIndex % gameColors.players.size],
                    )
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                // The score sits in the middle of the space between the name and the buttons.
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    ScoreBadge(player)
                }
                actions()
            }
            Row(
                modifier = Modifier.padding(start = AVATAR_SIZE + Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                if (!player.isKing && !player.isKooz) RankChip(rank = player.rank)
                if (player.isKing) CrownEntrance(animate = settled) { KingBadge() }
                if (player.isKooz) BucketDrop(animate = settled) { KoozBadge() }
                PlayerMessageLine(player.message, modifier = Modifier.weight(1f, fill = false))
            }
        }
    }
}

/** The score on a soft pill, tinted gold for KING, coral for KOOZ and neutral for everyone else. */
@Composable
private fun ScoreBadge(player: StandingUi, modifier: Modifier = Modifier) {
    val gameColors = DominoThemeExtras.gameColors
    val container by animateColorAsState(
        targetValue = when {
            player.isKing -> gameColors.kingContainer
            player.isKooz -> gameColors.koozContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        label = "scoreBadge",
    )
    // A background, not a Surface: the floating +N / -N label must not be clipped by the pill.
    Box(
        modifier = modifier
            .widthIn(min = SCORE_BADGE_MIN_WIDTH)
            .background(container, MaterialTheme.shapes.extraLarge)
            .padding(horizontal = Spacing.m, vertical = Spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedScore(score = player.score, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun PlayerAvatar(name: String, color: Color, modifier: Modifier = Modifier) {
    val textColor = if (color.luminance() > AVATAR_LIGHT_THRESHOLD) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.surface
    }
    Surface(
        modifier = modifier.size(AVATAR_SIZE),
        shape = MaterialTheme.shapes.medium,
        color = color,
        contentColor = textColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun RankChip(rank: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text = stringResource(R.string.rank_number, rank),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = Spacing.s, vertical = Spacing.xs / 2),
        )
    }
}

/**
 * The two score buttons at the end of each card. Colour and sign tell them apart, and each one
 * says "Add" or "Penalty" to screen readers.
 */
@Composable
fun ScoreButtons(onAdd: () -> Unit, onPenalty: () -> Unit, modifier: Modifier = Modifier) {
    val gameColors = DominoThemeExtras.gameColors
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        ScoreButton(
            label = stringResource(R.string.game_add),
            iconRes = R.drawable.ic_add,
            accent = gameColors.add,
            container = gameColors.addContainer,
            onClick = onAdd,
        )
        ScoreButton(
            label = stringResource(R.string.game_penalty),
            iconRes = R.drawable.ic_remove,
            accent = gameColors.penalty,
            container = gameColors.penaltyContainer,
            onClick = onPenalty,
        )
    }
}

@Composable
private fun ScoreButton(
    label: String,
    @DrawableRes iconRes: Int,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(SCORE_BUTTON_SIZE),
        shape = MaterialTheme.shapes.medium,
        color = container,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

private val AVATAR_SIZE = 40.dp
private val NAME_MAX_WIDTH = 120.dp
private val SCORE_BADGE_MIN_WIDTH = 64.dp
private val SCORE_BUTTON_SIZE = 48.dp
private const val AVATAR_LIGHT_THRESHOLD = 0.4f

@Preview
@Composable
private fun PlayerCardPreview() {
    DominoTheme {
        PlayerCard(
            StandingUi(
                playerId = 1,
                rank = 1,
                name = "Ahmed",
                score = 160,
                colorIndex = 0,
                qualified = true,
                isKing = true,
            ),
        )
    }
}
