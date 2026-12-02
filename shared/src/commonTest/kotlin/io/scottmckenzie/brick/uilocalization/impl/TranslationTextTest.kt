package io.scottmckenzie.brick.uilocalization.impl

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.TranslationType
import io.scottmckenzie.brick.userlocale.LocaleStringType
import io.scottmckenzie.brick.userlocale.PluralCategory
import kotlin.test.Test
import kotlin.test.assertEquals

class TranslationTextTest {

    private val rows = LocaleStringType.Plural(
        mapOf(PluralCategory.ONE to "%1\$s Zeile", PluralCategory.OTHER to "%1\$s Zeilen"),
    )

    private fun text(category: PluralCategory?) = TranslationText(
        translation = TranslationType(
            language = "de",
            strings = mapOf(
                "greeting" to LocaleStringType.Text("Hallo %1\$s, %2\$d"),
                "name" to LocaleStringType.Text("Ana"),
                "rows" to rows,
            ),
        ),
        pluralCategory = { category },
    )

    @Test
    fun `text fills placeholders with args in order`() {
        assertEquals("Hallo Ana, 3", text(null).text(DisplayText.Resource("greeting", listOf("Ana", 3))))
    }

    @Test
    fun `placeholder without an arg stays as written`() {
        assertEquals("Hallo Ana, %2\$d", text(null).text(DisplayText.Resource("greeting", listOf("Ana"))))
    }

    @Test
    fun `arg that is display text uses the translation`() {
        val greeting = DisplayText.Resource("greeting", listOf(DisplayText.Resource("name"), 3))
        assertEquals("Hallo Ana, 3", text(null).text(greeting))
    }

    @Test
    fun `plural uses the form for the count's category`() {
        assertEquals("1 Zeile", text(PluralCategory.ONE).text(DisplayText.Plural("rows", 1, listOf(1))))
    }

    @Test
    fun `plural uses other when the file lacks the category's form`() {
        assertEquals("2 Zeilen", text(PluralCategory.FEW).text(DisplayText.Plural("rows", 2, listOf(2))))
    }

    @Test
    fun `plural uses other when the platform has no category`() {
        assertEquals("1 Zeilen", text(null).text(DisplayText.Plural("rows", 1, listOf(1))))
    }
}
