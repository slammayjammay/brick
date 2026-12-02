package io.scottmckenzie.brick.systemkeyboard.impl

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.scottmckenzie.brick.config.GeometryType
import io.scottmckenzie.brick.config.GridWeightsRules
import io.scottmckenzie.brick.config.GridWeightsType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.savedconfig.ConfigLoadResultType
import io.scottmckenzie.brick.savedconfig.ConfigLoader
import io.scottmckenzie.brick.savedconfig.ConfigWriteResultType
import io.scottmckenzie.brick.savedconfig.SavedConfigs
import kotlinx.coroutines.runBlocking

// Opens the resizer on the layout [session]'s keyboard shows, and saves the
// size it ends on for that layout. [onOpenChange] runs whenever it opens or
// closes.
internal class KeyboardResizer(
    private val configLoader: ConfigLoader,
    private val savedConfigs: SavedConfigs,
    private val session: KeyboardSession,
    private val onOpenChange: () -> Unit,
) {
    // Null while closed.
    var state: ResizerStateType? by mutableStateOf(null)
        private set


    // Shows a notice instead when the size to reset to can't be found.
    fun open() {
        val keyboard = session.keyboard ?: return
        val source = session.source ?: return
        val layout = keyboard.state.value.activeLayout
        // TODO: the reset size comes from the config saved now, which can be
        // newer than the one showing when the companion saved a config since
        // the last field focus.
        val reset = when (val loaded = runBlocking { configLoader.loadWithoutSavedSizes() }) {
            is ConfigLoadResultType.Loaded -> loaded.config.layoutsByNameFor(session.orientation)[layout.name]
            is ConfigLoadResultType.Failed -> {
                keyboard.notify(DisplayText.Resource(Strings.keyboard_notice_resizer_failed, listOf(loaded.message)))
                return
            }
        }
        if (reset == null || !GridWeightsRules.fits(reset.gridWeights, layout.cells.size, layout.cells.first().size)) {
            keyboard.notify(
                DisplayText.Resource(Strings.keyboard_notice_resizer_layout_changed, listOf(layout.name)),
            )
            return
        }
        state = ResizerStateType(layout, reset.geometry, reset.gridWeights, source, session.orientation)
        onOpenChange()
    }


    // A size equal to the reset size deletes the saved size instead. Closes
    // once the keyboard shows the saved size.
    fun save(geometry: GeometryType, gridWeights: GridWeightsType) {
        val open = state ?: return
        val isReset = geometry == open.resetGeometry && gridWeights == open.resetGridWeights
        val written = runBlocking {
            if (isReset) {
                savedConfigs.deleteSize(open.source, open.orientation, open.layout.name)
            } else {
                savedConfigs.saveSize(open.source, open.orientation, open.layout.name, geometry, gridWeights)
            }
        }
        if (written is ConfigWriteResultType.Failed) {
            session.keyboard?.notify(
                DisplayText.Resource(Strings.keyboard_notice_size_save_failed, listOf(written.message)),
            )
        }
        session.reload()
        close()
    }

    // Closes without saving.
    fun close() {
        if (state == null) return
        state = null
        onOpenChange()
    }
}
