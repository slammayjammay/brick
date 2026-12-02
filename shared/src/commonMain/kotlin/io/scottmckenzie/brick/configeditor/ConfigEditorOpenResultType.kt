package io.scottmckenzie.brick.configeditor

import io.scottmckenzie.brick.localization.DisplayText

sealed interface ConfigEditorOpenResultType {
    data class Opened(val editor: ConfigEditor) : ConfigEditorOpenResultType
    data class Failed(val reason: DisplayText) : ConfigEditorOpenResultType
}
