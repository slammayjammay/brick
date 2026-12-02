package io.scottmckenzie.brick.systemkeyboard.impl

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.scottmckenzie.brick.config.DisplayModeType
import io.scottmckenzie.brick.config.GeometryType
import io.scottmckenzie.brick.placement.KeyboardPlacement

// The keyboard's window: how it is set up, and which part of the screen it
// tells Android it covers.
internal class ImeWindow(private val service: InputMethodService) {
    val rootView: View? get() = service.window?.window?.decorView

    fun setUp() {
        val win = service.window?.window ?: return
        WindowCompat.setDecorFitsSystemWindows(win, false)
        win.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        WindowInsetsControllerCompat(win, win.decorView).apply {
            hide(WindowInsetsCompat.Type.navigationBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
    }

    fun screenHeightDp(): Float = service.resources.configuration.screenHeightDp.toFloat()

    // [outInsets] arrives holding Android's own insets, which fit a docked
    // keyboard as is: the window is exactly the keyboard. A floating keyboard
    // leaves the app the whole screen and takes touches only on its keys.
    // While [resizerOpen] every touch goes to the IME and the app keeps the
    // whole screen, since the window is then as tall as the screen.
    fun computeInsets(
        outInsets: InputMethodService.Insets,
        keyboardView: View,
        shape: WindowShapeType,
        resizerOpen: Boolean,
    ) {
        val root = rootView ?: return
        if (resizerOpen) {
            outInsets.contentTopInsets = root.height
            outInsets.visibleTopInsets = root.height
            outInsets.touchableInsets = InputMethodService.Insets.TOUCHABLE_INSETS_FRAME
        } else if (shape.displayMode == DisplayModeType.Floating) {
            setFloatingInsets(outInsets, root, keyboardView, shape.geometry)
        }
    }

    // The keys sit at the top of [keyboardView], which is exactly the keyboard
    // container.
    private fun setFloatingInsets(
        outInsets: InputMethodService.Insets,
        root: View,
        keyboardView: View,
        geometry: GeometryType,
    ) {
        val placement = KeyboardPlacement(
            left = geometry.left,
            width = geometry.width,
            height = geometry.height,
            lift = geometry.lift,
            boxWidthDp = with(density()) { keyboardView.width.toDp().value },
            boxHeightDp = screenHeightDp(),
        )
        val location = IntArray(2).also(keyboardView::getLocationInWindow)
        // Rounds the same way Compose does when it places and sizes the body.
        val leftPx = location[0] + placement.bodyLeftDp.roundToPx()
        val topPx = location[1]
        val rightPx = leftPx + placement.bodyWidthDp.roundToPx()
        val bottomPx = topPx + placement.bodyHeightDp.roundToPx()
        outInsets.contentTopInsets = root.height
        outInsets.visibleTopInsets = root.height
        outInsets.touchableRegion.set(leftPx, topPx, rightPx, bottomPx)
        outInsets.touchableInsets = InputMethodService.Insets.TOUCHABLE_INSETS_REGION
    }

    // Makes Android ask for the insets again.
    fun requestInsets() {
        rootView?.requestLayout()
    }

    private fun density(): Density = Density(service.resources.displayMetrics.density)

    private fun Float.roundToPx(): Int = with(density()) { this@roundToPx.dp.roundToPx() }
}
