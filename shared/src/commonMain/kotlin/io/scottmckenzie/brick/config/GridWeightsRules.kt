package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import kotlin.math.abs

object GridWeightsRules {
    const val MIN_WEIGHT: Float = 0.05f

    // How far a list of weights may add up to from 1.0.
    private const val SUM_TOLERANCE: Float = 0.01f

    // Why [weights] are not allowed, or null when they are.
    fun problem(weights: PartialGridWeightsType): DisplayText? =
        weights.rowWeights?.let {
            problem(it, Strings.config_grid_row_weights_range, Strings.config_grid_row_weights_sum)
        } ?: weights.colWeights?.let {
            problem(it, Strings.config_grid_column_weights_range, Strings.config_grid_column_weights_sum)
        }

    private fun problem(weights: List<Float>, outOfRange: String, badSum: String): DisplayText? = when {
        weights.any { it !in 0f..1f } -> DisplayText.Resource(outOfRange)
        abs(weights.sum() - 1f) > SUM_TOLERANCE -> DisplayText.Resource(badSum)
        else -> null
    }

    // Whether there is one weight per row and one per column of a
    // [rowCount] x [colCount] grid.
    fun fits(weights: GridWeightsType, rowCount: Int, colCount: Int): Boolean =
        weights.rowWeights.size == rowCount && weights.colWeights.size == colCount

    // [weights] with each weight at least MIN_WEIGHT, each list adding up to
    // 1.0.
    fun clamp(weights: GridWeightsType): GridWeightsType = GridWeightsType(
        rowWeights = clamp(weights.rowWeights),
        colWeights = clamp(weights.colWeights),
    )

    private fun clamp(weights: List<Float>): List<Float> {
        var result = weights.map { if (it.isFinite()) it else 0f }
        var total: Float
        var iter = 0
        do {
            val raised = result.map { it.coerceAtLeast(MIN_WEIGHT) }
            total = raised.sum()
            result = raised.map { it / total }
            iter++
        } while (total > 1.0f && iter < 10)
        return result
    }
}
