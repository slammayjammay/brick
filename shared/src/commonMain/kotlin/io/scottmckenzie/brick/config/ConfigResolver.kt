package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.config.impl.CellsSection
import io.scottmckenzie.brick.config.impl.ConfigChecks
import io.scottmckenzie.brick.config.impl.GeometrySection
import io.scottmckenzie.brick.config.impl.GridWeightsSection
import io.scottmckenzie.brick.config.impl.LayoutConfigSection


// Fills in every value a partial config leaves out: a value comes from the
// binding (for a repeat), then the layout, then the global config, then
// ConfigDefaults.
object ConfigResolver {
    // [config] resolved for no orientation and for every orientation.
    fun resolve(config: PartialConfigType): ConfigResolveResultType {
        ConfigChecks.problem(config)?.let { return ConfigResolveResultType.Failed(it) }
        fun layoutsFor(orientation: OrientationType?) = config.layouts.map {
            resolved(it, config.globalLayoutsConfig, config.globalLayoutsConfigWhen, orientation)
        }
        return ConfigResolveResultType.Resolved(
            ConfigType(
                layouts = layoutsFor(null),
                hostFieldRules = config.hostFieldRules,
                layoutsByOrientation = OrientationType.entries.associateWith(::layoutsFor),
            ),
        )
    }

    // [layout] resolved over [global], for [orientation]. [globalWhen] holds
    // the global overrides; none apply to a null orientation.
    fun resolveLayout(
        layout: PartialLayoutType,
        global: PartialLayoutConfigType,
        globalWhen: Map<OrientationType, PartialLayoutConfigType> = emptyMap(),
        orientation: OrientationType? = null,
    ): LayoutResolveResultType {
        val problem = ConfigChecks.globalProblem(global, globalWhen)
            ?: ConfigChecks.layoutProblem(layout, global, globalWhen, listOf(orientation))
        if (problem != null) return LayoutResolveResultType.Failed(problem)
        return LayoutResolveResultType.Resolved(resolved(layout, global, globalWhen, orientation))
    }

    private fun resolved(
        layout: PartialLayoutType,
        global: PartialLayoutConfigType,
        globalWhen: Map<OrientationType, PartialLayoutConfigType>,
        orientation: OrientationType?,
    ): LayoutType {
        val merged = LayoutConfigSection.mergedFor(layout, global, globalWhen, orientation)
        val config = LayoutConfigSection.resolve(merged)
        return LayoutType(
            name = layout.name,
            config = config,
            geometry = GeometrySection.resolve(merged.geometry),
            gridWeights = GridWeightsSection.resolve(merged.gridWeights, layout.cells.size, layout.cells.first().size),
            cells = CellsSection.resolve(layout.cells, config.repeat),
            buffer = layout.buffer,
        )
    }
}
