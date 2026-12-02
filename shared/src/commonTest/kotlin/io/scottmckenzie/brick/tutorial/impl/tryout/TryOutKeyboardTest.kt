package io.scottmckenzie.brick.tutorial.impl.tryout

import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.textfield.InMemoryClipboard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val CONFIG_TOML = """
    [layouts.main.cells.r0c0]
    center = "d"
"""

class TryOutKeyboardTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)

    private fun TryOutKeyboard.tap() {
        keyboard.onInput(0, 0, GestureEventType.Started)
        keyboard.onInput(0, 0, GestureEventType.Released(emptyList()))
    }

    @Test
    fun typesIntoItsOwnText() {
        val tryOut = TryOutKeyboard(scope, InMemoryClipboard(), parseAndResolveOrThrow(CONFIG_TOML), null, emptyList())

        tryOut.tap()

        assertEquals("d", tryOut.textState.text.toString())
        assertNull(tryOut.keyboard.state.value.notification)
    }

    @Test
    fun showsTheLoadNotices() {
        val notice = DisplayText.Plain("fell back")
        val tryOut = TryOutKeyboard(scope, InMemoryClipboard(), parseAndResolveOrThrow(CONFIG_TOML), null, listOf(notice))

        assertEquals(notice, tryOut.keyboard.state.value.notification?.message)
    }
}
