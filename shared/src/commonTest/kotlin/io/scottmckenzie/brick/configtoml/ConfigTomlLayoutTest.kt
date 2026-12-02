package io.scottmckenzie.brick.configtoml

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.PartialGridWeightsType
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialKeybindingType
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConfigTomlLayoutTest {

    // --- layout names ---

    @Test fun `layouts keep file order and take their names from the table keys`() {
        val config = parseOrThrow("""
            [layouts.zeta.cells.r0c0]
            center = "z"

            [layouts.alpha.cells.r0c0]
            center = "a"

            [layouts.mid.cells.r0c0]
            center = "m"
        """)
        assertEquals(listOf("zeta", "alpha", "mid"), config.layouts.map { it.name })
    }

    // --- grid shape ---

    @Test fun `grid dimensions inferred from max cell position`() {
        val grid = parseOrThrow("""
            [layouts.test.cells.r0c0]
            center = "a"
        """).layoutsByName["test"]!!.cells
        assertEquals(1, grid.size)
    }

    @Test fun `missing cells default to Empty`() {
        val grid = parseOrThrow("""
            [layouts.test.cells.r0c0]
            center = "a"
            [layouts.test.cells.r0c2]
            center = "c"
        """).layoutsByName["test"]!!.cells
        assertEquals(PartialKeyCellType(), grid[0][1])
    }

    // --- multiple layouts ---

    @Test fun `multiple layouts parsed independently`() {
        val layouts = parseOrThrow("""
            [layouts.test.cells.r0c0]
            center = "a"
            [layouts.shift.cells.r0c0]
            center = "A"
        """)
        val base = layouts.layoutsByName["test"]!!.cells[0][0]
        val shift = layouts.layoutsByName["shift"]!!.cells[0][0]
        assertEquals(PartialKeybindingType("a", ImeCommandType.Insert("a")), base.gestures[emptyList()])
        assertEquals(PartialKeybindingType("A", ImeCommandType.Insert("A")), shift.gestures[emptyList()])
    }

    // --- default layout file ---

    @Test fun `default layout file parses without warnings`() {
        val toml = SystemFileSystem.source(Path("src/commonMain/composeResources/files/config.toml")).buffered().readString()
        val layouts = parseOrThrow(toml)
        assertTrue(layouts.layoutsByName.containsKey("az"))
    }

    @Test fun `default test layout is 3x3`() {
        val toml = SystemFileSystem.source(Path("src/commonMain/composeResources/files/config.toml")).buffered().readString()
        val grid = parseOrThrow(toml).layoutsByName["az"]!!.cells
        assertEquals(3, grid.size)
        assertTrue(grid.all { it.size == 3 })
    }

    // --- weights ---

    @Test fun `weights section parsed for layout`() {
        val w = parseOrThrow("""
            [layouts.az.config.grid_weights]
            rows = [0.25, 0.5, 0.25]
            cols = [0.2, 0.6, 0.2]
            [layouts.az.cells.r2c2]
        """.trimIndent()).layoutsByName["az"]!!.config.gridWeights!!
        assertEquals(listOf(0.25f, 0.5f, 0.25f), w.rowWeights)
        assertEquals(listOf(0.2f, 0.6f, 0.2f), w.colWeights)
    }

    @Test fun `layout without weights section absent from weights map`() {
        val weights = parseOrThrow("""
            [layouts.az.cells.r0c0]
            center = "a"
        """.trimIndent()).layoutsByName["az"]?.config?.gridWeights
        assertNull(weights)
    }

    // config rejects it; configtoml only reads it.
    @Test fun `global grid_weights is read`() {
        val result = parseOrThrow("""
            [global.layouts_config.grid_weights]
            rows = [0.3, 0.4, 0.3]
            cols = [0.25, 0.5, 0.25]
            [layouts.az.cells.r0c0]
            center = "a"
        """.trimIndent())
        assertEquals(
            PartialGridWeightsType(listOf(0.3f, 0.4f, 0.3f), listOf(0.25f, 0.5f, 0.25f)),
            result.globalLayoutsConfig.gridWeights,
        )
    }

    @Test fun `layout without its own weights has null weights, even with global grid_weights set`() {
        val result = parseOrThrow("""
            [global.layouts_config.grid_weights]
            rows = [0.3, 0.4, 0.3]
            cols = [0.25, 0.5, 0.25]
            [layouts.az.cells.r0c0]
            center = "a"
            [layouts.numbers.config.grid_weights]
            rows = [0.5, 0.5]
            cols = [0.33, 0.34, 0.33]
            [layouts.numbers.cells.r1c2]
        """.trimIndent())
        assertNull(result.layoutsByName["az"]!!.config.gridWeights)
        assertEquals(
            listOf(0.5f, 0.5f),
            result.layoutsByName["numbers"]!!.config.gridWeights!!.rowWeights,
        )
    }

    @Test fun `grid_weights matching the cell grid exactly is accepted`() {
        val result = parseOrThrow("""
            [layouts.az.config.grid_weights]
            rows = [0.5, 0.5]
            cols = [0.33, 0.33, 0.34]
            [layouts.az.cells.r0c0]
            center = "a"
            [layouts.az.cells.r0c2]
            [layouts.az.cells.r1c0]
            center = "b"
        """.trimIndent())
        val w = result.layoutsByName["az"]!!.config.gridWeights!!
        assertEquals(2, w.rowWeights!!.size)
        assertEquals(3, w.colWeights!!.size)
    }

    @Test fun `grid_weights with only cols leaves rows unset`() {
        val w = parseOrThrow("""
            [layouts.az.config.grid_weights]
            cols = [0.5, 0.5]
            [layouts.az.cells.r0c1]
            center = "a"
        """.trimIndent()).layoutsByName["az"]!!.config.gridWeights!!
        assertNull(w.rowWeights)
        assertEquals(listOf(0.5f, 0.5f), w.colWeights)
    }

    @Test fun `grid_weights entry set to nan throws`() {
        assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [layouts.az.config.grid_weights]
                rows = [nan, 0.5]
                cols = [1.0]
                [layouts.az.cells.r0c0]
                center = "a"
                [layouts.az.cells.r1c0]
                center = "b"
            """.trimIndent())
        }
    }

}
