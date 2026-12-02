package io.scottmckenzie.brick.configtoml

import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.ConfigPlaceType
import io.scottmckenzie.brick.config.ConfigProblemType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.config.PartialConfigType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.configtoml.impl.CellToml
import io.scottmckenzie.brick.configtoml.impl.ConfigBlockToml
import io.scottmckenzie.brick.configtoml.impl.ConfigParseException
import io.scottmckenzie.brick.configtoml.impl.HostFieldRuleToml
import io.scottmckenzie.brick.configtoml.impl.LayoutToml
import io.scottmckenzie.brick.configtoml.impl.TomlPaths
import io.scottmckenzie.brick.configtoml.impl.TomlTree
import io.scottmckenzie.brick.configtoml.impl.TomlValue
import io.scottmckenzie.brick.gesture.GestureType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

// The keyboard config as TOML text.
object ConfigToml {
    fun parse(text: String): ConfigParseResultType = try {
        ConfigParseResultType.Parsed(read(TomlTree.parse(text)))
    } catch (e: ConfigParseException) {
        ConfigParseResultType.Failed(e.text)
    }

    fun emit(config: PartialConfigType): String {
        val sections = mutableListOf<String>()
        sections += banner("Host field detect", listOfNotNull(HostFieldRuleToml.write(config.hostFieldRules)))
        sections += banner(
            "Global config",
            ConfigBlockToml.write(TomlPaths.globalConfig(null), config.globalLayoutsConfig) +
                ConfigBlockToml.writeWhen(config.globalLayoutsConfigWhen) { TomlPaths.globalConfig(it) },
        )
        for (layout in config.layouts) sections += banner("Layout: ${layout.name}", LayoutToml.write(layout))
        return sections.joinToString("\n\n", postfix = "\n")
    }

    // A config problem as text that names where in the TOML file it is.
    fun problemText(problem: ConfigProblemType): DisplayText =
        path(problem.place)?.let { DisplayText.Resource(Strings.toml_problem_at, listOf(it, problem.message)) }
            ?: problem.message

    // [cell] as a cell name like r1c2.
    fun cellName(cell: CellPositionType): String = CellToml.cellKey(cell)

    // A cell name like r1c2, or null when [name] is not one.
    fun parseCellName(name: String): CellPositionType? = CellToml.readCellKey(name)

    // [gesture] as a gesture key like down_up.
    fun gestureKey(gesture: GestureType): String = CellToml.gestureKey(gesture)

    // A gesture key like down_up, or null when [key] is not one.
    fun parseGestureKey(key: String): GestureType? = CellToml.readGestureKey(key)

    // [orientation] as an override key like orientation_landscape.
    fun orientationKey(orientation: OrientationType): String = TomlPaths.orientationKey(orientation)

    private fun read(root: TomlValue.Table): PartialConfigType {
        root.requireOnly(setOf(TomlPaths.RULES_PARENT, TomlPaths.GLOBAL, TomlPaths.LAYOUTS))
        val rulesParent = root[TomlPaths.RULES_PARENT]?.asTable()
        rulesParent?.requireOnly(setOf(TomlPaths.RULES))
        val global = root[TomlPaths.GLOBAL]?.asTable()
        global?.requireOnly(setOf(TomlPaths.GLOBAL_CONFIG, TomlPaths.GLOBAL_CONFIG_WHEN))
        val layouts = root[TomlPaths.LAYOUTS]?.asTable()
        return PartialConfigType(
            globalLayoutsConfig = global?.get(TomlPaths.GLOBAL_CONFIG)?.asTable()?.let { ConfigBlockToml.read(it) }
                ?: PartialLayoutConfigType(),
            layouts = layouts?.keys.orEmpty().map { name -> LayoutToml.read(name, layouts!![name]!!.asTable()) },
            hostFieldRules = rulesParent?.get(TomlPaths.RULES)?.asTable()?.let { HostFieldRuleToml.read(it) }
                .orEmpty(),
            globalLayoutsConfigWhen = global?.get(TomlPaths.GLOBAL_CONFIG_WHEN)?.asTable()
                ?.let { ConfigBlockToml.readWhen(it) } ?: emptyMap(),
        )
    }

    // Comment lines around [sections] that help a reader find their way
    // around the file. Nothing when there are no sections.
    private fun banner(title: String, sections: List<String>): List<String> =
        if (sections.isEmpty()) emptyList() else listOf("# ---- $title ----") + sections + "# ---- end $title ----"

    private fun path(place: ConfigPlaceType): Any? = when (place) {
        ConfigPlaceType.Config -> null
        is ConfigPlaceType.GlobalConfig -> TomlPaths.globalConfig(place.orientation)
        is ConfigPlaceType.LayoutConfig -> TomlPaths.layoutConfig(place.layout, place.orientation)
        is ConfigPlaceType.Layout -> place.orientation?.let {
            DisplayText.Resource(
                Strings.toml_path_for_orientation,
                listOf(TomlPaths.layout(place.layout), TomlPaths.orientationKey(it)),
            )
        } ?: TomlPaths.layout(place.layout)
        is ConfigPlaceType.Binding ->
            TomlPaths.cell(place.layout, CellPositionType(place.row, place.col)) + "." +
                CellToml.gestureKey(place.gesture)
    }
}
