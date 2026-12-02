package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.gesture.GestureType

// Where in a config a problem is.
sealed interface ConfigPlaceType {
    // The config as a whole.
    data object Config : ConfigPlaceType

    // The global layouts config, or its override for [orientation].
    data class GlobalConfig(val orientation: OrientationType?) : ConfigPlaceType

    // [layout]'s own config, or its override for [orientation].
    data class LayoutConfig(val layout: String, val orientation: OrientationType?) : ConfigPlaceType

    // [layout] as a whole. [orientation] is set when only the layout merged
    // for that orientation has the problem.
    data class Layout(val layout: String, val orientation: OrientationType?) : ConfigPlaceType

    // The binding for [gesture] on the key at [row], [col] of [layout].
    data class Binding(val layout: String, val row: Int, val col: Int, val gesture: GestureType) : ConfigPlaceType
}
