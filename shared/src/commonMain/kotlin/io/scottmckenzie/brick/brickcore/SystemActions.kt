package io.scottmckenzie.brick.brickcore

// TODO: replace SystemActions with BrickCommand's onCommandRan, so whoever
// runs the keyboard carries out these Commands itself.

// What the keyboard asks of the system running it.
interface SystemActions {
    fun showImeSwitcher()
    fun dismiss()
    fun openApp()
}
