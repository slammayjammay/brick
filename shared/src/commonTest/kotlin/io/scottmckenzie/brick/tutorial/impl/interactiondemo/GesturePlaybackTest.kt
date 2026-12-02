package io.scottmckenzie.brick.tutorial.impl.interactiondemo

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.brickcore.BrickCore
import io.scottmckenzie.brick.brickcore.ONE_KEY_CONFIG
import io.scottmckenzie.brick.gesture.DirectionType.Down
import io.scottmckenzie.brick.gesture.DirectionType.Hold
import io.scottmckenzie.brick.gesture.DirectionType.Left
import io.scottmckenzie.brick.gesture.DirectionType.Right
import io.scottmckenzie.brick.gesture.DirectionType.Up
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.gesture.GestureType
import io.scottmckenzie.brick.tutorial.impl.demokeyboard.DemoKeyboard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString

// Runs gestures on the shipped config with the default motion. A bare core
// shows the path the real gesture detection finds; an editor shows what the
// gesture types.
class GesturePlaybackTest {

    private val config: ConfigType by lazy {
        parseAndResolveOrThrow(SystemFileSystem.source(Path("src/commonMain/composeResources/files/config.toml")).buffered().readString())
    }

    private val core: BrickCore by lazy {
        BrickCore(ONE_KEY_CONFIG).also {
            it.load(config)
            it.switchLayout("az")
        }
    }

    private fun demo(row: Int, col: Int, gesture: GestureType) =
        GesturePlayback(core.state, core::onInput, row, col, gesture)

    private fun pathAt(row: Int, col: Int) = core.state.value.tracker.at(row, col)?.path

    // Asserts the demo detects [gesture] on the key, and that the key binds it
    // to [label].
    private fun assertDetects(label: String, row: Int, col: Int, gesture: GestureType) {
        val demo = demo(row, col, gesture)
        demo.seek(demo.durationMs - 1)
        assertEquals(gesture, pathAt(row, col))
        assertEquals(label, core.state.value.gesturesAt(row, col)[gesture]?.label)
    }

    @Test fun `a tap`() = assertDetects("h", 0, 0, emptyList())

    @Test fun `a swipe up`() = assertDetects("u", 1, 0, listOf(Up))

    @Test fun `a swipe right`() = assertDetects("e", 1, 0, listOf(Right))

    @Test fun `a swipe down`() = assertDetects("o", 1, 0, listOf(Down))

    @Test fun `a swipe left`() = assertDetects("i", 1, 0, listOf(Left))

    @Test fun `a reversal`() = assertDetects("b", 1, 1, listOf(Right, Left))

    @Test fun `three directions`() = assertDetects("qu", 0, 1, listOf(Left, Up, Right))

    @Test fun `a hold`() = assertDetects("Ⓢ", 0, 2, listOf(Left, Down, Hold, Left))

    @Test fun `a key in the short bottom row`() = assertDetects("⇧", 2, 0, listOf(Up))

    @Test fun `a gesture the key does not bind is still detected as given`() {
        val demo = demo(1, 0, listOf(Right, Up))
        demo.seek(demo.durationMs - 1)
        assertEquals(listOf(Right, Up), pathAt(1, 0))
    }

    @Test fun `stepping frame by frame detects the same path as one jump`() {
        val demo = demo(1, 1, listOf(Right, Left))
        var timeMs = 0L
        while (timeMs < demo.durationMs - 1) {
            demo.seek(timeMs)
            timeMs += 16
        }
        demo.seek(demo.durationMs - 1)
        assertEquals(listOf(Right, Left), pathAt(1, 1))
    }

    @Test fun `nothing is pressed and the finger is up before the press`() {
        val demo = demo(1, 0, listOf(Right))
        demo.seek(-1)
        assertNull(pathAt(1, 0))
        assertNull(demo.finger.value)
    }

    @Test fun `the press shows the key pressed with the finger at the center`() {
        val demo = demo(1, 0, listOf(Right))
        demo.seek(0)
        assertEquals(emptyList(), pathAt(1, 0))
        assertEquals(FingerOffsetType(0f, 0f), demo.finger.value)
    }

    @Test fun `lifting releases the key and hides the finger`() {
        val demo = demo(1, 0, listOf(Right))
        demo.seek(demo.durationMs)
        assertTrue(core.state.value.tracker.active.isEmpty())
        assertNull(demo.finger.value)
    }

    @Test fun `seeking back is refused`() {
        val demo = demo(1, 0, listOf(Right))
        demo.seek(100)
        assertFailsWith<IllegalArgumentException> { demo.seek(99) }
    }

    @Test fun `a cell outside the layout plays nothing`() {
        val demo = demo(5, 0, listOf(Right))
        assertEquals(0L, demo.durationMs)
        demo.seek(0)
        demo.seek(1000)
        assertTrue(core.state.value.tracker.active.isEmpty())
        assertNull(demo.finger.value)
    }

    // An editor on the shipped config, typing into [text] with the cursor at
    // its end.
    private class Typing(config: ConfigType, text: String = "") {
        private val keyboard = DemoKeyboard(CoroutineScope(Dispatchers.Unconfined), config)
        val textState = keyboard.textState.also { it.setTextAndPlaceCursorAtEnd(text) }
        val editor = keyboard.editor

        fun play(row: Int, col: Int, gesture: GestureType, untilMs: Long? = null) {
            val demo = GesturePlayback(editor.state, editor::onInput, row, col, gesture)
            demo.seek(untilMs ?: demo.durationMs)
        }
    }

    @Test fun `a played gesture types`() {
        val typing = Typing(config)
        typing.play(1, 0, listOf(Up, Down))
        assertEquals("y", typing.textState.text.toString())
    }

    @Test fun `nothing is typed before the finger lifts`() {
        val typing = Typing(config)
        typing.play(1, 0, emptyList(), untilMs = 1)
        assertEquals("", typing.textState.text.toString())
    }

    @Test fun `a played gesture switches layouts`() {
        val typing = Typing(config)
        typing.play(0, 2, emptyList())
        assertEquals("numbers", typing.editor.state.value.activeLayout?.name)
    }

    @Test fun `a sequence types across a one-shot uppercase layout`() {
        val typing = Typing(config)
        typing.play(2, 0, listOf(Up))
        typing.play(0, 0, emptyList())
        typing.play(1, 0, listOf(Left))
        typing.play(0, 2, emptyList())
        typing.play(0, 0, listOf(Up))
        assertEquals("Hi!", typing.textState.text.toString())
    }

    @Test fun `resting on a repeating key repeats it, and lifting adds nothing`() {
        val text = "abcdefghijklmnopqrstuvwxyz"
        val typing = Typing(config, text)
        var ticks = 0
        val demo = GesturePlayback(typing.editor.state, { row, col, input ->
            if (input is GestureEventType.RepeatTick) ticks++
            typing.editor.onInput(row, col, input)
        }, 1, 2, listOf(Hold))
        demo.seek(demo.durationMs)
        assertTrue(ticks > 1, "expected several repeats, got $ticks")
        assertEquals(text.length - ticks, typing.textState.text.length)
    }
}
