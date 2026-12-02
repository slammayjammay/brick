package io.scottmckenzie.brick.command

import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.key.NamedKeyType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CommandTextTest {

    // Asserts the exact emitted string and the round trip back through
    // CommandText.parse.
    private fun assertEmits(expected: String, command: BrickCommandType) {
        val emitted = CommandText.emit(command)
        assertEquals(expected, emitted)
        assertEquals(command, CommandText.parse(emitted))
    }

    @Test fun `Backspace emits token`() {
        assertEmits("\$Backspace", ImeCommandType.Backspace)
    }

    @Test fun `Enter emits token`() {
        assertEmits("\$Enter", ImeCommandType.Enter)
    }

    @Test fun `Tab emits token`() {
        assertEmits("\$Tab", ImeCommandType.Tab)
    }

    @Test fun `ShowImeSwitcher emits token`() {
        assertEmits("\$ShowImeSwitcher", ImeCommandType.ShowImeSwitcher)
    }

    @Test fun `Dismiss emits token`() {
        assertEmits("\$Dismiss", ImeCommandType.Dismiss)
    }

    @Test fun `OpenApp emits token`() {
        assertEmits("\$OpenApp", ImeCommandType.OpenApp)
    }

    @Test fun `ResizerEnter emits token`() {
        assertEmits("\$ResizerEnter", ImeCommandType.ResizerEnter)
    }

    @Test fun `SelectAllText emits token`() {
        assertEmits("\$SelectAllText", ImeCommandType.SelectAllText)
    }

    @Test fun `Copy emits token`() {
        assertEmits("\$Copy", ImeCommandType.Copy)
    }

    @Test fun `Paste emits token`() {
        assertEmits("\$Paste", ImeCommandType.Paste)
    }

    @Test fun `Undo emits token`() {
        assertEmits("\$Undo", ImeCommandType.Undo)
    }

    @Test fun `Redo emits token`() {
        assertEmits("\$Redo", ImeCommandType.Redo)
    }

    @Test fun `UndoLastInsert emits token`() {
        assertEmits("\$UndoLastInsert", ImeCommandType.UndoLastInsert)
    }

    @Test fun `SetTarget emits its target, or nothing for a toggle`() {
        assertEmits("\$SetTarget:host", ImeCommandType.SetTarget(EditTargetType.Host))
        assertEmits("\$SetTarget:buffer", ImeCommandType.SetTarget(EditTargetType.Buffer))
        assertEmits("\$SetTarget", ImeCommandType.SetTarget(null))
    }

    @Test fun `buffer commands emit tokens`() {
        assertEmits("\$BufferPull", ImeCommandType.BufferPull)
        assertEmits("\$BufferCommit", ImeCommandType.BufferCommit)
        assertEmits("\$BufferReset", ImeCommandType.BufferReset)
        assertEmits("\$BufferSelectionSwitchPost", ImeCommandType.BufferSelectionSwitchPost)
    }

    @Test fun `SwitchLayout without revert emits name only`() {
        assertEmits(
            "\$SwitchLayout:az",
            ImeCommandType.SwitchLayout("az", revertAfter = null),
        )
    }

    @Test fun `SwitchLayout with revert emits name and count`() {
        assertEmits(
            "\$SwitchLayout:az_upper:1",
            ImeCommandType.SwitchLayout("az_upper", revertAfter = 1),
        )
    }

    @Test fun `CursorMove with zero y emits x only`() {
        assertEmits("\$CursorMove:-1", ImeCommandType.CursorMove(-1, 0))
    }

    @Test fun `CursorMove with nonzero y emits both`() {
        assertEmits("\$CursorMove:2:-1", ImeCommandType.CursorMove(2, -1))
    }

    @Test fun `SelectionMoveAnchor with zero y emits x only`() {
        assertEmits("\$SelectionMoveAnchor:-1", ImeCommandType.SelectionMoveAnchor(-1, 0))
    }

    @Test fun `SelectionMoveAnchor with nonzero y emits both`() {
        assertEmits("\$SelectionMoveAnchor:2:-1", ImeCommandType.SelectionMoveAnchor(2, -1))
    }

    @Test fun `SelectionMoveActive with zero y emits x only`() {
        assertEmits("\$SelectionMoveActive:3", ImeCommandType.SelectionMoveActive(3, 0))
    }

    @Test fun `SelectionMoveActive with nonzero y emits both`() {
        assertEmits("\$SelectionMoveActive:0:1", ImeCommandType.SelectionMoveActive(0, 1))
    }

    @Test fun `Notify emits message`() {
        assertEmits("\$Notify:hello", ImeCommandType.Notify("hello"))
    }

    // A command whose values are empty still writes its colon. Without it the
    // string reads back as plain text, since a required-values name with no
    // colon is not a command. The config editor can save both of these.
    @Test fun `empty values keep the colon`() {
        assertEmits("\$Notify:", ImeCommandType.Notify(""))
        assertEmits("\$SwitchLayout:", ImeCommandType.SwitchLayout("", revertAfter = null))
    }

    @Test fun `safe Insert emits bare text`() {
        assertEmits("a", ImeCommandType.Insert("a"))
    }

    @Test fun `Insert of an ime command string uses the Insert command`() {
        assertEmits(
            "\$Insert:\$Backspace",
            ImeCommandType.Insert("\$Backspace"),
        )
    }

    @Test fun `Insert of a buffer command string uses the Insert command`() {
        assertEmits(
            "\$Insert:\$BufferCommit",
            ImeCommandType.Insert("\$BufferCommit"),
        )
    }

    @Test fun `empty Insert emits empty text`() {
        assertEmits("", ImeCommandType.Insert(""))
    }

    @Test fun `Insert of text with a colon emits bare text`() {
        assertEmits("a:b", ImeCommandType.Insert("a:b"))
    }

    // Copy takes no values, so "$Copy:x" is not a command and is safe bare.
    @Test fun `Insert of a no-values command name with values emits bare text`() {
        assertEmits("\$Copy:x", ImeCommandType.Insert("\$Copy:x"))
    }

    @Test fun `Insert of text that names a command with values uses the Insert command`() {
        assertEmits("\$Insert:\$Notify:", ImeCommandType.Insert("\$Notify:"))
        assertEmits("\$Insert:\$Insert:x", ImeCommandType.Insert("\$Insert:x"))
    }

    @Test fun `Insert of its own name without a colon emits bare text`() {
        assertEmits("\$Insert", ImeCommandType.Insert("\$Insert"))
    }

    @Test fun `emitFull writes the Insert command even for safe text`() {
        assertEquals("\$Insert:a", CommandText.emitFull(ImeCommandType.Insert("a")))
        assertEquals("\$Insert:", CommandText.emitFull(ImeCommandType.Insert("")))
    }

    @Test fun `SwitchLayout name containing colon throws`() {
        assertFailsWith<IllegalArgumentException> {
            CommandText.emit(
                ImeCommandType.SwitchLayout("bad:name", revertAfter = null),
            )
        }
    }

    // --- Key ---

    @Test fun `Key with no modifier segment emits token`() {
        assertEmits("\$Key:c", ImeCommandType.Key(KeyType.Character('c'), KeyModifiersType.Armed))
    }

    @Test fun `Key with explicit empty modifiers emits trailing colon`() {
        assertEmits("\$Key:c:", ImeCommandType.Key(KeyType.Character('c'), KeyModifiersType.Exactly(emptySet())))
    }

    @Test fun `Key with explicit single modifier emits it`() {
        assertEmits(
            "\$Key:c:ControlLeft",
            ImeCommandType.Key(KeyType.Character('c'), KeyModifiersType.Exactly(setOf(ModifierKeyType.ControlLeft))),
        )
    }

    @Test fun `Key with explicit multiple modifiers emits deterministic order`() {
        assertEmits(
            "\$Key:c:ControlLeft,AltLeft,ShiftLeft",
            ImeCommandType.Key(
                KeyType.Character('c'),
                KeyModifiersType.Exactly(setOf(ModifierKeyType.ShiftLeft, ModifierKeyType.ControlLeft, ModifierKeyType.AltLeft))),
        )
    }

    @Test fun `Key named key emits token`() {
        assertEmits("\$Key:ArrowUp:", ImeCommandType.Key(KeyType.Named(NamedKeyType.ArrowUp), KeyModifiersType.Exactly(emptySet())))
    }

    @Test fun `Key with a modifier key name as the base key emits token`() {
        assertEmits(
            "\$Key:ShiftLeft:ControlLeft",
            ImeCommandType.Key(KeyType.Modifier(ModifierKeyType.ShiftLeft), KeyModifiersType.Exactly(setOf(ModifierKeyType.ControlLeft))),
        )
    }

    @Test fun `Key short modifier alias parses to canonical form`() {
        assertEquals(
            ImeCommandType.Key(KeyType.Character('c'), KeyModifiersType.Exactly(setOf(ModifierKeyType.ControlLeft))),
            CommandText.parse("\$Key:c:Control"),
        )
    }

    @Test fun `Key unrecognized modifier throws`() {
        assertFailsWith<IllegalArgumentException> {
            CommandText.parse("\$Key:c:NotAModifier")
        }
    }

    @Test fun `Key unrecognized key name throws`() {
        assertFailsWith<IllegalArgumentException> {
            CommandText.parse("\$Key:notakey:")
        }
    }

    // --- KeyOrInsert ---

    @Test fun `KeyOrInsert with no modifier segment emits token`() {
        assertEmits("\$KeyOrInsert:c", ImeCommandType.KeyOrInsert(KeyType.Character('c'), KeyModifiersType.Armed))
    }

    @Test fun `KeyOrInsert with explicit empty modifiers emits trailing colon`() {
        assertEmits(
            "\$KeyOrInsert:c:",
            ImeCommandType.KeyOrInsert(KeyType.Character('c'), KeyModifiersType.Exactly(emptySet())),
        )
    }

    @Test fun `KeyOrInsert with explicit multiple modifiers emits deterministic order`() {
        assertEmits(
            "\$KeyOrInsert:c:ControlLeft,AltLeft,ShiftLeft",
            ImeCommandType.KeyOrInsert(
                KeyType.Character('c'),
                KeyModifiersType.Exactly(setOf(ModifierKeyType.ShiftLeft, ModifierKeyType.ControlLeft, ModifierKeyType.AltLeft)),
            ),
        )
    }

    @Test fun `KeyOrInsert named key emits token`() {
        assertEmits("\$KeyOrInsert:Enter", ImeCommandType.KeyOrInsert(KeyType.Named(NamedKeyType.Enter)))
    }

    // --- ModifierOn / ModifierOff ---

    @Test fun `ModifierOn emits token`() {
        assertEmits(
            "\$ModifierOn:ControlLeft",
            ImeCommandType.ModifierOn(ModifierKeyType.ControlLeft),
        )
    }

    @Test fun `ModifierOn explicit right variant emits token`() {
        assertEmits(
            "\$ModifierOn:ShiftRight",
            ImeCommandType.ModifierOn(ModifierKeyType.ShiftRight),
        )
    }

    @Test fun `ModifierOff emits token`() {
        assertEmits(
            "\$ModifierOff:ControlLeft",
            ImeCommandType.ModifierOff(ModifierKeyType.ControlLeft),
        )
    }

    @Test fun `ModifierOn short alias parses to canonical form`() {
        assertEquals(
            ImeCommandType.ModifierOn(ModifierKeyType.ControlLeft),
            CommandText.parse("\$ModifierOn:Control"),
        )
    }

    @Test fun `ModifierOn unrecognized modifier throws`() {
        assertFailsWith<IllegalArgumentException> {
            CommandText.parse("\$ModifierOn:NotAModifier")
        }
    }

    @Test fun `ModifierOff unrecognized modifier throws`() {
        assertFailsWith<IllegalArgumentException> {
            CommandText.parse("\$ModifierOff:NotAModifier")
        }
    }

    // --- findChar ---

    @Test fun `FindCharNext emits target and no trailing colon when flagless`() {
        assertEmits(
            "\$FindCharNext:j",
            FindCharCommandType.FindCharNext('j', FindCharFlags()),
        )
    }

    @Test fun `FindCharPrev emits canonical flag order`() {
        assertEmits(
            "\$FindCharPrev:j:sameLine,anyCase",
            FindCharCommandType.FindCharPrev('j', FindCharFlags(sameLine = true, anyCase = true)),
        )
        assertEmits(
            "\$FindCharPrev:j:anyCase",
            FindCharCommandType.FindCharPrev('j', FindCharFlags(anyCase = true)),
        )
    }

    @Test fun `findChar special-char targets emit as escapes`() {
        assertEmits("\$FindCharNext:\$colon", FindCharCommandType.FindCharNext(':', FindCharFlags()))
        assertEmits("\$FindCharNext:\$tab", FindCharCommandType.FindCharNext('\t', FindCharFlags()))
        assertEmits("\$FindCharNext:\$newline", FindCharCommandType.FindCharNext('\n', FindCharFlags()))
        assertEmits("\$FindCharNext:\$space", FindCharCommandType.FindCharNext(' ', FindCharFlags()))
    }

    @Test fun `FindCharEnter emits no trailing colon when flagless`() {
        assertEmits(
            "\$FindCharEnterNext",
            FindCharCommandType.FindCharEnterNext(FindCharFlags()),
        )
        assertEmits(
            "\$FindCharEnterPrev:sameLine",
            FindCharCommandType.FindCharEnterPrev(FindCharFlags(sameLine = true)),
        )
    }

    @Test fun `FindCharExit and FindCharReplay round-trip`() {
        assertEmits("\$FindCharExit", FindCharCommandType.FindCharExit)
        assertEmits("\$FindCharReplay", FindCharCommandType.FindCharReplay)
    }

    @Test fun `findChar non-ASCII target round-trips`() {
        assertEmits("\$FindCharNext:é", FindCharCommandType.FindCharNext('é', FindCharFlags()))
    }

    // The emitter protects exactly the text the parser would read back as a
    // command, no more. $Key:zz matches the Key form, so it needs the Insert
    // command even though its value is malformed; $Key and $foo match no
    // command at all and are safe bare.
    @Test fun `Insert of text with a bad command value uses the Insert command`() {
        assertEmits("\$Insert:\$Key:zz", ImeCommandType.Insert("\$Key:zz"))
    }

    @Test fun `Insert of text that is not a command emits bare text`() {
        assertEmits("\$Key", ImeCommandType.Insert("\$Key"))
        assertEmits("\$foo", ImeCommandType.Insert("\$foo"))
        assertEmits("\$", ImeCommandType.Insert("\$"))
    }

    // Values that read for each name, or null for a name that takes none.
    private fun sampleValues(name: CommandNameType): String? = when (name) {
        CommandNameType.Notify, CommandNameType.SwitchLayout -> "x"
        // Text that would read back as a command, so Insert writes its name.
        CommandNameType.Insert -> "\$Backspace"
        CommandNameType.Key, CommandNameType.KeyOrInsert,
        CommandNameType.FindCharNext, CommandNameType.FindCharPrev -> "a"
        CommandNameType.ModifierOn, CommandNameType.ModifierOff -> "Shift"
        CommandNameType.SetTarget -> "buffer"
        CommandNameType.CursorMove, CommandNameType.SelectionMoveAnchor,
        CommandNameType.SelectionMoveActive -> "1"
        CommandNameType.Backspace, CommandNameType.Enter, CommandNameType.Tab,
        CommandNameType.SelectAllText, CommandNameType.Copy, CommandNameType.Paste,
        CommandNameType.Undo, CommandNameType.Redo, CommandNameType.UndoLastInsert,
        CommandNameType.ShowImeSwitcher, CommandNameType.Dismiss, CommandNameType.OpenApp,
        CommandNameType.ResizerEnter,
        CommandNameType.FindCharEnterNext, CommandNameType.FindCharEnterPrev,
        CommandNameType.FindCharExit, CommandNameType.FindCharReplay,
        CommandNameType.BufferPull, CommandNameType.BufferCommit, CommandNameType.BufferReset,
        CommandNameType.BufferSelectionSwitchPost -> null
    }

    // The compiler checks the read and write tables each have a case for
    // every name and command, but not that the two agree.
    @Test fun `every name reads back a command that writes that name`() {
        val mismatched = CommandNameType.entries.filter { name ->
            val values = sampleValues(name)?.let { ":$it" } ?: ""
            val written = CommandText.emit(CommandText.parse("\$${name.name}$values"))
            written.removePrefix("\$").substringBefore(':') != name.name
        }
        assertEquals(emptyList(), mismatched)
    }
}
