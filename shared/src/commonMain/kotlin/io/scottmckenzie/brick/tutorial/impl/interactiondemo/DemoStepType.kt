package io.scottmckenzie.brick.tutorial.impl.interactiondemo

import io.scottmckenzie.brick.gesture.GestureType

// [gesture] on the key at ([row], [col]).
internal data class DemoStepType(val row: Int, val col: Int, val gesture: GestureType)
