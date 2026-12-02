package io.scottmckenzie.brick.configeditor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.ConfigResolveResultType
import io.scottmckenzie.brick.config.ConfigResolver
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.config.GridWeightsType
import io.scottmckenzie.brick.config.HostFieldRuleType
import io.scottmckenzie.brick.config.LayoutBufferType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.config.PartialConfigType
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialLayoutCellsType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.config.PartialLayoutType
import io.scottmckenzie.brick.configeditor.impl.EditTargetType
import io.scottmckenzie.brick.configtoml.ConfigParseResultType
import io.scottmckenzie.brick.configtoml.ConfigToml
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

// The config being edited: a draft that each edit replaces when config accepts
// the result, and the saved config the draft is compared against.
class ConfigEditor private constructor(opened: HeldType) {
    private var heldDraft by mutableStateOf(opened)
    private var heldSaved by mutableStateOf(opened)

    val draft: PartialConfigType get() = heldDraft.config
    val resolvedDraft: ConfigType get() = heldDraft.resolved
    val saved: PartialConfigType get() = heldSaved.config
    val resolvedSaved: ConfigType get() = heldSaved.resolved

    val hasUnsavedChanges: Boolean get() = draft != saved


    fun draftToml(): String = ConfigToml.emit(draft)

    // [config] is the draft as it was when the save started, so an edit made
    // while the save was writing still counts as unsaved.
    fun markSaved(config: PartialConfigType) {
        heldSaved = when (val resolved = ConfigResolver.resolve(config)) {
            is ConfigResolveResultType.Resolved -> HeldType(config, resolved.config)
            is ConfigResolveResultType.Failed -> error("saved config does not resolve: ${resolved.problem}")
        }
    }

    // A layout name the draft does not use yet, based on [copyFrom] when the
    // new layout copies that layout.
    fun newLayoutName(copyFrom: String? = null): String {
        val base = copyFrom?.let { "${it}_copy" } ?: "new_layout"
        return generateSequence(1) { it + 1 }
            .map { if (it == 1) base else "${base}_$it" }
            .first { it !in draft.layoutsByName }
    }

    // TODO: layouts need to be reorderable. A new layout always appends. The
    // keyboard no longer opens on the first layout (the on_host_field_detect rules
    // pick it), but order still matters: the first layout is the keyboard's
    // fallback when nothing else picked one (BrickCommand.onStartInput), and
    // the config editor opens on the first layout. There is currently no way to change that order from the GUI
    // without hand-editing the TOML.
    // [copyFrom] names the layout the new one copies; null adds a blank layout.
    fun addLayout(name: String, copyFrom: String? = null): ConfigEditResultType {
        val layout = if (copyFrom == null) {
            PartialLayoutType(name = name, cells = listOf(listOf(PartialKeyCellType())))
        } else {
            draft.layoutsByName[copyFrom]?.copy(name = name) ?: return unknownLayout(copyFrom)
        }
        return edit(draft.copy(layouts = draft.layouts + layout))
    }


    fun renameLayout(oldName: String, newName: String): ConfigEditResultType =
        editLayout(oldName) { it.copy(name = newName) }

    fun deleteLayout(name: String): ConfigEditResultType {
        if (name !in draft.layoutsByName) return unknownLayout(name)
        return edit(draft.copy(layouts = draft.layouts.filterNot { it.name == name }))
    }

    // [orientation] picks the layout's override for it; null is its own config.
    fun updateLayoutConfig(
        name: String,
        orientation: OrientationType? = null,
        transform: (PartialLayoutConfigType) -> PartialLayoutConfigType,
    ): ConfigEditResultType {
        val target = EditTargetType.Layout(name, orientation)
        val config = target.configIn(draft) ?: return unknownLayout(name)
        return edit(target.replacedIn(draft, transform(config)))
    }

    // TODO: shrinking the grid can be blocked by the buffer view box

    // A grid with a new number of rows or columns also drops the grid weights
    // of the layout's overrides, as they no longer fit it.
    fun setLayoutGrid(name: String, cells: PartialLayoutCellsType, gridWeights: GridWeightsType): ConfigEditResultType =
        editLayout(name) { layout ->
            val reshaped = cells.size != layout.cells.size || cells.first().size != layout.cells.first().size
            layout.copy(
                cells = cells,
                config = layout.config.copy(gridWeights = gridWeights.toPartial()),
                configWhen = if (reshaped) {
                    layout.configWhen.mapValues { (_, config) -> config.copy(gridWeights = null) }
                        .filterValues { it != PartialLayoutConfigType() }
                } else {
                    layout.configWhen
                },
            )
        }

    fun setBuffer(name: String, buffer: LayoutBufferType?): ConfigEditResultType =
        editLayout(name) { it.copy(buffer = buffer) }

    fun setCell(name: String, position: CellPositionType, cell: PartialKeyCellType): ConfigEditResultType {
        val layout = draft.layoutsByName[name] ?: return unknownLayout(name)
        if (layout.cells.getOrNull(position.row)?.getOrNull(position.col) == null) {
            return ConfigEditResultType.Rejected(
                DisplayText.Resource(Strings.editor_unknown_cell, listOf(ConfigToml.cellName(position))),
            )
        }
        val cells = layout.cells.mapIndexed { row, rowCells ->
            if (row != position.row) rowCells
            else rowCells.mapIndexed { col, old -> if (col == position.col) cell else old }
        }
        return editLayout(name) { it.copy(cells = cells) }
    }

    // [orientation] picks the global override for it; null is the global config.
    fun updateGlobalConfig(
        orientation: OrientationType? = null,
        transform: (PartialLayoutConfigType) -> PartialLayoutConfigType,
    ): ConfigEditResultType {
        val target = EditTargetType.Global(orientation)
        return edit(target.replacedIn(draft, transform(target.configIn(draft))))
    }

    // Replaces the on_host_field_detect rule at [index], or adds [rule] at the end
    // when [index] is null. Rules are found by position rather than name because
    // editing a rule may rename it.
    fun setRule(index: Int?, rule: HostFieldRuleType): ConfigEditResultType {
        val rules = draft.hostFieldRules
        if (index != null && index !in rules.indices) return unknownRule(index)
        val updated = if (index == null) rules + rule else rules.toMutableList().also { it[index] = rule }
        return edit(draft.copy(hostFieldRules = updated))
    }

    fun deleteRule(index: Int): ConfigEditResultType {
        val rules = draft.hostFieldRules
        if (index !in rules.indices) return unknownRule(index)
        return edit(draft.copy(hostFieldRules = rules.filterIndexed { i, _ -> i != index }))
    }

    // Replaces every on_host_field_detect rule with [rules], in that order.
    fun setRules(rules: List<HostFieldRuleType>): ConfigEditResultType =
        edit(draft.copy(hostFieldRules = rules))

    fun replaceFromToml(text: String): ConfigEditResultType =
        when (val parsed = ConfigToml.parse(text)) {
            is ConfigParseResultType.Parsed -> edit(parsed.config)
            is ConfigParseResultType.Failed -> ConfigEditResultType.Rejected(parsed.message)
        }

    private fun editLayout(name: String, transform: (PartialLayoutType) -> PartialLayoutType): ConfigEditResultType {
        if (name !in draft.layoutsByName) return unknownLayout(name)
        return edit(draft.copy(layouts = draft.layouts.map { if (it.name == name) transform(it) else it }))
    }

    private fun edit(candidate: PartialConfigType): ConfigEditResultType =
        when (val resolved = ConfigResolver.resolve(candidate)) {
            is ConfigResolveResultType.Resolved -> {
                heldDraft = HeldType(candidate, resolved.config)
                ConfigEditResultType.Applied
            }
            is ConfigResolveResultType.Failed -> ConfigEditResultType.Rejected(ConfigToml.problemText(resolved.problem))
        }

    private fun unknownLayout(name: String) = ConfigEditResultType.Rejected(DisplayText.Resource(Strings.editor_unknown_layout, listOf(name)))

    private fun unknownRule(index: Int) = ConfigEditResultType.Rejected(DisplayText.Resource(Strings.editor_unknown_rule, listOf(index)))

    private data class HeldType(val config: PartialConfigType, val resolved: ConfigType)

    companion object {
        fun open(toml: String): ConfigEditorOpenResultType {
            val config = when (val parsed = ConfigToml.parse(toml)) {
                is ConfigParseResultType.Parsed -> parsed.config
                is ConfigParseResultType.Failed -> return ConfigEditorOpenResultType.Failed(parsed.message)
            }
            return when (val resolved = ConfigResolver.resolve(config)) {
                is ConfigResolveResultType.Resolved ->
                    ConfigEditorOpenResultType.Opened(ConfigEditor(HeldType(config, resolved.config)))
                is ConfigResolveResultType.Failed ->
                    ConfigEditorOpenResultType.Failed(ConfigToml.problemText(resolved.problem))
            }
        }
    }
}
