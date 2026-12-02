package io.scottmckenzie.brick.tutorial.impl.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.tutorial.impl.demokeyboard.DemoKeyboardPlaceholderUI
import io.scottmckenzie.brick.tutorial.impl.demokeyboard.DemoKeyboardUI
import io.scottmckenzie.brick.tutorial.impl.demokeyboard.rememberDemoKeyboard

// The <KeyboardContainerVsBody/> markdown widget: a working keyboard (the body)
// inside a black box (the container). The body is narrower than the
// container, centered, flush with the container top and lifted off the
// container bottom. The body runs on the config [demoConfig] loads.
@Composable
internal fun KeyboardContainerVsBodyWidgetUI(demoConfig: DemoConfig) {
    // Narrower than the page so the space beside it stays free for scrolling.
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier.fillMaxWidth(0.85f).background(Color.Black),
            contentAlignment = Alignment.TopCenter,
        ) {
            val bodyModifier = Modifier.fillMaxWidth(0.8f).padding(bottom = 24.dp)
            DemoConfigUI(demoConfig, placeholder = { DemoKeyboardPlaceholderUI(bodyModifier) }) { config ->
                DemoKeyboardUI(keyboard = rememberDemoKeyboard(config), modifier = bodyModifier)
            }
        }
    }
}
