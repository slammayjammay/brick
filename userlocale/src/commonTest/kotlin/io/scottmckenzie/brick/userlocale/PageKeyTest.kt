package io.scottmckenzie.brick.userlocale

import kotlin.test.Test
import kotlin.test.assertEquals

class PageKeyTest {

    @Test
    fun `slashes and hyphens become underscores`() {
        assertEquals("content_find_char_tutorial_reference", PageKey.of("find-char/tutorial-reference.md"))
    }
}
