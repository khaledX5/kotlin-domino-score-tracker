package io.github.khaledx5.dominoscore.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.domain.history.Achievement
import io.github.khaledx5.dominoscore.domain.history.Medal
import io.github.khaledx5.dominoscore.ui.components.AchievementRow
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import io.github.khaledx5.dominoscore.ui.theme.DominoThemeExtras
import io.github.khaledx5.dominoscore.ui.theme.Spacing
import io.github.khaledx5.dominoscore.ui.theme.forNumbers
import java.math.BigDecimal

@Composable
fun PlayerCardScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerCardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(state) {
        if (state == PlayerCardUiState.Missing) currentOnBack()
    }
    PlayerCardContent(state = state, onBack = onBack, modifier = modifier)
}

/** One person at one table size: the headline record, then the details two by two, then the last games. */
@Composable
fun PlayerCardContent(state: PlayerCardUiState, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val title = (state as? PlayerCardUiState.Ready)?.card?.name ?: stringResource(R.string.player_card_title)
    ScreenScaffold(title = title, onBack = onBack, modifier = modifier) { padding ->
        when (state) {
            PlayerCardUiState.Loading, PlayerCardUiState.Missing -> Loading(padding)

            is PlayerCardUiState.Ready -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = Spacing.screenHorizontal, vertical = Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                item(key = "headline") { Headline(state.card) }
                item(key = "facts") { Facts(state.card) }
                item(key = "recent") { RecentResults(state.card.recentResults, state.card.longestWinStreak) }
                item(key = "achievements") { Achievements(state.card.achievements) }
            }
        }
    }
}

@Composable
private fun Headline(card: PlayerCardUi) {
    SectionCard {
        Text(
            text = pluralStringResource(R.plurals.player_card_table, card.playerCount, card.playerCount),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Text(text = placeMark(card.medal, card.position), style = MaterialTheme.typography.headlineMedium)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.stats_wins, card.wins),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = pluralStringResource(R.plurals.stats_games, card.games, card.games) +
                        stringResource(R.string.history_facts_separator) +
                        stringResource(R.string.stats_win_rate, card.winRatePercent),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Facts(card: PlayerCardUi) {
    val facts = listOf(
        stringResource(R.string.player_card_average) to rememberOneDecimal(card.averageScore),
        stringResource(R.string.player_card_best) to card.bestScore.toString(),
        stringResource(R.string.player_card_add) to (card.biggestAdd?.let { "+$it" } ?: "—"),
        stringResource(R.string.player_card_penalty) to (card.biggestPenalty?.let { "−$it" } ?: "—"),
        stringResource(R.string.player_card_king) to card.kingFinishes.toString(),
        stringResource(R.string.player_card_kooz) to card.koozFinishes.toString(),
    )
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        facts.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                pair.forEach { (label, value) ->
                    FactTile(label = label, value = value, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FactTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.forNumbers(),
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The last games as small chips, newest first (a win in teal, a loss in coral), and the longest win streak. */
@Composable
private fun RecentResults(results: List<Boolean>, longestWinStreak: Int) {
    val gameColors = DominoThemeExtras.gameColors
    SectionCard {
        Text(text = stringResource(R.string.player_card_recent), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.player_card_streak, longestWinStreak),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            results.forEach { won ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (won) gameColors.addContainer else gameColors.penaltyContainer,
                ) {
                    Text(
                        text = stringResource(if (won) R.string.player_card_win else R.string.player_card_loss),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.xs),
                    )
                }
            }
        }
    }
}

/** Every achievement, the earned ones first, with how many of all were earned at this table size. */
@Composable
private fun Achievements(earned: Set<Achievement>) {
    SectionCard {
        Text(
            text = stringResource(R.string.player_card_achievements, earned.size, Achievement.entries.size),
            style = MaterialTheme.typography.titleMedium,
        )
        Achievement.entries.sortedByDescending { it in earned }.forEach { achievement ->
            AchievementRow(achievement = achievement, earned = achievement in earned)
        }
    }
}

@Composable
private fun placeMark(medal: Medal?, position: Int): String = when (medal) {
    Medal.GOLD -> stringResource(R.string.stats_medal_gold)
    Medal.SILVER -> stringResource(R.string.stats_medal_silver)
    Medal.BRONZE -> stringResource(R.string.stats_medal_bronze)
    null -> stringResource(R.string.rank_number, position)
}

@Preview
@Composable
private fun PlayerCardPreview() {
    DominoTheme {
        PlayerCardContent(
            state = PlayerCardUiState.Ready(
                PlayerCardUi(
                    name = "Sara",
                    playerCount = 3,
                    position = 1,
                    medal = Medal.GOLD,
                    games = 12,
                    wins = 7,
                    winRatePercent = 58,
                    averageScore = BigDecimal("84.5"),
                    bestScore = 131,
                    longestWinStreak = 4,
                    kingFinishes = 8,
                    koozFinishes = 2,
                    biggestPenalty = 25,
                    biggestAdd = 40,
                    recentResults = listOf(true, true, false, true, false),
                    achievements = setOf(Achievement.FIRST_WIN, Achievement.KNOCKOUT),
                ),
            ),
            onBack = {},
        )
    }
}
