package io.scottmckenzie.brick.gesture

sealed interface GestureEventType {
    data object Started : GestureEventType

    data class PathChanged(val path: GestureType) : GestureEventType

    data class RepeatTick(val path: GestureType) : GestureEventType

    data class Released(val path: GestureType) : GestureEventType

    data object Cancelled : GestureEventType
}
