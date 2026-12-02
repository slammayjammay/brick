package io.scottmckenzie.brick.systemkeyboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.window.ComposeUIViewController
import io.scottmckenzie.brick.brickcore.BrickKeyboard
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.orientation.OrientationIos
import io.scottmckenzie.brick.placement.KeyboardPlacement
import io.scottmckenzie.brick.savedconfig.ConfigLoader
import io.scottmckenzie.brick.savedconfig.SavedConfigsIos
import io.scottmckenzie.brick.savedtranslation.SavedTranslations
import io.scottmckenzie.brick.storage.FileStorageIos
import io.scottmckenzie.brick.storage.KeyValueStorageIos
import io.scottmckenzie.brick.systemkeyboard.impl.KeyboardSession
import io.scottmckenzie.brick.systemkeyboard.impl.KeyboardTranslations
import io.scottmckenzie.brick.systemkeyboard.impl.KeyboardTranslationsUI
import io.scottmckenzie.brick.systemkeyboard.impl.SystemActionsIos
import io.scottmckenzie.brick.systemkeyboard.impl.SystemKeyboardUI
import io.scottmckenzie.brick.textfield.ClipboardIos
import io.scottmckenzie.brick.textfield.TextDocumentProxyTextEditor
import io.scottmckenzie.brick.uilocalization.EnglishLocaleFile
import kotlin.native.runtime.GC
import kotlin.native.runtime.NativeRuntimeApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import platform.UIKit.UIInputViewController
import platform.UIKit.UIScreen
import platform.UIKit.UIViewController

// The keyboard running as the system's input method. The extension's view
// controller hands it each of its events, and gives it its own [attach]ed
// while it is on screen. [onHeightChanged] is told, in points, how tall the
// extension's view should be.
class SystemKeyboard(
    private val onHeightChanged: (Double) -> Unit,
) {
    private val scope = MainScope()
    private val configLoader = ConfigLoader(SavedConfigsIos.get())
    private var controller: UIInputViewController? = null
    private var screenHeightDp by mutableStateOf(readScreenHeightDp())
    private var orientation = readOrientation()
    private val session = KeyboardSession(
        loadConfig = { runBlocking { configLoader.load() } },
        createKeyboard = ::createKeyboard,
    )
    private val translations = KeyboardTranslations(
        SavedTranslations(FileStorageIos(), KeyValueStorageIos(), EnglishLocaleFile::read),
        scope,
    )

    // A new view controller each call. This keeps no reference to it.
    fun makeViewController(): UIViewController = ComposeUIViewController {
        KeyboardTranslationsUI(translations) {
            SystemKeyboardUI(session.state, screenHeightDp)
        }
    }

    // Held only between [attach] and [detach], so the view controller and this
    // never keep each other alive.
    fun attach(controller: UIInputViewController) {
        this.controller = controller
    }

    fun detach() {
        controller = null
    }

    // Cancels the coroutines this started. It can not be used afterward.
    fun dispose() {
        scope.cancel()
    }

    @OptIn(NativeRuntimeApi::class)
    fun collectGarbage() {
        GC.collect()
    }

    fun onStartInputView() {
        refreshScreen()
        session.start(orientation)
        translations.start()
    }

    // Only called when the keyboard closes.
    fun onFinishInputView() {
        session.stop()
        session.close()
    }

    // Called on every layout, which is when a rotation arrives.
    fun onLayout() {
        val before = orientation
        refreshScreen()
        if (orientation != before) session.setOrientation(orientation)
    }

    private fun refreshScreen() {
        screenHeightDp = readScreenHeightDp()
        orientation = readOrientation()
    }

    private fun createKeyboard(config: ConfigType): BrickKeyboard {
        val editor = TextDocumentProxyTextEditor({ controller?.textDocumentProxy }, ClipboardIos)
        return BrickKeyboard(
            config = config,
            scope = scope,
            textEditor = editor,
            systemActions = SystemActionsIos { controller },
            clipboard = ClipboardIos,
        ).also(::reportHeightChanges)
    }

    private fun reportHeightChanges(keyboard: BrickKeyboard) {
        scope.launch {
            combine(
                keyboard.state.map { it.activeLayout.geometry }.distinctUntilChanged(),
                snapshotFlow { screenHeightDp },
            ) { geometry, screenHeightDp ->
                KeyboardPlacement(
                    left = geometry.left,
                    width = geometry.width,
                    height = geometry.height,
                    lift = geometry.lift,
                    boxWidthDp = readScreenWidthDp(),
                    boxHeightDp = screenHeightDp,
                ).containerHeightDp.toDouble()
            }
                .distinctUntilChanged()
                .collect(onHeightChanged)
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun readScreenHeightDp(): Float = UIScreen.mainScreen.bounds.useContents { size.height }.toFloat()

    @OptIn(ExperimentalForeignApi::class)
    private fun readScreenWidthDp(): Float = UIScreen.mainScreen.bounds.useContents { size.width }.toFloat()

    private fun readOrientation(): OrientationType = OrientationIos.from(readScreenWidthDp(), readScreenHeightDp())
}
