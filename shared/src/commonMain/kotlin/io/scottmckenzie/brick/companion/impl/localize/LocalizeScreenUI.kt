package io.scottmckenzie.brick.companion.impl.localize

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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.applanguage.LanguageName
import io.scottmckenzie.brick.companion.impl.ActionResultType
import io.scottmckenzie.brick.companion.impl.ActivatableListUI
import io.scottmckenzie.brick.companion.impl.ScreenFrameUI
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.savedtranslation.SavedTranslations
import io.scottmckenzie.brick.savedtranslation.SavedTranslationsStateType
import io.scottmckenzie.brick.uilocalization.Localized
import io.scottmckenzie.brick.userfiles.UserFiles
import kotlinx.coroutines.launch

@Composable
internal fun LocalizeScreenUI(
    savedTranslations: SavedTranslations,
    userFiles: UserFiles,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    val screen = remember(savedTranslations) { LocalizeScreen(savedTranslations) }
    val coroutineScope = rememberCoroutineScope()
    var importProblems by remember { mutableStateOf<List<DisplayText>>(emptyList()) }
    var showSelectDialog by remember { mutableStateOf(false) }
    val state = savedTranslations.state.collectAsState().value
    val activeLanguage = (state as? SavedTranslationsStateType.Loaded)?.translation?.language

    ScreenFrameUI(modifier) { showMessages ->
        val exportTranslation = userFiles.rememberSavePicker { location ->
            coroutineScope.launch { showMessages(TranslationExport.export(location).messages) }
        }
        val importTranslation = userFiles.rememberOpenPicker { file ->
            coroutineScope.launch {
                val result = TranslationImport.import(file, savedTranslations)
                if (result is ActionResultType.Succeeded && result.problems.isNotEmpty()) {
                    importProblems = result.problems
                } else {
                    showMessages(result.messages)
                }
            }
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
                text = Localized.text(Strings.localize_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = Localized.text(Strings.localize_intro),
                style = MaterialTheme.typography.bodyMedium,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = Localized.text(Strings.localize_export_help),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(
                    onClick = { exportTranslation(TranslationExport.FILE_NAME) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(Localized.text(Strings.localize_export))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = Localized.text(Strings.localize_import_help),
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = importTranslation,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(Localized.text(Strings.localize_import))
                    }
                    // The languages load first so the dialog opens already filled.
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                showMessages(screen.refreshLanguages().messages)
                                showSelectDialog = true
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(Localized.text(Strings.localize_select_imported))
                    }
                }
            }
        }


        if (showSelectDialog) {
            ActivatableListUI(
                title = Localized.text(Strings.localize_select_title),
                defaultLabel = Localized.text(Strings.localize_default),
                ids = screen.languages,
                activeId = activeLanguage,
                deleteTitle = Localized.text(Strings.localize_delete_title),
                deleteText = { DisplayText.Resource(Strings.localize_delete_text, listOf(it)) },
                deleteDescription = { DisplayText.Resource(Strings.localize_delete_named, listOf(it)) },
                onDefaultClick = {
                    coroutineScope.launch {
                        val result = screen.selectDefault()
                        if (result is ActionResultType.Succeeded) showSelectDialog = false
                        showMessages(result.messages)
                    }
                },
                onActivate = { language ->
                    coroutineScope.launch {
                        val result = screen.select(language)
                        if (result is ActionResultType.Succeeded) showSelectDialog = false
                        showMessages(result.messages)
                    }
                },
                onDelete = { language -> coroutineScope.launch { showMessages(screen.delete(language).messages) } },
                onClose = { showSelectDialog = false },
                testTag = "selectTranslation",
                labelOf = LanguageName::of,
            )
        }

        if (importProblems.isNotEmpty()) {
            TranslationProblemsDialogUI(
                problems = importProblems,
                onClose = { importProblems = emptyList() },
            )
        }
    }
}
