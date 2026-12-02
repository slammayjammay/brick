package io.scottmckenzie.brick.configtoml.impl

import io.scottmckenzie.brick.config.DisplayModeType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.config.PartialHoldType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.config.PartialLayoutNotifierType
import io.scottmckenzie.brick.config.PartialLayoutOverlayType

// The config block: global.layouts_config, a layout's config, and each
// override under a config_when.
internal object ConfigBlockToml {
    private val HOLD = TomlFields(PartialHoldType(), listOf(
        TomlField.long("delay", { it.delay }) { h, v -> h.copy(delay = v) },
    ))

    private val NOTIFIER = TomlFields(PartialLayoutNotifierType(), listOf(
        PositionToml.field({ it.position }) { n, v -> n.copy(position = v) },
        TomlField.long("timeout", { it.timeout }) { n, v -> n.copy(timeout = v) },
    ))

    private val OVERLAY = TomlFields(PartialLayoutOverlayType(), listOf(
        PositionToml.field({ it.position }) { o, v -> o.copy(position = v) },
    ))

    // Written in the block's own table.
    private val VALUES = TomlFields(PartialLayoutConfigType(), listOf(
        TomlField.choice("display_mode", DisplayModeType.entries, { it.configName }, { it.displayMode }) { c, v ->
            c.copy(displayMode = v)
        },
        TomlField.int("gesture_threshold", { it.gestureThreshold }) { c, v -> c.copy(gestureThreshold = v) },
        TomlField.inlineTable("hold", HOLD, { it.hold }) { c, v -> c.copy(hold = v) },
        TomlField.inlineTable("repeat", RepeatToml.FIELDS, { it.repeat }) { c, v -> c.copy(repeat = v) },
    ))

    // Each written as a table of its own.
    private val SUBTABLES = listOf<TomlSubtable<PartialLayoutConfigType, *>>(
        TomlSubtable("grid_weights", GridWeightsToml.FIELDS, { it.gridWeights }) { c, v -> c.copy(gridWeights = v) },
        TomlSubtable("geometry", GeometryToml.FIELDS, { it.geometry }) { c, v -> c.copy(geometry = v) },
        TomlSubtable("notifier", NOTIFIER, { it.notifier }) { c, v -> c.copy(notifier = v) },
        TomlSubtable("overlay", OVERLAY, { it.overlay }) { c, v -> c.copy(overlay = v) },
        TomlSubtable("theme", ThemeToml.FIELDS, { it.theme }) { c, v -> c.copy(theme = v) },
        TomlSubtable("vibrate", VibrateToml.FIELDS, { it.vibrate }) { c, v -> c.copy(vibrate = v) },
    )

    private val SUBTABLE_KEYS = SUBTABLES.mapTo(mutableSetOf()) { it.key }

    fun read(table: TomlValue.Table): PartialLayoutConfigType =
        SUBTABLES.fold(VALUES.read(table, SUBTABLE_KEYS)) { config, subtable -> subtable.readInto(config, table) }

    // The block's own table is left out when it would be empty.
    fun write(path: String, config: PartialLayoutConfigType): List<String> {
        val own = VALUES.entries(config).takeIf { it.isNotEmpty() }?.let { TomlWriter.table(path, it) }
        return listOfNotNull(own) + SUBTABLES.mapNotNull { it.write(path, config) }
    }

    fun readWhen(table: TomlValue.Table): Map<OrientationType, PartialLayoutConfigType> {
        table.requireOnly(OrientationType.entries.mapTo(mutableSetOf()) { TomlPaths.orientationKey(it) })
        return OrientationType.entries.mapNotNull { orientation ->
            table[TomlPaths.orientationKey(orientation)]?.let { orientation to read(it.asTable()) }
        }.toMap()
    }

    // [pathOf] gives each orientation's path. An override that sets nothing
    // still writes its table, so a round trip keeps it.
    fun writeWhen(
        configWhen: Map<OrientationType, PartialLayoutConfigType>,
        pathOf: (OrientationType) -> String,
    ): List<String> = OrientationType.entries.flatMap { orientation ->
        val config = configWhen[orientation] ?: return@flatMap emptyList()
        val path = pathOf(orientation)
        write(path, config).ifEmpty { listOf("[$path]") }
    }
}
