package io.scottmckenzie.brick.config

data class ConfigType(
    // In the order the config file lists them, with no orientation override
    // applied.
    val layouts: List<LayoutType>,
    val hostFieldRules: List<HostFieldRuleType>,
    // [layouts] with each orientation's overrides applied, in the same order.
    val layoutsByOrientation: Map<OrientationType, List<LayoutType>> =
        OrientationType.entries.associateWith { layouts },
) {
    val layoutsByName: Map<String, LayoutType> = layouts.associateBy { it.name }

    private val orientedLayoutsByName: Map<OrientationType, Map<String, LayoutType>> =
        layoutsByOrientation.mapValues { (_, oriented) -> oriented.associateBy { it.name } }

    init {
        require(layouts.isNotEmpty()) { "a config must have at least one layout" }
        require(layoutsByName.size == layouts.size) { "every layout must have its own name" }
        require(layoutsByOrientation.keys == OrientationType.entries.toSet()) {
            "every orientation must have its layouts"
        }
        val names = layouts.map { it.name }
        require(layoutsByOrientation.values.all { oriented -> oriented.map { it.name } == names }) {
            "every orientation must have the same layouts, in the same order"
        }
    }

    fun layoutsByNameFor(orientation: OrientationType?): Map<String, LayoutType> =
        orientation?.let(orientedLayoutsByName::getValue) ?: layoutsByName
}
