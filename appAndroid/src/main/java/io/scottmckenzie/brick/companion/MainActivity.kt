package io.scottmckenzie.brick.companion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import io.scottmckenzie.brick.savedconfig.SavedConfigsAndroid
import io.scottmckenzie.brick.savedtranslation.SavedTranslationsAndroid
import io.scottmckenzie.brick.savedtranslation.SavedTranslationsStateType
import io.scottmckenzie.brick.textfield.ClipboardAndroid
import io.scottmckenzie.brick.uilocalization.TranslationUI
import io.scottmckenzie.brick.uitheme.BrickTheme
import io.scottmckenzie.brick.userfiles.UserFilesAndroid

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val savedTranslations = SavedTranslationsAndroid.get(this)
        val platform = CompanionPlatform(
            savedConfigs = SavedConfigsAndroid.get(this),
            clipboard = ClipboardAndroid(this),
            userFiles = UserFilesAndroid,
            systemKeyboardSetup = { SetupStepsUI() },
            savedTranslations = savedTranslations,
        )
        setContent {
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
}
