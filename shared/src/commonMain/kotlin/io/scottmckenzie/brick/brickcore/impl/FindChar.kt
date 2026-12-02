package io.scottmckenzie.brick.brickcore.impl

import io.scottmckenzie.brick.command.FindCharFlags
import io.scottmckenzie.brick.textfield.TextEditor
import io.scottmckenzie.brick.textfield.TextNavigation

// Runtime state and orchestration for findChar. Owns the two pieces of
// keyboard-session state and runs one find against a target's
// field: password gate -> replay record -> field read -> search
// (TextNavigation.findChar) -> selection -> setSelection.
internal class FindChar(
    private val fieldReader: FieldReader,
) {

    private var armed: Arm? = null

    private var replay: ReplayRecord? = null

    val isArmed: Boolean get() = armed != null

    // Waits for the next command to name the character to find.
    fun arm(target: TextEditor, forward: Boolean, flags: FindCharFlags) {
        // Checked before the field is ever read, so password text is never
        // pulled into memory. Nothing is armed, so BrickEditor runs
        // the next command normally rather than consuming it.
        if (!target.fieldTraits().hidesText) {
            armed = Arm(forward, flags)
        }
    }

    fun disarm() { armed = null }

    // Forgets the arm and the replay record.
    fun reset() {
        armed = null
        replay = null
    }

    // Takes the character named by the command that came after [arm], and
    // always clears the arm. A null [char] (the command did not name exactly
    // one character) is swallowed with no effect.
    fun consumeArm(target: TextEditor, char: Char?) {
        val arm = armed ?: return
        armed = null
        if (char != null) find(target, arm.forward, char, arm.flags)
    }

    // Runs the last find again, if there was one.
    fun replay(target: TextEditor) {
        replay?.let { find(target, it.forward, it.char, it.flags) }
    }



    fun find(target: TextEditor, forward: Boolean, char: Char, flags: FindCharFlags) {
        // password gate, then replay record, then the read -- so a password
        // field is a complete no-op (no cursor change, no replay record) and
        // password text is never fetched.
        if (target.fieldTraits().hidesText) return
        replay = ReplayRecord(char, forward, flags)
        val field = fieldReader.read(target) ?: return
        val start = field.startOffset ?: return

        val hit = TextNavigation.findChar(
            text = field.text,
            fromOffset = field.active,
            target = char,
            forward = forward,
            crossNewlines = !flags.sameLine,
            ignoreCase = flags.anyCase,
        ) ?: return // not found: silent no-op

        val land = hit + 1
        val (anchor, active) = selectionAfterFind(field.anchor, field.active, land)
        target.setSelection(start + anchor, start + active)
    }

    // Given the selection before the find and the landing offset (just after
    // the matched char), the new (anchor, active).
    //
    // - No prior selection: both collapse to the landing point.
    // - Prior selection: the anchor stays and the active end moves to the
    //   landing point, crossing the anchor if it lands before it.
    private fun selectionAfterFind(anchor: Int, active: Int, land: Int): Pair<Int, Int> =
        if (anchor == active) land to land else anchor to land

    private data class Arm(val forward: Boolean, val flags: FindCharFlags)

    private data class ReplayRecord(
        val char: Char,
        val forward: Boolean,
        val flags: FindCharFlags,
    )
}
