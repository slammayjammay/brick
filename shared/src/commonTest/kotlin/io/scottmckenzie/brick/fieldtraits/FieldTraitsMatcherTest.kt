package io.scottmckenzie.brick.fieldtraits

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FieldTraitsMatcherTest {

    private val field = FieldTraitsType(
        kind = FieldKindType.Text,
        enter = FieldEnterType.Default,
        capitalization = FieldCapitalizationType.None,
        lines = FieldLinesType.Single,
        visibility = FieldVisibilityType.Visible,
        platformExtras = emptySet(),
    )

    // The name of the rule that wins for [field], or null when none matches.
    private fun winner(field: FieldTraitsType, vararg rules: Pair<String, FieldTraitsFilterType>): String? =
        FieldTraitsMatcher(rules.toList()) { it.second }.match(field)?.first

    private fun matches(filter: FieldTraitsFilterType, field: FieldTraitsType): Boolean =
        winner(field, "rule" to filter) != null

    // --- matching ---

    @Test fun `no traits matches every field`() {
        assertTrue(matches(FieldTraitsFilterType(), field))
        assertTrue(matches(FieldTraitsFilterType(), field.copy(kind = FieldKindType.Unknown)))
    }

    @Test fun `a set trait must equal the field's`() {
        assertTrue(matches(FieldTraitsFilterType(kind = FieldKindType.Text), field))
        assertFalse(matches(FieldTraitsFilterType(kind = FieldKindType.Email), field))
    }

    @Test fun `every set trait must match`() {
        val filter = FieldTraitsFilterType(
            kind = FieldKindType.Text,
            lines = FieldLinesType.Multi,
        )
        assertFalse(matches(filter, field))
        assertTrue(matches(filter, field.copy(lines = FieldLinesType.Multi)))
    }

    @Test fun `unknown only matches an unknown field trait`() {
        val filter = FieldTraitsFilterType(lines = FieldLinesType.Unknown)
        assertFalse(matches(filter, field))
        assertTrue(matches(filter, field.copy(lines = FieldLinesType.Unknown)))
    }

    @Test fun `a set trait does not match an unknown field trait`() {
        val filter = FieldTraitsFilterType(lines = FieldLinesType.Multi)
        assertFalse(matches(filter, field.copy(lines = FieldLinesType.Unknown)))
    }

    @Test fun `required platform extras must all be on the field`() {
        val filter = FieldTraitsFilterType(
            platformExtras = setOf(
                FieldPlatformExtraType.AndroidDatetime,
                FieldPlatformExtraType.AndroidDate,
            ),
        )
        assertFalse(
            matches(filter, field.copy(platformExtras = setOf(FieldPlatformExtraType.AndroidDatetime))),
        )
        assertTrue(
            matches(
                filter,
                field.copy(
                    platformExtras = setOf(
                        FieldPlatformExtraType.AndroidDatetime,
                        FieldPlatformExtraType.AndroidDate,
                        FieldPlatformExtraType.AndroidPrevious,
                    ),
                ),
            ),
        )
    }

    // --- picking the winner ---

    @Test fun `the rule with the most set traits wins`() {
        assertEquals(
            "text-single",
            winner(
                field,
                "any" to FieldTraitsFilterType(),
                "text-single" to FieldTraitsFilterType(kind = FieldKindType.Text, lines = FieldLinesType.Single),
                "text" to FieldTraitsFilterType(kind = FieldKindType.Text),
            ),
        )
    }

    @Test fun `each platform extra counts as one set trait`() {
        val withExtras = field.copy(
            platformExtras = setOf(FieldPlatformExtraType.AndroidDatetime, FieldPlatformExtraType.AndroidDate),
        )
        assertEquals(
            "extras",
            winner(
                withExtras,
                "kind" to FieldTraitsFilterType(kind = FieldKindType.Text),
                "extras" to FieldTraitsFilterType(platformExtras = withExtras.platformExtras),
            ),
        )
    }

    @Test fun `a tie goes to the rule listed first`() {
        val lines = "lines" to FieldTraitsFilterType(lines = FieldLinesType.Single)
        val kind = "kind" to FieldTraitsFilterType(kind = FieldKindType.Text)
        assertEquals("lines", winner(field, lines, kind))
        assertEquals("kind", winner(field, kind, lines))
    }

    @Test fun `a rule that does not match never wins`() {
        assertEquals(
            "any",
            winner(
                field,
                "email" to FieldTraitsFilterType(kind = FieldKindType.Email, lines = FieldLinesType.Single),
                "any" to FieldTraitsFilterType(),
            ),
        )
    }

    @Test fun `no matching rule gives null`() {
        assertNull(winner(field, "email" to FieldTraitsFilterType(kind = FieldKindType.Email)))
        assertNull(winner(field))
    }
}
