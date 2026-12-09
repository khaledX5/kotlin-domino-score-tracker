package io.github.khaledx5.dominoscore.ui.race

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.domain.model.PlayerId
import io.github.khaledx5.dominoscore.domain.race.ScoreRace
import io.github.khaledx5.dominoscore.ui.theme.DominoThemeExtras
import io.github.khaledx5.dominoscore.ui.theme.forNumbers

/** What the chart highlights besides the lines themselves. */
data class ChartFocus(
    /** The player being followed: their line is thick and the others fade. */
    val selected: PlayerId? = null,
    /** The step under the finger: a ring on the followed line, or a vertical line for everyone. */
    val cursor: Int? = null,
)

/** Colors of the chart, read from the theme once per composition. */
private class ChartPalette(
    val players: List<Color>,
    val grid: Color,
    val label: Color,
    val gold: Color,
    val add: Color,
    val penalty: Color,
    val cursor: Color,
)

/**
 * The score race: one step line per player (the score jumps at each move, it never slopes), the
 * target, the rounds, gold rings where the lead changed and a trophy where the game was won.
 * Drawn left to right in every language. [upTo] stops the lines at a step for the replay, and
 * [reveal] (0..1) uncovers the chart from the left for the draw-in animation.
 */
@Composable
fun ScoreRaceChart(
    race: ScoreRace,
    steps: IntRange,
    description: String,
    modifier: Modifier = Modifier,
    focus: ChartFocus = ChartFocus(),
    upTo: Int = steps.last,
    reveal: Float = 1f,
    compact: Boolean = false,
) {
    val gameColors = DominoThemeExtras.gameColors
    val palette = ChartPalette(
        players = gameColors.players,
        grid = MaterialTheme.colorScheme.outlineVariant,
        label = MaterialTheme.colorScheme.onSurfaceVariant,
        gold = gameColors.king,
        add = gameColors.add,
        penalty = gameColors.penalty,
        cursor = MaterialTheme.colorScheme.onSurface,
    )
    val roundLabels = race.rounds.associateWith { stringResource(R.string.race_round_short, it) }
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.forNumbers()
    Canvas(modifier = modifier.semantics { contentDescription = description }) {
        val geometry = RaceChartGeometry(race, steps, size.width, size.height, chartInsets(compact))
        val painter = ChartPainter(this, geometry, palette, textMeasurer, labelStyle)
        val end = upTo.coerceIn(steps)
        clipRect(right = geometry.left + (size.width - geometry.left) * reveal.coerceIn(0f, 1f)) {
            painter.drawGrid(roundLabels.takeIf { steps.first == 0 && race.rounds.size > 1 }, compact)
            painter.drawLines(end, focus.selected)
            painter.drawMarks(end, focus.selected, compact)
            focus.cursor?.let { painter.drawCursor(it.coerceIn(steps), focus.selected) }
        }
    }
}

/** The room kept for labels; shared with the finger tracking so both use the same plot. */
internal fun Density.chartInsets(compact: Boolean) = ChartInsets(
    left = (if (compact) 6.dp else 28.dp).toPx(),
    top = 16.dp.toPx(),
    right = 34.dp.toPx(),
    bottom = (if (compact) 6.dp else 18.dp).toPx(),
)

private class ChartPainter(
    private val scope: DrawScope,
    private val geometry: RaceChartGeometry,
    private val palette: ChartPalette,
    private val textMeasurer: TextMeasurer,
    private val labelStyle: TextStyle,
) {
    private val race = geometry.race
    private val steps = geometry.steps

    private fun colorOf(playerId: PlayerId): Color {
        val colorIndex = race.players.first { it.id == playerId }.colorIndex
        return palette.players[colorIndex % palette.players.size]
    }

    private fun alphaOf(playerId: PlayerId, selected: PlayerId?) =
        if (selected == null || selected == playerId) 1f else FADED_ALPHA

    private fun label(text: String, at: Offset, color: Color, alpha: Float = 1f, centered: Boolean = false) {
        val layout = textMeasurer.measure(text, labelStyle.copy(color = color))
        val x = if (centered) at.x - layout.size.width / 2f else at.x
        scope.drawText(layout, topLeft = Offset(x, at.y - layout.size.height / 2f), alpha = alpha)
    }

    fun drawGrid(roundLabels: Map<Int, String>?, compact: Boolean) = with(scope) {
        if (0f in geometry.lowestScore..geometry.highestScore) {
            drawLine(
                palette.grid,
                Offset(geometry.left, geometry.y(0)),
                Offset(geometry.right, geometry.y(0)),
                1.dp.toPx(),
            )
            if (!compact) label("0", Offset(geometry.left - 12.dp.toPx(), geometry.y(0)), palette.label)
        }
        roundLabels?.forEach { (round, text) ->
            if (round == race.rounds.first()) return@forEach
            val x = geometry.x(race.stepsOf(round).first)
            drawLine(
                palette.grid,
                Offset(x, geometry.top),
                Offset(x, geometry.bottom),
                1.dp.toPx(),
                pathEffect = DOTTED,
            )
            if (!compact) label(text, Offset(x + 2.dp.toPx(), geometry.top - 6.dp.toPx()), palette.label)
        }
        if (geometry.showsTarget) drawTarget()
        if (!compact) drawStepNumbers()
    }

    private fun drawTarget() = with(scope) {
        val path = Path()
        steps.forEach { step ->
            val y = geometry.y(race.targetAt(step))
            if (step == steps.first) path.moveTo(geometry.x(step), y) else path.lineTo(geometry.x(step), y)
            if (step < steps.last) path.lineTo(geometry.x(step + 1), y)
        }
        if (steps.first == steps.last) path.lineTo(geometry.right, geometry.y(race.targetAt(steps.first)))
        drawPath(path, palette.gold, style = Stroke(1.5.dp.toPx(), pathEffect = DASHED))
    }

    private fun drawStepNumbers() = with(scope) {
        val count = steps.last - steps.first
        val every = when {
            count <= 8 -> 1
            count <= 20 -> 3
            count <= 50 -> 5
            else -> 10
        }
        (steps.first + 1..steps.last).filter { (it - steps.first - 1) % every == 0 }.forEach { step ->
            label("$step", Offset(geometry.x(step), size.height - 7.dp.toPx()), palette.label, centered = true)
        }
    }

    fun drawLines(end: Int, selected: PlayerId?) = with(scope) {
        val finalScores = race.scoresAt(end)
        val order = race.players.map { it.id }.sortedBy { finalScores.getValue(it) }.let { ids ->
            if (selected != null) ids - selected + selected else ids
        }
        order.forEach { id ->
            val path = Path().apply {
                moveTo(geometry.x(steps.first), geometry.y(race.scoreOf(id, steps.first)))
                for (step in steps.first + 1..end) {
                    lineTo(geometry.x(step), geometry.y(race.scoreOf(id, step - 1)))
                    lineTo(geometry.x(step), geometry.y(race.scoreOf(id, step)))
                }
            }
            val width = if (id == selected) 3.5.dp else 2.dp
            drawPath(
                path,
                colorOf(id),
                alpha = alphaOf(id, selected),
                style = Stroke(width.toPx(), join = StrokeJoin.Round),
            )
        }
    }

    fun drawMarks(end: Int, selected: PlayerId?, compact: Boolean) = with(scope) {
        race.leadChanges.filter { it in steps.first + 1..end }.forEach { step ->
            val leader = race.leaderAt(step) ?: return@forEach
            val center = Offset(geometry.x(step), geometry.y(race.scoreOf(leader, step)))
            drawCircle(palette.gold, 3.5.dp.toPx(), center, style = Stroke(1.6.dp.toPx()))
        }
        race.winningStep?.takeIf { it in steps.first + 1..end }?.let { step ->
            val winner = checkNotNull(race.winnerId)
            label(
                TROPHY,
                Offset(geometry.x(step), geometry.y(race.scoreOf(winner, step)) - 12.dp.toPx()),
                palette.gold,
                centered = true,
            )
        }
        if (selected != null && !compact) drawMoveLabels(selected, end)
        val target = race.targetAt(steps.last).takeIf { geometry.showsTarget }
        val targetY = target?.let(geometry::y)
        // The target number and the scores share the right edge once the lines reach it.
        val (labelYs, targetLabelY) = spreadEndLabels(
            playerYs = race.players.map { geometry.y(race.scoreOf(it.id, end)) },
            targetY = targetY.takeIf { end == steps.last },
            gap = END_LABEL_GAP.toPx(),
        )
        if (target != null && targetY != null) {
            label("$target", Offset(geometry.right + 4.dp.toPx(), targetLabelY ?: targetY), palette.gold)
        }
        race.players.forEachIndexed { index, player ->
            val score = race.scoreOf(player.id, end)
            val center = Offset(geometry.x(end), geometry.y(score))
            val alpha = alphaOf(player.id, selected)
            drawCircle(colorOf(player.id), 4.dp.toPx(), center, alpha = alpha)
            label("$score", Offset(center.x + 7.dp.toPx(), labelYs[index]), colorOf(player.id), alpha)
        }
    }

    /** A dot on every move of the followed player, with +N / -N where there is room for it. */
    private fun drawMoveLabels(selected: PlayerId, end: Int) = with(scope) {
        var lastLabelX = Float.NEGATIVE_INFINITY
        race.movesOf(selected).filter { it.step in steps.first + 1..end }.forEach { move ->
            val center = Offset(geometry.x(move.step), geometry.y(race.scoreOf(selected, move.step)))
            drawCircle(colorOf(selected), 2.6.dp.toPx(), center)
            if (center.x - lastLabelX < MIN_LABEL_GAP.toPx()) return@forEach
            lastLabelX = center.x
            val text = if (move.points > 0) "+${move.points}" else "${move.points}"
            val offsetY = if (move.points > 0) -MOVE_LABEL_OFFSET.toPx() else MOVE_LABEL_OFFSET.toPx()
            label(
                text,
                center + Offset(0f, offsetY),
                if (move.points >
                    0
                ) {
                    palette.add
                } else {
                    palette.penalty
                },
                centered = true,
            )
        }
    }

    fun drawCursor(step: Int, selected: PlayerId?) = with(scope) {
        val x = geometry.x(step)
        if (selected != null) {
            val center = Offset(x, geometry.y(race.scoreOf(selected, step)))
            drawCircle(palette.cursor, 7.dp.toPx(), center, style = Stroke(2.dp.toPx()))
        } else {
            drawLine(
                palette.cursor,
                Offset(x, geometry.top),
                Offset(x, geometry.bottom),
                1.2.dp.toPx(),
                alpha = CURSOR_ALPHA,
            )
        }
    }

    private companion object {
        const val FADED_ALPHA = 0.3f
        const val CURSOR_ALPHA = 0.8f
        const val TROPHY = "🏆"
        val MIN_LABEL_GAP = 22.dp
        val END_LABEL_GAP = 13.dp

        // Clear of the 7 dp cursor ring, so the followed move keeps its +N readable.
        val MOVE_LABEL_OFFSET = 16.dp
        val DASHED = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
        val DOTTED = PathEffect.dashPathEffect(floatArrayOf(4f, 7f))
    }
}

/**
 * The end labels with the target number among them: on a tie the target stays on top and the
 * score moves under it. Without a target the scores alone are spread.
 */
internal fun spreadEndLabels(playerYs: List<Float>, targetY: Float?, gap: Float): Pair<List<Float>, Float?> {
    if (targetY == null) return spreadLabels(playerYs, gap) to null
    val placed = spreadLabels(listOf(targetY) + playerYs, gap)
    return placed.drop(1) to placed.first()
}

/**
 * Moves the scores at the end of the lines apart so close scores (19 and 17) never print on top
 * of each other. Keeps the input order; labels only move down from the one above them.
 */
internal fun spreadLabels(ys: List<Float>, gap: Float): List<Float> {
    val placed = FloatArray(ys.size)
    var previous = Float.NEGATIVE_INFINITY
    ys.indices.sortedBy { ys[it] }.forEach { index ->
        placed[index] = maxOf(ys[index], previous + gap)
        previous = placed[index]
    }
    return placed.toList()
}
