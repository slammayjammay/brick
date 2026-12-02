package io.scottmckenzie.brick.companion.impl

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.uilocalization.Localized
import kotlinx.coroutines.launch

// The space around a screen's content, with a snackbar for its messages.
// [content] is given a function that shows messages in the snackbar, each on
// its own line.
@Composable
internal fun ScreenFrameUI(
    modifier: Modifier = Modifier,
    content: @Composable (showMessages: (List<DisplayText>) -> Unit) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val load = Localized.rememberLoad()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            content { messages ->
                if (messages.isNotEmpty()) {
                    scope.launch {
                        val text = messages.map { load(it) }.joinToString("\n")
                        snackbarHostState.showSnackbar(text, withDismissAction = true)
                    }
                }
            }
        }
    }
}
