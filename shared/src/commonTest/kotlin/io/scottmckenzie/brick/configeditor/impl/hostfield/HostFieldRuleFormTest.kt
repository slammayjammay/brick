package io.scottmckenzie.brick.configeditor.impl.hostfield

import io.scottmckenzie.brick.command.BrickCommandSequenceType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.HostFieldRuleType
import io.scottmckenzie.brick.fieldtraits.FieldTraitsFilterType
import io.scottmckenzie.brick.fieldtraits.FieldKindType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HostFieldRuleFormTest {

    @Test fun `a rule survives a round trip through the form`() {
        val rule = HostFieldRuleType(
            name = "numbers",
            filter = FieldTraitsFilterType(kind = FieldKindType.entries.first()),
            command = ImeCommandType.SwitchLayout("numbers", null),
        )
        assertEquals(rule, HostFieldRuleForm.of(rule).toRule())
    }

    @Test fun `a new rule needs a name before applying`() {
        val form = HostFieldRuleForm.of(null)
        assertFalse(form.canApply)
        assertTrue(form.copy(name = "x").canApply)
    }

    @Test fun `a rule with no commands survives a round trip through the form`() {
        val rule = HostFieldRuleType("quiet", FieldTraitsFilterType(), BrickCommandSequenceType(emptyList()))
        assertEquals(rule, HostFieldRuleForm.of(rule).toRule())
    }
}
