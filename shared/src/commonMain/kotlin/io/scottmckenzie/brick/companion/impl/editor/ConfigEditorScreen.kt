package io.scottmckenzie.brick.companion.impl.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.scottmckenzie.brick.companion.impl.ActionResultType
import io.scottmckenzie.brick.configeditor.ConfigEditor
import io.scottmckenzie.brick.configeditor.ConfigEditorOpenResultType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.savedconfig.ActiveConfigResultType
import io.scottmckenzie.brick.savedconfig.ActiveConfigType
import io.scottmckenzie.brick.savedconfig.ActiveNameResultType
import io.scottmckenzie.brick.savedconfig.ConfigSaveResultType
import io.scottmckenzie.brick.savedconfig.ConfigWriteResultType
import io.scottmckenzie.brick.savedconfig.SavedConfigs

// What the config editor screen edits (the active config, once opened) and
// what its buttons do. Each action returns the text to show the user.
internal class ConfigEditorScreen(private val savedConfigs: SavedConfigs) {
    // Null until [open] succeeds.
    var editor by mutableStateOf<ConfigEditor?>(null)
        private set

    // Why [open] failed, or null.
    var loadError by mutableStateOf<DisplayText?>(null)
        private set

    suspend fun open() {
        val text = when (val active = savedConfigs.loadActive()) {
            is ActiveConfigResultType.Found -> active.text
            is ActiveConfigResultType.Failed -> {
                loadError = active.message
                return
            }
        }
        when (val opened = ConfigEditor.open(text)) {
            is ConfigEditorOpenResultType.Opened -> editor = opened.editor
            is ConfigEditorOpenResultType.Failed -> loadError = opened.reason
        }
    }

    // The name the save dialog starts with.
    suspend fun saveNamePrefill(): String = when (val name = savedConfigs.active()) {
        is ActiveNameResultType.Found -> when (val active = name.active) {
            ActiveConfigType.Default -> SavedConfigs.DEFAULT_NAME
            is ActiveConfigType.Saved -> active.name
        }
        is ActiveNameResultType.ResetToDefault, is ActiveNameResultType.Failed -> SavedConfigs.DEFAULT_NAME
    }

    suspend fun saveAs(rawName: String): ActionResultType {
        val editing = editor
            ?: return ActionResultType.Failed(DisplayText.Resource(Strings.editor_save_failed_no_config))
        // The draft as it was when the save started, so an edit made while
        // the save writes still counts as unsaved.
        val draft = editing.draft
        return when (val saved = savedConfigs.saveAsActive(rawName, editing.draftToml())) {
            is ConfigSaveResultType.Saved -> {
                editing.markSaved(draft)
                ActionResultType.Succeeded(DisplayText.Resource(Strings.editor_saved_as, listOf(saved.name)))
            }
            is ConfigSaveResultType.Failed ->
                ActionResultType.Failed(DisplayText.Resource(Strings.editor_save_failed, listOf(saved.message)))
        }
    }

    suspend fun startPreview(): ActionResultType {
        val text = editor?.draftToml()
            ?: return ActionResultType.Failed(DisplayText.Resource(Strings.editor_preview_start_failed_no_config))
        return when (val set = savedConfigs.setPreview(text)) {
            ConfigWriteResultType.Success -> ActionResultType.Succeeded()
            is ConfigWriteResultType.Failed ->
                ActionResultType.Failed(DisplayText.Resource(Strings.editor_preview_start_failed, listOf(set.message)))
        }
    }

    suspend fun stopPreview(): ActionResultType = when (val cleared = savedConfigs.clearPreview()) {
        ConfigWriteResultType.Success -> ActionResultType.Succeeded()
        is ConfigWriteResultType.Failed ->
            ActionResultType.Failed(DisplayText.Resource(Strings.editor_preview_stop_failed, listOf(cleared.message)))
    }
}
