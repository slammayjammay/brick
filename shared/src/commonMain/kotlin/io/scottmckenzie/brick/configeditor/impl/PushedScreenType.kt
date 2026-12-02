package io.scottmckenzie.brick.configeditor.impl

import io.scottmckenzie.brick.config.CellPositionType

// A config editor screen opened on top of a dropdown screen, or on top of
// another of these.
internal sealed interface PushedScreenType {
    data class Config(val target: EditTargetType) : PushedScreenType
    data class Theme(val target: EditTargetType) : PushedScreenType
    data class Grid(val layoutName: String) : PushedScreenType
    data class Buffer(val layoutName: String) : PushedScreenType
    data class GeometryDialog(val target: EditTargetType) : PushedScreenType
    data object AddLayoutDialog : PushedScreenType
    // [target] is the override picked in its dropdown.
    data class Overrides(val target: EditTargetType) : PushedScreenType
    data class Cell(val layoutName: String, val position: CellPositionType) : PushedScreenType
    // [index] is the rule's position in the rule list, null for a new rule.
    data class Rule(val index: Int?) : PushedScreenType
    data object RawToml : PushedScreenType
}
