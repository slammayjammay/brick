package io.scottmckenzie.brick.config.impl

import io.scottmckenzie.brick.config.ConfigDefaults
import io.scottmckenzie.brick.config.GridWeightsRules
import io.scottmckenzie.brick.config.GridWeightsType
import io.scottmckenzie.brick.config.PartialGridWeightsType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

internal object GridWeightsSection {
    fun merge(base: PartialGridWeightsType?, top: PartialGridWeightsType?): PartialGridWeightsType? =
        Tables.merge(base, top) { b, t ->
            PartialGridWeightsType(
                rowWeights = t.rowWeights ?: b.rowWeights,
                colWeights = t.colWeights ?: b.colWeights,
            )
        }

    // Why [weights] do not fit a [rowCount] x [colCount] grid, or null when
    // they do.
    fun problem(weights: PartialGridWeightsType?, rowCount: Int, colCount: Int): DisplayText? {
        val rows = weights?.rowWeights
        val cols = weights?.colWeights
        return when {
            rows != null && rows.size != rowCount ->
                DisplayText.Plural(Strings.config_grid_row_weights_count, rowCount, listOf(rowCount, rows.size))
            cols != null && cols.size != colCount ->
                DisplayText.Plural(Strings.config_grid_column_weights_count, colCount, listOf(colCount, cols.size))
            else -> null
        }
    }

    fun resolve(weights: PartialGridWeightsType?, rowCount: Int, colCount: Int): GridWeightsType {
        val d = ConfigDefaults.gridWeights(rowCount, colCount)
        return GridWeightsRules.clamp(
            GridWeightsType(
                rowWeights = weights?.rowWeights ?: d.rowWeights,
                colWeights = weights?.colWeights ?: d.colWeights,
            ),
        )
    }
}
