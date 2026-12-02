package io.scottmckenzie.brick.configeditor.impl.command

import io.scottmckenzie.brick.command.CommandNameType
import io.scottmckenzie.brick.command.CommandText
import io.scottmckenzie.brick.command.DEFAULT_MOVE_Y
import io.scottmckenzie.brick.command.ImeCommandType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AddCommandFormTest {

    @Test fun `a command with no fields can save right away`() {
        val form = AddCommandForm.of(CommandNameType.Backspace)
        assertTrue(form.canSave)
        assertEquals(CommandText.emit(ImeCommandType.Backspace), form.commandText())
    }

    @Test fun `a required field must be filled before saving`() {
        val form = AddCommandForm.of(CommandNameType.Insert)
        assertFalse(form.canSave)

        val filled = form.withValue("text", CommandFieldValueType.StringValue("hi"))
        assertTrue(filled.canSave)
        assertEquals(CommandText.emit(ImeCommandType.Insert("hi")), filled.commandText())
    }

    @Test fun `fields start at their prefill`() {
        val form = AddCommandForm.of(CommandNameType.CursorMove)
        assertEquals(CommandFieldValueType.StringValue(DEFAULT_MOVE_Y.toString()), form.values.getValue("y"))
    }
}
