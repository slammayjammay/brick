package io.scottmckenzie.brick.gesture

class GestureSetType private constructor(
    private val gestures: Map<GestureType, RepeatType?>,
    private val holdsAnywhere: Boolean,
) {
    constructor(gestures: Map<GestureType, RepeatType?>) : this(gestures, holdsAnywhere = false)

    constructor(paths: Set<GestureType>) : this(paths.associateWith { null })

    fun continuesIntoHold(path: GestureType): Boolean =
        holdsAnywhere || gestures.keys.any {
            it.size > path.size &&
                it[path.size] == DirectionType.Hold &&
                it.subList(0, path.size) == path
        }

    fun repeatFor(path: GestureType): RepeatType? = gestures[path]

    companion object {
        val HOLD_ANYWHERE = GestureSetType(emptyMap(), holdsAnywhere = true)
    }
}
