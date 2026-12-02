package io.scottmckenzie.brick.config

data class PartialGridWeightsType(
    val rowWeights: List<Float>? = null,
    val colWeights: List<Float>? = null,
)
