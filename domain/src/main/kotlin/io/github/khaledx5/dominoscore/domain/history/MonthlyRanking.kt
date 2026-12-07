package io.github.khaledx5.dominoscore.domain.history

import java.time.YearMonth
import java.time.ZoneId

/**
 * One month of one table size, ranked on its own: [history] holds only the games finished in
 * [month]. [king] is first on that month's leaderboard; [kooz] finished as KOOZ most often.
 */
data class MonthlyRanking(
    val month: YearMonth,
    val history: PlayerCountHistory,
    val king: PlayerStatistics?,
    val kooz: PlayerStatistics?,
)

/** The months [history] has games in, newest first, in the local time of [zone]. */
fun PlayerCountHistory.months(zone: ZoneId): List<YearMonth> =
    games.map { YearMonth.from(it.completedAt.atZone(zone)) }.distinct().sortedDescending()

/**
 * Most KOOZ finishes first; then fewer wins, more games, and the name, so a tie always comes out the
 * same. The king is never also the KOOZ of the month, and nobody without a KOOZ finish can be it.
 */
private val koozOrder: Comparator<PlayerStatistics> =
    compareByDescending<PlayerStatistics> { it.koozFinishes }
        .thenBy { it.wins }
        .thenByDescending { it.games }
        .thenBy { it.profile.name.key }
        .thenBy { it.profile.id.value }

/** Ranks the games of [history] that were finished in [month], local time of [zone]. */
fun PlayerCountHistory.rankMonth(month: YearMonth, zone: ZoneId): MonthlyRanking {
    val inMonth = games.filter { YearMonth.from(it.completedAt.atZone(zone)) == month }
    val monthly = historyFor(playerCount, inMonth)
    val king = monthly.leaderboard.firstOrNull()?.statistics
    val kooz = monthly.leaderboard
        .map { it.statistics }
        .filter { it != king && it.koozFinishes > 0 }
        .sortedWith(koozOrder)
        .firstOrNull()
    return MonthlyRanking(month = month, history = monthly, king = king, kooz = kooz)
}
