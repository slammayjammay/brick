package io.scottmckenzie.brick.uicolorpicker

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.color.ColorHsva
import io.scottmckenzie.brick.color.ColorType
import io.scottmckenzie.brick.color.toCompose
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uicolorpicker.impl.ColorPicker
import io.scottmckenzie.brick.uicolorpicker.impl.ColorSliderTrack
import io.scottmckenzie.brick.uicolorpicker.impl.ColorSliderUI
import io.scottmckenzie.brick.uicolorpicker.impl.ColorSwatchUI
import io.scottmckenzie.brick.uicolorpicker.impl.ColorTextFieldUI
import io.scottmckenzie.brick.uicolorpicker.impl.SaturationValueSquareUI
import io.scottmckenzie.brick.uilocalization.Localized

private const val HUE_DEGREES = 360f
// Just short of a full turn, which would wrap back to red.
private const val HUE_SLIDER_MAX = 359.99f
private val GAP = 12.dp
private val ALPHA_FIELD_WIDTH = 80.dp

// TODO: the square and sliders have no accessibility semantics, so the text
// fields are the only way to set a color without dragging.

// A color picker: a saturation/value square, hue and alpha sliders, and
// optional hex and alpha text fields.
//
// [onColorChange] fires continuously while the user drags or types.
// [onColorSelected] fires on pointer up on the square or a slider, and on each
// valid text edit. It fires only for a color that differs from the last one
// selected, which starts as [initialColor].
//
// The slider row keeps its own height. [expandColorBox] grows only the square
// to fill the height left over, so [modifier] must bound the height. Left
// false, the square is as tall as the picker is wide and the height must be
// unbounded.
//
// [initialColor] is read once. To show another color, give the picker a new
// `key`.
@Composable
fun ColorPickerUI(
    initialColor: ColorType,
    onColorSelected: (ColorType) -> Unit,
    onColorChange: (ColorType) -> Unit = {},
    showTextInputs: Boolean = false,
    expandColorBox: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val latestOnChange by rememberUpdatedState(onColorChange)
    val latestOnSelected by rememberUpdatedState(onColorSelected)
    val picker = remember {
        ColorPicker(
            initial = initialColor,
            onChange = { latestOnChange(it) },
            onSelected = { latestOnSelected(it) },
        )
    }
    var state by remember { mutableStateOf(picker.state) }
    fun update(action: ColorPicker.() -> Unit) {
        picker.action()
        state = picker.state
    }

    val hsva = state.hsva
    val color = ColorHsva.toColor(hsva).toCompose()
    val alphaTrack = remember(color) { ColorSliderTrack.alpha(color) }

    Column(modifier = modifier) {
        // The square is the only weighted child when expandColorBox is set, so
        // it gets the height left after the slider rows measure themselves.
        SaturationValueSquareUI(
            hue = hsva.hue,
            saturation = hsva.saturation,
            value = hsva.value,
            onChange = { s, v, commit -> update { setSaturationValue(s, v, commit) } },
            fillHeight = expandColorBox,
            modifier = if (expandColorBox) Modifier.weight(1f) else Modifier,
        )
        Spacer(Modifier.height(GAP))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ColorSwatchUI(color = color)
            Spacer(Modifier.width(GAP))
            ColorSliderUI(
                fraction = hsva.hue / HUE_DEGREES,
                onChange = { fraction, commit ->
                    val hue = (fraction * HUE_DEGREES).coerceAtMost(HUE_SLIDER_MAX)
                    update { setHue(hue, commit) }
                },
                track = ColorSliderTrack.hue,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(GAP))
        ColorSliderUI(
            fraction = hsva.alpha,
            onChange = { fraction, commit -> update { setAlpha(fraction, commit) } },
            track = alphaTrack,
            checkerboard = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (showTextInputs) {
            Spacer(Modifier.height(GAP))
            Row {
                ColorTextFieldUI(
                    label = Localized.text(Strings.colorpicker_hex),
                    text = state.hexText,
                    onTextChange = { update { editHex(it) } },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(GAP))
                ColorTextFieldUI(
                    label = "A",
                    text = state.alphaText,
                    onTextChange = { update { editAlpha(it) } },
                    modifier = Modifier.width(ALPHA_FIELD_WIDTH),
                    keyboardType = KeyboardType.Number,
                )
            }
        }
    }
}
