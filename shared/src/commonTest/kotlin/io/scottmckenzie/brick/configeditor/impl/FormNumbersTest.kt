package io.scottmckenzie.brick.configeditor.impl

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.DisplayTextException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class FormNumbersTest {

    @Test fun `wholeNumber parses a plain integer`() {
        assertEquals(20L, FormNumbers.wholeNumber("20", "editor_field_repeat_delay"))
    }

    @Test fun `wholeNumber rejects a fractional value and names the field`() {
        val error = assertFailsWith<DisplayTextException> {
            FormNumbers.wholeNumber("20.5", "editor_field_repeat_delay")
        }
        assertEquals(
            DisplayText.Resource(
                "editor_whole_number_invalid",
                listOf(DisplayText.Resource("editor_field_repeat_delay"), "20.5"),
            ),
            error.text,
        )
    }

    @Test fun `wholeNumber rejects non-numeric text`() {
        assertFailsWith<IllegalArgumentException> { FormNumbers.wholeNumber("soon", "editor_field_repeat_delay") }
    }

    @Test fun `optionalWholeNumber is null for a blank box`() {
        assertNull(FormNumbers.optionalWholeNumber(" ", "editor_field_repeat_delay"))
    }

    @Test fun `number parses a decimal`() {
        assertEquals(0.5f, FormNumbers.number("0.5", "editor_field_repeat_delay"))
    }

    @Test fun `number rejects non-numeric text and names the field`() {
        val error = assertFailsWith<DisplayTextException> {
            FormNumbers.number("wide", "editor_field_overlay_right")
        }
        assertEquals(
            DisplayText.Resource(
                "editor_number_invalid",
                listOf(DisplayText.Resource("editor_field_overlay_right"), "wide"),
            ),
            error.text,
        )
    }
}
