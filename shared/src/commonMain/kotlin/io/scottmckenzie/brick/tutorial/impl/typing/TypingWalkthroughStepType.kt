package io.scottmckenzie.brick.tutorial.impl.typing

import io.scottmckenzie.brick.tutorial.impl.interactiondemo.DemoStepType

// What the typing walkthrough shows the user next.
internal sealed interface TypingWalkthroughStepType {
    // The sentence is typed.
    data object Done : TypingWalkthroughStepType

    // Perform [step] on the layout [layoutName].
    data class Gesture(
        val layoutName: String,
        val step: DemoStepType,
    ) : TypingWalkthroughStepType
}
