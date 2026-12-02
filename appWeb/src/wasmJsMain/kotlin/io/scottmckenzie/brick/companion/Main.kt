package io.scottmckenzie.brick.companion

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import io.scottmckenzie.brick.savedconfig.SavedConfigsWeb
import io.scottmckenzie.brick.savedtranslation.SavedTranslations
import io.scottmckenzie.brick.savedtranslation.SavedTranslationsStateType
import io.scottmckenzie.brick.storage.FileStorageWeb
import io.scottmckenzie.brick.storage.KeyValueStorageWeb
import io.scottmckenzie.brick.textfield.BrowserClipboard
import io.scottmckenzie.brick.uilocalization.EnglishLocaleFile
import io.scottmckenzie.brick.uilocalization.StringsLoadedUI
import io.scottmckenzie.brick.uilocalization.TranslationUI
import io.scottmckenzie.brick.userfiles.UserFilesWeb

// Web entry point.
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val savedTranslations = SavedTranslations(FileStorageWeb(), KeyValueStorageWeb(), EnglishLocaleFile::read)
    val platform = CompanionPlatform(
        savedConfigs = SavedConfigsWeb.create(),
        clipboard = BrowserClipboard(),
        userFiles = UserFilesWeb,
        systemKeyboardSetup = null,
        savedTranslations = savedTranslations,
    )
    ComposeViewport(viewportContainerId = "ComposeTarget") {
        WebAppUI {
            LaunchedEffect(savedTranslations) { savedTranslations.load() }
            val translations = savedTranslations.state.collectAsState().value
            if (translations is SavedTranslationsStateType.Loaded) {
                TranslationUI(translations.translation) {
                    StringsLoadedUI {
                        AppNavUI(platform = platform)
                    }
                }
            }
        }
    }
}
