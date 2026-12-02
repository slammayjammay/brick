package io.scottmckenzie.brick.companion.impl.keyboardconfig

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.scottmckenzie.brick.companion.impl.ActionResultType
import io.scottmckenzie.brick.config.ConfigResolveResultType
import io.scottmckenzie.brick.config.ConfigResolver
import io.scottmckenzie.brick.configtoml.ConfigParseResultType
import io.scottmckenzie.brick.configtoml.ConfigToml
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.savedconfig.ActiveConfigResultType
import io.scottmckenzie.brick.savedconfig.ActiveConfigType
import io.scottmckenzie.brick.savedconfig.ActiveNameResultType
import io.scottmckenzie.brick.savedconfig.ConfigListResultType
import io.scottmckenzie.brick.savedconfig.ConfigReadResultType
import io.scottmckenzie.brick.savedconfig.ConfigSaveResultType
import io.scottmckenzie.brick.savedconfig.ConfigWriteResultType
import io.scottmckenzie.brick.savedconfig.SavedConfigs
import io.scottmckenzie.brick.userfiles.FileReadResultType
import io.scottmckenzie.brick.userfiles.FileWriteResultType
import io.scottmckenzie.brick.userfiles.PickedFile
import io.scottmckenzie.brick.userfiles.PickedSaveLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// What the keyboard config screen shows (the active config's name and the
// saved config names) and what its buttons do. Each action returns the text
// to show the user.
internal class KeyboardConfigScreen(private val savedConfigs: SavedConfigs) {
    // The active saved config's name, or null for the default.
    var activeName by mutableStateOf<String?>(null)
        private set

    var savedNames by mutableStateOf<List<String>>(emptyList())
        private set

    suspend fun refreshActiveName(): ActionResultType = when (val name = savedConfigs.active()) {
        is ActiveNameResultType.Found -> {
            activeName = (name.active as? ActiveConfigType.Saved)?.name
            ActionResultType.Succeeded()
        }
        is ActiveNameResultType.ResetToDefault -> {
            activeName = null
            ActionResultType.Succeeded(name.message)
        }
        is ActiveNameResultType.Failed -> {
            activeName = null
            ActionResultType.Failed(DisplayText.Resource(Strings.keyboard_config_read_active_failed, listOf(name.message)))
        }
    }

    suspend fun refreshSavedNames(): ActionResultType = when (val list = savedConfigs.list()) {
        is ConfigListResultType.Found -> {
            savedNames = list.names
            ActionResultType.Succeeded()
        }
        is ConfigListResultType.Failed -> {
            savedNames = emptyList()
            ActionResultType.Failed(DisplayText.Resource(Strings.keyboard_config_list_failed, listOf(list.message)))
        }
    }

    suspend fun import(file: PickedFile): ActionResultType {
        val picked = when (val read = file.read(SavedConfigs.MAX_BYTES)) {
            is FileReadResultType.Read -> read.file
            is FileReadResultType.TooLarge ->
                return ActionResultType.Failed(DisplayText.Resource(Strings.keyboard_config_import_too_large, listOf(read.maxBytes / 1024)))
            is FileReadResultType.Failed -> return importFailed(read.message)
        }
        problemWith(picked.text)?.let { return importFailed(it) }
        val rawName = picked.name?.substringBeforeLast('.').orEmpty()
        return when (val saved = savedConfigs.saveAsActive(rawName, picked.text)) {
            is ConfigSaveResultType.Saved -> succeeded(DisplayText.Resource(Strings.keyboard_config_imported, listOf(saved.name)))
            is ConfigSaveResultType.Failed -> importFailed(saved.message)
        }
    }

    suspend fun export(location: PickedSaveLocation): ActionResultType {
        val text = when (val active = savedConfigs.loadActive()) {
            is ActiveConfigResultType.Found -> active.text
            is ActiveConfigResultType.Failed ->
                return ActionResultType.Failed(DisplayText.Resource(Strings.keyboard_config_export_failed, listOf(active.message)))
        }
        return when (val written = location.write(text)) {
            is FileWriteResultType.Written -> ActionResultType.Succeeded(DisplayText.Resource(Strings.keyboard_config_exported))
            is FileWriteResultType.Cancelled -> ActionResultType.Succeeded()
            is FileWriteResultType.Failed ->
                ActionResultType.Failed(DisplayText.Resource(Strings.keyboard_config_export_failed, listOf(written.message)))
        }
    }

    suspend fun select(name: String): ActionResultType {
        val text = when (val read = savedConfigs.load(name)) {
            is ConfigReadResultType.Found -> read.text
            ConfigReadResultType.Missing ->
                return ActionResultType.Failed(DisplayText.Resource(Strings.keyboard_config_load_missing, listOf(name)))
            is ConfigReadResultType.Failed -> return selectFailed(name, read.message)
        }
        problemWith(text)?.let { return selectFailed(name, it) }
        return when (val active = savedConfigs.setActive(name)) {
            ConfigWriteResultType.Success -> succeeded(DisplayText.Resource(Strings.keyboard_config_loaded, listOf(name)))
            is ConfigWriteResultType.Failed -> selectFailed(name, active.message)
        }
    }

    suspend fun resetToDefault(): ActionResultType =
        when (val reset = savedConfigs.setActive(null)) {
            ConfigWriteResultType.Success -> succeeded(DisplayText.Resource(Strings.keyboard_config_reset))
            is ConfigWriteResultType.Failed ->
                ActionResultType.Failed(DisplayText.Resource(Strings.keyboard_config_reset_failed, listOf(reset.message)))
        }

    suspend fun delete(name: String): ActionResultType {
        val deleted = savedConfigs.delete(name)
        val namesProblem = refreshSavedNames().message
        val nameProblem = refreshActiveName().message
        val problems = listOfNotNull(namesProblem, nameProblem)
        return when (deleted) {
            ConfigWriteResultType.Success ->
                ActionResultType.Succeeded(DisplayText.Resource(Strings.keyboard_config_deleted, listOf(name)), problems)
            is ConfigWriteResultType.Failed -> ActionResultType.Failed(
                DisplayText.Resource(Strings.keyboard_config_delete_failed, listOf(name, deleted.message)),
                problems,
            )
        }
    }

    private suspend fun succeeded(message: DisplayText): ActionResultType =
        ActionResultType.Succeeded(message, listOfNotNull(refreshActiveName().message))

    private fun importFailed(reason: DisplayText) =
        ActionResultType.Failed(DisplayText.Resource(Strings.keyboard_config_import_failed, listOf(reason)))

    private fun selectFailed(name: String, reason: DisplayText) =
        ActionResultType.Failed(DisplayText.Resource(Strings.keyboard_config_load_failed, listOf(name, reason)))

    // Why [text] is not a usable config, or null when it is.
    private suspend fun problemWith(text: String): DisplayText? = withContext(Dispatchers.Default) {
        when (val parsed = ConfigToml.parse(text)) {
            is ConfigParseResultType.Failed -> parsed.message
            is ConfigParseResultType.Parsed -> when (val resolved = ConfigResolver.resolve(parsed.config)) {
                is ConfigResolveResultType.Resolved -> null
                is ConfigResolveResultType.Failed -> ConfigToml.problemText(resolved.problem)
            }
        }
    }
}
