package io.scottmckenzie.brick.configtoml

import io.scottmckenzie.brick.config.PartialLayoutCellsType
import io.scottmckenzie.brick.fieldtraits.FieldTraitsFilterType
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ShippedConfigTest {

    private val toml: String by lazy { SystemFileSystem.source(Path("src/commonMain/composeResources/files/config.toml")).buffered().readString() }

    private val grid: PartialLayoutCellsType by lazy { parseOrThrow(toml).layoutsByName["az"]!!.cells }
    private val slots get() = grid.flatten()

    @Test fun `shipped config resolves`() {
        parseAndResolveOrThrow(toml)
    }

    @Test fun `grid has 3 rows`() =
        assertEquals(3, grid.size)

    @Test fun `grid has 3 columns`() {
        assertTrue(grid.isNotEmpty())
        val width = grid.first().size
        assertTrue(grid.all { it.size == width })
        assertEquals(3, width)
    }

    @Test fun `has an on_host_field_detect rule with no traits`() {
        val toml = SystemFileSystem.source(Path("src/commonMain/composeResources/files/config.toml")).buffered().readString()
        val rules = parseOrThrow(toml).hostFieldRules
        assertTrue(rules.any { it.filter == FieldTraitsFilterType() })
    }

    @Test fun `all char slots have a center binding`() {
        val charSlots = slots.filterNot { it.isBlank }
        assertTrue(charSlots.isNotEmpty())
        assertTrue(charSlots.all { it.gestures.containsKey(emptyList()) })
    }
}
