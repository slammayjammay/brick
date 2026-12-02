package io.scottmckenzie.brick.brickui.impl

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import io.scottmckenzie.brick.config.VibrationType
import kotlin.test.Test
import kotlin.test.assertEquals

class VibrationHapticsTest {
    @Test fun `every vibration plays the Compose haptic of the same name`() {
        VibrationType.entries.forEach { assertEquals(it.name, VibrationHaptics.of(it).toString()) }
    }

    @Test fun `there is a vibration for every Compose haptic`() {
        assertEquals(
            HapticFeedbackType.values().map { it.toString() }.toSet(),
            VibrationType.entries.map { it.name }.toSet(),
        )
    }
}
