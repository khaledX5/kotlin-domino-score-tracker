package io.github.khaledx5.dominoscore.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.domain.history.Achievement
import io.github.khaledx5.dominoscore.ui.theme.DominoThemeExtras
import io.github.khaledx5.dominoscore.ui.theme.Spacing

/** The emoji, name and condition of every achievement, in one place for the card and the winner screen. */
@Composable
fun achievementEmoji(achievement: Achievement): String = stringResource(
    when (achievement) {
        Achievement.FIRST_WIN -> R.string.achievement_first_win_emoji
        Achievement.HAT_TRICK -> R.string.achievement_hat_trick_emoji
        Achievement.TABLE_KING -> R.string.achievement_table_king_emoji
        Achievement.OFFICIAL_KOOZ -> R.string.achievement_official_kooz_emoji
        Achievement.COMEBACK -> R.string.achievement_comeback_emoji
        Achievement.KNOCKOUT -> R.string.achievement_knockout_emoji
        Achievement.ROASTED -> R.string.achievement_roasted_emoji
        Achievement.CLEAN_WIN -> R.string.achievement_clean_win_emoji
        Achievement.CRUSHING_WIN -> R.string.achievement_crushing_win_emoji
        Achievement.VETERAN -> R.string.achievement_veteran_emoji
    },
)

@Composable
fun achievementName(achievement: Achievement): String = stringResource(
    when (achievement) {
        Achievement.FIRST_WIN -> R.string.achievement_first_win
        Achievement.HAT_TRICK -> R.string.achievement_hat_trick
        Achievement.TABLE_KING -> R.string.achievement_table_king
        Achievement.OFFICIAL_KOOZ -> R.string.achievement_official_kooz
        Achievement.COMEBACK -> R.string.achievement_comeback
        Achievement.KNOCKOUT -> R.string.achievement_knockout
        Achievement.ROASTED -> R.string.achievement_roasted
        Achievement.CLEAN_WIN -> R.string.achievement_clean_win
        Achievement.CRUSHING_WIN -> R.string.achievement_crushing_win
        Achievement.VETERAN -> R.string.achievement_veteran
    },
)

/** The numbers come from the domain, so the text can never say a different threshold than the rule. */
@Composable
fun achievementCondition(achievement: Achievement): String = when (achievement) {
    Achievement.FIRST_WIN -> stringResource(R.string.achievement_first_win_how)

    Achievement.HAT_TRICK -> pluralStringResource(
        R.plurals.achievement_hat_trick_how,
        Achievement.HAT_TRICK_WINS,
        Achievement.HAT_TRICK_WINS,
    )

    Achievement.TABLE_KING -> pluralStringResource(
        R.plurals.achievement_table_king_how,
        Achievement.TABLE_KING_FINISHES,
        Achievement.TABLE_KING_FINISHES,
    )

    Achievement.OFFICIAL_KOOZ -> pluralStringResource(
        R.plurals.achievement_official_kooz_how,
        Achievement.OFFICIAL_KOOZ_FINISHES,
        Achievement.OFFICIAL_KOOZ_FINISHES,
    )

    Achievement.COMEBACK -> stringResource(R.string.achievement_comeback_how)

    Achievement.KNOCKOUT -> stringResource(R.string.achievement_knockout_how, Achievement.KNOCKOUT_ADD)

    Achievement.ROASTED -> stringResource(R.string.achievement_roasted_how, Achievement.ROASTED_PENALTY)

    Achievement.CLEAN_WIN -> stringResource(R.string.achievement_clean_win_how)

    Achievement.CRUSHING_WIN -> stringResource(R.string.achievement_crushing_win_how)

    Achievement.VETERAN -> pluralStringResource(
        R.plurals.achievement_veteran_how,
        Achievement.VETERAN_GAMES,
        Achievement.VETERAN_GAMES,
    )
}

/** One achievement: bright on a gold wash once earned, faded with its condition while it is still to come. */
@Composable
fun AchievementRow(achievement: Achievement, earned: Boolean, modifier: Modifier = Modifier) {
    val gameColors = DominoThemeExtras.gameColors
    val state = stringResource(if (earned) R.string.achievement_earned else R.string.achievement_locked)
    val name = achievementName(achievement)
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = "$name, $state" },
        shape = MaterialTheme.shapes.medium,
        color = if (earned) gameColors.kingContainer else Color.Transparent,
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = Spacing.m, vertical = Spacing.s)
                .alpha(if (earned) 1f else LOCKED_ALPHA),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(text = achievementEmoji(achievement), style = MaterialTheme.typography.titleLarge)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = name, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = achievementCondition(achievement),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private const val LOCKED_ALPHA = 0.45f
