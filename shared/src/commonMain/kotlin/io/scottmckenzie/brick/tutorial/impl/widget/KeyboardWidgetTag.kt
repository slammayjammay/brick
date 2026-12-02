package io.scottmckenzie.brick.tutorial.impl.widget

import io.scottmckenzie.brick.command.CommandText
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.configtoml.ConfigToml
import io.scottmckenzie.brick.markdown.MarkdownWidgetTagType
import io.scottmckenzie.brick.tutorial.impl.interactiondemo.DemoStepType

// Reads a <Keyboard .../> markdown tag:
// - c1, c2, ...: commands written as in the config, numbered from 1 with no
//   gaps, run at startup in number order.
// - play: steps like "r1c0:up_down" separated by spaces, with the gesture
//   named as in the config.
// - type: printable ASCII text, typed by steps planned on the config. Not
//   with play or still.
// - still: at most one step, shown at the moment before the finger lifts.
// - withDisplay: "true" or "false".
internal object KeyboardWidgetTag {
    private val COMMAND_ATTRIBUTE = Regex("""c([1-9][0-9]*)""")
    private val VALUES = setOf("play", "type", "withDisplay")
    private val FLAGS = setOf("still")

    fun read(tag: MarkdownWidgetTagType): KeyboardWidgetTagType {
        require(FLAGS.containsAll(tag.flags)) {
            "unknown Keyboard flags: ${tag.flags - FLAGS}"
        }
        val commands = tag.values.filterKeys { it !in VALUES }.mapKeys { (name, _) ->
            requireNotNull(COMMAND_ATTRIBUTE.matchEntire(name)?.groupValues?.get(1)?.toIntOrNull()) {
                "unknown Keyboard attribute: $name"
            }
        }
        require(commands.keys == (1..commands.size).toSet()) {
            "Keyboard commands must be numbered from c1 with no gaps, got ${commands.keys.sorted().map { "c$it" }}"
        }
        val steps = tag.values["play"]?.trim()?.split(Regex("""\s+"""))?.map(::readStep).orEmpty()
        val still = "still" in tag.flags
        require(!still || steps.size <= 1) { "a still Keyboard plays at most one step, got ${steps.size}" }
        val typing = tag.values["type"]
        if (typing != null) {
            require("play" !in tag.values) { "a Keyboard takes play or type, not both" }
            require(!still) { "a still Keyboard does not type" }


            require(typing.isNotEmpty() && typing.all { it in ' '..'~' }) {
                "Keyboard type is not printable ASCII: $typing"
            }
        }
        val withDisplay = when (val value = tag.values["withDisplay"]) {
            null, "false" -> false
            "true" -> true
            else -> throw IllegalArgumentException("Keyboard withDisplay is not true or false: $value")
        }
        return KeyboardWidgetTagType(
            init = (1..commands.size).map { readCommand(commands.getValue(it)) },
            steps = steps,
            typing = typing,
            still = still,
            withDisplay = withDisplay,
        )
    }

    // Text that starts like a command must name a real one; any other text
    // inserts itself.
    private fun readCommand(value: String): BrickCommandType {
        require(!value.startsWith('$') || CommandText.isCommand(value)) { "unknown Keyboard command: $value" }
        return CommandText.parse(value)
    }

    private fun readStep(step: String): DemoStepType {
        val cellName = step.substringBefore(':')
        val gestureName = step.substringAfter(':', missingDelimiterValue = "")
        val (row, col) = requireNotNull(ConfigToml.parseCellName(cellName)) {
            "Keyboard play step has no cell like r1c0: $step"
        }
        val gesture = requireNotNull(ConfigToml.parseGestureKey(gestureName)) {
            "Keyboard play step has an unknown gesture: $step"
        }
        return DemoStepType(row, col, gesture)
    }
}
