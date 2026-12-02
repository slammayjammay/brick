package io.scottmckenzie.brick.configeditor

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.GridWeightsType
import io.scottmckenzie.brick.config.HostFieldRuleType
import io.scottmckenzie.brick.config.LayoutBufferType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.config.PartialGridWeightsType
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialKeybindingType
import io.scottmckenzie.brick.config.PartialLayoutOverlayType
import io.scottmckenzie.brick.config.PartialRepeatType
import io.scottmckenzie.brick.config.PositionType
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.fieldtraits.FieldTraitsFilterType
import io.scottmckenzie.brick.fieldtraits.FieldKindType
import io.scottmckenzie.brick.fieldtraits.FieldPlatformExtraType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ConfigEditorTest {

    private val validToml = """
        [layouts.az.cells.r0c0]
        center = "a"

        [layouts.numbers.cells.r0c0]
        center = "1"
    """.trimIndent()

    private val gridToml = """
        [layouts.az.cells.r0c0]
        center = "a"

        [layouts.az.cells.r0c1]
    """.trimIndent()

    private fun open(toml: String): ConfigEditor =
        assertIs<ConfigEditorOpenResultType.Opened>(ConfigEditor.open(toml)).editor

    private fun ConfigEditResultType.assertApplied() = assertEquals(ConfigEditResultType.Applied, this)

    private fun ConfigEditResultType.assertRejected() = assertIs<ConfigEditResultType.Rejected>(this)

    private val at00 = CellPositionType(0, 0)
    private val at01 = CellPositionType(0, 1)

    private fun labelled(label: String) = PartialKeyCellType(
        mapOf(emptyList<DirectionType>() to PartialKeybindingType("a", ImeCommandType.Insert("a"))),
        label,
    )

    @Test fun `open succeeds`() {
        val editor = open(validToml)
        assertEquals(setOf("az", "numbers"), editor.draft.layoutsByName.keys)
        assertEquals(editor.draft, editor.saved)
    }

    @Test fun `open fails for invalid toml`() {
        assertIs<ConfigEditorOpenResultType.Failed>(ConfigEditor.open("not valid toml [[["))
    }

    @Test fun `open fails when config has no layouts`() {
        assertIs<ConfigEditorOpenResultType.Failed>(ConfigEditor.open(""))
    }

    @Test fun `a rejected edit leaves the draft unchanged`() {
        val editor = open(validToml)
        val before = editor.draft
        editor.renameLayout("az", "numbers").assertRejected()
        assertEquals(before, editor.draft)
    }

    @Test fun `the resolved draft follows each edit`() {
        val editor = open(validToml)
        editor.renameLayout("az", "letters").assertApplied()
        assertEquals(listOf("letters", "numbers"), editor.resolvedDraft.layouts.map { it.name })
    }

    @Test fun `hasUnsavedChanges tracks open, edit and markSaved`() {
        val editor = open(validToml)
        assertFalse(editor.hasUnsavedChanges)

        editor.setCell("az", at00, labelled("x")).assertApplied()
        assertTrue(editor.hasUnsavedChanges)

        editor.markSaved(editor.draft)
        assertFalse(editor.hasUnsavedChanges)
    }

    // An edit made while a save is writing must still count as unsaved.
    @Test fun `markSaved with an earlier draft leaves a later edit unsaved`() {
        val editor = open(validToml)
        val snapshot = editor.draft

        editor.setCell("az", at00, labelled("x")).assertApplied()
        editor.markSaved(snapshot)

        assertTrue(editor.hasUnsavedChanges)
    }

    @Test fun `markSaved updates the resolved saved config`() {
        val editor = open(validToml)
        editor.renameLayout("az", "letters").assertApplied()
        editor.markSaved(editor.draft)
        assertEquals(listOf("letters", "numbers"), editor.resolvedSaved.layouts.map { it.name })
    }

    @Test fun `draftToml opens back to the draft`() {
        val editor = open(validToml)
        editor.setCell("az", at00, labelled("x")).assertApplied()
        assertEquals(editor.draft, open(editor.draftToml()).draft)
    }

    @Test fun `updateGlobalConfig transforms the global layout config`() {
        val editor = open(validToml)
        editor.updateGlobalConfig { it.copy(gestureThreshold = 42) }.assertApplied()
        assertEquals(42, editor.draft.globalLayoutsConfig.gestureThreshold)
    }

    @Test fun `updateLayoutConfig transforms only the targeted layout's config`() {
        val editor = open(validToml)
        editor.updateLayoutConfig("az") { it.copy(gestureThreshold = 42) }.assertApplied()
        assertEquals(42, editor.draft.layoutsByName.getValue("az").config.gestureThreshold)
        assertEquals(null, editor.draft.layoutsByName.getValue("numbers").config.gestureThreshold)
    }

    @Test fun `updateLayoutConfig rejects an unknown layout`() {
        open(validToml).updateLayoutConfig("nope") { it }.assertRejected()
    }

    @Test fun `updateGlobalConfig rejects an out-of-order overlay position`() {
        val editor = open(validToml)
        editor.updateGlobalConfig {
            it.copy(overlay = PartialLayoutOverlayType(position = PositionType(0.9f, 0.0f, 0.1f, 1.0f)))
        }.assertRejected()
    }

    @Test fun `updateGlobalConfig accepts a valid overlay position`() {
        val editor = open(validToml)
        editor.updateGlobalConfig {
            it.copy(overlay = PartialLayoutOverlayType(position = PositionType(0.1f, 0.0f, 0.9f, 1.0f)))
        }.assertApplied()
        assertEquals(PositionType(0.1f, 0.0f, 0.9f, 1.0f), editor.draft.globalLayoutsConfig.overlay?.position)
    }

    @Test fun `updateGlobalConfig rejects a zero repeat rate`() {
        open(validToml).updateGlobalConfig { it.copy(repeat = PartialRepeatType(0L, 0L)) }.assertRejected()
    }

    @Test fun `updateLayoutConfig rejects a negative repeat delay`() {
        open(validToml).updateLayoutConfig("az") { it.copy(repeat = PartialRepeatType(-5L, 10L)) }.assertRejected()
    }

    @Test fun `updateLayoutConfig with an orientation writes only that override`() {
        val editor = open(validToml)
        editor.updateLayoutConfig("az", OrientationType.LANDSCAPE) { it.copy(gestureThreshold = 42) }.assertApplied()
        val layout = editor.draft.layoutsByName.getValue("az")
        assertEquals(42, layout.configWhen[OrientationType.LANDSCAPE]?.gestureThreshold)
        assertEquals(null, layout.config.gestureThreshold)
        assertEquals(null, layout.configWhen[OrientationType.PORTRAIT])
    }

    @Test fun `updateGlobalConfig with an orientation writes only that override`() {
        val editor = open(validToml)
        editor.updateGlobalConfig(OrientationType.PORTRAIT) { it.copy(gestureThreshold = 42) }.assertApplied()
        assertEquals(42, editor.draft.globalLayoutsConfigWhen[OrientationType.PORTRAIT]?.gestureThreshold)
        assertEquals(null, editor.draft.globalLayoutsConfig.gestureThreshold)
    }

    @Test fun `an override left empty is removed`() {
        val editor = open(validToml)
        editor.updateLayoutConfig("az", OrientationType.LANDSCAPE) { it.copy(gestureThreshold = 42) }.assertApplied()
        editor.updateLayoutConfig("az", OrientationType.LANDSCAPE) { it.copy(gestureThreshold = null) }.assertApplied()
        assertEquals(emptyMap(), editor.draft.layoutsByName.getValue("az").configWhen)
        assertFalse(editor.hasUnsavedChanges)
    }

    @Test fun `updateLayoutConfig with an orientation rejects an unknown layout`() {
        open(validToml).updateLayoutConfig("nope", OrientationType.LANDSCAPE) { it }.assertRejected()
    }

    @Test fun `renameLayout renames a layout while keeping its cells`() {
        val editor = open(validToml)
        val before = editor.draft.layoutsByName.getValue("az")
        editor.renameLayout("az", "letters").assertApplied()

        assertEquals(listOf("letters", "numbers"), editor.draft.layouts.map { it.name })
        assertEquals(before.copy(name = "letters"), editor.draft.layoutsByName.getValue("letters"))
    }

    @Test fun `renameLayout rejects a blank name`() {
        open(validToml).renameLayout("az", "  ").assertRejected()
    }

    @Test fun `renameLayout rejects a name already taken`() {
        open(validToml).renameLayout("az", "numbers").assertRejected()
    }

    @Test fun `renameLayout rejects an unknown layout`() {
        open(validToml).renameLayout("nope", "other").assertRejected()
    }

    @Test fun `deleteLayout removes the layout`() {
        val editor = open(validToml)
        editor.deleteLayout("numbers").assertApplied()
        assertEquals(setOf("az"), editor.draft.layoutsByName.keys)
    }

    @Test fun `deleteLayout rejects the only layout`() {
        val editor = open(validToml)
        editor.deleteLayout("numbers").assertApplied()
        editor.deleteLayout("az").assertRejected()
    }

    @Test fun `deleteLayout rejects an unknown layout`() {
        open(validToml).deleteLayout("nope").assertRejected()
    }

    @Test fun `newLayoutName picks a name no layout uses`() {
        val editor = open(validToml)
        assertEquals("new_layout", editor.newLayoutName())
        editor.addLayout("new_layout").assertApplied()
        assertEquals("new_layout_2", editor.newLayoutName())
    }

    @Test fun `addLayout adds an empty layout at the end`() {
        val editor = open(validToml)
        editor.addLayout("extra").assertApplied()

        assertEquals(listOf("az", "numbers", "extra"), editor.draft.layouts.map { it.name })
        assertEquals(listOf(listOf(PartialKeyCellType())), editor.draft.layoutsByName.getValue("extra").cells)
    }

    @Test fun `newLayoutName for a copy appends _copy to the copied layout's name`() {
        val editor = open(validToml)
        assertEquals("az_copy", editor.newLayoutName(copyFrom = "az"))
        editor.addLayout("az_copy", copyFrom = "az").assertApplied()
        assertEquals("az_copy_2", editor.newLayoutName(copyFrom = "az"))
    }

    @Test fun `addLayout copies every part of the copied layout under the new name`() {
        val editor = open(validToml)
        editor.setBuffer("az", LayoutBufferType(at00, at00)).assertApplied()
        editor.updateLayoutConfig("az") { it.copy(gestureThreshold = 42) }.assertApplied()
        editor.updateLayoutConfig("az", OrientationType.LANDSCAPE) { it.copy(gestureThreshold = 7) }.assertApplied()
        val source = editor.draft.layoutsByName.getValue("az")

        editor.addLayout("az_copy", copyFrom = "az").assertApplied()

        assertEquals(listOf("az", "numbers", "az_copy"), editor.draft.layouts.map { it.name })
        assertEquals(source.copy(name = "az_copy"), editor.draft.layoutsByName.getValue("az_copy"))
        assertEquals(source, editor.draft.layoutsByName.getValue("az"))
    }

    @Test fun `addLayout rejects copying an unknown layout`() {
        open(validToml).addLayout("extra", copyFrom = "nope").assertRejected()
    }

    @Test fun `addLayout rejects a blank name`() {
        open(validToml).addLayout("  ").assertRejected()
    }

    @Test fun `addLayout rejects a name already taken`() {
        open(validToml).addLayout("az").assertRejected()
    }

    @Test fun `setCell copies a cell within the same layout`() {
        val editor = open(gridToml)
        val source = editor.draft.layoutsByName.getValue("az").cells[0][0]
        editor.setCell("az", at01, source).assertApplied()
        assertEquals(source, editor.draft.layoutsByName.getValue("az").cells[0][1])
    }

    @Test fun `setCell copies a cell across two different layouts`() {
        val editor = open(validToml)
        val source = editor.draft.layoutsByName.getValue("numbers").cells[0][0]
        editor.setCell("az", at00, source).assertApplied()

        assertEquals(source, editor.draft.layoutsByName.getValue("az").cells[0][0])
        assertEquals(source, editor.draft.layoutsByName.getValue("numbers").cells[0][0])
    }

    @Test fun `setCell clears a cell when given an empty cell`() {
        val editor = open(gridToml)
        editor.setCell("az", at00, PartialKeyCellType()).assertApplied()
        assertEquals(
            listOf(listOf(PartialKeyCellType(), PartialKeyCellType())),
            editor.draft.layoutsByName.getValue("az").cells,
        )
    }

    @Test fun `setCell keeps a label on a cell with no gestures`() {
        val editor = open(gridToml)
        val cell = PartialKeyCellType(emptyMap(), "x")
        editor.setCell("az", at01, cell).assertApplied()
        assertEquals(cell, editor.draft.layoutsByName.getValue("az").cells[0][1])
    }

    @Test fun `setCell rejects a cell outside the grid`() {
        open(gridToml).setCell("az", CellPositionType(1, 0), PartialKeyCellType()).assertRejected()
    }

    @Test fun `setCell rejects a negative repeat delay`() {
        val binding = PartialKeybindingType("b", ImeCommandType.Insert("b"), PartialRepeatType(-1L, null))
        val cell = PartialKeyCellType(mapOf(emptyList<DirectionType>() to binding), null)
        open(gridToml).setCell("az", at01, cell).assertRejected()
    }

    @Test fun `setLayoutGrid commits the new cells and grid weights`() {
        val editor = open(validToml)
        val newCells = listOf(listOf(PartialKeyCellType(), PartialKeyCellType()))
        val newWeights = GridWeightsType(rowWeights = listOf(1f), colWeights = listOf(0.5f, 0.5f))
        editor.setLayoutGrid("az", newCells, newWeights).assertApplied()

        val layout = editor.draft.layoutsByName.getValue("az")
        assertEquals(newCells, layout.cells)
        assertEquals(PartialGridWeightsType(listOf(1f), listOf(0.5f, 0.5f)), layout.config.gridWeights)
    }

    @Test fun `setLayoutGrid with a new shape drops the overrides' grid weights`() {
        val editor = open(validToml)
        editor.updateLayoutConfig("az", OrientationType.LANDSCAPE) {
            it.copy(gestureThreshold = 42, gridWeights = PartialGridWeightsType(listOf(1f), listOf(1f)))
        }.assertApplied()
        val newCells = listOf(listOf(PartialKeyCellType(), PartialKeyCellType()))
        val newWeights = GridWeightsType(rowWeights = listOf(1f), colWeights = listOf(0.5f, 0.5f))
        editor.setLayoutGrid("az", newCells, newWeights).assertApplied()

        val override = editor.draft.layoutsByName.getValue("az").configWhen[OrientationType.LANDSCAPE]
        assertEquals(null, override?.gridWeights)
        assertEquals(42, override?.gestureThreshold)
    }

    @Test fun `setLayoutGrid with the same shape keeps the overrides' grid weights`() {
        val editor = open(validToml)
        val weights = PartialGridWeightsType(listOf(1f), listOf(1f))
        editor.updateLayoutConfig("az", OrientationType.LANDSCAPE) { it.copy(gridWeights = weights) }.assertApplied()
        val cells = editor.draft.layoutsByName.getValue("az").cells
        editor.setLayoutGrid("az", cells, GridWeightsType(listOf(1f), listOf(1f))).assertApplied()

        assertEquals(weights, editor.draft.layoutsByName.getValue("az").configWhen[OrientationType.LANDSCAPE]?.gridWeights)
    }

    @Test fun `setBuffer sets the layout's buffer`() {
        val editor = open(gridToml)
        val buffer = LayoutBufferType(at00, at01)
        editor.setBuffer("az", buffer).assertApplied()
        assertEquals(buffer, editor.draft.layoutsByName.getValue("az").buffer)
    }

    @Test fun `setBuffer removes the buffer when passed null`() {
        val editor = open(gridToml)
        editor.setBuffer("az", LayoutBufferType(at00, at01)).assertApplied()
        editor.setBuffer("az", null).assertApplied()
        assertEquals(null, editor.draft.layoutsByName.getValue("az").buffer)
    }

    @Test fun `setBuffer rejects an unknown layout`() {
        open(gridToml).setBuffer("nope", LayoutBufferType(at00, at01)).assertRejected()
    }

    @Test fun `setBuffer rejects a view out of bounds`() {
        open(gridToml).setBuffer("az", LayoutBufferType(at00, CellPositionType(1, 0))).assertRejected()
    }

    // Layout order drives the "Currently editing" dropdown, so an edit must
    // not reshuffle it.
    @Test fun `layout order survives an edit`() {
        val editor = open(
            """
            [layouts.zeta.cells.r0c0]
            center = "z"

            [layouts.alpha.cells.r0c0]
            center = "a"
            """.trimIndent(),
        )
        assertEquals(listOf("zeta", "alpha"), editor.draft.layouts.map { it.name })

        editor.setCell("zeta", at00, labelled("Z")).assertApplied()
        assertEquals(listOf("zeta", "alpha"), editor.draft.layouts.map { it.name })

        editor.renameLayout("zeta", "omega").assertApplied()
        assertEquals(listOf("omega", "alpha"), editor.draft.layouts.map { it.name })
    }

    @Test fun `replaceFromToml replaces the draft`() {
        val editor = open(validToml)
        editor.replaceFromToml(gridToml).assertApplied()
        assertEquals(listOf("az"), editor.draft.layouts.map { it.name })
    }

    @Test fun `replaceFromToml rejects text that does not parse`() {
        open(validToml).replaceFromToml("not valid toml [[[").assertRejected()
    }

    @Test fun `replaceFromToml rejects a config that does not resolve`() {
        open(validToml).replaceFromToml("").assertRejected()
    }

    private fun rule(name: String, kind: FieldKindType? = null) = HostFieldRuleType(
        name = name,
        filter = FieldTraitsFilterType(kind = kind),
        command = ImeCommandType.Backspace,
    )

    private fun ConfigEditor.ruleNames(): List<String> = draft.hostFieldRules.map { it.name }

    private fun withRules(vararg names: String): ConfigEditor = open(validToml).also { editor ->
        names.forEach { editor.setRule(null, rule(it)).assertApplied() }
    }

    @Test fun `setRule with no position adds a rule at the end`() {
        assertEquals(listOf("first", "second"), withRules("first", "second").ruleNames())
    }

    @Test fun `setRule keeps traits and platform extras`() {
        val editor = open(validToml)
        val filter = FieldTraitsFilterType(
            kind = FieldKindType.Email,
            platformExtras = setOf(FieldPlatformExtraType.AndroidDate),
        )
        editor.setRule(null, HostFieldRuleType("email", filter, ImeCommandType.Enter)).assertApplied()
        val saved = editor.draft.hostFieldRules.single()
        assertEquals(filter, saved.filter)
        assertEquals(ImeCommandType.Enter, saved.command)
    }

    @Test fun `setRule at a position replaces that rule in place`() {
        val editor = withRules("a", "b", "c")
        editor.setRule(1, rule("renamed", FieldKindType.Url)).assertApplied()
        assertEquals(listOf("a", "renamed", "c"), editor.ruleNames())
        assertEquals(FieldKindType.Url, editor.draft.hostFieldRules[1].filter.kind)
    }

    @Test fun `setRule accepts a rule keeping its own name`() {
        withRules("a").setRule(0, rule("a", FieldKindType.Url)).assertApplied()
    }

    @Test fun `setRule rejects a blank name`() {
        val editor = open(validToml)
        editor.setRule(null, rule("")).assertRejected()
        editor.setRule(null, rule("  ")).assertRejected()
    }

    @Test fun `setRule rejects a name another rule already has`() {
        val editor = withRules("a", "b")
        editor.setRule(null, rule("a")).assertRejected()
        editor.setRule(1, rule("a")).assertRejected()
        assertEquals(listOf("a", "b"), editor.ruleNames())
    }

    @Test fun `setRule rejects a position that does not exist`() {
        val editor = withRules("a")
        editor.setRule(1, rule("b")).assertRejected()
        editor.setRule(-1, rule("b")).assertRejected()
    }

    @Test fun `deleteRule removes only that rule`() {
        val editor = withRules("a", "b", "c")
        editor.deleteRule(1).assertApplied()
        assertEquals(listOf("a", "c"), editor.ruleNames())
    }

    @Test fun `deleting the last rule leaves no rules`() {
        val editor = withRules("a")
        editor.deleteRule(0).assertApplied()
        assertEquals(emptyList(), editor.draft.hostFieldRules)
    }

    @Test fun `deleteRule rejects a position that does not exist`() {
        open(validToml).deleteRule(0).assertRejected()
    }

    @Test fun `setRules saves the rules in the given order`() {
        val editor = withRules("a", "b", "c")
        val rules = editor.draft.hostFieldRules
        editor.setRules(listOf(rules[2], rules[0], rules[1])).assertApplied()
        assertEquals(listOf("c", "a", "b"), editor.ruleNames())
    }

    @Test fun `setRules with no rules removes them all`() {
        val editor = withRules("a")
        editor.setRules(emptyList()).assertApplied()
        assertEquals(emptyList(), editor.draft.hostFieldRules)
    }

    @Test fun `setRules rejects a blank name`() {
        open(validToml).setRules(listOf(rule("a"), rule(" "))).assertRejected()
    }

    @Test fun `setRules rejects two rules with the same name`() {
        val editor = withRules("a")
        editor.setRules(listOf(rule("b"), rule("b"))).assertRejected()
        assertEquals(listOf("a"), editor.ruleNames())
    }
}
