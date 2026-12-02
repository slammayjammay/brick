package io.scottmckenzie.brick.tutorial.impl.demokeyboard

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.brickcore.BrickEditor
import io.scottmckenzie.brick.fieldtraits.FieldTraitsType
import io.scottmckenzie.brick.textfield.InMemoryTextEditor
import io.scottmckenzie.brick.textfield.TextViewport
import kotlinx.coroutines.CoroutineScope

// A keyboard that types into its own [textState], with no platform behind it.
// Starts on the layout the config picks for its field, then runs [init] in
// order.
internal class DemoKeyboard(
    scope: CoroutineScope,
    config: ConfigType,
    init: List<BrickCommandType> = emptyList(),
) {
    val textState = TextFieldState()
    val viewport = TextViewport()
    val editor: BrickEditor = BrickEditor(config, scope, InMemoryTextEditor(textState, FieldTraitsType.Plain, viewport = viewport)).also { editor ->
        editor.startInput(config)
        init.forEach(editor::handleCommandOrSequence)
    }

    fun stop() {
        editor.onStop()
        editor.close()
    }

    companion object {
        // Width over height.
        const val ASPECT_RATIO = 4f / 3f
    }
}

// A [DemoKeyboard], stopped when it leaves the composition.
@Composable
internal fun rememberDemoKeyboard(
    config: ConfigType,
    init: List<BrickCommandType> = emptyList(),
): DemoKeyboard {
    val coroutineScope = rememberCoroutineScope()
    val keyboard = remember(config, init) { DemoKeyboard(coroutineScope, config, init) }
    DisposableEffect(keyboard) { onDispose(keyboard::stop) }
    return keyboard
}
