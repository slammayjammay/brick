package io.scottmckenzie.brick.configtoml.impl

import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.config.PartialLayoutType

internal object LayoutToml {
    private val KEYS = setOf(
        TomlPaths.LAYOUT_CONFIG,
        TomlPaths.LAYOUT_CONFIG_WHEN,
        TomlPaths.BUFFER,
        TomlPaths.CELLS,
    )

    fun read(name: String, table: TomlValue.Table): PartialLayoutType {
        table.requireOnly(KEYS)
        return PartialLayoutType(
            name = name,
            config = table[TomlPaths.LAYOUT_CONFIG]?.asTable()?.let { ConfigBlockToml.read(it) }
                ?: PartialLayoutConfigType(),
            cells = table[TomlPaths.CELLS]?.asTable()?.let { CellToml.readGrid(it) } ?: emptyList(),
            buffer = table[TomlPaths.BUFFER]?.asTable()?.let { BufferToml.read(it) },
            configWhen = table[TomlPaths.LAYOUT_CONFIG_WHEN]?.asTable()?.let { ConfigBlockToml.readWhen(it) }
                ?: emptyMap(),
        )
    }

    fun write(layout: PartialLayoutType): List<String> {
        val name = layout.name
        val sections = ConfigBlockToml.write(TomlPaths.layoutConfig(name, null), layout.config) +
            ConfigBlockToml.writeWhen(layout.configWhen) { TomlPaths.layoutConfig(name, it) } +
            listOfNotNull(layout.buffer?.let { BufferToml.write(TomlPaths.buffer(name), it) }) +
            CellToml.writeGrid(name, layout.cells)
        // A layout with nothing in it still needs a table to keep its name.
        return sections.ifEmpty { listOf(TomlWriter.table(TomlPaths.layout(name), emptyList())) }
    }
}
