package io.github.khaledx5.dominoscore.ui.race

import io.github.khaledx5.dominoscore.domain.model.PlayerId
import io.github.khaledx5.dominoscore.domain.race.ScoreRace

/**
 * Who the table is following on the chart and which move the finger (or the arrows) stopped on.
 * Kept as plain data so the chart, the card, the arrows and the replay all move together.
 */
data class RaceSelection(val selected: PlayerId? = null, val step: Int? = null) {
    val focus: ChartFocus get() = ChartFocus(selected, step)
}

/**
 * The steps the cursor can stop on inside [steps]: the followed player's own moves, or every move
 * when nobody is followed. The first step of [steps] is the table before them, so it never counts.
 */
fun ScoreRace.stops(selected: PlayerId?, steps: IntRange): List<Int> {
    val inside = steps.first + 1..steps.last
    val candidates = if (selected == null) moves else movesOf(selected)
    return candidates.map { it.step }.filter { it in inside }
}

/**
 * Following a player puts the cursor on their last move so the card shows something at once;
 * tapping the followed player again lets go of them.
 */
fun RaceSelection.follow(playerId: PlayerId, race: ScoreRace, steps: IntRange): RaceSelection =
    if (selected == playerId) {
        RaceSelection()
    } else {
        RaceSelection(selected = playerId, step = race.stops(playerId, steps).lastOrNull())
    }

/** The next (or previous, for a negative [by]) stop, staying on the last one at the ends. */
fun RaceSelection.moveBy(by: Int, race: ScoreRace, steps: IntRange): RaceSelection {
    val stops = race.stops(selected, steps)
    if (stops.isEmpty()) return copy(step = null)
    val current = step?.let { stops.indexOf(it) }?.takeIf { it >= 0 }
    val next = if (current == null) {
        if (by < 0) stops.lastIndex else 0
    } else {
        (current + by).coerceIn(stops.indices)
    }
    return copy(step = stops[next])
}

/** A selection made for another range (the whole game) brought into [steps] (one round). */
fun RaceSelection.fitTo(race: ScoreRace, steps: IntRange): RaceSelection {
    val stops = race.stops(selected, steps)
    return copy(step = step?.takeIf { it in stops } ?: stops.lastOrNull().takeIf { selected != null })
}
