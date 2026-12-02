package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.config.KeybindingType
import io.scottmckenzie.brick.gesture.GestureType

// The keys being pressed: what draws the press look and the swipe popup.
data class BrickTracker(
    val active: List<ActiveBrickType> = emptyList(),
) {
    val overlay: ActiveBrickType? get() = active.lastOrNull()

    fun at(row: Int, col: Int): ActiveBrickType? =
        active.firstOrNull { it.row == row && it.col == col }

    fun withPath(
        row: Int,
        col: Int,
        path: GestureType,
        gestures: Map<GestureType, KeybindingType>,
    ): BrickTracker {
        val updated = ActiveBrickType(row = row, col = col, path = path, gestures = gestures)
        return if (at(row, col) == null) {
            copy(active = active + updated)
        } else {
            copy(active = active.map { if (it.row == row && it.col == col) updated else it })
        }
    }

    fun without(row: Int, col: Int): BrickTracker =
        copy(active = active.filterNot { it.row == row && it.col == col })
}
