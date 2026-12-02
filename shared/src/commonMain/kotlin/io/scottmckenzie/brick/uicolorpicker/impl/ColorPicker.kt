package io.scottmckenzie.brick.uicolorpicker.impl

import io.scottmckenzie.brick.color.ColorHex
import io.scottmckenzie.brick.color.ColorHsva
import io.scottmckenzie.brick.color.ColorHsvaType
import io.scottmckenzie.brick.color.ColorType
import kotlin.math.roundToInt

// The color being picked, and the hex and alpha text shown for it. Text that
// parses changes and selects the color as it is typed; text that does not is
// left as typed and changes nothing.
//
// [onChange] gets every new color. [onSelected] gets a color only when a
// commit or valid text lands on one that differs from the last selected, which
// starts as [initial].
internal class ColorPicker(
    initial: ColorType,
    private val onChange: (ColorType) -> Unit,
    private val onSelected: (ColorType) -> Unit,
) {
    var state = stateFor(ColorHsva.fromColor(initial))
        private set
    private var lastSelected = initial

    fun setSaturationValue(saturation: Float, value: Float, commit: Boolean) =
        update(state.hsva.withSaturationValue(saturation, value), commit)

    fun setHue(hue: Float, commit: Boolean) = update(state.hsva.withHue(hue), commit)

    fun setAlpha(alpha: Float, commit: Boolean) = update(state.hsva.withAlpha(alpha), commit)

    fun editHex(text: String) {
        val color = ColorHex.parse(text)
        if (color == null) {
            state = state.copy(hexText = text)
            return
        }
        val hsva = hsvaFor(color)
        state = ColorPickerStateType(hsva, text, percentText(hsva.alpha))
        onChange(color)
        select(color)
    }

    fun editAlpha(text: String) {
        val percent = parsePercent(text)
        if (percent == null) {
            state = state.copy(alphaText = text)
            return
        }
        val hsva = state.hsva.withAlpha(percent / 100f)
        val color = ColorHsva.toColor(hsva)
        state = ColorPickerStateType(hsva, ColorHex.format(color), text)
        onChange(color)
        select(color)
    }

    private fun update(hsva: ColorHsvaType, commit: Boolean) {
        val color = ColorHsva.toColor(hsva)
        state = stateFor(hsva)
        onChange(color)
        if (commit) select(color)
    }

    private fun select(color: ColorType) {
        if (color == lastSelected) return
        lastSelected = color
        onSelected(color)
    }

    private fun shownColor(): ColorType = ColorHsva.toColor(state.hsva)

    // Keeps the held hue and saturation when [color] is the one already shown.
    private fun hsvaFor(color: ColorType): ColorHsvaType =
        if (color == shownColor()) state.hsva else ColorHsva.fromColor(color)

    private fun parsePercent(text: String): Int? = text.toIntOrNull()?.coerceIn(0, 100)

    private fun stateFor(hsva: ColorHsvaType) = ColorPickerStateType(
        hsva = hsva,
        hexText = ColorHex.format(ColorHsva.toColor(hsva)),
        alphaText = percentText(hsva.alpha),
    )

    private fun percentText(alpha: Float): String = (alpha * 100f).roundToInt().toString()
}
