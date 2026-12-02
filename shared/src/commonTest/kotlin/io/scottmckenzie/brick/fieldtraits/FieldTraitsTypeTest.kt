package io.scottmckenzie.brick.fieldtraits

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FieldTraitsTypeTest {

    private val field = FieldTraitsType(
        kind = FieldKindType.Text,
        enter = FieldEnterType.Default,
        capitalization = FieldCapitalizationType.None,
        lines = FieldLinesType.Single,
        visibility = FieldVisibilityType.Visible,
        platformExtras = emptySet(),
    )

    @Test fun `text is hidden unless the field is visible`() {
        assertFalse(field.hidesText)
        assertTrue(field.copy(visibility = FieldVisibilityType.Hidden).hidesText)
        assertTrue(field.copy(visibility = FieldVisibilityType.Unknown).hidesText)
    }
}
