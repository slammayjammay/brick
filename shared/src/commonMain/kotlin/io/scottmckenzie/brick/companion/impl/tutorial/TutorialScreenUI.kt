package io.scottmckenzie.brick.companion.impl.tutorial

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.scottmckenzie.brick.savedconfig.ConfigLoadResultType
import io.scottmckenzie.brick.savedconfig.ConfigLoader
import io.scottmckenzie.brick.textfield.TextClipboard
import io.scottmckenzie.brick.tutorial.TutorialSection
import io.scottmckenzie.brick.tutorial.TutorialUI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// The tutorial's demos run on the default config. Try out runs on the config
// the keyboard shows.
@Composable
internal fun TutorialScreenUI(
    configLoader: ConfigLoader,
    clipboard: TextClipboard,
    startSection: TutorialSection,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loadDemoConfig: suspend () -> ConfigLoadResultType = remember(configLoader) {
        { withContext(Dispatchers.Default) { configLoader.loadDefault() } }
    }
    val loadTryOutConfig = remember(configLoader) { configLoader::load }
    TutorialUI(loadDemoConfig, loadTryOutConfig, clipboard, modifier, startSection, onExit = onBack)
}
