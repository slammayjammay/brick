package io.scottmckenzie.brick.uilocalization

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.uilocalization.impl.StringResources
import io.scottmckenzie.brick.uilocalization.impl.TranslationText
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource



// Turns DisplayText into the text shown to the user: the active translation
// when there is one, otherwise the shipped text in the platform's language.
// A key with no text shows as the key itself.
object Localized {
    // The translation shown in place of the shipped text, or null for none.
    internal val translation = staticCompositionLocalOf<TranslationText?> { null }

    @Composable
    fun text(text: DisplayText): String {
        translation.current?.let { return it.text(text) }
        return when (text) {
            is DisplayText.Plain -> text.text
            is DisplayText.Resource -> {
                val args = text.args.map { if (it is DisplayText) text(it) else it }
                val resource = StringResources.find(text.key)
                if (resource == null) text.key else stringResource(resource, *args.toTypedArray())
            }
            is DisplayText.Plural -> {
                val args = text.args.map { if (it is DisplayText) text(it) else it }
                val resource = StringResources.findPlural(text.key)
                if (resource == null) text.key else pluralStringResource(resource, text.count, *args.toTypedArray())
            }
        }
    }

    @Composable
    fun text(key: String, vararg args: Any): String = text(DisplayText.Resource(key, args.toList()))

    // For code outside composition, e.g. a snackbar shown from a coroutine.
    // The returned function uses the translation active where it's remembered.
    @Composable
    fun rememberLoad(): suspend (DisplayText) -> String {
        val active = translation.current
        return remember(active) { { text -> active?.text(text) ?: load(text) } }
    }

    private suspend fun load(text: DisplayText): String = when (text) {
        is DisplayText.Plain -> text.text
        is DisplayText.Resource -> {
            val args = text.args.map { if (it is DisplayText) load(it) else it }
            val resource = StringResources.find(text.key)
            if (resource == null) text.key else getString(resource, *args.toTypedArray())
        }
        is DisplayText.Plural -> {
            val args = text.args.map { if (it is DisplayText) load(it) else it }
            val resource = StringResources.findPlural(text.key)
            if (resource == null) text.key else getPluralString(resource, text.count, *args.toTypedArray())
        }
    }
}
