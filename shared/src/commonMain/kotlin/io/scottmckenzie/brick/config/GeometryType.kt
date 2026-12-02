package io.scottmckenzie.brick.config

data class GeometryType(
    val left: Float,
    val width: Float,
    val height: Float,
    val lift: Float,
) {
    // As a partial value that sets every field.
    fun toPartial() = PartialGeometryType(left, width, height, lift)
}
