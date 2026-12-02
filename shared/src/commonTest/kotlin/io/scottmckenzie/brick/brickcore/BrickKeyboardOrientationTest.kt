package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.textfield.FakeTextEditor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals

private val CONFIG = """
    [layouts.az.config.geometry]
    height = 0.5

    [layouts.az.config_when.orientation_landscape.geometry]
    height = 0.6

    [layouts.az.cells.r0c0]
    center = "a"
"""

class BrickKeyboardOrientationTest {

    private val keyboard = BrickKeyboard(
        ONE_KEY_CONFIG,
        CoroutineScope(Dispatchers.Unconfined),
        textEditor = FakeTextEditor(),
        systemActions = SystemActionsFake(),
    )

    private fun open(orientation: OrientationType?) {
        keyboard.setOrientation(orientation)
        keyboard.startInput(parseAndResolveOrThrow(CONFIG))
    }

    @Test fun `a rotation switches to the new orientation's config`() {
        open(OrientationType.PORTRAIT)
        assertEquals(0.5f, keyboard.state.value.activeLayout.geometry.height)

        keyboard.setOrientation(OrientationType.LANDSCAPE)

        assertEquals(0.6f, keyboard.state.value.activeLayout.geometry.height)
    }
}
