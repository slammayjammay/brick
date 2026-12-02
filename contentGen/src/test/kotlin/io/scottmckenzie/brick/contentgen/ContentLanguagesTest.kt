package io.scottmckenzie.brick.contentgen

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ContentLanguagesTest {

    @Test
    fun `default language uses the plain values folder`() {
        assertEquals("values", ContentLanguages.valuesFolder("en"))
    }

    @Test
    fun `language without region keeps its tag`() {
        assertEquals("values-es", ContentLanguages.valuesFolder("es"))
    }

    @Test
    fun `region gets an r prefix`() {
        assertEquals("values-pt-rBR", ContentLanguages.valuesFolder("pt-BR"))
    }

    @Test
    fun `folder named the Compose way is rejected`() {
        assertFailsWith<IllegalArgumentException> { ContentLanguages.valuesFolder("pt-rBR") }
    }
}
