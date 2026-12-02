# Intro

Tap and swipe different keys to type.

<Keyboard withDisplay="true" c1="$Insert:Brick " type="typing demo :)"/>

<Spacer size="12"/>

See [Walkthroughs](walkthroughs) to get a general feel of typing demo
sentences.

See [Explainer](explainer) to learn all the letters.

See [Config](config) to learn the customizable settings.

See [Commands](commands) to learn available keyboard actions.

See [Try out](try-out) to use and learn all the actions of your active config.

There are 3 main layouts. Tap "○" to cycle them.
- **az**
- **numbers**
- **symbols**

<Keyboard play="r0c2:center_hold r0c3:center_hold r0c6:center_hold"/>

<Spacer size="12"/>

## Shift and Caps Lock

**az_upper** is a separate layout from **az**. Swipe @%up%@ on space to enter
it. Inserting a letter automatically switches back to lower case **az**, like
Shift. Swipe @%up-left%@ on space to stay on uppercase like Caps Lock.

<Keyboard play="r2c0:up_hold"/>

<Spacer size="12"/>

## In-keyboard draft buffer

Instead of typing directly into an app, you can type into an in-keyboard draft
and apply it all at once. Layouts **az_buffer** and **az_upper_buffer** are the
a-z layout equivalents that include the buffer bar at the top.

<Keyboard withDisplay="true" c1="$Insert:host field: ''" c2="$CursorMove:-1" play="r0c2:up_down r2c1:right_left r1c1:center r2c0:left r2c1:left_up r0c2:left_up"/>

<Spacer size="12"/>

Layout **mover** uses the buffer to perform cursor movements and selections.

<Keyboard c1="$SetTarget:buffer" c2="$Insert:Brick" c3="$Enter" c4="$Insert:Keyboard" play="r2c0:down_up_down r2c0:up r2c0:left r2c1:down r2c1:right r2c1:hold_left r2c1:right r2c1:hold_left"/>
