package io.scottmckenzie.brick.companion.impl.keyboardconfig

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.companion.impl.ActionResultType
import io.scottmckenzie.brick.companion.impl.ActivatableListUI
import io.scottmckenzie.brick.companion.impl.ScreenFrameUI
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.savedconfig.SavedConfigs
import io.scottmckenzie.brick.uilocalization.Localized
import io.scottmckenzie.brick.userfiles.UserFiles
import kotlinx.coroutines.launch

@Composable
internal fun KeyboardConfigScreenUI(
    savedConfigs: SavedConfigs,
    userFiles: UserFiles,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onConfigEditorClick: () -> Unit = {},
) {
    val screen = remember(savedConfigs) { KeyboardConfigScreen(savedConfigs) }
    val coroutineScope = rememberCoroutineScope()
    var showSelectConfigDialog by remember { mutableStateOf(false) }

    ScreenFrameUI(modifier) { showMessages ->
        LaunchedEffect(screen) {
            showMessages(screen.refreshActiveName().messages)
        }

        val filePicker = userFiles.rememberOpenPicker { file ->
            coroutineScope.launch { showMessages(screen.import(file).messages) }
        }

        val exportLauncher = userFiles.rememberSavePicker { location ->
            coroutineScope.launch { showMessages(screen.export(location).messages) }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            OutlinedButton(onClick = onBack) {
                Text(Localized.text(Strings.button_back))
            }
            Text(
                text = Localized.text(Strings.keyboard_config_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = Localized.text(Strings.keyboard_config_import_help),
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { filePicker() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(Localized.text(Strings.keyboard_config_import))
                    }
                    // The names load first so the dialog opens already filled.
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                showMessages(screen.refreshSavedNames().messages)
                                showSelectConfigDialog = true
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(Localized.text(Strings.keyboard_config_select_saved))
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = Localized.text(Strings.keyboard_config_editor_help),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(
                    onClick = onConfigEditorClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(Localized.text(Strings.keyboard_config_editor))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = Localized.text(Strings.keyboard_config_export_help),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(
                    onClick = { exportLauncher("brick_config.toml") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(Localized.text(Strings.keyboard_config_export))
                }
            }
        }

        if (showSelectConfigDialog) {
            ActivatableListUI(
                title = Localized.text(Strings.keyboard_config_select_title),
                defaultLabel = Localized.text(Strings.keyboard_config_default),
                ids = screen.savedNames,
                activeId = screen.activeName,
                deleteTitle = Localized.text(Strings.keyboard_config_delete_title),
                deleteText = { DisplayText.Resource(Strings.keyboard_config_delete_text, listOf(it)) },
                deleteDescription = { DisplayText.Resource(Strings.keyboard_config_delete_named, listOf(it)) },
                onDefaultClick = {
                    coroutineScope.launch {
                        val result = screen.resetToDefault()
                        if (result is ActionResultType.Succeeded) showSelectConfigDialog = false
                        showMessages(result.messages)
                    }
                },
                onActivate = { name ->
                    coroutineScope.launch {
                        val result = screen.select(name)
                        if (result is ActionResultType.Succeeded) showSelectConfigDialog = false
                        showMessages(result.messages)
                    }
                },
                onDelete = { name -> coroutineScope.launch { showMessages(screen.delete(name).messages) } },
                onClose = { showSelectConfigDialog = false },
                testTag = "selectConfig",
            )
        }
    }
}
