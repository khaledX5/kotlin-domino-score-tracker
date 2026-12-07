package io.github.khaledx5.dominoscore.share

import androidx.compose.runtime.Immutable

/** One leaderboard line of the month image: [mark] is the medal or place, [details] the short record. */
@Immutable
data class MonthCardRow(val mark: String, val name: String, val wins: String, val details: String, val isFirst: Boolean)

/**
 * Everything printed on the month image, already in the app language, like [ResultCard]: the
 * screen builds it from string resources and the renderer only draws. [rows] are the leaderboard,
 * best first; the renderer shows the first [MonthCardRenderer.MAX_ROWS] and [moreLine] says the rest.
 */
@Immutable
data class MonthCard(
    val brand: String,
    val month: String,
    val subtitle: String,
    val kingLabel: String,
    val kingName: String,
    val koozLabel: String,
    val koozName: String,
    val rows: List<MonthCardRow>,
    val moreLine: String?,
    val footer: String,
    /** "Get it on Google Play" in the app language, printed beside the QR code. */
    val storeLine: String,
    val rtl: Boolean,
)
