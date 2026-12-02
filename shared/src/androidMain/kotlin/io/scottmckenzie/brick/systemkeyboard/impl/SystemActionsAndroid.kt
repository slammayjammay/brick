package io.scottmckenzie.brick.systemkeyboard.impl

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.view.inputmethod.InputMethodManager
import io.scottmckenzie.brick.brickcore.SystemActions

internal class SystemActionsAndroid(
    private val service: InputMethodService,
) : SystemActions {
    override fun showImeSwitcher() {
        (service.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .showInputMethodPicker()
    }

    override fun dismiss() {
        service.requestHideSelf(0)
    }

    override fun openApp() {
        val keyguard = service.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (keyguard.isKeyguardLocked) return
        val intent = service.packageManager.getLaunchIntentForPackage(service.packageName)
            ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        service.startActivity(intent)
    }
}
