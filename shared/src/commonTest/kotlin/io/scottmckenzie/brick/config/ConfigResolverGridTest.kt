package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.localization.DisplayText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ConfigResolverGridTest {

    private val key = PartialKeyCellType()

    private fun layout(
        cells: PartialLayoutCellsType,
        config: PartialLayoutConfigType = PartialLayoutConfigType(),
        buffer: LayoutBufferType? = null,
    ) = PartialLayoutType(name = "a", config = config, cells = cells, buffer = buffer)

    private fun config(layout: PartialLayoutType) =
        PartialConfigType(globalLayoutsConfig = PartialLayoutConfigType(), layouts = listOf(layout))

    private fun problemOf(layout: PartialLayoutType): ConfigProblemType =
        (ConfigResolver.resolve(config(layout)) as ConfigResolveResultType.Failed).problem

    private val noCells = ConfigProblemType(ConfigPlaceType.Layout("a", null), DisplayText.Resource("config_layout_no_cells"))
    private val ragged = ConfigProblemType(
        ConfigPlaceType.Layout("a", null),
        DisplayText.Resource("config_layout_rows_uneven"),
    )

    // --- empty ---

    @Test fun `grid - no rows`() {
        assertEquals(noCells, problemOf(layout(emptyList())))
    }

    @Test fun `grid - one empty row`() {
        assertEquals(noCells, problemOf(layout(listOf(emptyList()))))
    }

    @Test fun `grid - several empty rows`() {
        assertEquals(noCells, problemOf(layout(listOf(emptyList(), emptyList()))))
    }

    @Test fun `grid - an empty first row before rows with cells`() {
        assertEquals(noCells, problemOf(layout(listOf(emptyList(), listOf(key, key)))))
    }

    @Test fun `grid - resolveLayout fails on no cells instead of throwing`() {
        val empty: List<PartialLayoutCellsType> = listOf(emptyList(), listOf(emptyList()))
        for (cells in empty) {
            assertEquals(
                LayoutResolveResultType.Failed(noCells),
                ConfigResolver.resolveLayout(layout(cells), PartialLayoutConfigType()),
            )
        }
    }

    // --- ragged ---

    @Test fun `grid - a later row shorter than the first`() {
        assertEquals(ragged, problemOf(layout(listOf(listOf(key, key), listOf(key)))))
    }

    @Test fun `grid - a later row longer than the first`() {
        assertEquals(ragged, problemOf(layout(listOf(listOf(key), listOf(key, key)))))
    }

    @Test fun `grid - only a middle row differs`() {
        assertEquals(ragged, problemOf(layout(listOf(listOf(key, key), listOf(key), listOf(key, key)))))
    }

    @Test fun `grid - only the last row differs`() {
        assertEquals(ragged, problemOf(layout(listOf(listOf(key, key), listOf(key, key), listOf(key, key, key)))))
    }

    @Test fun `grid - an empty later row`() {
        assertEquals(ragged, problemOf(layout(listOf(listOf(key, key), emptyList()))))
    }

    @Test fun `grid - resolveLayout fails on a ragged grid instead of throwing`() {
        assertEquals(
            LayoutResolveResultType.Failed(ragged),
            ConfigResolver.resolveLayout(layout(listOf(listOf(key, key), listOf(key))), PartialLayoutConfigType()),
        )
    }

    @Test fun `grid - the shape is reported before grid weights and the buffer view are read`() {
        val weights = PartialGridWeightsType(rowWeights = listOf(0.5f, 0.5f), colWeights = listOf(1f))
        val view = LayoutBufferType(CellPositionType(5, 5), CellPositionType(6, 6))
        assertEquals(
            ragged,
            problemOf(
                layout(
                    cells = listOf(listOf(key), listOf(key, key)),
                    config = PartialLayoutConfigType(gridWeights = weights),
                    buffer = view,
                ),
            ),
        )
    }

    @Test fun `grid - a ragged layout is reported even when another layout is fine`() {
        val fine = layout(listOf(listOf(key)))
        val config = PartialConfigType(
            globalLayoutsConfig = PartialLayoutConfigType(),
            layouts = listOf(fine.copy(name = "fine"), layout(listOf(listOf(key), emptyList()))),
        )
        assertEquals(ragged, (ConfigResolver.resolve(config) as ConfigResolveResultType.Failed).problem)
    }

    // --- shapes that are allowed ---

    @Test fun `grid - one cell, one row and one column all resolve`() {
        for ((rows, cols) in listOf(1 to 1, 1 to 5, 5 to 1)) {
            val cells = List(rows) { List(cols) { key } }
            val resolved = ConfigResolver.resolveLayout(layout(cells), PartialLayoutConfigType())
            val resolvedLayout = (resolved as LayoutResolveResultType.Resolved).layout
            assertEquals(rows, resolvedLayout.cells.size, "rows of ${rows}x$cols")
            assertEquals(cols, resolvedLayout.cells.first().size, "cols of ${rows}x$cols")
            assertEquals(ConfigDefaults.gridWeights(rows, cols), resolvedLayout.gridWeights, "weights of ${rows}x$cols")
        }
    }

    @Test fun `grid - every row of a resolved layout keeps its length`() {
        val resolved = ConfigResolver.resolveLayout(
            layout(List(3) { List(4) { key } }),
            PartialLayoutConfigType(),
        ) as LayoutResolveResultType.Resolved
        assertTrue(resolved.layout.cells.all { it.size == 4 })
    }
}
