package io.scottmckenzie.brick.systemkeyboard.impl

import io.scottmckenzie.brick.config.GeometryType
import io.scottmckenzie.brick.config.GridWeightsType
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.savedconfig.ConfigSourceType

// The open resizer: [layout] as the keyboard showed it, the size Reset moves
// back to, and where its size is saved.
internal data class ResizerStateType(
    val layout: LayoutType,
    val resetGeometry: GeometryType,
    val resetGridWeights: GridWeightsType,
    val source: ConfigSourceType,
    val orientation: OrientationType?,
)
