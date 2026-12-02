package io.scottmckenzie.brick.config.impl

import io.scottmckenzie.brick.config.ConfigDefaults
import io.scottmckenzie.brick.config.LayoutThemeType
import io.scottmckenzie.brick.config.PartialLayoutThemeType

internal object ThemeSection {
    fun merge(base: PartialLayoutThemeType?, top: PartialLayoutThemeType?): PartialLayoutThemeType? =
        Tables.merge(base, top) { b, t ->
            PartialLayoutThemeType(
                containerBg = t.containerBg ?: b.containerBg,
                keyboardBorder = t.keyboardBorder ?: b.keyboardBorder,
                keyBg = t.keyBg ?: b.keyBg,
                keyFg = t.keyFg ?: b.keyFg,
                keyPressedBg = t.keyPressedBg ?: b.keyPressedBg,
                keyPressedFg = t.keyPressedFg ?: b.keyPressedFg,
                overlayBg = t.overlayBg ?: b.overlayBg,
                overlayFg = t.overlayFg ?: b.overlayFg,
                notifierBg = t.notifierBg ?: b.notifierBg,
                notifierFg = t.notifierFg ?: b.notifierFg,
                bufferCursor = t.bufferCursor ?: b.bufferCursor,
                bufferGoalpost = t.bufferGoalpost ?: b.bufferGoalpost,
                bufferGoalpostEnds = t.bufferGoalpostEnds ?: b.bufferGoalpostEnds,
                bufferHighlight = t.bufferHighlight ?: b.bufferHighlight,
                bufferUnfocusedScrim = t.bufferUnfocusedScrim ?: b.bufferUnfocusedScrim,
            )
        }

    fun resolve(theme: PartialLayoutThemeType?): LayoutThemeType {
        val d = ConfigDefaults.THEME
        return LayoutThemeType(
            containerBg = theme?.containerBg ?: d.containerBg,
            keyboardBorder = theme?.keyboardBorder ?: d.keyboardBorder,
            keyBg = theme?.keyBg ?: d.keyBg,
            keyFg = theme?.keyFg ?: d.keyFg,
            keyPressedBg = theme?.keyPressedBg ?: d.keyPressedBg,
            keyPressedFg = theme?.keyPressedFg ?: d.keyPressedFg,
            overlayBg = theme?.overlayBg ?: d.overlayBg,
            overlayFg = theme?.overlayFg ?: d.overlayFg,
            notifierBg = theme?.notifierBg ?: d.notifierBg,
            notifierFg = theme?.notifierFg ?: d.notifierFg,
            bufferCursor = theme?.bufferCursor ?: d.bufferCursor,
            bufferGoalpost = theme?.bufferGoalpost ?: d.bufferGoalpost,
            bufferGoalpostEnds = theme?.bufferGoalpostEnds ?: d.bufferGoalpostEnds,
            bufferHighlight = theme?.bufferHighlight ?: d.bufferHighlight,
            bufferUnfocusedScrim = theme?.bufferUnfocusedScrim ?: d.bufferUnfocusedScrim,
        )
    }
}
