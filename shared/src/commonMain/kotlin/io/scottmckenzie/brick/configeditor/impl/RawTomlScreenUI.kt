package io.scottmckenzie.brick.configeditor.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized
import kotlinx.coroutines.launch

// Edits the whole config as TOML text.
@Composable
internal fun RawTomlScreenUI(
    initialToml: String,
    onApply: (String) -> Unit,
    onBack: () -> Unit,
    onCopy: suspend (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    val tomlState = remember(initialToml) { TextFieldState(initialToml) }

    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EditorHeaderUI(
                title = Localized.text(Strings.editor_raw_toml_title),
                onBack = onBack,
                backTestTag = "rawTomlBack",
                onApply = { onApply(tomlState.text.toString()) },
                applyTestTag = "rawTomlApply",
            )
            OutlinedTextField(
                state = tomlState,
                placeholder = { Text(Localized.text(Strings.editor_raw_toml_placeholder)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("rawTomlInput"),
            )
            OutlinedButton(
                onClick = {
                    coroutineScope.launch { onCopy(tomlState.text.toString()) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rawTomlCopy"),
            ) {
                Text(Localized.text(Strings.editor_raw_toml_copy))
            }
        }
    }
}
