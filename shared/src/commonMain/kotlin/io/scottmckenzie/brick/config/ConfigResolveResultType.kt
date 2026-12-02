package io.scottmckenzie.brick.config

sealed interface ConfigResolveResultType {
    data class Resolved(val config: ConfigType) : ConfigResolveResultType
    data class Failed(val problem: ConfigProblemType) : ConfigResolveResultType
}
