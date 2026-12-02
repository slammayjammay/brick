package io.scottmckenzie.brick.systemkeyboard.impl

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.brickcore.BrickKeyboard
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.savedconfig.ConfigLoadResultType
import io.scottmckenzie.brick.savedconfig.ConfigSourceType

// TODO: TryOutKeyboard also starts a keyboard on a config; decide whether
// the two should share that step or are meant to differ.

// Loads the config into a keyboard, and starts and stops it as fields gain and
// lose focus. Once a keyboard exists, a failed load keeps it and shows the
// failure as a notice.
internal class KeyboardSession(
    private val loadConfig: () -> ConfigLoadResultType,
    private val createKeyboard: (ConfigType) -> BrickKeyboard,
) {
    // Which config the keyboard shows. Null while there is no keyboard.
    var source: ConfigSourceType? = null
        private set

    // Null when the platform reports neither portrait nor landscape.
    var orientation: OrientationType? = null
        private set

    // Declared after [source], which the first load sets.
    var state: SessionStateType by mutableStateOf(firstState())
        private set

    val keyboard: BrickKeyboard? get() = (state as? SessionStateType.Ready)?.keyboard

    // Called when a field gains focus.
    fun start(orientation: OrientationType?) {
        when (val loaded = loadConfig()) {
            is ConfigLoadResultType.Loaded -> {
                val current = keyboard
                    ?: createKeyboard(loaded.config).also { state = SessionStateType.Ready(it) }
                source = loaded.source
                setOrientation(orientation)
                current.startInput(loaded.config)
                loaded.notices.forEach(current::notify)
            }
            is ConfigLoadResultType.Failed -> {
                val message = failureText(loaded.message)
                val current = keyboard
                if (current != null) current.notify(message) else state = SessionStateType.Failed(message)
            }
        }
    }

    fun setOrientation(orientation: OrientationType?) {
        this.orientation = orientation
        keyboard?.setOrientation(orientation)
    }

    // Loads the config into the running keyboard again, keeping the same
    // layouts picked.
    fun reload() {
        val current = keyboard ?: return
        when (val loaded = loadConfig()) {
            is ConfigLoadResultType.Loaded -> {
                source = loaded.source
                current.loadKeepingLayouts(loaded.config)
                loaded.notices.forEach(current::notify)
            }
            is ConfigLoadResultType.Failed -> current.notify(failureText(loaded.message))
        }
    }

    fun stop() {
        keyboard?.onStop()
    }

    // Called when the keyboard closes.
    fun close() {
        keyboard?.close()
    }

    private fun firstState(): SessionStateType = when (val loaded = loadConfig()) {
        is ConfigLoadResultType.Loaded -> {
            val created = createKeyboard(loaded.config)
            source = loaded.source
            loaded.notices.forEach(created::notify)
            SessionStateType.Ready(created)
        }
        is ConfigLoadResultType.Failed -> SessionStateType.Failed(failureText(loaded.message))
    }

    private fun failureText(message: DisplayText) =
        DisplayText.Resource(Strings.keyboard_notice_load_failed, listOf(message))
}
