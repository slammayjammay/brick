package io.scottmckenzie.brick.companion

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.ComposeUIViewController
import io.scottmckenzie.brick.savedconfig.SavedConfigsIos
import io.scottmckenzie.brick.savedtranslation.SavedTranslations
import io.scottmckenzie.brick.savedtranslation.SavedTranslationsStateType
import io.scottmckenzie.brick.storage.FileStorageIos
import io.scottmckenzie.brick.storage.KeyValueStorageIos
import io.scottmckenzie.brick.textfield.ClipboardIos
import io.scottmckenzie.brick.uilocalization.EnglishLocaleFile
import io.scottmckenzie.brick.uilocalization.TranslationUI
import io.scottmckenzie.brick.uitheme.BrickTheme
import io.scottmckenzie.brick.userfiles.UserFilesIos
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
    val savedTranslations = SavedTranslations(FileStorageIos(), KeyValueStorageIos(), EnglishLocaleFile::read)
    val platform = CompanionPlatform(
        savedConfigs = SavedConfigsIos.get(),
        clipboard = ClipboardIos,
        userFiles = UserFilesIos,
        systemKeyboardSetup = { SetupStepsUI() },
        savedTranslations = savedTranslations,
    )
    return ComposeUIViewController {
        BrickTheme {
            LaunchedEffect(savedTranslations) { savedTranslations.load() }
            val translations = savedTranslations.state.collectAsState().value
            if (translations is SavedTranslationsStateType.Loaded) {
                TranslationUI(translations.translation) {
                    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                        AppNavUI(
                            platform = platform,
                            modifier = Modifier.padding(innerPadding),
                        )
                    }
                }
            }
        }
    }
}
