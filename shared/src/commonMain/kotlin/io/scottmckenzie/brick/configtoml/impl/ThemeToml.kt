package io.scottmckenzie.brick.configtoml.impl

import io.scottmckenzie.brick.color.ColorHex
import io.scottmckenzie.brick.color.ColorType
import io.scottmckenzie.brick.config.PartialLayoutThemeType
import io.scottmckenzie.brick.localization.Strings

internal object ThemeToml {
    val FIELDS = TomlFields(PartialLayoutThemeType(), listOf(
        color("container_bg", { it.containerBg }) { t, v -> t.copy(containerBg = v) },
        color("keyboard_border", { it.keyboardBorder }) { t, v -> t.copy(keyboardBorder = v) },
        color("key_bg", { it.keyBg }) { t, v -> t.copy(keyBg = v) },
        color("key_fg", { it.keyFg }) { t, v -> t.copy(keyFg = v) },
        color("key_pressed_bg", { it.keyPressedBg }) { t, v -> t.copy(keyPressedBg = v) },
        color("key_pressed_fg", { it.keyPressedFg }) { t, v -> t.copy(keyPressedFg = v) },
        color("overlay_bg", { it.overlayBg }) { t, v -> t.copy(overlayBg = v) },
        color("overlay_fg", { it.overlayFg }) { t, v -> t.copy(overlayFg = v) },
        color("notifier_bg", { it.notifierBg }) { t, v -> t.copy(notifierBg = v) },
        color("notifier_fg", { it.notifierFg }) { t, v -> t.copy(notifierFg = v) },
        color("buffer_cursor", { it.bufferCursor }) { t, v -> t.copy(bufferCursor = v) },
        color("buffer_goalpost", { it.bufferGoalpost }) { t, v -> t.copy(bufferGoalpost = v) },
        color("buffer_goalpost_ends", { it.bufferGoalpostEnds }) { t, v ->
            t.copy(bufferGoalpostEnds = v)
        },
        color("buffer_highlight", { it.bufferHighlight }) { t, v -> t.copy(bufferHighlight = v) },
        color("buffer_unfocused_scrim", { it.bufferUnfocusedScrim }) { t, v ->
            t.copy(bufferUnfocusedScrim = v)
        },
    ))

    private fun color(
        key: String,
        get: (PartialLayoutThemeType) -> ColorType?,
        set: (PartialLayoutThemeType, ColorType) -> PartialLayoutThemeType,
    ) = TomlField(
        key, get, set,
        { value ->
            val text = value.asText()
            ColorHex.parse(text) ?: value.fail(Strings.toml_color_format, text)
        },
        { TomlWriter.string(ColorHex.format(it)) },
    )
}
