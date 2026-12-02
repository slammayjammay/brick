package io.scottmckenzie.brick.config

data class LayoutType(
    val name: String,
    val config: LayoutConfigType,
    val geometry: GeometryType,
    val gridWeights: GridWeightsType,
    val cells: LayoutCellsType,
    val buffer: LayoutBufferType?,
)
