package io.scottmckenzie.brick.tutorial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Toc
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.savedconfig.ConfigLoadResultType
import io.scottmckenzie.brick.textfield.TextClipboard
import io.scottmckenzie.brick.tutorial.impl.page.TutorialNavigator
import io.scottmckenzie.brick.tutorial.impl.page.TutorialPageUI
import io.scottmckenzie.brick.tutorial.impl.widget.DemoConfig
import io.scottmckenzie.brick.uilocalization.Localized

private val TUTORIAL_PADDING = 16.dp

// [loadDemoConfig] loads the config the demo keyboards run on, once, when
// they are first shown. [loadTryOutConfig] loads the config Try out runs on,
// each time Try out is shown.
@Composable
fun TutorialUI(
    loadDemoConfig: suspend () -> ConfigLoadResultType,
    loadTryOutConfig: suspend () -> ConfigLoadResultType,
    clipboard: TextClipboard,
    modifier: Modifier = Modifier,
    startSection: TutorialSection = TutorialSection.Intro,
    exitLabel: String = Localized.text(Strings.tutorial_exit),
    onExit: () -> Unit = {},
    contentMaxWidth: Dp = Dp.Unspecified,
) {
    val navigator = remember { TutorialNavigator(startSection) }
    val demoConfig = remember(loadDemoConfig) { DemoConfig(loadDemoConfig) }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val sidePadding = if (contentMaxWidth.isSpecified) ((maxWidth - contentMaxWidth) / 2).coerceAtLeast(0.dp) else 0.dp
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = sidePadding).padding(TUTORIAL_PADDING),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                OutlinedButton(onClick = onExit) {
                    Text(exitLabel)
                }
                Box {
                    var menuOpen by remember { mutableStateOf(false) }
                    OutlinedButton(onClick = { menuOpen = true }) {
                        Icon(Icons.AutoMirrored.Filled.Toc, contentDescription = Localized.text(Strings.tutorial_section))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        TutorialSection.entries.forEach { section ->
                            val active = section == navigator.section
                            DropdownMenuItem(
                                text = { Text(Localized.text(section.label)) },
                                onClick = {
                                    navigator.show(section)
                                    menuOpen = false
                                },
                                colors = if (active) {
                                    MenuDefaults.itemColors(textColor = MaterialTheme.colorScheme.primary)
                                } else {
                                    MenuDefaults.itemColors()
                                },
                            )
                        }
                    }
                }
            }
            TutorialPageUI(
                navigator = navigator,
                demoConfig = demoConfig,
                loadTryOutConfig = loadTryOutConfig,
                clipboard = clipboard,
                padding = TUTORIAL_PADDING,
                sidePadding = sidePadding,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
    }
}
