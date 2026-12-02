package io.scottmckenzie.brick.placement




/**
 * Where the keyboard is painted inside a [boxWidthDp] x [boxHeightDp] box.
 *
 * [left], [width], [height] and [lift] are fractions of the box and must
 * already fit inside it: [left] + [width] at most 1, [height] + [lift] at most 1.
 * [lift] is the gap below the body.
 */
class KeyboardPlacement(
    left: Float,
    width: Float,
    height: Float,
    lift: Float,
    boxWidthDp: Float,
    boxHeightDp: Float,
) {
    /** Container height: the body plus the lift below it. */
    val containerHeightDp: Float = boxHeightDp * (height + lift)

    val bodyLeftDp: Float = boxWidthDp * left

    val bodyWidthDp: Float = boxWidthDp * width

    val bodyHeightDp: Float = boxHeightDp * height

    /** Gap between the body bottom and the container bottom. */
    val liftDp: Float = boxHeightDp * lift
}
