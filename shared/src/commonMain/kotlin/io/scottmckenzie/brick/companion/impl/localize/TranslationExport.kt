package io.scottmckenzie.brick.companion.impl.localize

import io.scottmckenzie.brick.companion.impl.ActionResultType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.EnglishLocaleFile
import io.scottmckenzie.brick.userfiles.FileWriteResultType
import io.scottmckenzie.brick.userfiles.PickedSaveLocation

// Saves the app's English text as a file for users to translate.
internal object TranslationExport {
    const val FILE_NAME = "brick-translation.locale.md"

    suspend fun export(location: PickedSaveLocation): ActionResultType {
        val text = EnglishLocaleFile.read() ?: return failed(DisplayText.Resource(Strings.localize_file_missing))
        return when (val written = location.write(text)) {
            is FileWriteResultType.Written -> ActionResultType.Succeeded(DisplayText.Resource(Strings.localize_exported))
            is FileWriteResultType.Cancelled -> ActionResultType.Succeeded()
            is FileWriteResultType.Failed -> failed(written.message)
        }
    }

    private fun failed(reason: DisplayText): ActionResultType =
        ActionResultType.Failed(DisplayText.Resource(Strings.localize_export_failed, listOf(reason)))
}
