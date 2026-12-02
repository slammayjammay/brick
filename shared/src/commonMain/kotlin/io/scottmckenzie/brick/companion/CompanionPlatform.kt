package io.scottmckenzie.brick.companion

import androidx.compose.runtime.Composable
import io.scottmckenzie.brick.savedconfig.SavedConfigs
import io.scottmckenzie.brick.savedtranslation.SavedTranslations
import io.scottmckenzie.brick.textfield.TextClipboard
import io.scottmckenzie.brick.userfiles.UserFiles

// What the companion app needs from the platform it runs on.
// [systemKeyboardSetup] is null when the platform has no system keyboard.
class CompanionPlatform(
    val savedConfigs: SavedConfigs,
    val clipboard: TextClipboard,
    val userFiles: UserFiles,
    val systemKeyboardSetup: (@Composable () -> Unit)?,
    val savedTranslations: SavedTranslations,
)
