package io.scottmckenzie.brick.brickui

import io.scottmckenzie.brick.config.KeybindingType
import io.scottmckenzie.brick.config.LayoutConfigType
import io.scottmckenzie.brick.gesture.GesturePress
import io.scottmckenzie.brick.gesture.GestureSetType
import io.scottmckenzie.brick.gesture.GestureType

// A press on a key, using [config] as it is at the down. It takes positions in
// dp.
object BrickKeyPress {
    fun of(
        config: LayoutConfigType,
        gestures: Map<GestureType, KeybindingType>,
    ): GesturePress = GesturePress(
        threshold = config.gestureThreshold.toFloat(),
        holdDelayMs = config.holdDelayMs,
        gestures = GestureSetType(gestures.mapValues { it.value.repeat }),
    )
}
