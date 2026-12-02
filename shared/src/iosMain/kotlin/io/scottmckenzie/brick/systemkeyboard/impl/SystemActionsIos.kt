package io.scottmckenzie.brick.systemkeyboard.impl

import io.scottmckenzie.brick.brickcore.SystemActions
import platform.UIKit.UIInputViewController

// [controller] is null while the keyboard is detached from its view controller.
internal class SystemActionsIos(
    private val controller: () -> UIInputViewController?,
) : SystemActions {
    override fun showImeSwitcher() {
        controller()?.advanceToNextInputMode()
    }

    override fun dismiss() {
        controller()?.dismissKeyboard()
    }

    // A keyboard extension has no way to open its containing app.
    override fun openApp() {}
}
