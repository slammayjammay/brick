package io.scottmckenzie.brick.tutorial.impl.widget

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.gesture.DirectionType.Down
import io.scottmckenzie.brick.gesture.DirectionType.Right
import io.scottmckenzie.brick.gesture.DirectionType.Up
import io.scottmckenzie.brick.markdown.MarkdownWidgetTagType
import io.scottmckenzie.brick.tutorial.impl.interactiondemo.DemoStepType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class KeyboardWidgetTagTest {

    private fun tag(vararg values: Pair<String, String>, flags: Set<String> = emptySet()) =
        KeyboardWidgetTag.read(MarkdownWidgetTagType("Keyboard", values.toMap(), flags))

    @Test fun `a bare tag is a working keyboard`() {
        assertEquals(
            KeyboardWidgetTagType(
                init = emptyList(),
                steps = emptyList(),
                typing = null,
                still = false,
                withDisplay = false,
            ),
            tag(),
        )
    }

    @Test fun `commands run in number order, written as in the config`() {
        assertEquals(
            listOf(ImeCommandType.SwitchLayout("az_upper", revertAfter = null), ImeCommandType.Insert("a")),
            tag("c2" to "a", "c1" to "\$SwitchLayout:az_upper").init,
        )
    }

    @Test fun `play reads cells and gestures by their config names`() {
        assertEquals(
            listOf(
                DemoStepType(2, 0, listOf(Up)),
                DemoStepType(0, 0, emptyList()),
                DemoStepType(1, 0, listOf(Up, Down)),
            ),
            tag("play" to " r2c0:up  r0c0:center r1c0:up_down ").steps,
        )
    }

    @Test fun `still takes one step or none`() {
        assertEquals(
            listOf(DemoStepType(1, 0, listOf(Right))),
            tag("play" to "r1c0:right", flags = setOf("still")).steps,
        )
        assertEquals(emptyList(), tag(flags = setOf("still")).steps)
    }

    @Test fun `type keeps its text as written`() {
        assertEquals(" Hi, 1~ ", tag("type" to " Hi, 1~ ").typing)
    }

    @Test fun `withDisplay reads true and false`() {
        assertEquals(true, tag("withDisplay" to "true").withDisplay)
        assertEquals(false, tag("withDisplay" to "false").withDisplay)
    }

    @Test fun `a bad tag throws`() {
        assertFailsWith<IllegalArgumentException> { tag("c2" to "a") }
        assertFailsWith<IllegalArgumentException> { tag("c0" to "a") }
        assertFailsWith<IllegalArgumentException> { tag("c1" to "\$NotACommand") }
        assertFailsWith<IllegalArgumentException> { tag("extra" to "1") }
        assertFailsWith<IllegalArgumentException> { tag(flags = setOf("loop")) }
        assertFailsWith<IllegalArgumentException> { tag("play" to "") }
        assertFailsWith<IllegalArgumentException> { tag("play" to "r1c0") }
        assertFailsWith<IllegalArgumentException> { tag("play" to "x1c0:up") }
        assertFailsWith<IllegalArgumentException> { tag("play" to "r1c0:tap") }
        assertFailsWith<IllegalArgumentException> {
            tag("play" to "r1c0:up r1c0:down", flags = setOf("still"))
        }
        assertFailsWith<IllegalArgumentException> { tag("withDisplay" to "yes") }
        assertFailsWith<IllegalArgumentException> { tag("type" to "") }
        assertFailsWith<IllegalArgumentException> { tag("type" to "a\nb") }
        assertFailsWith<IllegalArgumentException> { tag("type" to "a\tb") }
        assertFailsWith<IllegalArgumentException> { tag("type" to "caf\u00e9") }
        assertFailsWith<IllegalArgumentException> { tag("type" to "a", "play" to "r1c0:up") }
        assertFailsWith<IllegalArgumentException> { tag("type" to "a", flags = setOf("still")) }
    }
}
