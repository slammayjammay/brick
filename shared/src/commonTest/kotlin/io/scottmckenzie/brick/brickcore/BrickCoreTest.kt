package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.localization.DisplayText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

// main has two keys: (0, 0) with a center and an up binding, and (0, 1) with
// only a center binding. small has one key, so (0, 1) does not exist there.
// main's notifier timeout is 500, or 900 in landscape.
private val CONFIG = """
    [layouts.main.config.notifier]
    timeout = 500

    [layouts.main.config_when.orientation_landscape.notifier]
    timeout = 900

    [layouts.main.cells.r0c0]
    center = "${'$'}Copy"
    up = "${'$'}Paste"

    [layouts.main.cells.r0c1]
    center = "${'$'}Undo"

    [layouts.small.cells.r0c0]
    center = "${'$'}Redo"
"""

// Opens the core's protected members to these tests.
private class TestCore(config: ConfigType) : BrickCore(config) {
    val loadedConfig get() = config
    val current get() = currentLayout
    val previous get() = previousLayout
    fun arm(modifier: ModifierKeyType) = armModifier(modifier)
    fun disarm(modifier: ModifierKeyType) = disarmModifier(modifier)
    fun clearArmed() = clearArmedModifiers()
}

class BrickCoreTest {

    private val up = listOf(DirectionType.Up)
    private val down = listOf(DirectionType.Down)

    private fun core() = TestCore(parseAndResolveOrThrow(CONFIG))

    private fun onMain() = core().apply { switchLayout("main") }

    // --- load ---

    @Test fun `a new core shows the first layout and picks none`() {
        val core = core()
        assertEquals("main", core.state.value.activeLayout.name)
        assertNull(core.current)
        assertNull(core.previous)
    }

    @Test fun `loading shows the first layout and forgets the current and previous layouts`() {
        val core = onMain()
        core.switchLayout("small")
        core.load(parseAndResolveOrThrow(CONFIG))
        assertNull(core.current)
        assertNull(core.previous)
        assertEquals("main", core.state.value.activeLayout.name)
    }

    @Test fun `an orientation change with no layout picked shows that orientation's first layout`() {
        val core = core()
        core.setOrientation(OrientationType.LANDSCAPE)
        assertNull(core.current)
        assertEquals(900L, core.state.value.activeLayout.config.notifier.timeout)
    }

    // --- loadKeepingLayouts ---

    @Test fun `loading while keeping layouts keeps the same ones picked from the new config`() {
        val core = onMain()
        core.switchLayout("small")
        val next = parseAndResolveOrThrow(CONFIG.replace("timeout = 500", "timeout = 600"))
        core.loadKeepingLayouts(next)
        assertSame(next, core.loadedConfig)
        assertSame(next.layoutsByName["small"], core.current)
        assertSame(next.layoutsByName["main"], core.previous)
        assertEquals("small", core.state.value.activeLayout.name)
    }

    @Test fun `loading while keeping layouts shows the new config's size of the layout showing`() {
        val core = onMain()
        val next = parseAndResolveOrThrow(CONFIG.replace("timeout = 500", "timeout = 600"))
        core.loadKeepingLayouts(next)
        assertEquals(600L, core.state.value.activeLayout.config.notifier.timeout)
    }

    @Test fun `loading while keeping layouts picks none when a picked layout is gone`() {
        val core = onMain()
        core.switchLayout("small")
        core.loadKeepingLayouts(parseAndResolveOrThrow(CONFIG.substringBefore("[layouts.small")))
        assertNull(core.current)
        assertNull(core.previous)
        assertEquals("main", core.state.value.activeLayout.name)
    }

    // --- switchLayout ---

    @Test fun `a switch builds the layout and remembers the one it left`() {
        val core = onMain()
        assertTrue(core.switchLayout("small"))
        assertEquals("small", core.state.value.activeLayout?.name)
        assertSame(core.loadedConfig.layoutsByName["small"], core.current)
        assertSame(core.loadedConfig.layoutsByName["main"], core.previous)
        assertEquals(
            ImeCommandType.Redo,
            core.state.value.gesturesAt(0, 0)[emptyList()]?.action,
        )
    }

    @Test fun `a switch to a missing layout changes nothing and shows no notice`() {
        val core = onMain()
        val before = core.state.value
        assertFalse(core.switchLayout("missing"))
        assertEquals("main", core.current?.name)
        assertNull(core.previous)
        assertEquals(before, core.state.value)
    }

    @Test fun `a switch to the layout already showing keeps the previous layout`() {
        val core = onMain()
        core.switchLayout("small")
        core.switchLayout("small")
        assertEquals("main", core.previous?.name)
    }

    @Test fun `the first switch after a load has no previous layout`() {
        val core = onMain()
        core.load(parseAndResolveOrThrow(CONFIG))
        core.switchLayout("small")
        assertNull(core.previous)
    }

    // --- setOrientation ---

    @Test fun `an orientation swaps in its layouts and keeps the same ones picked`() {
        val core = onMain()
        core.switchLayout("small")
        core.switchLayout("main")
        core.setOrientation(OrientationType.LANDSCAPE)
        val landscape = core.loadedConfig.layoutsByNameFor(OrientationType.LANDSCAPE)
        assertSame(landscape["main"], core.current)
        assertSame(landscape["small"], core.previous)
        assertEquals(900L, core.state.value.activeLayout?.config?.notifier?.timeout)
    }

    @Test fun `a switch picks the layout for the current orientation`() {
        val core = core()
        core.setOrientation(OrientationType.LANDSCAPE)
        core.switchLayout("main")
        assertEquals(900L, core.state.value.activeLayout?.config?.notifier?.timeout)
    }

    @Test fun `no orientation uses the layouts with no override applied`() {
        val core = core()
        core.setOrientation(OrientationType.LANDSCAPE)
        core.setOrientation(null)
        core.switchLayout("main")
        assertEquals(500L, core.state.value.activeLayout?.config?.notifier?.timeout)
    }

    @Test fun `loading keeps the orientation`() {
        val core = core()
        core.setOrientation(OrientationType.LANDSCAPE)
        core.load(parseAndResolveOrThrow(CONFIG))
        core.switchLayout("main")
        assertEquals(900L, core.state.value.activeLayout?.config?.notifier?.timeout)
    }

    // --- setNotification ---

    @Test fun `setNotification shows and clears a notification`() {
        val core = onMain()
        core.setNotification(NotifierType(0, DisplayText.Plain("hi")))
        assertEquals(DisplayText.Plain("hi"), core.state.value.notification?.message)
        core.setNotification(null)
        assertNull(core.state.value.notification)
    }

    // --- armed modifiers ---

    @Test fun `modifiers arm, disarm and clear`() {
        val core = onMain()
        core.arm(ModifierKeyType.ShiftLeft)
        core.arm(ModifierKeyType.ControlLeft)
        assertEquals(setOf(ModifierKeyType.ShiftLeft, ModifierKeyType.ControlLeft), core.state.value.armedModifiers)
        core.disarm(ModifierKeyType.ShiftLeft)
        assertEquals(setOf(ModifierKeyType.ControlLeft), core.state.value.armedModifiers)
        core.clearArmed()
        assertEquals(emptySet(), core.state.value.armedModifiers)
    }

    // --- onInput ---

    @Test fun `Started and PathChanged answer None`() {
        val core = onMain()
        assertEquals(KeyInputResultType.None, core.onInput(0, 0, GestureEventType.Started))
        assertEquals(KeyInputResultType.None, core.onInput(0, 0, GestureEventType.PathChanged(up)))
    }

    @Test fun `letting go on a bound path chooses its action`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        core.onInput(0, 0, GestureEventType.PathChanged(up))
        assertEquals(
            KeyInputResultType.Action(ImeCommandType.Paste),
            core.onInput(0, 0, GestureEventType.Released(up)),
        )
    }

    @Test fun `letting go on an unbound path cancels`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        assertEquals(KeyInputResultType.Cancel, core.onInput(0, 0, GestureEventType.Released(down)))
    }

    @Test fun `a lost finger cancels`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        assertEquals(KeyInputResultType.Cancel, core.onInput(0, 0, GestureEventType.Cancelled))
    }

    @Test fun `a release with no press answers None`() {
        val core = onMain()
        assertEquals(KeyInputResultType.None, core.onInput(0, 0, GestureEventType.Released(emptyList())))
        core.onInput(0, 0, GestureEventType.Started)
        core.onInput(0, 0, GestureEventType.Released(emptyList()))
        // The first Released ended the press.
        assertEquals(KeyInputResultType.None, core.onInput(0, 0, GestureEventType.Released(emptyList())))
    }

    @Test fun `a repeat tick on a bound path chooses its action`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        assertEquals(
            KeyInputResultType.Action(ImeCommandType.Copy),
            core.onInput(0, 0, GestureEventType.RepeatTick(emptyList())),
        )
    }

    @Test fun `a repeat tick on an unbound path answers None and does not count as fired`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        assertEquals(KeyInputResultType.None, core.onInput(0, 0, GestureEventType.RepeatTick(down)))
        assertEquals(KeyInputResultType.Cancel, core.onInput(0, 0, GestureEventType.Released(down)))
    }

    @Test fun `letting go on the path that repeated answers None`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        core.onInput(0, 0, GestureEventType.RepeatTick(emptyList()))
        assertEquals(KeyInputResultType.None, core.onInput(0, 0, GestureEventType.Released(emptyList())))
    }

    @Test fun `after a repeat, letting go on an unbound path answers None, not Cancel`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        core.onInput(0, 0, GestureEventType.RepeatTick(emptyList()))
        core.onInput(0, 0, GestureEventType.PathChanged(down))
        assertEquals(KeyInputResultType.None, core.onInput(0, 0, GestureEventType.Released(down)))
    }

    @Test fun `moving away from a repeated path and back fires again on release`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        core.onInput(0, 0, GestureEventType.PathChanged(up))
        core.onInput(0, 0, GestureEventType.RepeatTick(up))
        core.onInput(0, 0, GestureEventType.PathChanged(up + DirectionType.Hold))
        core.onInput(0, 0, GestureEventType.PathChanged(up))
        assertEquals(
            KeyInputResultType.Action(ImeCommandType.Paste),
            core.onInput(0, 0, GestureEventType.Released(up)),
        )
    }

    @Test fun `two keys keep their own press records`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        core.onInput(0, 1, GestureEventType.Started)
        core.onInput(0, 1, GestureEventType.RepeatTick(emptyList()))
        // (0, 1) fired, (0, 0) did not.
        assertEquals(KeyInputResultType.Cancel, core.onInput(0, 0, GestureEventType.Released(down)))
        assertEquals(KeyInputResultType.None, core.onInput(0, 1, GestureEventType.Released(emptyList())))
    }

    @Test fun `a lost finger after a repeat answers None, not Cancel`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        core.onInput(0, 0, GestureEventType.RepeatTick(emptyList()))
        assertEquals(KeyInputResultType.None, core.onInput(0, 0, GestureEventType.Cancelled))
    }

    @Test fun `a lost finger ends the press`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        core.onInput(0, 1, GestureEventType.Started)
        core.onInput(0, 0, GestureEventType.RepeatTick(emptyList()))
        core.onInput(0, 0, GestureEventType.Cancelled)
        assertEquals(listOf(1), core.pressed.map { it.col })
        assertEquals(KeyInputResultType.None, core.onInput(0, 0, GestureEventType.Cancelled))
        assertEquals(KeyInputResultType.None, core.onInput(0, 0, GestureEventType.Released(emptyList())))
    }

    @Test fun `a lost finger with no press answers None`() {
        val core = onMain()
        assertEquals(KeyInputResultType.None, core.onInput(0, 0, GestureEventType.Cancelled))
    }

    @Test fun `a second start on a pressed key forgets that it repeated`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        core.onInput(0, 0, GestureEventType.RepeatTick(emptyList()))
        core.onInput(0, 0, GestureEventType.Started)
        // The repeat belonged to the first press.
        assertEquals(KeyInputResultType.Cancel, core.onInput(0, 0, GestureEventType.Released(down)))
    }

    @Test fun `a second start on a pressed key forgets the path that repeated`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        core.onInput(0, 0, GestureEventType.RepeatTick(emptyList()))
        core.onInput(0, 0, GestureEventType.Started)
        assertEquals(
            KeyInputResultType.Action(ImeCommandType.Copy),
            core.onInput(0, 0, GestureEventType.Released(emptyList())),
        )
    }

    @Test fun `a second start on a pressed key leaves one pressed key with an empty path`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        core.onInput(0, 0, GestureEventType.PathChanged(up))
        core.onInput(0, 0, GestureEventType.Started)
        assertEquals(listOf(0 to 0), core.pressed.map { it.row to it.col })
        assertEquals(emptyList(), core.state.value.tracker.at(0, 0)?.path)
    }

    @Test fun `a release is looked up in the layout showing when it arrives`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        // The same name with a new binding, so the press is kept.
        core.load(parseAndResolveOrThrow(CONFIG.replace("${'$'}Copy", "${'$'}Redo")))
        assertEquals(
            KeyInputResultType.Action(ImeCommandType.Redo),
            core.onInput(0, 0, GestureEventType.Released(emptyList())),
        )
    }

    @Test fun `a switch to a different layout drops every press`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        core.onInput(0, 1, GestureEventType.Started)
        core.onInput(0, 1, GestureEventType.PathChanged(up))
        core.switchLayout("small")
        assertEquals(emptyList(), core.pressed)
        assertEquals(KeyInputResultType.None, core.onInput(0, 0, GestureEventType.Released(emptyList())))
        assertEquals(KeyInputResultType.None, core.onInput(0, 1, GestureEventType.Cancelled))
    }

    @Test fun `a load that shows a different layout drops every press`() {
        val core = onMain()
        core.switchLayout("small")
        core.onInput(0, 0, GestureEventType.Started)
        core.load(parseAndResolveOrThrow(CONFIG))
        assertEquals("main", core.state.value.activeLayout.name)
        assertEquals(emptyList(), core.pressed)
    }

    @Test fun `messages from a dropped press change nothing`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        core.switchLayout("small")
        assertEquals(KeyInputResultType.None, core.onInput(0, 0, GestureEventType.PathChanged(up)))
        assertEquals(KeyInputResultType.None, core.onInput(0, 0, GestureEventType.RepeatTick(emptyList())))
        assertEquals(emptyList(), core.pressed)
    }

    @Test fun `a new press after a switch is tracked again`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        core.switchLayout("small")
        core.onInput(0, 0, GestureEventType.Started)
        assertEquals(
            KeyInputResultType.Action(ImeCommandType.Redo),
            core.onInput(0, 0, GestureEventType.Released(emptyList())),
        )
    }

    // --- pressed keys ---

    private val BrickCore.pressed get() = state.value.tracker.active

    @Test fun `a press adds the key with an empty path and its bindings`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        assertEquals(
            listOf(ActiveBrickType(0, 0, emptyList(), core.state.value.gesturesAt(0, 0))),
            core.pressed,
        )
        assertTrue(core.pressed.single().gestures.isNotEmpty())
    }

    @Test fun `a path change updates the key's path`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        core.onInput(0, 0, GestureEventType.PathChanged(up))
        assertEquals(up, core.state.value.tracker.at(0, 0)?.path)
    }

    @Test fun `a repeat tick leaves the pressed keys alone`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        val before = core.state.value.tracker
        core.onInput(0, 0, GestureEventType.RepeatTick(emptyList()))
        assertEquals(before, core.state.value.tracker)
    }

    @Test fun `a release removes the key`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        core.onInput(0, 1, GestureEventType.Started)
        core.onInput(0, 0, GestureEventType.Released(emptyList()))
        assertEquals(listOf(1), core.pressed.map { it.col })
    }

    @Test fun `showing a layout with the same name keeps the pressed keys`() {
        val core = onMain()
        core.onInput(0, 0, GestureEventType.Started)
        core.load(parseAndResolveOrThrow(CONFIG))
        core.switchLayout("main")
        core.setOrientation(OrientationType.LANDSCAPE)
        assertEquals(listOf(0 to 0), core.pressed.map { it.row to it.col })
    }
}
