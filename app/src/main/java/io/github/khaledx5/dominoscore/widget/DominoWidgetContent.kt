package io.github.khaledx5.dominoscore.widget

import android.text.BidiFormatter
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.navigation.LaunchTarget
import io.github.khaledx5.dominoscore.ui.theme.MidnightTeal
import io.github.khaledx5.dominoscore.ui.theme.MidnightTealDarkGameColors

/**
 * Midnight Teal on navy in both phone themes: the widget looks like the app's dark cards. Players
 * keep the dark theme's colors, where slate turns off-white so no dot vanishes on navy.
 */
private object WidgetColors {
    val background = ColorProvider(MidnightTeal.MidnightNavy)
    val pill = ColorProvider(MidnightTeal.DeepSlate)
    val text = ColorProvider(MidnightTeal.OffWhite)
    val muted = ColorProvider(MidnightTeal.MutedGray)
    val teal = ColorProvider(MidnightTeal.ElectricTeal)
    val mint = ColorProvider(MidnightTeal.SoftMint)
    val king = ColorProvider(MidnightTeal.WarmGold)
    val kooz = ColorProvider(MidnightTeal.Coral)

    fun player(colorIndex: Int): ColorProvider =
        ColorProvider(MidnightTealDarkGameColors.players.getOrElse(colorIndex) { MidnightTeal.MutedGray })
}

@Composable
internal fun DominoWidgetContent(state: WidgetState) {
    val context = LocalContext.current
    // A tap opens the game in progress; otherwise the app as it was. "New game" has its own button.
    val tapTarget = if (state is WidgetState.InProgress) LaunchTarget.GAME else null
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionStartActivity(LaunchTarget.intent(context, tapTarget)))
            .background(WidgetColors.background)
            .cornerRadius(20.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        when (state) {
            WidgetState.Idle -> IdleContent()
            is WidgetState.InProgress -> InProgressContent(state)
            is WidgetState.LastResult -> LastResultContent(state)
        }
    }
}

@Composable
private fun InProgressContent(state: WidgetState.InProgress) {
    Column(modifier = GlanceModifier.fillMaxWidth()) {
        InProgressHeader(target = state.target)
        state.rows.forEach { row -> PlayerRow(row) }
        state.lastMove?.let { move -> LastMoveLine(move) }
    }
}

@Composable
private fun InProgressHeader(target: Int) {
    val context = LocalContext.current
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = context.getString(R.string.widget_in_progress),
            style = TextStyle(color = WidgetColors.teal, fontSize = 13.sp, fontWeight = FontWeight.Medium),
            modifier = GlanceModifier.defaultWeight(),
        )
        Text(
            text = context.getString(R.string.widget_target, target),
            style = TextStyle(color = WidgetColors.muted, fontSize = 11.sp),
        )
    }
}

/** "Last move: Omar +6". The sign stays beside its number in Arabic too. */
@Composable
private fun LastMoveLine(move: WidgetMove) {
    val context = LocalContext.current
    val points = BidiFormatter.getInstance().unicodeWrap(if (move.points > 0) "+${move.points}" else "${move.points}")
    Text(
        text = context.getString(R.string.widget_last_move, move.name, points),
        style = TextStyle(color = WidgetColors.mint, fontSize = 11.sp),
        modifier = GlanceModifier.padding(top = 4.dp),
        maxLines = 1,
    )
}

@Composable
private fun LastResultContent(state: WidgetState.LastResult) {
    val context = LocalContext.current
    val date = DateUtils.formatDateTime(
        context,
        state.completedAt.toEpochMilli(),
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH,
    )
    Column(modifier = GlanceModifier.fillMaxWidth()) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = context.getString(R.string.widget_last_result),
                style = TextStyle(color = WidgetColors.king, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                modifier = GlanceModifier.defaultWeight(),
            )
            Text(text = date, style = TextStyle(color = WidgetColors.muted, fontSize = 11.sp))
        }
        state.rows.forEach { row -> PlayerRow(row) }
        NewGameButton()
    }
}

@Composable
private fun NewGameButton() {
    val context = LocalContext.current
    Button(
        text = context.getString(R.string.home_new_game),
        onClick = actionStartActivity(LaunchTarget.intent(context, LaunchTarget.NEW_GAME)),
        colors = ButtonDefaults.buttonColors(
            backgroundColor = WidgetColors.teal,
            contentColor = WidgetColors.background,
        ),
        modifier = GlanceModifier.fillMaxWidth().padding(top = 8.dp),
    )
}

@Composable
private fun PlayerRow(row: WidgetRow) {
    val context = LocalContext.current
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = GlanceModifier.size(8.dp).cornerRadius(4.dp).background(WidgetColors.player(row.colorIndex))) {}
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(
            text = if (row.isWinner) context.getString(R.string.widget_winner, row.name) else row.name,
            style = TextStyle(color = WidgetColors.text, fontSize = 13.sp),
            modifier = GlanceModifier.defaultWeight(),
            maxLines = 1,
        )
        when {
            row.isKing -> Badge(context.getString(R.string.rank_king_badge), WidgetColors.king)
            row.isKooz -> Badge(context.getString(R.string.rank_kooz_badge), WidgetColors.kooz)
        }
        Text(
            text = row.score.toString(),
            style = TextStyle(color = WidgetColors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium),
            modifier = GlanceModifier
                .background(WidgetColors.pill)
                .cornerRadius(12.dp)
                .padding(horizontal = 10.dp, vertical = 1.dp),
        )
    }
}

@Composable
private fun Badge(text: String, color: ColorProvider) {
    Text(
        text = text,
        style = TextStyle(color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium),
        modifier = GlanceModifier.padding(horizontal = 6.dp),
    )
}

@Composable
private fun IdleContent() {
    val context = LocalContext.current
    Column(modifier = GlanceModifier.fillMaxWidth()) {
        Text(
            text = context.getString(R.string.app_name),
            style = TextStyle(color = WidgetColors.teal, fontSize = 13.sp, fontWeight = FontWeight.Medium),
        )
        Text(
            text = context.getString(R.string.widget_no_game),
            style = TextStyle(color = WidgetColors.muted, fontSize = 12.sp),
            modifier = GlanceModifier.padding(top = 6.dp),
        )
        NewGameButton()
    }
}
