package io.scottmckenzie.brick.tutorial.impl.typing

import io.scottmckenzie.brick.command.BrickCommandOrSequenceType
import io.scottmckenzie.brick.command.BrickCommandSequenceType
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.brickcore.KeyCommands
import io.scottmckenzie.brick.tutorial.impl.demokeyboard.DemoKeyboard
import io.scottmckenzie.brick.tutorial.impl.interactiondemo.DemoStepType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel

// A run of this many characters or more on another layout switches there with
// a switch that stays. A shorter run prefers one that returns after typing.
private const val STAYING_SWITCH_RUN = 3

// The last SwitchLayout [binding] runs, or null when it runs none.
internal fun lastSwitch(binding: BrickCommandOrSequenceType): ImeCommandType.SwitchLayout? = when (binding) {
    is ImeCommandType.SwitchLayout -> binding
    is BrickCommandSequenceType -> binding.commands.filterIsInstance<ImeCommandType.SwitchLayout>().lastOrNull()
    else -> null
}

// Works out which keys to press to type on the keyboard of [config].
internal class TypingPlanner(private val config: ConfigType) {

    // A key's gesture and its whole binding, [command].
    private class PlanKey(val step: DemoStepType, val command: BrickCommandOrSequenceType)

    // A key whose binding ends on another layout through [switch].
    private class SwitchKey(val key: PlanKey, val switch: ImeCommandType.SwitchLayout)

    // The steps that type [text] on a DemoKeyboard that runs [init] at
    // startup. For each character:
    // - the current layout types it if it can;
    // - otherwise the first layout in config order that can, reached with the
    //   fewest switches.
    // Within a layout the first key that types it is used: rows top to bottom,
    // keys left to right, gestures in the order the config writes them.
    // Each step runs on a scratch editor, so the plan follows the layout the
    // editor is really on. Throws when [text] can not be typed.
    fun plan(init: List<BrickCommandType>, text: String): List<DemoStepType> {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        try {
            val scratch = DemoKeyboard(scope, config, init)
            val textState = scratch.textState
            val selection = textState.selection
            val expected = textState.text.toString().replaceRange(selection.min, selection.max, text)
            val steps = mutableListOf<DemoStepType>()
            fun run(key: PlanKey) {
                steps += key.step
                scratch.editor.handleCommandOrSequence(key.command)
            }
            fun activeLayout() = scratch.editor.state.value.activeLayout

            text.forEachIndexed { index, char ->
                val current = activeLayout()
                if (keyTyping(current, char) == null) {
                    val target = requireNotNull(config.layouts.firstOrNull { keyTyping(it, char) != null }) {
                        "no layout types '$char'"
                    }
                    val run = text.drop(index).takeWhile { keyTyping(current, it) == null && keyTyping(target, it) != null }
                    val route = requireNotNull(switchRoute(current, target, staying = run.length >= STAYING_SWITCH_RUN)) {
                        "no switches lead from layout ${current.name} to ${target.name}"
                    }
                    route.forEach { run(it.key) }
                }
                run(requireNotNull(keyTyping(activeLayout(), char)) { "switching layouts to type '$char' did not reach it" })
            }

            require(textState.text.toString() == expected) {
                "typing \"$text\" gave \"${textState.text}\""
            }
            return steps
        } finally {
            scope.cancel()
        }
    }

    // The next step toward typing [sentence], given the [typed] text and the
    // active [layout]. Case matters. Once [typed] strays from [sentence], the
    // step is a backspace. Otherwise it is the first step of a plan for the
    // rest of [sentence], starting on [layout].
    fun nextStep(sentence: String, typed: String, layout: LayoutType): TypingWalkthroughStepType {
        val matched = typed.commonPrefixWith(sentence).length
        val step = when {
            matched < typed.length -> backspaceStep(layout)
            matched < sentence.length -> plan(
                listOf(ImeCommandType.SwitchLayout(layout.name, revertAfter = null)),
                sentence.drop(matched),
            ).first()
            else -> return TypingWalkthroughStepType.Done
        }
        return TypingWalkthroughStepType.Gesture(layout.name, step)
    }

    // The first key on [layout] that backspaces, else the first step of the
    // shortest route to a layout that has one. Throws when no layout has one.
    private fun backspaceStep(layout: LayoutType): DemoStepType {
        backspaceKey(layout)?.let { return it }
        val target = requireNotNull(config.layouts.firstOrNull { backspaceKey(it) != null }) {
            "no layout has a backspace"
        }
        val route = requireNotNull(switchRoute(layout, target, staying = false)) {
            "no switches lead from layout ${layout.name} to ${target.name}"
        }
        return route.first().key.step
    }

    private fun backspaceKey(layout: LayoutType): DemoStepType? =
        keys(layout).firstOrNull { (_, action) -> action == ImeCommandType.Backspace }?.first

    // A route of keys that only switch, else one that may use keys whose
    // binding also runs other commands.
    private fun switchRoute(from: LayoutType, to: LayoutType, staying: Boolean): List<SwitchKey>? =
        switchRoute(from, to, staying, plainOnly = true) ?: switchRoute(from, to, staying, plainOnly = false)

    // The fewest switches from [from] to [to], or null when none lead there.
    // Among routes as short, one whose last switch stays when [staying] is
    // true, or returns after typing when it is false, then the first found.
    private fun switchRoute(
        from: LayoutType,
        to: LayoutType,
        staying: Boolean,
        plainOnly: Boolean,
    ): List<SwitchKey>? {
        val routes = mutableMapOf(from.name to emptyList<SwitchKey>())
        var layer = listOf(from)
        while (layer.isNotEmpty()) {
            val arrivals = layer.flatMap { layout ->
                switches(layout, plainOnly).filter { it.switch.layoutName == to.name }.map { routes.getValue(layout.name) + it }
            }
            if (arrivals.isNotEmpty()) {
                return arrivals.firstOrNull { (it.last().switch.revertAfter == null) == staying } ?: arrivals.first()
            }
            layer = layer.flatMap { layout ->
                switches(layout, plainOnly).mapNotNull { switchKey ->
                    val name = switchKey.switch.layoutName
                    if (name in routes) return@mapNotNull null
                    routes[name] = routes.getValue(layout.name) + switchKey
                    config.layoutsByName.getValue(name)
                }
            }
        }
        return null
    }

    // The first key of [layout] whose binding commits [char] as text.
    private fun keyTyping(layout: LayoutType, char: Char): PlanKey? =
        keys(layout).firstOrNull { (_, action) ->
            KeyCommands.insertedText(action, emptySet()) == char.toString()
        }?.let { (step, action) -> PlanKey(step, action) }

    // Keys of [layout] whose binding's last switch goes to another layout of
    // the config, in key order. Only keys bound to the switch alone when
    // [plainOnly].
    private fun switches(layout: LayoutType, plainOnly: Boolean): List<SwitchKey> =
        keys(layout).mapNotNull { (step, action) ->
            val switch = lastSwitch(action)
            if (switch != null && (!plainOnly || action == switch) && switch.layoutName != layout.name && switch.layoutName in config.layoutsByName) {
                SwitchKey(PlanKey(step, action), switch)
            } else {
                null
            }
        }.toList()

    // Every gesture of every key of [layout], in key order, with its binding.
    private fun keys(layout: LayoutType): Sequence<Pair<DemoStepType, BrickCommandOrSequenceType>> = sequence {
        layout.cells.forEachIndexed { row, rowCells ->
            rowCells.forEachIndexed { col, cell ->
                cell.gestures.forEach { (gesture, binding) -> yield(DemoStepType(row, col, gesture) to binding.action) }
            }
        }
    }
}
