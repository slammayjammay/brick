package io.scottmckenzie.brick.tutorial.impl.interactiondemo

// How the demo finger moves. Distances are in dp, times in ms.
internal data class FingerMotionType(
    // How far each direction of a swipe travels.
    val swipeDistanceDp: Float = 60f,
    // How long each direction of a swipe takes to travel.
    val moveMs: Long = 250L,
    // The rest after the finger lands, before it moves.
    val pressLingerMs: Long = 250L,
    // The rest between two directions of a swipe.
    val turnLingerMs: Long = 100L,
    // The rest after the last direction, before the finger lifts.
    val releaseLingerMs: Long = 250L,
    // How much longer than the hold delay a Hold rests.
    val holdMarginMs: Long = 150L,
)
