package io.scottmckenzie.brick.configeditor.impl

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// The config editor's open screens: the one picked from the dropdown, and the
// ones opened on top of it, if any.
internal class OpenScreens(top: TopScreenType) {
    var top: TopScreenType by mutableStateOf(top)
        private set

    // Oldest first.
    private var stack: List<PushedScreenType> by mutableStateOf(emptyList())

    // The screen shown, when one is open on top of the dropdown screen.
    val pushed: PushedScreenType? get() = stack.lastOrNull()

    // Shows [screen] and closes the ones on top.
    fun pick(screen: TopScreenType) {
        top = screen
        stack = emptyList()
    }

    fun push(screen: PushedScreenType) {
        stack = stack + screen
    }

    // Closes the screen shown, showing the one under it.
    fun pop() {
        stack = stack.dropLast(1)
    }

    // Shows [screen] in place of the screen shown.
    fun replace(screen: PushedScreenType) {
        stack = stack.dropLast(1) + screen
    }

    // TODO: screens are checked for missing layouts both here and where they
    // are shown. Answering with the fallback when asked would make the other
    // checks unnecessary.

    // Closes the screens for layouts not in [layoutNames], and the screens
    // opened on top of them. When the dropdown screen closes, the first of
    // [layoutNames] is shown instead.
    fun keepLayouts(layoutNames: List<String>) {
        stack = stack.takeWhile { screen -> screen.layoutName()?.let { it in layoutNames } != false }
        val topLayout = (top as? TopScreenType.Layout)?.name
        if (topLayout != null && topLayout !in layoutNames) pick(TopScreenType.Layout(layoutNames.first()))
    }

    private fun PushedScreenType.layoutName(): String? = when (this) {
        is PushedScreenType.Config -> (target as? EditTargetType.Layout)?.name
        is PushedScreenType.Theme -> (target as? EditTargetType.Layout)?.name
        is PushedScreenType.Grid -> layoutName
        is PushedScreenType.Buffer -> layoutName
        is PushedScreenType.GeometryDialog -> (target as? EditTargetType.Layout)?.name
        PushedScreenType.AddLayoutDialog -> null
        is PushedScreenType.Overrides -> (target as? EditTargetType.Layout)?.name
        is PushedScreenType.Cell -> layoutName
        is PushedScreenType.Rule -> null
        PushedScreenType.RawToml -> null
    }
}
