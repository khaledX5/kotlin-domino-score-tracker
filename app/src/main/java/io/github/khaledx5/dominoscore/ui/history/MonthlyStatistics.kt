package io.github.khaledx5.dominoscore.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.domain.history.MonthlyRanking
import io.github.khaledx5.dominoscore.ui.theme.DominoThemeExtras
import io.github.khaledx5.dominoscore.ui.theme.Spacing
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/** One month of one size: who ruled it, who carried the bucket, and its own leaderboard. */
@Immutable
data class MonthlyUi(
    val month: YearMonth,
    /** The months with games just before and after this one, or null at either end. */
    val olderMonth: YearMonth?,
    val newerMonth: YearMonth?,
    val kingName: String?,
    val koozName: String?,
    val statistics: StatisticsUi,
)

/** [months] are every month with games of this size, newest first. */
internal fun MonthlyRanking.toUi(months: List<YearMonth>): MonthlyUi {
    val index = months.indexOf(month)
    return MonthlyUi(
        month = month,
        olderMonth = months.getOrNull(index + 1),
        newerMonth = if (index > 0) months[index - 1] else null,
        kingName = king?.profile?.name?.value,
        koozName = kooz?.profile?.name?.value,
        statistics = history.toStatisticsUi(),
    )
}

@Composable
internal fun StatsPeriodSelector(
    selected: StatsPeriod,
    onSelect: (StatsPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        StatsPeriod.entries.forEachIndexed { index, period ->
            SegmentedButton(
                selected = period == selected,
                onClick = { onSelect(period) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = StatsPeriod.entries.size),
                // Same look as the player count above it: teal when picked, no check mark.
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                    inactiveContainerColor = MaterialTheme.colorScheme.surface,
                ),
                icon = {},
            ) {
                Text(
                    stringResource(
                        when (period) {
                            StatsPeriod.ALL_TIME -> R.string.stats_period_all_time
                            StatsPeriod.MONTHLY -> R.string.stats_period_monthly
                        },
                    ),
                )
            }
        }
    }
}

/** "‹ December 2026 ›": the arrows step only to months that have games, and hide at the ends. */
@Composable
internal fun MonthSwitcher(monthly: MonthlyUi, onSelectMonth: (YearMonth) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        MonthArrow(
            month = monthly.olderMonth,
            icon = R.drawable.ic_chevron_start,
            description = R.string.stats_month_older,
            onSelectMonth = onSelectMonth,
        )
        Text(
            text = rememberMonthLabel(monthly.month),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        MonthArrow(
            month = monthly.newerMonth,
            icon = R.drawable.ic_chevron_end,
            description = R.string.stats_month_newer,
            onSelectMonth = onSelectMonth,
        )
    }
}

@Composable
private fun MonthArrow(month: YearMonth?, icon: Int, description: Int, onSelectMonth: (YearMonth) -> Unit) {
    IconButton(onClick = { month?.let(onSelectMonth) }, enabled = month != null) {
        if (month != null) Icon(painter = painterResource(icon), contentDescription = stringResource(description))
    }
}

/** 👑 King of the month and 🪣 KOOZ of the month, side by side on a gold wash. */
@Composable
internal fun MonthTitles(monthly: MonthlyUi, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = DominoThemeExtras.gameColors.kingContainer),
    ) {
        Row(modifier = Modifier.padding(Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            MonthTitle(
                label = stringResource(R.string.stats_month_king),
                name = monthly.kingName,
                modifier = Modifier.weight(1f),
            )
            MonthTitle(
                label = stringResource(R.string.stats_month_kooz),
                name = monthly.koozName,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MonthTitle(label: String, name: String?, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = name ?: stringResource(R.string.stats_month_nobody),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/** The month name in the app language, like "December 2026" or "ديسمبر 2026". */
@Composable
private fun rememberMonthLabel(month: YearMonth): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(month, locale) { month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)) }
}
