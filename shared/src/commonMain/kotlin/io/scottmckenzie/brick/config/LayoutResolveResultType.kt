package io.scottmckenzie.brick.config

sealed interface LayoutResolveResultType {
    data class Resolved(val layout: LayoutType) : LayoutResolveResultType
    data class Failed(val problem: ConfigProblemType) : LayoutResolveResultType
}
