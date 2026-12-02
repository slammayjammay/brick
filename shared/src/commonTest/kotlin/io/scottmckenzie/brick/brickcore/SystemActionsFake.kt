package io.scottmckenzie.brick.brickcore

internal class SystemActionsFake : SystemActions {
    val calls = mutableListOf<String>()

    override fun showImeSwitcher() { calls += "showImeSwitcher" }
    override fun dismiss() { calls += "dismiss" }
    override fun openApp() { calls += "openApp" }
}
