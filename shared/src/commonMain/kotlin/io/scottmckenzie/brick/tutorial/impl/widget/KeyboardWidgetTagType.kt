package io.scottmckenzie.brick.tutorial.impl.widget

import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.tutorial.impl.interactiondemo.DemoStepType


// What a <Keyboard .../> markdown tag asks to show.
internal data class KeyboardWidgetTagType(
    // Run once at startup, in order.
    val init: List<BrickCommandType>,
    // Played in order, over and over.
    val steps: List<DemoStepType>,
    // Typed over and over, with steps planned on the config. Null when the
    // tag gives no text to type.
    val typing: String?,
    // Shows the only step, if any, at the moment before the finger lifts, on
    // a keyboard that takes no touch.
    val still: Boolean,
    val withDisplay: Boolean,
)
