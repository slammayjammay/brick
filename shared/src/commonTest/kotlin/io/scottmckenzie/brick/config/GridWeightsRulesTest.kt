package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.localization.DisplayText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GridWeightsRulesTest {

    @Test fun `default produces equal row weights`() {
        val w = ConfigDefaults.gridWeights(2, 3)
        assertEquals(2, w.rowWeights.size)
        assertEquals(0.5f, w.rowWeights[0], 0.001f)
        assertEquals(0.5f, w.rowWeights[1], 0.001f)
    }

    @Test fun `default produces equal col weights`() {
        val w = ConfigDefaults.gridWeights(2, 3)
        assertEquals(3, w.colWeights.size)
        assertEquals(1f / 3f, w.colWeights[0], 0.001f)
        assertEquals(1f / 3f, w.colWeights[1], 0.001f)
        assertEquals(1f / 3f, w.colWeights[2], 0.001f)
    }

    @Test fun `default row weights sum to 1`() {
        val w = ConfigDefaults.gridWeights(2, 3)
        assertEquals(1.0f, w.rowWeights.sum(), 0.001f)
    }

    @Test fun `default col weights sum to 1`() {
        val w = ConfigDefaults.gridWeights(2, 3)
        assertEquals(1.0f, w.colWeights.sum(), 0.001f)
    }

    @Test fun `fits only a grid with one weight per row and per column`() {
        val w = ConfigDefaults.gridWeights(2, 3)
        assertTrue(GridWeightsRules.fits(w, 2, 3))
        assertFalse(GridWeightsRules.fits(w, 3, 3))
        assertFalse(GridWeightsRules.fits(w, 2, 2))
    }

    @Test fun `clamp normalizes row weights to sum to 1`() {
        val w = GridWeightsRules.clamp(GridWeightsType(
            rowWeights = listOf(2f, 2f),
            colWeights = listOf(1f, 1f, 1f),
        ))
        assertEquals(1.0f, w.rowWeights.sum(), 0.001f)
        assertEquals(0.5f, w.rowWeights[0], 0.001f)
    }

    @Test fun `clamp normalizes col weights to sum to 1`() {
        val w = GridWeightsRules.clamp(GridWeightsType(
            rowWeights = listOf(1f, 1f),
            colWeights = listOf(3f, 1f, 2f),
        ))
        assertEquals(1.0f, w.colWeights.sum(), 0.001f)
        assertEquals(0.5f, w.colWeights[0], 0.001f)
    }

    @Test fun `clamp enforces minimum per row element`() {
        val w = GridWeightsRules.clamp(GridWeightsType(
            rowWeights = listOf(0.001f, 0.999f),
            colWeights = listOf(0.5f, 0.25f, 0.25f),
        ))
        assertTrue(w.rowWeights[0] >= GridWeightsRules.MIN_WEIGHT)
        assertTrue(w.rowWeights[1] >= GridWeightsRules.MIN_WEIGHT)
    }

    @Test fun `clamp enforces minimum per col element`() {
        val w = GridWeightsRules.clamp(GridWeightsType(
            rowWeights = listOf(0.5f, 0.5f),
            colWeights = listOf(0.001f, 0.499f, 0.5f),
        ))
        assertTrue(w.colWeights[0] >= GridWeightsRules.MIN_WEIGHT)
    }

    @Test fun `clamp treats a NaN weight as zero rather than poisoning the array`() {
        val w = GridWeightsRules.clamp(GridWeightsType(
            rowWeights = listOf(Float.NaN, 1f),
            colWeights = listOf(1f, 1f, 1f),
        ))
        assertEquals(1.0f, w.rowWeights.sum(), 0.001f)
        assertTrue(w.rowWeights.all { it.isFinite() && it >= GridWeightsRules.MIN_WEIGHT })
        assertTrue(w.rowWeights[0] < w.rowWeights[1])
    }

    @Test fun `clamp treats an infinite weight as zero`() {
        val w = GridWeightsRules.clamp(GridWeightsType(
            rowWeights = listOf(1f, 1f),
            colWeights = listOf(Float.POSITIVE_INFINITY, 1f, 1f),
        ))
        assertEquals(1.0f, w.colWeights.sum(), 0.001f)
        assertTrue(w.colWeights.all { it.isFinite() && it >= GridWeightsRules.MIN_WEIGHT })
    }

    @Test fun `clamp on already-valid weights is identity`() {
        val w = ConfigDefaults.gridWeights(2, 3)
        assertEquals(w, GridWeightsRules.clamp(w))
    }

    @Test fun `weights between 0 and 1 that add up to 1 are allowed`() {
        assertNull(GridWeightsRules.problem(PartialGridWeightsType(listOf(0.3f, 0.7f), listOf(0f, 1f))))
    }

    @Test fun `weights a little off 1 are allowed`() {
        assertNull(GridWeightsRules.problem(PartialGridWeightsType(rowWeights = listOf(0.33f, 0.33f, 0.33f))))
    }

    @Test fun `weights that do not add up to 1 are not allowed`() {
        assertEquals(
            DisplayText.Resource("config_grid_row_weights_sum"),
            GridWeightsRules.problem(PartialGridWeightsType(rowWeights = listOf(0.5f, 0.6f))),
        )
    }

    @Test fun `a negative weight is not allowed`() {
        assertEquals(
            DisplayText.Resource("config_grid_column_weights_range"),
            GridWeightsRules.problem(PartialGridWeightsType(colWeights = listOf(-0.5f, 1.5f))),
        )
    }
}
