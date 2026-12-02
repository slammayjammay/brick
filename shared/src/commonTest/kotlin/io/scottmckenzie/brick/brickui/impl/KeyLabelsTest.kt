package io.scottmckenzie.brick.brickui.impl

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.command.KeyModifiersType
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.config.KeybindingType
import io.scottmckenzie.brick.config.LayoutCellsType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.gesture.GestureType
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString

class KeyLabelsTest {

    private val none = KeyLabels(emptySet())
    private fun armed(vararg modifiers: ModifierKeyType) = KeyLabels(modifiers.toSet()).fill("\$modifier_list")

    private val config: ConfigType by lazy {
        val toml = SystemFileSystem.source(Path("src/commonMain/composeResources/files/config.toml")).buffered().readString()
        parseAndResolveOrThrow(toml)
    }
    private val grid: LayoutCellsType get() = config.layoutsByName["az"]!!.cells
    private val key11 get() = grid[1][1].gestures
    private val key00 get() = grid[0][0].gestures
    // az r0c2: face label is the "$modifier_list" token, center label is "123".
    private val cell02 get() = grid[0][2]
    // mover r2c0: has a face label but binds nothing at center.
    private val cursorCell
        get() = config.layoutsByName["mover"]!!.cells[2][0]

    private fun withCenter(gestures: Map<GestureType, KeybindingType>, label: String) =
        gestures + (emptyList<DirectionType>() to
            KeybindingType(label, ImeCommandType.KeyOrInsert(KeyType.Character('n'), KeyModifiersType.Armed), null))

    // --- rest (empty path) ---

    @Test fun `rest center is the center binding, action and all`() {
        val s = none.brickOptions(emptyList(), key11)
        assertEquals(ImeCommandType.KeyOrInsert(KeyType.Character('n'), KeyModifiersType.Armed), s.center?.action)
        assertEquals("n", s.center?.label)
    }

    @Test fun `rest center shows the center binding's own label when it has one`() {
        assertEquals("N", none.brickOptions(emptyList(), withCenter(key11, "N")).center?.label)
    }

    @Test fun `rest center never falls back to the cell face label`() {
        assertEquals("\$modifier_list", cell02.label)
        assertEquals("123", none.brickOptions(emptyList(), cell02.gestures).center?.label)
    }

    @Test fun `rest center is absent when the cell binds nothing at center`() {
        assertEquals("✜", cursorCell.label)
        assertNull(none.brickOptions(emptyList(), cursorCell.gestures).center)
    }

    @Test fun `rest center with an unlabelled binding stays blank`() {
        assertEquals("", none.brickOptions(emptyList(), withCenter(key11, "")).center?.label)
    }

    @Test fun `rest satellites are the simple swipe results`() {
        val s = none.brickOptions(emptyList(), key11)
        assertEquals("t", s.up?.label)
        assertEquals("s", s.down?.label)
        assertEquals("k", s.left?.label)
        assertEquals("p", s.right?.label)
    }

    @Test fun `rest 0,0 up blank, others set`() {
        val s = none.brickOptions(emptyList(), key00)
        assertEquals(ImeCommandType.KeyOrInsert(KeyType.Character('h'), KeyModifiersType.Armed), s.center?.action)
        assertNull(s.up)
        assertEquals("c", s.down?.label)
        assertEquals("th", s.left?.label)
        assertEquals("f", s.right?.label)
    }

    // --- one swipe deep ---

    @Test fun `after up on 1,1 center t and down satellite d`() {
        val s = none.brickOptions(listOf(DirectionType.Up), key11)
        assertEquals("t", s.center?.label)
        assertEquals("d", s.down?.label)
        assertNull(s.up?.label)
        assertNull(s.left?.label)
        assertNull(s.right?.label)
    }

    // --- compound depth ---

    @Test fun `after up-down on 1,1 center d, satellites blank`() {
        val s = none.brickOptions(listOf(DirectionType.Up, DirectionType.Down), key11)
        assertEquals("d", s.center?.label)
        assertNull(s.up)
        assertNull(s.down)
        assertNull(s.left)
        assertNull(s.right)
    }

    // --- dynamic label substitution ---

    @Test fun `center token is substituted`() {
        val s = KeyLabels(setOf(ModifierKeyType.ShiftLeft, ModifierKeyType.ControlLeft))
            .brickOptions(emptyList(), withCenter(key11, "\$modifier_list"))
        assertEquals("SC", s.center?.label)
    }

    @Test fun `satellite label at rest is substituted`() {
        // r0c0's `right` binding is labelled "f" -- swap in a token to prove
        // substitution reaches satellites.
        val gestures = key00 + (listOf(DirectionType.Right) to KeybindingType("\$modifier_list", ImeCommandType.Insert("f"), null))
        val s = KeyLabels(setOf(ModifierKeyType.ControlLeft, ModifierKeyType.MetaLeft))
            .brickOptions(emptyList(), gestures)
        assertEquals("CM", s.right?.label)
    }

    @Test fun `token deep in a compound gesture path is substituted`() {
        // r1c1's up-down path ("z") is two swipes deep -- proves the
        // substitution isn't limited to the four cardinal satellites.
        val gestures = key11 + (listOf(DirectionType.Up, DirectionType.Down) to
            KeybindingType("\$modifier_list", ImeCommandType.Insert("z"), null))
        val s = KeyLabels(setOf(ModifierKeyType.AltLeft)).brickOptions(listOf(DirectionType.Up), gestures)
        assertEquals("A", s.down?.label)
    }

    @Test fun `unknown token in a label is left literal`() {
        val s = none.brickOptions(emptyList(), withCenter(key11, "\$unknown"))
        assertEquals("\$unknown", s.center?.label)
    }

    // --- filling a single label ---

    @Test fun `a label with no token is unchanged`() =
        assertEquals("h", KeyLabels(setOf(ModifierKeyType.ShiftLeft)).fill("h"))

    @Test fun `every occurrence of a token is filled`() =
        assertEquals(
            "S S",
            KeyLabels(setOf(ModifierKeyType.ShiftLeft)).fill("\$modifier_list \$modifier_list"),
        )

    @Test fun `an unknown token next to a known one is left as written`() =
        assertEquals(
            "S-\$suffix",
            KeyLabels(setOf(ModifierKeyType.ShiftLeft)).fill("\$modifier_list-\$suffix"),
        )

    // --- the modifier list ---

    @Test fun `no modifiers is the hardcoded circle`() =
        assertEquals("○", armed())

    @Test fun `single modifier`() =
        assertEquals("A", armed(ModifierKeyType.AltRight))

    @Test fun `letters follow activation order, not a fixed order`() =
        assertEquals("MC", armed(ModifierKeyType.MetaLeft, ModifierKeyType.ControlLeft))

    @Test fun `reversing activation order reverses the letters`() =
        assertEquals("AS", armed(ModifierKeyType.AltRight, ModifierKeyType.ShiftLeft))

    @Test fun `left and right variants of the same modifier collapse to one letter`() =
        assertEquals("S", armed(ModifierKeyType.ShiftLeft, ModifierKeyType.ShiftRight))

    @Test fun `a repeated letter keeps only its first occurrence position`() =
        assertEquals(
            "CA",
            armed(ModifierKeyType.ControlLeft, ModifierKeyType.AltLeft, ModifierKeyType.ControlRight),
        )

    @Test fun `all four modifiers in activation order`() =
        assertEquals(
            "MASC",
            armed(
                ModifierKeyType.MetaLeft,
                ModifierKeyType.AltLeft,
                ModifierKeyType.ShiftLeft,
                ModifierKeyType.ControlLeft,
            ),
        )
}
