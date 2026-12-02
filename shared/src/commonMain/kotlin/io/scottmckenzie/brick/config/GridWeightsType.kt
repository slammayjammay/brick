package io.scottmckenzie.brick.config

data class GridWeightsType(
    val rowWeights: List<Float>,
    val colWeights: List<Float>,
) {
    // As a partial value that sets every field.
    fun toPartial() = PartialGridWeightsType(rowWeights, colWeights)
}
