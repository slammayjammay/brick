package io.scottmckenzie.brick.brickui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import io.scottmckenzie.brick.brickcore.BrickKeyboard
import io.scottmckenzie.brick.brickui.impl.VibrationHaptics
import io.scottmckenzie.brick.buffer.BufferViewUI
import io.scottmckenzie.brick.uitheme.BrickTheme

// TODO: visual indicators (modifiers, findChar, etc)

// Draws [keyboard] the way [KeyboardContainerUI] does and plays its haptics.
// Holds no logic of its own.
@Composable
fun BrickKeyboardUI(keyboard: BrickKeyboard, screenHeightDp: Float, modifier: Modifier = Modifier) {
    BrickTheme {
        val haptic = LocalHapticFeedback.current
        LaunchedEffect(keyboard, haptic) {
            keyboard.vibrations.collect { haptic.performHapticFeedback(VibrationHaptics.of(it)) }
        }
        val theme by keyboard.state.collectSliceAsState { it.activeLayout.config.theme }
        KeyboardContainerUI(
            holder = keyboard.state,
            screenHeightDp = screenHeightDp,
            onInput = { row, col, input -> keyboard.onInput(row, col, input) },
            modifier = modifier,
            onNotificationTap = keyboard::dismissNotification,
            bufferContent = { fontSize ->
                BufferViewUI(
                    keyboard.buffer,
                    KeyboardThemeColors.buffer(theme),
                    fontSize,
                    onSelect = keyboard::moveBufferSelection,
                    touch = true,
                )
            },
        )
    }
}
