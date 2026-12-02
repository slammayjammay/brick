package io.scottmckenzie.brick.uilocalization.impl

import io.scottmckenzie.brick.applanguage.LanguagePlural
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.TranslationType
import io.scottmckenzie.brick.userlocale.LocaleStringType
import io.scottmckenzie.brick.userlocale.PluralCategory


// Turns DisplayText into text from [translation].
internal class TranslationText(
    private val translation: TranslationType,
    private val pluralCategory: (count: Int) -> PluralCategory? = {
        LanguagePlural.category(translation.language, it)
    },
) {
    fun text(text: DisplayText): String = when (text) {
        is DisplayText.Plain -> text.text
        is DisplayText.Resource -> when (val entry = translation.strings[text.key]) {
            null -> text.key
            is LocaleStringType.Text -> Placeholders.fill(entry.text, args(text.args))
            is LocaleStringType.Plural -> Placeholders.fill(entry.forms.getValue(PluralCategory.OTHER), args(text.args))
        }
        is DisplayText.Plural -> when (val entry = translation.strings[text.key]) {
            null -> text.key
            is LocaleStringType.Text -> Placeholders.fill(entry.text, args(text.args))
            is LocaleStringType.Plural -> {
                val form = pluralCategory(text.count)?.let { entry.forms[it] } ?: entry.forms.getValue(PluralCategory.OTHER)
                Placeholders.fill(form, args(text.args))
            }
        }
    }

    private fun args(args: List<Any>): List<Any> = args.map { if (it is DisplayText) text(it) else it }
}
