package io.scottmckenzie.brick.config

data class PartialLayoutType(
    val name: String,
    val config: PartialLayoutConfigType = PartialLayoutConfigType(),
    val cells: PartialLayoutCellsType,
    val buffer: LayoutBufferType? = null,
    val configWhen: Map<OrientationType, PartialLayoutConfigType> = emptyMap(),
)
