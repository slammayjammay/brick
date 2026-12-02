package io.scottmckenzie.brick.userfiles

import androidx.compose.runtime.Composable

// Files on the user's device, picked through the system's own pickers.
// Each picker is made inside the screen that uses it, so a pick still reaches
// the screen when the system rebuilds it while the picker is open.
interface UserFiles {
    // Returns a function that opens the picker. [onPick] runs with the file
    // the user picks, and does not run when they cancel.
    @Composable
    fun rememberOpenPicker(onPick: (PickedFile) -> Unit): () -> Unit

    // Returns a function that opens the save picker with a suggested file
    // name. [onPick] runs with the place the user picks, and does not run when
    // they cancel. A platform whose picker needs the file's contents first
    // runs [onPick] straight away and asks where to save when writing.
    @Composable
    fun rememberSavePicker(onPick: (PickedSaveLocation) -> Unit): (String) -> Unit
}
