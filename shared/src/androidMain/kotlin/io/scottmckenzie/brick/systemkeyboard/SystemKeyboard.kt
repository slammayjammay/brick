package io.scottmckenzie.brick.systemkeyboard

import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.view.View
import androidx.compose.ui.platform.ComposeView
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.brickcore.BrickKeyboard
import io.scottmckenzie.brick.brickcore.BrickStateType
import io.scottmckenzie.brick.orientation.OrientationAndroid
import io.scottmckenzie.brick.savedconfig.ConfigLoader
import io.scottmckenzie.brick.savedconfig.SavedConfigsAndroid
import io.scottmckenzie.brick.savedtranslation.SavedTranslationsAndroid
import io.scottmckenzie.brick.systemkeyboard.impl.ComposeHost
import io.scottmckenzie.brick.systemkeyboard.impl.ImeWindow
import io.scottmckenzie.brick.systemkeyboard.impl.KeyboardResizer
import io.scottmckenzie.brick.systemkeyboard.impl.KeyboardSession
import io.scottmckenzie.brick.systemkeyboard.impl.KeyboardTranslations
import io.scottmckenzie.brick.systemkeyboard.impl.KeyboardTranslationsUI
import io.scottmckenzie.brick.systemkeyboard.impl.SystemActionsAndroid
import io.scottmckenzie.brick.systemkeyboard.impl.SystemKeyboardUI
import io.scottmckenzie.brick.systemkeyboard.impl.WindowShapeType
import io.scottmckenzie.brick.textfield.ClipboardAndroid
import io.scottmckenzie.brick.textfield.InputConnectionTextEditor
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking


// The keyboard running as the system's input method. [service] hands it each
// of its events.
class SystemKeyboard(
    private val service: InputMethodService,
) {
    private val composeHost = ComposeHost()
    private val imeWindow = ImeWindow(service)
    private val savedConfigs = SavedConfigsAndroid.get(service)
    private val configLoader = ConfigLoader(savedConfigs)
    private val session = KeyboardSession(
        loadConfig = { runBlocking { configLoader.load() } },
        createKeyboard = ::createKeyboard,
    )
    private val resizer = KeyboardResizer(configLoader, savedConfigs, session, onOpenChange = imeWindow::requestInsets)
    private val translations = KeyboardTranslations(SavedTranslationsAndroid.get(service), composeHost.scope)
    private var keyboardView: View? = null


    // Closes the resizer before the keyboard hears of the new field.
    fun onStartInputView() {
        resizer.close()
        session.start(OrientationAndroid.from(service.resources.configuration.orientation))
        translations.start()
        composeHost.show()
    }

    fun onConfigurationChanged(newConfig: Configuration) {
        resizer.close()
        session.setOrientation(OrientationAndroid.from(newConfig.orientation))
    }

    fun onFinishInputView() {
        resizer.close()
        session.stop()
        composeHost.hide()
    }


    fun onWindowHidden() {
        session.close()
    }

    fun onDestroy() {
        composeHost.destroy()
    }

    fun onComputeInsets(outInsets: InputMethodService.Insets) {
        val current = session.keyboard ?: return
        val view = keyboardView ?: return
        imeWindow.computeInsets(outInsets, view, windowShape(current.state.value), resizerOpen = resizer.state != null)
    }

    // Never covers the app with Android's fullscreen text editor.
    fun onEvaluateFullscreenMode(): Boolean = false

    fun onCreateInputView(): View {
        imeWindow.setUp()
        imeWindow.rootView?.let(composeHost::attach)
        val view = ComposeView(service)
        view.setContent {
            KeyboardTranslationsUI(translations) {
                SystemKeyboardUI(
                    state = session.state,
                    resizer = resizer.state,
                    screenHeightDp = imeWindow.screenHeightDp(),
                    onResizerSave = resizer::save,
                    onResizerCancel = resizer::close,
                )
            }
        }
        keyboardView = view
        return view
    }

    private fun createKeyboard(config: ConfigType): BrickKeyboard {
        val editor = InputConnectionTextEditor({ service.currentInputConnection }, { service.currentInputEditorInfo })
        return BrickKeyboard(
            config = config,
            scope = composeHost.scope,
            textEditor = editor,
            systemActions = SystemActionsAndroid(service),
            clipboard = ClipboardAndroid(service),
            onCommandRan = { if (it == ImeCommandType.ResizerEnter) resizer.open() },
        ).also(::requestInsetsOnShapeChange)
    }

    private fun requestInsetsOnShapeChange(keyboard: BrickKeyboard) {
        composeHost.scope.launch {
            keyboard.state
                .map(::windowShape)
                .distinctUntilChanged()
                .collect { imeWindow.requestInsets() }
        }
    }

    private fun windowShape(state: BrickStateType): WindowShapeType =
        WindowShapeType(state.activeLayout.geometry, state.activeLayout.config.displayMode)
}
