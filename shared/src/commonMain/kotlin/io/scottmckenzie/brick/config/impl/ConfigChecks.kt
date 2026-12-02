package io.scottmckenzie.brick.config.impl

import io.scottmckenzie.brick.config.ConfigPlaceType
import io.scottmckenzie.brick.config.ConfigProblemType
import io.scottmckenzie.brick.config.GeometryRules
import io.scottmckenzie.brick.config.HostFieldRuleType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.config.PartialConfigType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.config.PartialLayoutType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

// Each value is checked at every level that sets it, even one a later level
// overrides. What depends on more than one level is checked once they are
// merged.
internal object ConfigChecks {
    // The first problem in [config], or null when it resolves.
    fun problem(config: PartialConfigType): ConfigProblemType? =
        layoutsProblem(config.layouts)
            ?: hostFieldRulesProblem(config.hostFieldRules)
            ?: globalProblem(config.globalLayoutsConfig, config.globalLayoutsConfigWhen)
            ?: config.layouts.firstNotNullOfOrNull { layout ->
                layoutProblem(
                    layout,
                    config.globalLayoutsConfig,
                    config.globalLayoutsConfigWhen,
                    listOf(null) + OrientationType.entries,
                )
            }

    private fun layoutsProblem(layouts: List<PartialLayoutType>): ConfigProblemType? {
        if (layouts.isEmpty()) return configProblem(Strings.config_no_layouts)
        if (layouts.any { it.name.isBlank() }) return configProblem(Strings.config_layout_name_blank)
        layouts.firstOrNull { !isPlainName(it.name) }?.let {
            return configProblem(Strings.config_layout_name_chars, it.name)
        }
        val repeated = layouts.groupingBy { it.name }.eachCount().filterValues { it > 1 }.keys
        if (repeated.isEmpty()) return null
        return configProblem(Strings.config_layout_names_repeated, repeated.joinToString())
    }

    private fun isPlainName(name: String): Boolean =
        name.all { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '-' || it == '_' }

    private fun hostFieldRulesProblem(rules: List<HostFieldRuleType>): ConfigProblemType? {
        if (rules.any { it.name.isBlank() }) return configProblem(Strings.config_rule_name_blank)
        val repeated = rules.groupingBy { it.name }.eachCount().filterValues { it > 1 }.keys
        if (repeated.isEmpty()) return null
        return configProblem(Strings.config_rule_names_repeated, repeated.joinToString())
    }

    private fun configProblem(message: String, vararg args: Any): ConfigProblemType =
        ConfigProblemType(ConfigPlaceType.Config, DisplayText.Resource(message, args.toList()))

    fun globalProblem(
        global: PartialLayoutConfigType,
        globalWhen: Map<OrientationType, PartialLayoutConfigType>,
    ): ConfigProblemType? = levels(global, globalWhen).firstNotNullOfOrNull { (orientation, config) ->
        val message = if (config.gridWeights != null) {
            DisplayText.Resource(Strings.config_global_grid_weights)
        } else {
            LayoutConfigSection.problem(config)
        }
        message?.let { ConfigProblemType(ConfigPlaceType.GlobalConfig(orientation), it) }
    }

    // [layout] is merged with [global] for each of [orientations]; null is no
    // orientation. [global]'s own levels are not checked here.
    fun layoutProblem(
        layout: PartialLayoutType,
        global: PartialLayoutConfigType,
        globalWhen: Map<OrientationType, PartialLayoutConfigType>,
        orientations: List<OrientationType?>,
    ): ConfigProblemType? {
        val name = layout.name
        levels(layout.config, layout.configWhen).firstNotNullOfOrNull { (orientation, config) ->
            LayoutConfigSection.problem(config)
                ?.let { ConfigProblemType(ConfigPlaceType.LayoutConfig(name, orientation), it) }
        }?.let { return it }
        CellsSection.gridProblem(layout.cells)?.let { return ConfigProblemType(ConfigPlaceType.Layout(name, null), it) }
        CellsSection.bindingProblem(layout)?.let { return it }
        val rowCount = layout.cells.size
        val colCount = layout.cells.first().size
        layout.buffer?.let { BufferSection.problem(it, rowCount, colCount) }
            ?.let { return ConfigProblemType(ConfigPlaceType.Layout(name, null), it) }
        return orientations.firstNotNullOfOrNull { orientation ->
            val merged = LayoutConfigSection.mergedFor(layout, global, globalWhen, orientation)
            val message = GridWeightsSection.problem(merged.gridWeights, rowCount, colCount)
                ?: GeometryRules.problem(GeometrySection.resolve(merged.geometry))
            message?.let { ConfigProblemType(ConfigPlaceType.Layout(name, orientation), it) }
        }
    }

    // [config] and each of its overrides, by the orientation each is for.
    private fun levels(
        config: PartialLayoutConfigType,
        overrides: Map<OrientationType, PartialLayoutConfigType>,
    ): List<Pair<OrientationType?, PartialLayoutConfigType>> = listOf(null to config) + overrides.toList()
}
