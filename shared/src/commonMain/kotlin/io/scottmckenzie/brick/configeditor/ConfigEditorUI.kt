package io.scottmckenzie.brick.configeditor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.config.PartialLayoutThemeType
import io.scottmckenzie.brick.configeditor.impl.EditTargetType
import io.scottmckenzie.brick.configeditor.impl.EditingDropdownUI
import io.scottmckenzie.brick.configeditor.impl.OpenScreens
import io.scottmckenzie.brick.configeditor.impl.PushedScreenType
import io.scottmckenzie.brick.configeditor.impl.RawTomlScreenUI
import io.scottmckenzie.brick.configeditor.impl.TopScreenType
import io.scottmckenzie.brick.configeditor.impl.cell.CellScreenUI
import io.scottmckenzie.brick.configeditor.impl.hostfield.HostFieldRuleListScreenUI
import io.scottmckenzie.brick.configeditor.impl.hostfield.HostFieldRuleScreenUI
import io.scottmckenzie.brick.configeditor.impl.layout.AddLayoutDialogUI
import io.scottmckenzie.brick.configeditor.impl.layout.BufferScreenUI
import io.scottmckenzie.brick.configeditor.impl.layout.GeometryDialogUI
import io.scottmckenzie.brick.configeditor.impl.layout.GlobalOnlyLayout
import io.scottmckenzie.brick.configeditor.impl.layout.GlobalScreenUI
import io.scottmckenzie.brick.configeditor.impl.layout.GridScreenUI
import io.scottmckenzie.brick.configeditor.impl.layout.LayoutConfigScreenUI
import io.scottmckenzie.brick.configeditor.impl.layout.LayoutScreenUI
import io.scottmckenzie.brick.configeditor.impl.layout.OverridesScreenUI
import io.scottmckenzie.brick.configeditor.impl.layout.ThemeScreenUI
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uitheme.BrickTheme

// The override the overrides screen opens on.
private val FIRST_ORIENTATION = OrientationType.entries.first()

@Composable
fun ConfigEditorUI(
    editor: ConfigEditor,
    // Clipboard access is platform-specific, so the host provides it.
    onCopyToml: suspend (String) -> Unit,
    onMessage: (DisplayText) -> Unit,
    modifier: Modifier = Modifier,
) {
    val screens = remember(editor) { OpenScreens(TopScreenType.Layout(editor.draft.layouts.first().name)) }

    // Applies an edit made on the screen shown. On success a pushed screen
    // closes unless [closeScreen] is false, and a screen that stays open says
    // so; either way, screens for layouts the edit removed close. [onApplied]
    // runs first.
    fun commit(result: ConfigEditResultType, closeScreen: Boolean = true, onApplied: () -> Unit = {}) {
        when (result) {
            is ConfigEditResultType.Rejected -> onMessage(result.reason)
            ConfigEditResultType.Applied -> {
                onApplied()
                if (closeScreen && screens.pushed != null) screens.pop() else onMessage(DisplayText.Resource(Strings.editor_edits_applied))
                screens.keepLayouts(editor.draft.layouts.map { it.name })
            }
        }
    }

    fun updateConfig(
        target: EditTargetType,
        transform: (PartialLayoutConfigType) -> PartialLayoutConfigType,
    ): ConfigEditResultType = when (target) {
        is EditTargetType.Global -> editor.updateGlobalConfig(target.orientation, transform)
        is EditTargetType.Layout -> editor.updateLayoutConfig(target.name, target.orientation, transform)
    }

    val hostFieldRules = editor.draft.hostFieldRules
    // The config as the keyboard draws it, for the screens that preview it.
    val resolvedConfig = editor.resolvedDraft

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = screens.pushed != null,
        onBackCompleted = screens::pop,
    )

    BrickTheme {
        Surface(modifier = modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (screens.pushed == null) {
                        EditingDropdownUI(
                            top = screens.top,
                            layoutNames = editor.draft.layouts.map { it.name },
                            onPick = screens::pick,
                            onRawToml = { screens.push(PushedScreenType.RawToml) },
                            onAddLayout = { screens.push(PushedScreenType.AddLayoutDialog) },
                        )
                    }
                    val topModifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                    when (val top = screens.top) {
                        is TopScreenType.Layout -> editor.draft.layoutsByName[top.name]?.let { layout ->
                            LayoutScreenUI(
                                name = top.name,
                                layout = layout,
                                previewLayout = resolvedConfig.layoutsByName.getValue(top.name),
                                onEditTheme = { screens.push(PushedScreenType.Theme(EditTargetType.Layout(top.name))) },
                                onEditConfig = { screens.push(PushedScreenType.Config(EditTargetType.Layout(top.name))) },
                                onEditOverrides = {
                                    screens.push(PushedScreenType.Overrides(EditTargetType.Layout(top.name, FIRST_ORIENTATION)))
                                },
                                onEditBuffer = { screens.push(PushedScreenType.Buffer(top.name)) },
                                onEditGrid = { screens.push(PushedScreenType.Grid(top.name)) },
                                onOpenGeometryDialog = {
                                    screens.push(PushedScreenType.GeometryDialog(EditTargetType.Layout(top.name)))
                                },
                                onCellTap = { position -> screens.push(PushedScreenType.Cell(top.name, position)) },
                                onRename = { newName ->
                                    commit(editor.renameLayout(top.name, newName)) {
                                        screens.pick(TopScreenType.Layout(newName))
                                    }
                                },
                                onDelete = { commit(editor.deleteLayout(top.name)) },
                                modifier = topModifier,
                            )
                        }
                        TopScreenType.Global -> GlobalScreenUI(
                            previewLayout = remember(editor.draft) { GlobalOnlyLayout.of(editor.draft) },
                            onOpenGeometryDialog = { screens.push(PushedScreenType.GeometryDialog(EditTargetType.Global())) },
                            onEditTheme = { screens.push(PushedScreenType.Theme(EditTargetType.Global())) },
                            onEditConfig = { screens.push(PushedScreenType.Config(EditTargetType.Global())) },
                            onEditOverrides = {
                                screens.push(PushedScreenType.Overrides(EditTargetType.Global(FIRST_ORIENTATION)))
                            },
                            modifier = topModifier,
                        )
                        TopScreenType.HostFieldRules -> HostFieldRuleListScreenUI(
                            rules = hostFieldRules,
                            onAdd = { screens.push(PushedScreenType.Rule(null)) },
                            onEdit = { screens.push(PushedScreenType.Rule(it)) },
                            onDelete = { commit(editor.deleteRule(it)) },
                            onReorder = { commit(editor.setRules(it)) },
                            modifier = topModifier,
                        )
                    }
                }

                val pushedModifier = Modifier.fillMaxSize()
                when (val pushed = screens.pushed) {
                    null -> {}
                    is PushedScreenType.Config -> LayoutConfigScreenUI(
                        target = pushed.target,
                        draft = editor.draft,
                        onApply = { config -> commit(updateConfig(pushed.target) { config }) },
                        onMessage = onMessage,
                        onBack = screens::pop,
                        modifier = pushedModifier,
                    )
                    is PushedScreenType.Theme -> ThemeScreenUI(
                        target = pushed.target,
                        draft = editor.draft,
                        onApply = { theme ->
                            commit(updateConfig(pushed.target) { it.copy(theme = theme.takeIf { t -> t != PartialLayoutThemeType() }) })
                        },
                        onBack = screens::pop,
                        modifier = pushedModifier,
                    )
                    is PushedScreenType.Grid -> {
                        val layout = editor.draft.layoutsByName[pushed.layoutName]
                        val resolvedLayout = resolvedConfig.layoutsByName[pushed.layoutName]
                        if (layout != null && resolvedLayout != null) {
                            GridScreenUI(
                                layout = layout,
                                global = editor.draft.globalLayoutsConfig,
                                startGridWeights = resolvedLayout.gridWeights,
                                onBack = screens::pop,
                                onApply = { newCells, newGridWeights ->
                                    val hadOverrideWeights = layout.configWhen.values.any { it.gridWeights != null }
                                    commit(editor.setLayoutGrid(pushed.layoutName, newCells, newGridWeights)) {
                                        val overrides = editor.draft.layoutsByName[pushed.layoutName]?.configWhen.orEmpty()
                                        if (hadOverrideWeights && overrides.values.none { it.gridWeights != null }) {
                                            onMessage(DisplayText.Resource(Strings.editor_grid_weights_override_removed))
                                        }
                                    }
                                },
                                modifier = pushedModifier,
                            )
                        }
                    }
                    is PushedScreenType.Buffer -> {
                        val layout = editor.draft.layoutsByName[pushed.layoutName]
                        val resolvedLayout = resolvedConfig.layoutsByName[pushed.layoutName]
                        if (layout != null && resolvedLayout != null) {
                            BufferScreenUI(
                                layout = layout,
                                previewLayout = resolvedLayout,
                                onBack = screens::pop,
                                onApply = { newBuffer ->
                                    commit(editor.setBuffer(pushed.layoutName, newBuffer))
                                },
                                modifier = pushedModifier,
                            )
                        }
                    }
                    is PushedScreenType.GeometryDialog -> GeometryDialogUI(
                        target = pushed.target,
                        draft = editor.draft,
                        saved = editor.saved,
                        onSave = { config -> commit(updateConfig(pushed.target) { config }) },
                        onCancel = screens::pop,
                    )
                    PushedScreenType.AddLayoutDialog -> AddLayoutDialogUI(
                        layoutNames = editor.draft.layouts.map { it.name },
                        onCreate = { copyFrom ->
                            val newName = editor.newLayoutName(copyFrom)
                            commit(editor.addLayout(newName, copyFrom)) { screens.pick(TopScreenType.Layout(newName)) }
                        },
                        onDismiss = screens::pop,
                    )
                    is PushedScreenType.Overrides -> {
                        val target = pushed.target
                        val previewLayout = when (target) {
                            is EditTargetType.Global -> remember(editor.draft, target) {
                                GlobalOnlyLayout.of(editor.draft, target.orientation)
                            }
                            is EditTargetType.Layout -> resolvedConfig.layoutsByNameFor(target.orientation)[target.name]
                        }
                        if (previewLayout != null) {
                            OverridesScreenUI(
                                target = target,
                                draft = editor.draft,
                                previewLayout = previewLayout,
                                onPickOrientation = { screens.replace(PushedScreenType.Overrides(target.withOrientation(it))) },
                                onOpenGeometryDialog = { screens.push(PushedScreenType.GeometryDialog(target)) },
                                onEditTheme = { screens.push(PushedScreenType.Theme(target)) },
                                onEditConfig = { screens.push(PushedScreenType.Config(target)) },
                                onRemove = { config -> commit(updateConfig(target) { config }, closeScreen = false) },
                                onBack = screens::pop,
                                modifier = pushedModifier,
                            )
                        }
                    }
                    is PushedScreenType.Cell -> {
                        val layout = editor.draft.layoutsByName[pushed.layoutName]
                        val resolvedLayout = resolvedConfig.layoutsByName[pushed.layoutName]
                        if (layout != null && resolvedLayout != null) {
                            val position = pushed.position
                            CellScreenUI(
                                position = position,
                                cell = layout.cells.getOrNull(position.row)?.getOrNull(position.col)
                                    ?: PartialKeyCellType(),
                                allLayouts = editor.draft.layoutsByName,
                                layoutConfig = resolvedLayout.config,
                                onBack = screens::pop,
                                onApply = { cell -> commit(editor.setCell(pushed.layoutName, position, cell)) },
                                onMessage = onMessage,
                                modifier = pushedModifier,
                            )
                        }
                    }
                    is PushedScreenType.Rule -> HostFieldRuleScreenUI(
                        rule = pushed.index?.let { hostFieldRules.getOrNull(it) },
                        onBack = screens::pop,
                        onApply = { rule -> commit(editor.setRule(pushed.index, rule)) },
                        onMessage = onMessage,
                        modifier = pushedModifier,
                    )
                    PushedScreenType.RawToml -> RawTomlScreenUI(
                        initialToml = remember(editor.draft) { editor.draftToml() },
                        onApply = { text -> commit(editor.replaceFromToml(text)) },
                        onBack = screens::pop,
                        onCopy = onCopyToml,
                        modifier = pushedModifier,
                    )
                }
            }
        }
    }
}
