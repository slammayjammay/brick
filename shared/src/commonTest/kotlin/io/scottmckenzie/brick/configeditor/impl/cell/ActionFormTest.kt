package io.scottmckenzie.brick.configeditor.impl.cell

import io.scottmckenzie.brick.command.BrickCommandSequenceType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.PartialKeybindingType
import io.scottmckenzie.brick.config.PartialRepeatType
import io.scottmckenzie.brick.localization.DisplayTextException
import io.scottmckenzie.brick.localization.flat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ActionFormTest {

    @Test fun `a binding survives a round trip through the form`() {
        val binding = PartialKeybindingType("a", ImeCommandType.Insert("a"), PartialRepeatType(300, 50))
        assertEquals(binding, ActionForm.of(binding).toBinding())
    }

    @Test fun `a binding with no commands survives a round trip through the form`() {
        val binding = PartialKeybindingType("", BrickCommandSequenceType(emptyList()))
        assertEquals(binding, ActionForm.of(binding).toBinding())
    }

    @Test fun `blank repeat boxes use the layout default`() {
        val form = ActionForm(commands = listOf("a"), repeatEnabled = true)
        assertEquals(PartialRepeatType(null, null), form.toBinding().repeat)
    }

    @Test fun `a repeat box that is not a whole number names the box`() {
        val form = ActionForm(commands = listOf("a"), repeatEnabled = true, repeatDelay = "soon")
        val error = assertFailsWith<DisplayTextException> { form.toBinding() }
        assertTrue(error.text.flat().contains("editor_field_repeat_delay"), error.text.flat())
    }
}
