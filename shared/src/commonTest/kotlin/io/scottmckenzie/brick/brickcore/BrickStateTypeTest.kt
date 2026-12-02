package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialKeybindingType
import io.scottmckenzie.brick.config.PartialLayoutType
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.gesture.GestureType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.localization.DisplayText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// What BrickKeyUI reads from the state: its pressed look. It redraws only
// when that changes.
class BrickStateTypeTest {

    private val bound = PartialKeyCellType(mapOf(emptyList<DirectionType>() to PartialKeybindingType("", ImeCommandType.Tab)))
    private val layout = resolvedLayout(
        PartialLayoutType(name = "main", cells = listOf(listOf(bound, bound, PartialKeyCellType()))),
    )
    private val idle = BrickStateType(activeLayout = layout)

    private fun BrickStateType.slice(row: Int, col: Int) = showsPressed(row, col)
    private fun BrickStateType.press(row: Int, col: Int, path: GestureType = emptyList()) =
        copy(tracker = tracker.withPath(row, col, path, gesturesAt(row, col)))

    @Test fun `a key's own press changes its slice`() {
        assertFalse(idle.showsPressed(0, 0))
        assertTrue(idle.press(0, 0).showsPressed(0, 0))
    }

    @Test fun `another key's press and swipe leave a key's slice alone`() {
        val pressed = idle.press(0, 1)
        val swiped = idle.press(0, 1, listOf(DirectionType.Up))
        assertEquals(idle.slice(0, 0), pressed.slice(0, 0))
        assertEquals(idle.slice(0, 0), swiped.slice(0, 0))
    }

    @Test fun `a swipe on a held key leaves its slice alone`() {
        val held = idle.press(0, 0)
        assertEquals(held.slice(0, 0), held.press(0, 0, listOf(DirectionType.Up)).slice(0, 0))
    }

    @Test fun `armed modifiers and notices leave a key's slice alone`() {
        val changed = idle.copy(
            armedModifiers = setOf(ModifierKeyType.ShiftLeft),
            notification = NotifierType(0, DisplayText.Plain("hi")),
        )
        assertEquals(idle.slice(0, 0), changed.slice(0, 0))
    }

    @Test fun `a key with no bindings looks pressed too`() {
        assertTrue(idle.press(0, 2).showsPressed(0, 2))
    }
}
