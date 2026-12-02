package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.config.VibrationType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// Stands in for BrickKeyboardUI: records every vibration [keyboard] asks to
// play, in [played].
internal class FakeVibrationListener(keyboard: BrickKeyboard) {
    val played = mutableListOf<VibrationType>()

    init {
        CoroutineScope(Dispatchers.Unconfined).launch {
            keyboard.vibrations.collect { played += it }
        }
    }
}
