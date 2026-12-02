package io.scottmckenzie.brick.brickcore.impl

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.textfield.FakeTextEditor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FieldReaderTest {

    private val editor = FakeTextEditor("hello")
    private val notices = mutableListOf<DisplayText>()
    private val reader = FieldReader { notices += it }

    @Test fun `a read returns the field and notifies nothing`() {
        assertEquals("hello", reader.read(editor)?.text)
        assertTrue(notices.isEmpty())
    }

    @Test fun `a failed read returns null and notifies once`() {
        editor.readThrows = true
        assertNull(reader.read(editor))
        assertEquals(listOf<DisplayText>(DisplayText.Resource("keyboard_notice_read_failed")), notices)
    }
}
