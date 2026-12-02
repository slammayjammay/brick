package io.scottmckenzie.brick.fieldtraits

import platform.UIKit.UIKeyboardTypeASCIICapableNumberPad
import platform.UIKit.UIKeyboardTypeDecimalPad
import platform.UIKit.UIKeyboardTypeEmailAddress
import platform.UIKit.UIKeyboardTypeNamePhonePad
import platform.UIKit.UIKeyboardTypeNumberPad
import platform.UIKit.UIKeyboardTypePhonePad
import platform.UIKit.UIKeyboardTypeURL
import platform.UIKit.UIReturnKeyType
import platform.UIKit.UITextAutocapitalizationType
import platform.UIKit.UITextDocumentProxyProtocol

object TextInputTraitsReader {
    // The traits when there is no focused field to read.
    fun noField() = FieldTraitsType(
        kind = FieldKindType.Unknown,
        enter = FieldEnterType.Default,
        capitalization = FieldCapitalizationType.Unknown,
        lines = FieldLinesType.Unknown,
        visibility = FieldVisibilityType.Unknown,
        platformExtras = emptySet(),
    )

    fun read(proxy: UITextDocumentProxyProtocol): FieldTraitsType {
        val kind = when (proxy.keyboardType) {
            UIKeyboardTypeURL -> FieldKindType.Url
            UIKeyboardTypeEmailAddress -> FieldKindType.Email
            UIKeyboardTypeNumberPad, UIKeyboardTypeASCIICapableNumberPad -> FieldKindType.Integer
            UIKeyboardTypeDecimalPad -> FieldKindType.Decimal
            UIKeyboardTypePhonePad, UIKeyboardTypeNamePhonePad -> FieldKindType.Phone
            else -> FieldKindType.Text
        }
        val enter = when (proxy.returnKeyType) {
            UIReturnKeyType.UIReturnKeyGo -> FieldEnterType.Go
            UIReturnKeyType.UIReturnKeySearch,
            UIReturnKeyType.UIReturnKeyGoogle,
            UIReturnKeyType.UIReturnKeyYahoo,
            -> FieldEnterType.Search
            UIReturnKeyType.UIReturnKeySend -> FieldEnterType.Send
            UIReturnKeyType.UIReturnKeyNext -> FieldEnterType.Next
            UIReturnKeyType.UIReturnKeyDone -> FieldEnterType.Done
            else -> FieldEnterType.Default
        }
        val capitalization = when (proxy.autocapitalizationType) {
            UITextAutocapitalizationType.UITextAutocapitalizationTypeAllCharacters -> FieldCapitalizationType.Characters
            UITextAutocapitalizationType.UITextAutocapitalizationTypeWords -> FieldCapitalizationType.Words
            UITextAutocapitalizationType.UITextAutocapitalizationTypeSentences -> FieldCapitalizationType.Sentences
            UITextAutocapitalizationType.UITextAutocapitalizationTypeNone -> FieldCapitalizationType.None
            else -> FieldCapitalizationType.Unknown
        }
        val visibility = if (proxy.secureTextEntry) FieldVisibilityType.Hidden else FieldVisibilityType.Visible
        return FieldTraitsType(
            kind = kind,
            enter = enter,
            capitalization = capitalization,
            lines = FieldLinesType.Unknown,
            visibility = visibility,
            platformExtras = emptySet(),
        )
    }
}
