package io.scottmckenzie.brick.config

data class PartialConfigType(
    val globalLayoutsConfig: PartialLayoutConfigType,
    // In the order the config file lists them.
    val layouts: List<PartialLayoutType>,
    val hostFieldRules: List<HostFieldRuleType> = emptyList(),
    val globalLayoutsConfigWhen: Map<OrientationType, PartialLayoutConfigType> = emptyMap(),
) {
    // When two layouts share a name, the last of them.
    val layoutsByName: Map<String, PartialLayoutType> = layouts.associateBy { it.name }
}
