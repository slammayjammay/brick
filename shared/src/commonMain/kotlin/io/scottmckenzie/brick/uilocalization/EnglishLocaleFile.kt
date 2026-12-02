package io.scottmckenzie.brick.uilocalization

import io.scottmckenzie.brick.appresources.Res
import org.jetbrains.compose.resources.MissingResourceException

// The English locale file the app ships: every string and page, with
// directives not yet expanded.
object EnglishLocaleFile {
    // Null when the app can't find the file.
    suspend fun read(): String? = try {
        Res.readBytes("files/en.locale.md").decodeToString()
    } catch (_: MissingResourceException) {
        null
    }
}
