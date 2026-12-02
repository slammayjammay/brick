package io.scottmckenzie.brick.uicolorpicker.impl

import io.scottmckenzie.brick.color.ColorType
import kotlin.test.Test
import kotlin.test.assertEquals

class ColorPickerTest {
    private val changed = mutableListOf<ColorType>()
    private val selected = mutableListOf<ColorType>()

    private fun pickerOf(initial: ColorType) =
        ColorPicker(initial, onChange = { changed += it }, onSelected = { selected += it })

    private val purple = ColorType(0x822fa8ffu)
    private val gray = ColorType(0x808080ffu)

    @Test fun `starts showing the initial color as text`() {
        val picker = pickerOf(purple)
        assertEquals("#822fa8ff", picker.state.hexText)
        assertEquals("100", picker.state.alphaText)
    }

    @Test fun `typing a full hex changes and selects the color`() {
        val picker = pickerOf(purple)
        picker.editHex("#11223380")
        assertEquals(listOf(ColorType(0x11223380u)), changed)
        assertEquals(listOf(ColorType(0x11223380u)), selected)
        assertEquals("#11223380", picker.state.hexText)
        assertEquals("50", picker.state.alphaText)
    }

    @Test fun `typing a partial hex keeps the text and tells no one`() {
        val picker = pickerOf(purple)
        picker.editHex("#1122")
        assertEquals("#1122", picker.state.hexText)
        assertEquals(emptyList(), changed)
        assertEquals(emptyList(), selected)
    }

    @Test fun `typing the same hex twice selects it once`() {
        val picker = pickerOf(purple)
        picker.editHex("#112233ff")
        picker.editHex("#112233FF")
        assertEquals(listOf(ColorType(0x112233ffu)), selected)
    }

    @Test fun `typing the starting hex selects nothing`() {
        val picker = pickerOf(purple)
        picker.editHex("#822fa8ff")
        assertEquals(emptyList(), selected)
    }

    @Test fun `typing the hex of the shown color keeps the held hue`() {
        val picker = pickerOf(gray)
        picker.setHue(200f, commit = false)
        picker.editHex(picker.state.hexText)
        assertEquals(200f, picker.state.hsva.hue, 0.001f)
    }

    @Test fun `dragging changes the color and the text without selecting`() {
        val picker = pickerOf(ColorType(0xff0000ffu))
        picker.setSaturationValue(0f, 1f, commit = false)
        assertEquals(listOf(ColorType(0xffffffffu)), changed)
        assertEquals("#ffffffff", picker.state.hexText)
        assertEquals(emptyList(), selected)
    }

    @Test fun `letting go of a drag selects the color`() {
        val picker = pickerOf(ColorType(0xff0000ffu))
        picker.setHue(120f, commit = false)
        picker.setHue(120f, commit = true)
        assertEquals(listOf(ColorType(0x00ff00ffu)), selected)
    }

    @Test fun `letting go on the starting color selects nothing`() {
        val picker = pickerOf(ColorType(0xff0000ffu))
        picker.setHue(120f, commit = false)
        picker.setHue(0f, commit = true)
        assertEquals(emptyList(), selected)
    }

    @Test fun `a hue dragged through gray is held`() {
        val picker = pickerOf(purple)
        val hue = picker.state.hsva.hue
        picker.setSaturationValue(0f, 0.5f, commit = false)
        assertEquals(hue, picker.state.hsva.hue, 0.001f)
        picker.setSaturationValue(1f, 1f, commit = false)
        assertEquals(hue, picker.state.hsva.hue, 0.001f)
    }

    @Test fun `typing an alpha percent changes alpha and the hex`() {
        val picker = pickerOf(ColorType(0x112233ffu))
        picker.editAlpha("0")
        assertEquals(listOf(ColorType(0x11223300u)), changed)
        assertEquals("#11223300", picker.state.hexText)
        assertEquals("0", picker.state.alphaText)
        assertEquals(listOf(ColorType(0x11223300u)), selected)
    }

    @Test fun `an alpha over 100 counts as 100 and keeps the typed text`() {
        val picker = pickerOf(ColorType(0x11223380u))
        picker.editAlpha("150")
        assertEquals("150", picker.state.alphaText)
        assertEquals(listOf(ColorType(0x112233ffu)), selected)
    }

    @Test fun `a bad alpha keeps the text and tells no one`() {
        val picker = pickerOf(ColorType(0x112233ffu))
        picker.editAlpha("abc")
        assertEquals("abc", picker.state.alphaText)
        assertEquals(emptyList(), changed)
        assertEquals(emptyList(), selected)
    }

    @Test fun `dragging the alpha updates the alpha text`() {
        val picker = pickerOf(ColorType(0x112233ffu))
        picker.setAlpha(0.25f, commit = true)
        assertEquals("25", picker.state.alphaText)
        assertEquals(1, selected.size)
    }
}
