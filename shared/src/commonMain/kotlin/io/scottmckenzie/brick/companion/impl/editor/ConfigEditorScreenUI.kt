package io.scottmckenzie.brick.companion.impl.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.scottmckenzie.brick.companion.impl.ActionResultType
import io.scottmckenzie.brick.companion.impl.ScreenFrameUI
import io.scottmckenzie.brick.configeditor.ConfigEditorUI
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.savedconfig.SavedConfigs
import io.scottmckenzie.brick.textfield.TextClipboard
import io.scottmckenzie.brick.uilocalization.Localized
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch

@Composable
internal fun ConfigEditorScreenUI(
    savedConfigs: SavedConfigs,
    clipboard: TextClipboard,
    hasSystemKeyboard: Boolean,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    val screen = remember(savedConfigs) { ConfigEditorScreen(savedConfigs) }
    val coroutineScope = rememberCoroutineScope()
    var showExitConfirm by remember { mutableStateOf(false) }
    // The name the save dialog opens with; null while the dialog is closed.
    var saveAsPrefill by remember { mutableStateOf<String?>(null) }

    var showPreviewDialog by remember { mutableStateOf(false) }

    DisposableEffect(screen) {
        // NonCancellable: this screen's scope is already cancelled here.
        onDispose { coroutineScope.launch(NonCancellable) { screen.stopPreview() } }
    }

    LaunchedEffect(screen) {
        screen.open()
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = screen.editor?.hasUnsavedChanges == true,
        onBackCompleted = { showExitConfirm = true },
    )

    ScreenFrameUI(modifier) { showMessages ->
        val editing = screen.editor

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        if (editing?.hasUnsavedChanges == true) showExitConfirm = true else onBack()
                    },
                ) {
                    Text(Localized.text(Strings.editor_exit))
                }
                OutlinedButton(
                    // The prefill name is worked out before the dialog opens,
                    // so the field is never shown empty and then filled in
                    // underneath the user.
                    onClick = {
                        coroutineScope.launch { saveAsPrefill = screen.saveNamePrefill() }
                    },
                    enabled = editing != null,
                ) {
                    Text(Localized.text(Strings.button_save))
                }
                if (hasSystemKeyboard) {
                    OutlinedButton(
                        // The preview is set before the dialog opens: the
                        // dialog's field takes focus, which opens the
                        // keyboard, which loads whatever is set by then.
                        onClick = {
                            coroutineScope.launch {
                                when (val started = screen.startPreview()) {
                                    is ActionResultType.Succeeded -> showPreviewDialog = true
                                    is ActionResultType.Failed -> showMessages(started.messages)
                                }
                            }
                        },
                        enabled = editing != null,
                    ) {
                        Text(Localized.text(Strings.editor_try_out))
                    }
                }
            }
            HorizontalDivider()
            if (editing != null) {
                ConfigEditorUI(
                    editor = editing,
                    onCopyToml = { text -> clipboard.copy(text) },
                    onMessage = { showMessages(listOf(it)) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            } else {
                // A persistent banner rather than an indefinite snackbar: the
                // snackbar reads as an infinite animation to the Compose test
                // infra (waitForIdle never returns).
                screen.loadError?.let { message ->
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            Localized.text(Strings.editor_open_failed_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            Localized.text(message),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            Localized.text(
                                Strings.editor_open_failed_help,
                                Localized.text(Strings.keyboard_config_select_saved),
                                Localized.text(Strings.keyboard_config_default),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        if (showExitConfirm) {
            ExitConfirmDialogUI(
                onExit = {
                    showExitConfirm = false
                    onBack()
                },
                onCancel = { showExitConfirm = false },
            )
        }

        saveAsPrefill?.let { prefill ->
            SaveAsDialogUI(
                prefill = prefill,
                onSave = { name ->
                    saveAsPrefill = null
                    coroutineScope.launch { showMessages(screen.saveAs(name).messages) }
                },
                onCancel = { saveAsPrefill = null },
            )
        }

        if (showPreviewDialog) {
            PreviewDialogUI(
                onClose = { showPreviewDialog = false },
                onClearPreview = {
                    showPreviewDialog = false
                    coroutineScope.launch { showMessages(screen.stopPreview().messages) }
                },
            )
        }
    }
}
