package io.scottmckenzie.brick.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ConfigTypeTest {

    private fun layout(name: String) =
        PartialLayoutType(name = name, cells = listOf(listOf(PartialKeyCellType())))

    @Test fun `no layouts is allowed`() {
        assertEquals(emptyMap(), PartialConfigType(PartialLayoutConfigType(), emptyList()).layoutsByName)
    }

    @Test fun `a resolved config with no layouts is refused`() {
        assertFailsWith<IllegalArgumentException> { ConfigType(emptyList(), emptyList()) }
    }

    @Test fun `layouts are looked up by name`() {
        val config = PartialConfigType(PartialLayoutConfigType(), listOf(layout("a"), layout("b")))
        assertEquals(layout("b"), config.layoutsByName["b"])
    }

    private fun resolved(vararg names: String): List<LayoutType> =
        resolveOrThrow(PartialConfigType(PartialLayoutConfigType(), names.map(::layout))).layouts

    @Test fun `with no orientation layouts given, every orientation has the layouts with no override`() {
        val config = ConfigType(resolved("a"), emptyList())
        assertEquals(config.layoutsByName, config.layoutsByNameFor(OrientationType.LANDSCAPE))
    }

    @Test fun `an orientation with different layouts is refused`() {
        assertFailsWith<IllegalArgumentException> {
            ConfigType(
                resolved("a", "b"),
                emptyList(),
                layoutsByOrientation = mapOf(
                    OrientationType.PORTRAIT to resolved("a", "b"),
                    OrientationType.LANDSCAPE to resolved("b", "a"),
                ),
            )
        }
    }

    @Test fun `an orientation left out is refused`() {
        assertFailsWith<IllegalArgumentException> {
            ConfigType(
                resolved("a"),
                emptyList(),
                layoutsByOrientation = mapOf(OrientationType.LANDSCAPE to resolved("a")),
            )
        }
    }

    @Test fun `a resolved config with two layouts of one name is refused`() {
        val a = resolved("a")
        assertFailsWith<IllegalArgumentException> { ConfigType(a + a, emptyList()) }
    }

    @Test fun `a partial config with two layouts of one name looks up the last`() {
        val second = layout("a").copy(buffer = LayoutBufferType(CellPositionType(0, 0), CellPositionType(0, 0)))
        val config = PartialConfigType(PartialLayoutConfigType(), listOf(layout("a"), second))
        assertEquals(second, config.layoutsByName["a"])
    }
}
