package io.scottmckenzie.brick.tutorial.impl.tryout

import androidx.compose.foundation.text.input.TextFieldState
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.fieldtraits.FieldTraitsType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.textfield.InMemoryTextEditor
import io.scottmckenzie.brick.textfield.TextClipboard
import io.scottmckenzie.brick.textfield.TextViewport
import kotlinx.coroutines.CoroutineScope

// Shows [notices] once the keyboard has started.
internal class TryOutKeyboard(
    scope: CoroutineScope,
    clipboard: TextClipboard,
    config: ConfigType,
    orientation: OrientationType?,
    notices: List<DisplayText>,
) {
    val textState = TextFieldState()
    val viewport = TextViewport()
    var orientation = orientation
        private set
    val keyboard = TryOutBrickKeyboard(
        config = config,
        scope = scope,
        textEditor = InMemoryTextEditor(textState, FieldTraitsType.Plain, clipboard = clipboard, viewport = viewport),
        systemActions = TryOutSystemActions(),
        clipboard = clipboard,
    ).also {
        it.setOrientation(orientation)
        it.startInput(config)
        notices.forEach(it::notify)
    }

    // Keeps the same layouts picked and the text typed so far.
    fun setOrientation(orientation: OrientationType?) {
        if (orientation == this.orientation) return
        this.orientation = orientation
        keyboard.setOrientation(orientation)
    }

    fun stop() {
        keyboard.onStop()
        keyboard.close()
    }
}
