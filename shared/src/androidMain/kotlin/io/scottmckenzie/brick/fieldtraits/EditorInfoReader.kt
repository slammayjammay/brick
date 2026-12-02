package io.scottmckenzie.brick.fieldtraits

import android.text.InputType
import android.view.inputmethod.EditorInfo

object EditorInfoReader {
    // [inputType] and [imeOptions] are the focused field's EditorInfo values, or
    // 0 when there is no EditorInfo.
    fun read(inputType: Int, imeOptions: Int): FieldTraitsType {
        val extras = mutableSetOf<FieldPlatformExtraType>()
        val enter = when (imeOptions and EditorInfo.IME_MASK_ACTION) {
            EditorInfo.IME_ACTION_GO -> FieldEnterType.Go
            EditorInfo.IME_ACTION_SEARCH -> FieldEnterType.Search
            EditorInfo.IME_ACTION_SEND -> FieldEnterType.Send
            EditorInfo.IME_ACTION_NEXT -> FieldEnterType.Next
            EditorInfo.IME_ACTION_DONE -> FieldEnterType.Done
            EditorInfo.IME_ACTION_PREVIOUS -> {
                extras += FieldPlatformExtraType.AndroidPrevious
                FieldEnterType.Default
            }
            else -> FieldEnterType.Default
        }
        if (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0) {
            extras += FieldPlatformExtraType.AndroidNoEnterAction
        }

        val variation = inputType and InputType.TYPE_MASK_VARIATION
        var kind = FieldKindType.Text
        var capitalization = FieldCapitalizationType.None
        var lines = FieldLinesType.Single
        var visibility = FieldVisibilityType.Visible
        when (inputType and InputType.TYPE_MASK_CLASS) {
            InputType.TYPE_CLASS_TEXT -> {
                when (variation) {
                    InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                    InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS,
                    -> kind = FieldKindType.Email
                    InputType.TYPE_TEXT_VARIATION_URI -> kind = FieldKindType.Url
                    InputType.TYPE_TEXT_VARIATION_PASSWORD,
                    InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
                    -> visibility = FieldVisibilityType.Hidden
                }
                capitalization = when {
                    inputType and InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS != 0 ->
                        FieldCapitalizationType.Characters
                    inputType and InputType.TYPE_TEXT_FLAG_CAP_WORDS != 0 ->
                        FieldCapitalizationType.Words
                    inputType and InputType.TYPE_TEXT_FLAG_CAP_SENTENCES != 0 ->
                        FieldCapitalizationType.Sentences
                    else -> FieldCapitalizationType.None
                }
                if (inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0) {
                    lines = FieldLinesType.Multi
                }
                if (inputType and InputType.TYPE_TEXT_FLAG_IME_MULTI_LINE != 0) {
                    extras += FieldPlatformExtraType.AndroidImeMultiline
                }
            }
            InputType.TYPE_CLASS_NUMBER -> {
                kind = if (inputType and InputType.TYPE_NUMBER_FLAG_DECIMAL != 0) {
                    FieldKindType.Decimal
                } else {
                    FieldKindType.Integer
                }
                if (variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD) {
                    visibility = FieldVisibilityType.Hidden
                }
            }
            InputType.TYPE_CLASS_PHONE -> kind = FieldKindType.Phone
            InputType.TYPE_CLASS_DATETIME -> {
                kind = FieldKindType.Integer
                extras += FieldPlatformExtraType.AndroidDatetime
                when (variation) {
                    InputType.TYPE_DATETIME_VARIATION_DATE -> extras += FieldPlatformExtraType.AndroidDate
                    InputType.TYPE_DATETIME_VARIATION_TIME -> extras += FieldPlatformExtraType.AndroidTime
                }
            }
            // TYPE_NULL: the field gives no type info.
            else -> {
                kind = FieldKindType.Unknown
                capitalization = FieldCapitalizationType.Unknown
                lines = FieldLinesType.Unknown
                visibility = FieldVisibilityType.Unknown
            }
        }
        return FieldTraitsType(kind, enter, capitalization, lines, visibility, extras)
    }
}
