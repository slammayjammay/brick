package io.scottmckenzie.brick.systemkeyboard

import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo

class SystemKeyboardService : InputMethodService() {
    private lateinit var systemKeyboard: SystemKeyboard

    override fun onCreate() {
        super.onCreate()
        systemKeyboard = SystemKeyboard(this)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        systemKeyboard.onStartInputView()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        systemKeyboard.onConfigurationChanged(newConfig)
        super.onConfigurationChanged(newConfig)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        systemKeyboard.onFinishInputView()
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        systemKeyboard.onWindowHidden()
    }

    override fun onDestroy() {
        super.onDestroy()
        systemKeyboard.onDestroy()
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        systemKeyboard.onComputeInsets(outInsets)
    }

    override fun onEvaluateFullscreenMode(): Boolean = systemKeyboard.onEvaluateFullscreenMode()

    override fun onCreateInputView(): View = systemKeyboard.onCreateInputView()
}
