package io.scottmckenzie.brick.fieldtraits

import android.text.InputType
import android.view.inputmethod.EditorInfo
import kotlin.test.Test
import kotlin.test.assertEquals

class EditorInfoReaderTest {

    private fun traits(inputType: Int, imeOptions: Int = 0) = EditorInfoReader.read(inputType, imeOptions)

    private val text = InputType.TYPE_CLASS_TEXT

    @Test fun `plain text field`() {
        assertEquals(
            FieldTraitsType(
                kind = FieldKindType.Text,
                enter = FieldEnterType.Default,
                capitalization = FieldCapitalizationType.None,
                lines = FieldLinesType.Single,
                visibility = FieldVisibilityType.Visible,
                platformExtras = emptySet(),
            ),
            traits(text),
        )
    }

    @Test fun `no type info leaves kind, capitalization, lines and visibility unknown`() {
        val t = traits(InputType.TYPE_NULL, EditorInfo.IME_ACTION_SEND)
        assertEquals(FieldKindType.Unknown, t.kind)
        assertEquals(FieldCapitalizationType.Unknown, t.capitalization)
        assertEquals(FieldLinesType.Unknown, t.lines)
        assertEquals(FieldVisibilityType.Unknown, t.visibility)
        assertEquals(FieldEnterType.Send, t.enter)
    }

    // --- kind ---

    @Test fun `email variations are email`() {
        assertEquals(FieldKindType.Email, traits(text or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS).kind)
        assertEquals(FieldKindType.Email, traits(text or InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS).kind)
    }

    @Test fun `uri variation is url`() =
        assertEquals(FieldKindType.Url, traits(text or InputType.TYPE_TEXT_VARIATION_URI).kind)

    @Test fun `other text variations are text`() =
        assertEquals(FieldKindType.Text, traits(text or InputType.TYPE_TEXT_VARIATION_PERSON_NAME).kind)

    @Test fun `number is integer, or decimal with the decimal flag`() {
        val number = InputType.TYPE_CLASS_NUMBER
        assertEquals(FieldKindType.Integer, traits(number).kind)
        assertEquals(FieldKindType.Integer, traits(number or InputType.TYPE_NUMBER_FLAG_SIGNED).kind)
        assertEquals(FieldKindType.Decimal, traits(number or InputType.TYPE_NUMBER_FLAG_DECIMAL).kind)
    }

    @Test fun `phone class is phone`() =
        assertEquals(FieldKindType.Phone, traits(InputType.TYPE_CLASS_PHONE).kind)

    @Test fun `datetime is integer with datetime extras`() {
        val datetime = InputType.TYPE_CLASS_DATETIME
        assertEquals(FieldKindType.Integer, traits(datetime).kind)
        assertEquals(setOf(FieldPlatformExtraType.AndroidDatetime), traits(datetime).platformExtras)
        assertEquals(
            setOf(FieldPlatformExtraType.AndroidDatetime, FieldPlatformExtraType.AndroidDate),
            traits(datetime or InputType.TYPE_DATETIME_VARIATION_DATE).platformExtras,
        )
        assertEquals(
            setOf(FieldPlatformExtraType.AndroidDatetime, FieldPlatformExtraType.AndroidTime),
            traits(datetime or InputType.TYPE_DATETIME_VARIATION_TIME).platformExtras,
        )
    }

    // --- visibility ---

    @Test fun `password variations are hidden`() {
        assertEquals(FieldVisibilityType.Hidden, traits(text or InputType.TYPE_TEXT_VARIATION_PASSWORD).visibility)
        assertEquals(FieldVisibilityType.Hidden, traits(text or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD).visibility)
        val pin = traits(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD)
        assertEquals(FieldKindType.Integer, pin.kind)
        assertEquals(FieldVisibilityType.Hidden, pin.visibility)
    }

    @Test fun `visible password variation is visible text`() {
        val t = traits(text or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD)
        assertEquals(FieldKindType.Text, t.kind)
        assertEquals(FieldVisibilityType.Visible, t.visibility)
    }

    // --- capitalization ---

    @Test fun `capitalization flags map to capitalization`() {
        assertEquals(
            FieldCapitalizationType.Sentences,
            traits(text or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES).capitalization,
        )
        assertEquals(
            FieldCapitalizationType.Words,
            traits(text or InputType.TYPE_TEXT_FLAG_CAP_WORDS).capitalization,
        )
        assertEquals(
            FieldCapitalizationType.Characters,
            traits(text or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS).capitalization,
        )
    }

    @Test fun `the strongest capitalization flag wins`() {
        assertEquals(
            FieldCapitalizationType.Characters,
            traits(text or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS)
                .capitalization,
        )
        assertEquals(
            FieldCapitalizationType.Words,
            traits(text or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
                .capitalization,
        )
    }

    // --- lines ---

    @Test fun `multi-line flag is multi`() =
        assertEquals(FieldLinesType.Multi, traits(text or InputType.TYPE_TEXT_FLAG_MULTI_LINE).lines)

    @Test fun `ime multi-line flag stays single with an extra`() {
        val t = traits(text or InputType.TYPE_TEXT_FLAG_IME_MULTI_LINE)
        assertEquals(FieldLinesType.Single, t.lines)
        assertEquals(setOf(FieldPlatformExtraType.AndroidImeMultiline), t.platformExtras)
    }

    // --- enter ---

    @Test fun `actions map to enter`() {
        assertEquals(FieldEnterType.Default, traits(text, EditorInfo.IME_ACTION_UNSPECIFIED).enter)
        assertEquals(FieldEnterType.Default, traits(text, EditorInfo.IME_ACTION_NONE).enter)
        assertEquals(FieldEnterType.Go, traits(text, EditorInfo.IME_ACTION_GO).enter)
        assertEquals(FieldEnterType.Search, traits(text, EditorInfo.IME_ACTION_SEARCH).enter)
        assertEquals(FieldEnterType.Send, traits(text, EditorInfo.IME_ACTION_SEND).enter)
        assertEquals(FieldEnterType.Next, traits(text, EditorInfo.IME_ACTION_NEXT).enter)
        assertEquals(FieldEnterType.Done, traits(text, EditorInfo.IME_ACTION_DONE).enter)
    }

    @Test fun `previous action is default with an extra`() {
        val t = traits(text, EditorInfo.IME_ACTION_PREVIOUS)
        assertEquals(FieldEnterType.Default, t.enter)
        assertEquals(setOf(FieldPlatformExtraType.AndroidPrevious), t.platformExtras)
    }

    @Test fun `no-enter-action flag keeps the declared action with an extra`() {
        val t = traits(text, EditorInfo.IME_ACTION_SEND or EditorInfo.IME_FLAG_NO_ENTER_ACTION)
        assertEquals(FieldEnterType.Send, t.enter)
        assertEquals(setOf(FieldPlatformExtraType.AndroidNoEnterAction), t.platformExtras)
    }
}
