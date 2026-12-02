package io.scottmckenzie.brick.tutorial.impl.widget

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.markdown.MarkdownWidgetTagType
import io.scottmckenzie.brick.tutorial.impl.demokeyboard.DemoKeyboardPlaceholderUI
import io.scottmckenzie.brick.tutorial.impl.demokeyboard.DemoKeyboardUI
import io.scottmckenzie.brick.tutorial.impl.demokeyboard.rememberDemoKeyboard
import io.scottmckenzie.brick.tutorial.impl.interactiondemo.DemoPlayerUI
import io.scottmckenzie.brick.tutorial.impl.interactiondemo.DemoStillUI
import io.scottmckenzie.brick.tutorial.impl.typing.TypingPlanner

// The <Keyboard .../> markdown widget on the config [demoConfig] loads: a
// still, a played or typing keyboard, or a working one, as the tag asks.
@Composable
internal fun KeyboardWidgetUI(tag: MarkdownWidgetTagType, demoConfig: DemoConfig) {
    val keyboard = remember(tag) { KeyboardWidgetTag.read(tag) }
    // Narrower than the page so the space beside it stays free for scrolling.
    val modifier = Modifier.fillMaxWidth(0.85f)
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        DemoConfigUI(demoConfig, placeholder = { DemoKeyboardPlaceholderUI(modifier) }) { config ->
            KeyboardWidgetContentUI(keyboard, config, modifier)
        }
    }
}

@Composable
private fun KeyboardWidgetContentUI(keyboard: KeyboardWidgetTagType, config: ConfigType, modifier: Modifier) {
    val steps = remember(config, keyboard) {
        keyboard.typing?.let { TypingPlanner(config).plan(keyboard.init, it) } ?: keyboard.steps
    }
    when {
        keyboard.still -> DemoStillUI(
            config = config,
            init = keyboard.init,
            step = steps.singleOrNull(),
            modifier = modifier,
            withDisplay = keyboard.withDisplay,
        )
        steps.isNotEmpty() -> DemoPlayerUI(
            config = config,
            init = keyboard.init,
            steps = steps,
            modifier = modifier,
            withDisplay = keyboard.withDisplay,
        )
        else -> DemoKeyboardUI(
            keyboard = rememberDemoKeyboard(config, keyboard.init),
            modifier = modifier,
            withDisplay = keyboard.withDisplay,
        )
    }
}
