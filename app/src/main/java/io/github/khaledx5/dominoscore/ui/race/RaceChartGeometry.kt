package io.github.khaledx5.dominoscore.ui.race

import io.github.khaledx5.dominoscore.domain.model.PlayerId
import io.github.khaledx5.dominoscore.domain.race.ScoreRace
import kotlin.math.abs

/** Space kept around the plot for labels, in pixels. */
data class ChartInsets(val left: Float, val top: Float, val right: Float, val bottom: Float)

/**
 * Where every step and score of a race sits on the chart. Plain arithmetic with no drawing, so the
 * chart and the finger tracking share one mapping and both are tested on the JVM.
 * Steps run left to right whatever the language, like the numbers in the app.
 */
class RaceChartGeometry(val race: ScoreRace, val steps: IntRange, width: Float, height: Float, insets: ChartInsets) {
    private val plotLeft = insets.left
    private val plotRight = width - insets.right
    private val plotTop = insets.top
    private val plotBottom = height - insets.bottom

    /** The whole game shows its target; a single round only when the target is close to its scores. */
    val showsTarget: Boolean

    val lowestScore: Float
    val highestScore: Float

    init {
        val scores = steps.flatMap { race.scoresAt(it).values }
        val targets = steps.map(race::targetAt)
        var low = scores.min().toFloat()
        var high = scores.max().toFloat()
        val span = (high - low).coerceAtLeast(MIN_SPAN)
        showsTarget = steps == race.allSteps || targets.max() <= high + span * TARGET_REACH
        if (steps == race.allSteps) low = minOf(low, 0f)
        if (showsTarget) high = maxOf(high, targets.max().toFloat())
        val padded = (high - low).coerceAtLeast(MIN_SPAN)
        lowestScore = low - padded * BOTTOM_PADDING
        highestScore = high + padded * TOP_PADDING
    }

    val left: Float get() = plotLeft
    val right: Float get() = plotRight
    val top: Float get() = plotTop
    val bottom: Float get() = plotBottom

    fun x(step: Int): Float {
        val count = (steps.last - steps.first).coerceAtLeast(1)
        return plotLeft + (plotRight - plotLeft) * (step - steps.first) / count
    }

    fun y(score: Int): Float =
        plotBottom - (plotBottom - plotTop) * (score - lowestScore) / (highestScore - lowestScore)

    /** The step among [candidates] closest to [x] (a finger), or null when there is none. */
    fun nearestStep(x: Float, candidates: List<Int>): Int? = candidates.minByOrNull { abs(x(it) - x) }

    /**
     * The player whose line passes closest to the point ([x], [y]) at that step, within
     * [tolerance] pixels, or null when the finger is on an empty part of the chart.
     */
    fun playerAt(x: Float, y: Float, tolerance: Float): PlayerId? {
        val step = nearestStep(x, steps.toList()) ?: return null
        return race.players
            .map { it.id to abs(y(race.scoreOf(it.id, step)) - y) }
            .filter { (_, distance) -> distance <= tolerance }
            .minByOrNull { (_, distance) -> distance }
            ?.first
    }

    private companion object {
        const val MIN_SPAN = 10f
        const val TARGET_REACH = 0.25f
        const val BOTTOM_PADDING = 0.08f
        const val TOP_PADDING = 0.12f
    }
}
