package io.scottmckenzie.brick.config

// [start] is the top-left cell of the box and [end] the bottom-right.
data class LayoutBufferType(
    val start: CellPositionType,
    val end: CellPositionType,
)
