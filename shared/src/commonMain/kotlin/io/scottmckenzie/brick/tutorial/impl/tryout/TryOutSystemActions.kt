package io.scottmckenzie.brick.tutorial.impl.tryout

import io.scottmckenzie.brick.brickcore.SystemActions

// The try-out keyboard is not the system's keyboard, so each action does
// nothing.
internal class TryOutSystemActions : SystemActions {
    override fun showImeSwitcher() {}

    override fun dismiss() {}

    override fun openApp() {}
}
