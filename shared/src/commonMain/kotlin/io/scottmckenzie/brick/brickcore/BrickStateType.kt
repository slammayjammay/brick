package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.config.KeybindingType
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.gesture.GestureType
import io.scottmckenzie.brick.key.ModifierKeyType

data class BrickStateType(
    // The layout being drawn.
    val activeLayout: LayoutType,
    val armedModifiers: Set<ModifierKeyType> = emptySet(),
    val notification: NotifierType? = null,
    // The pressed keys and their swipe paths. A key is pressed exactly when
    // it is in here.
    val tracker: BrickTracker = BrickTracker(),
) {
    // The key's bindings in the active layout, or none when the key does not
    // exist in it.
    fun gesturesAt(row: Int, col: Int): Map<GestureType, KeybindingType> =
        activeLayout.cells.getOrNull(row)?.getOrNull(col)?.gestures ?: emptyMap()

    fun showsPressed(row: Int, col: Int): Boolean = tracker.at(row, col) != null
}
