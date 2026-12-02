package io.scottmckenzie.brick.tutorial.impl.typing

import io.scottmckenzie.brick.brickcore.KeyCommands
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.gesture.DirectionType.Down
import io.scottmckenzie.brick.gesture.DirectionType.Left
import io.scottmckenzie.brick.gesture.DirectionType.Right
import io.scottmckenzie.brick.gesture.DirectionType.Up
import io.scottmckenzie.brick.gesture.GestureType
import io.scottmckenzie.brick.tutorial.impl.demokeyboard.DemoKeyboard
import io.scottmckenzie.brick.tutorial.impl.interactiondemo.DemoStepType
import io.scottmckenzie.brick.tutorial.impl.interactiondemo.GesturePlayback
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString

// Plans typing on the shipped config.
class TypingPlannerTest {

    private val config: ConfigType by lazy {
        parseAndResolveOrThrow(SystemFileSystem.source(Path("src/commonMain/composeResources/files/config.toml")).buffered().readString())
    }

    private val planner by lazy { TypingPlanner(config) }

    private fun plan(text: String, init: List<BrickCommandType> = emptyList()) = planner.plan(init, text)

    private fun step(typed: String, layoutName: String = "az", sentence: String = "hello world") =
        planner.nextStep(sentence, typed, config.layoutsByName.getValue(layoutName))

    private fun gesture(layoutName: String, row: Int, col: Int, gesture: GestureType = emptyList()) =
        TypingWalkthroughStepType.Gesture(layoutName, DemoStepType(row, col, gesture))

    // What [steps] type when their finger motions play on a fresh keyboard
    // that runs [init] at startup.
    private fun played(steps: List<DemoStepType>, init: List<BrickCommandType> = emptyList()): String {
        val keyboard = DemoKeyboard(CoroutineScope(Dispatchers.Unconfined), config, init)
        val editor = keyboard.editor
        for (step in steps) {
            val demo = GesturePlayback(editor.state, editor::onInput, step.row, step.col, step.gesture)
            demo.seek(demo.durationMs)
        }
        return keyboard.textState.text.toString()
    }

    @Test fun `every printable ASCII character is typed by its played plan`() {
        for (char in ' '..'~') {
            assertEquals(char.toString(), played(plan(char.toString())), "typing '$char'")
        }
    }

    @Test fun `a mixed sentence is typed by its played plan`() {
        val text = "The QUICK brown fox; 1+1=2 isn't \"hard\"?"
        assertEquals(text, played(plan(text)))
    }

    @Test fun `the first key that types a character is used`() {
        assertEquals(listOf(DemoStepType(2, 0, emptyList())), plan(" "))
    }

    @Test fun `three capitals in a row use caps lock`() {
        assertEquals(
            listOf(
                DemoStepType(2, 0, listOf(Up, Left)),
                DemoStepType(0, 0, emptyList()),
                DemoStepType(1, 0, listOf(Right)),
                DemoStepType(1, 0, listOf(Up, Down)),
            ),
            plan("HEY"),
        )
    }

    @Test fun `the current layout types a character before the config order`() {
        assertEquals(
            listOf(
                DemoStepType(0, 2, emptyList()),
                DemoStepType(0, 0, emptyList()),
                DemoStepType(0, 0, listOf(Up)),
            ),
            plan("1!"),
        )
    }

    @Test fun `the plan starts where the startup commands leave the keyboard`() {
        val init = listOf(ImeCommandType.SwitchLayout("numbers", revertAfter = null))
        assertEquals(listOf(DemoStepType(0, 0, emptyList())), plan("1", init))
        assertEquals("ab1", played(plan("ab1", init), init))
    }

    @Test fun `a character no layout types throws`() {
        assertFailsWith<IllegalArgumentException> { plan("a\tb") }
    }

    @Test fun `nothing typed shows the first letter`() = assertEquals(gesture("az", 0, 0), step(""))

    @Test fun `a swiped letter`() = assertEquals(gesture("az", 1, 0, listOf(Right)), step("h"))

    @Test fun `typed case matters`() = assertEquals(gesture("az", 1, 2), step("H"))

    @Test fun `a space`() = assertEquals(gesture("az", 2, 0), step("hello"))

    @Test fun `a wrong letter shows backspace`() = assertEquals(gesture("az", 1, 2), step("hx"))

    @Test fun `a wrong letter before right ones shows backspace`() = assertEquals(gesture("az", 1, 2), step("xhello"))

    @Test fun `text past the sentence shows backspace`() = assertEquals(gesture("az", 1, 2), step("hello world!"))

    @Test fun `the whole sentence is done`() = assertEquals(TypingWalkthroughStepType.Done, step("hello world"))

    @Test fun `the whole sentence in another case is not done`() =
        assertEquals(gesture("az", 1, 2), step("Hello World"))

    @Test fun `a lowercase letter in the uppercase layout shows the abc tap`() =
        assertEquals(gesture("az_upper", 0, 2), step("", "az_upper"))

    @Test fun `an uppercase letter shows the shift swipe`() =
        assertEquals(gesture("az", 2, 0, listOf(Up)), step("", "az", sentence = "Hello"))

    @Test fun `an uppercase letter in the uppercase layout is shown there`() =
        assertEquals(gesture("az_upper", 0, 0), step("", "az_upper", sentence = "Hello"))

    @Test fun `a layout with its own backspace shows it`() =
        assertEquals(gesture("numbers", 2, 3), step("x", "numbers"))

    @Test fun `the symbols layout switch`() = assertEquals(gesture("symbols", 0, 6), step("", "symbols"))

    // From every layout, following the shown layout switches ends at a key
    // that is not one, which can only be the first letter.
    @Test fun `every layout leads to the first letter`() {
        for (start in config.layouts) {
            var layoutName = start.name
            val seen = mutableSetOf<String>()
            while (true) {
                assertTrue(seen.add(layoutName), "the layout switches from ${start.name} loop")
                val shown = assertIs<TypingWalkthroughStepType.Gesture>(step("", layoutName))
                val cell = config.layoutsByName.getValue(layoutName).cells[shown.step.row][shown.step.col]
                val action = cell.gestures.getValue(shown.step.gesture).action
                val switch = lastSwitch(action)
                if (switch == null) {
                    assertEquals("h", KeyCommands.insertedText(action, emptySet()), "the key reached from ${start.name}")
                    break
                }
                layoutName = switch.layoutName
            }
        }
    }
}
