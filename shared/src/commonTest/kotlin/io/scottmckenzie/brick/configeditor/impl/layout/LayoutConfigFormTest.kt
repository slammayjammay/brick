package io.scottmckenzie.brick.configeditor.impl.layout

import io.scottmckenzie.brick.config.DisplayModeType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.config.PartialLayoutNotifierType
import io.scottmckenzie.brick.config.PartialLayoutVibrateType
import io.scottmckenzie.brick.config.PositionType
import io.scottmckenzie.brick.config.VibrationSettingType
import io.scottmckenzie.brick.config.VibrationType
import io.scottmckenzie.brick.localization.DisplayTextException
import io.scottmckenzie.brick.localization.flat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LayoutConfigFormTest {

    private val base = PartialLayoutConfigType()

    private fun messageFor(form: LayoutConfigForm): String {
        val error = assertFailsWith<DisplayTextException> { form.applyTo(base) }
        return error.text.flat()
    }

    private fun assertNamesField(form: LayoutConfigForm, field: String) {
        val message = messageFor(form)
        assertTrue(message.contains(field), "message did not name \"$field\": $message")
    }

    @Test fun `blank fields clear everything`() {
        val result = LayoutConfigForm().applyTo(base)
        assertEquals(null, result.displayMode)
        assertEquals(null, result.gestureThreshold)
        assertEquals(null, result.hold)
        assertEquals(null, result.repeat)
        assertEquals(null, result.vibrate)
        assertEquals(null, result.overlay)
        assertEquals(null, result.notifier)
    }

    @Test fun `valid values are committed`() {
        val result = LayoutConfigForm(
                displayMode = DisplayModeType.Docked,
                gestureThreshold = "20",
                holdDelay = "300",
                repeatDelay = "400",
                repeatRate = "50",
                overlay = listOf("0.1", "0.0", "0.9", "1.0"),
                notifier = listOf("0.0", "0.0", "1.0", "0.2"),
                notifierTimeout = "1500",
            ).applyTo(base)
        assertEquals(DisplayModeType.Docked, result.displayMode)
        assertEquals(20, result.gestureThreshold)
        assertEquals(300L, result.hold?.delay)
        assertEquals(400L, result.repeat?.delayMs)
        assertEquals(50L, result.repeat?.rateMs)
        assertEquals(PositionType(0.1f, 0.0f, 0.9f, 1.0f), result.overlay?.position)
        assertEquals(PositionType(0.0f, 0.0f, 1.0f, 0.2f), result.notifier?.position)
        assertEquals(1500L, result.notifier?.timeout)
    }

    @Test fun `vibrate keeps off apart from not set`() {
        val result = LayoutConfigForm(
                vibrateStart = VibrationSettingType.Off,
                vibrateChoose = VibrationSettingType.On(VibrationType.KeyboardTap),
            ).applyTo(base)
        assertEquals(
            PartialLayoutVibrateType(
                actionStart = VibrationSettingType.Off,
                actionChoose = VibrationSettingType.On(VibrationType.KeyboardTap),
            ),
            result.vibrate,
        )
    }

    // A position is one value of four numbers, so it cannot be set in part.
    @Test fun `a partly filled overlay position is rejected`() {
        val message = messageFor(LayoutConfigForm(overlay = listOf("", "0.5", "", "")))
        assertTrue(message.contains("overlay"), message)
    }

    @Test fun `a partly filled notifier position is rejected`() {
        val message = messageFor(LayoutConfigForm(notifier = listOf("0.0", "", "", "")))
        assertTrue(message.contains("notifier"), message)
    }

    @Test fun `a blank notifier timeout keeps the value already in the config`() {
        val edited = PartialLayoutConfigType(
            notifier = PartialLayoutNotifierType(
                position = PositionType(0.1f, 0.2f, 0.8f, 0.9f),
                timeout = 1234L,
            ),
        )
        val result = LayoutConfigForm(notifier = listOf("0.0", "0.2", "0.8", "0.9")).applyTo(edited)
        assertEquals(PositionType(0.0f, 0.2f, 0.8f, 0.9f), result.notifier?.position)
        assertEquals(1234L, result.notifier?.timeout)
    }

    @Test fun `a blank notifier position with only a timeout leaves the position unset`() {
        val result = LayoutConfigForm(notifierTimeout = "900").applyTo(base)
        assertEquals(null, result.notifier?.position)
        assertEquals(900L, result.notifier?.timeout)
    }

    // The app's own keyboard can type anything into these boxes, so
    // "numeric" is only a hint. Bad input must come back naming the box
    // it came from rather than as a raw conversion failure.
    @Test fun `a fractional gesture threshold names the field`() {
        assertNamesField(LayoutConfigForm(gestureThreshold = "20.5"), "editor_field_gesture_threshold")
    }

    @Test fun `a non-numeric hold delay names the field`() {
        assertNamesField(LayoutConfigForm(holdDelay = "soon"), "editor_field_hold_delay")
    }

    @Test fun `a non-numeric repeat delay names the field`() {
        assertNamesField(LayoutConfigForm(repeatDelay = "x"), "editor_field_repeat_delay")
    }

    @Test fun `a non-numeric repeat rate names the field`() {
        assertNamesField(LayoutConfigForm(repeatRate = "x"), "editor_field_repeat_rate")
    }

    @Test fun `a non-numeric overlay edge names the field`() {
        assertNamesField(
            LayoutConfigForm(overlay = listOf("0.1", "0.2", "wide", "0.4")),
            "editor_field_overlay_right",
        )
    }

    @Test fun `a non-numeric notifier edge names the field`() {
        assertNamesField(
            LayoutConfigForm(notifier = listOf("low", "0.2", "0.8", "0.9")),
            "editor_field_notifier_left",
        )
    }

    @Test fun `a non-numeric notifier timeout names the field`() {
        assertNamesField(LayoutConfigForm(notifierTimeout = "1.5"), "editor_field_notifier_timeout")
    }
}
