package io.scottmckenzie.brick.contentgen

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith

class StringKeysWriterTest {

    @Test
    fun `each key becomes a constant holding itself`() {
        val source = StringKeysWriter.write(setOf("button_back"))
        assertContains(source, "internal object Strings {\n    const val `button_back` = \"button_back\"\n}\n")
    }

    @Test
    fun `key with uppercase letters is rejected`() {
        assertFailsWith<IllegalArgumentException> { StringKeysWriter.write(setOf("Button")) }
    }

    @Test
    fun `key starting with a digit is rejected`() {
        assertFailsWith<IllegalArgumentException> { StringKeysWriter.write(setOf("1_button")) }
    }
}
