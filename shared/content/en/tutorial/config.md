# Config and customization

Many things are customizable:

- keyboard size, position, colors, layouts, actions
- swipe threshold, hold and repeat timing
- layout cell count and size distribution
- running [Commands](commands) based on host text field types

The companion app comes with a GUI for customizing, or you can hand write a
TOML config file and import it.

Below are details for all settings.

Many settings are set globally, while also allowing layout specific overrides.

The keyboard **body** is the interactive keyboard and the **container** is the
surrounding area.

<KeyboardContainerVsBody/>

<Spacer size="12"/>

## Input detect

```toml
[config.on_host_field_detect]
text = { kind = "text", commands = ["$SwitchLayout:az"] }
integer = { kind = "integer", commands = ["$SwitchLayout:numbers"] }
```

Rule checks against a host text field where the best match runs its Commands.
The more specific a rule the better the match, with tiebreakers as the order
the rule is defined in.

The rule key/name isn't important as long as it's unique.

<Spacer size="12"/>

## Global layout settings

Each of these can be set globally and/or overridden by a specific layout.

- global: `global.layouts_config.setting = value`
- layout override: `layouts.NAME.config.setting = value`

<Spacer size="12"/>

### Display mode

`global.layouts_config.display_mode = "docked"`

Mode `docked` is the standard mode. Pins the keyboard to the bottom of the
screen and resizes app content to display above. Touches to the side or below
the keyboard body do not fall through to the underlying app.

Mode `floating` draws the keyboard over app content and keeps apps full-screen.
Touches that aren't on the keyboard body fall through to the underlying app.

Note: some devices may not allow floating keyboards.

<Spacer size="12"/>

### Gesture threshold

`global.layouts_config.gesture_threshold = 25`

Minimum swipe distance as dp units before a swipe is detected.

<Spacer size="12"/>

### Hold

`global.layouts_config.hold.delay = 400`

Minimum hold duration in milliseconds before a hold is detected.

<Spacer size="12"/>

### Repeat

```toml
[global.layouts_config.repeat]
delay = 400
rate = 40
```

<Spacer size="12"/>

#### `repeat.delay`

`global.layouts_config.repeat.delay = 400`

Minimum hold duration in milliseconds before repeat begins.

<Spacer size="12"/>

#### `repeat.rate`

`global.layouts_config.repeat.rate = 40`

Delay in milliseconds between repeated actions.

<Spacer size="12"/>

### Vibrate

```toml
[global.layouts_config.vibrate]
action_start = "VirtualTap"
action_cancel = ""
action_choose = "VirtualTap"
```

Value must be the name of a Compose [HapticFeedbackType](https://composables.com/jetpack-compose/androidx.compose.ui/ui/classes/HapticFeedbackType/api), for example `KeyboardTap`.

<Spacer size="12"/>

#### `vibrate.action.start`

`global.layouts_config.vibrate.action_start = "KeyboardTap"`

When a gesture begins.

<Spacer size="12"/>

#### `vibrate.action.cancel`

`global.layouts_config.vibrate.action_cancel = "Reject"`

When a gesture ends with no detected action.

<Spacer size="12"/>

#### `vibrate.action.choose`

`global.layouts_config.vibrate.action_choose = "Confirm"`

When a gesture ends with a detected action.

<Spacer size="12"/>

### Geometry

```toml
[global.layouts_config.geometry]
left = 0.0
lift = 0.0
width = 1.0
height = 0.5
```

Each value is a percentage of the screen width or height.

These values position the keyboard **body**. The **container** is always full
screen width, and is as tall as the body's top edge.

<Spacer size="12"/>

#### `geometry.left`

`global.layouts_config.geometry.left = 0.0`

Keyboard body offset from the left of the screen edge.

<Spacer size="12"/>

#### `geometry.lift`

`global.layouts_config.geometry.lift = 0.0`

Keyboard body offset from the bottom of the screen edge.

<Spacer size="12"/>

#### `geometry.width`

`global.layouts_config.geometry.width = 1.0`

Keyboard body width.

<Spacer size="12"/>

#### `geometry.height`

`global.layouts_config.geometry.height = 0.5`

Keyboard body height.

<Spacer size="12"/>

### Theme

```toml
[global.layouts_config.theme]
container_bg = "#000000ff"
keyboard_border = "#243246ff"
key_bg = "#0e141cff"
key_fg = "#8fa8c2ff"
key_pressed_bg = "#15233aff"
key_pressed_fg = "#bbd6f5ff"
overlay_bg = "#1e3a63ff"
overlay_fg = "#d2e8ffff"
notifier_bg = "#2c5ba0ff"
notifier_fg = "#eaf4ffff"
buffer_cursor = "#f8bbd0ff"
buffer_goalpost = "#f8bbd080"
buffer_goalpost_ends = "#ce93d8ff"
buffer_highlight = "#673ab755"
buffer_unfocused_scrim = "#0e141c66"
```

Colors for each UI element as `#RRGGBBAA` values.

<Spacer size="12"/>

#### `theme.container_bg`

`global.layouts_config.theme.container_bg = "#000000ff"`

Background color of the container.

<Spacer size="12"/>

#### `theme.keyboard_border`

`global.layouts_config.theme.keyboard_border = "#243246ff"`

Border color of the keyboard body.

<Spacer size="12"/>

#### `theme.key_bg`

`global.layouts_config.theme.key_bg = "#0e141cff"`

Background color of each keyboard cell.

<Spacer size="12"/>

#### `theme.key_fg`

`global.layouts_config.theme.key_fg = "#8fa8c2ff"`

Foreground color of each keyboard cell.

<Spacer size="12"/>

#### `theme.key_pressed_bg`

`global.layouts_config.theme.key_pressed_bg = "#15233aff"`

Background color of the currently pressed key.

<Spacer size="12"/>

#### `theme.key_pressed_fg`

`global.layouts_config.theme.key_pressed_fg = "#bbd6f5ff"`

Foreground color of the currently pressed key.

<Spacer size="12"/>

#### `theme.overlay_bg`

`global.layouts_config.theme.overlay_bg = "#1e3a63ff"`

Background color of the in-keyboard overlay.

<Spacer size="12"/>

#### `theme.overlay_fg`

`global.layouts_config.theme.overlay_fg = "#d2e8ffff"`

Foreground color of the in-keyboard overlay.

<Spacer size="12"/>

#### `theme.notifier_bg`

`global.layouts_config.theme.notifier_bg = "#2c5ba0ff"`

Background color of the in-keyboard notification.

<Spacer size="12"/>

#### `theme.notifier_fg`

`global.layouts_config.theme.notifier_fg = "#eaf4ffff"`

Foreground color of the in-keyboard notification.

<Spacer size="12"/>

#### `theme.buffer_cursor`

`global.layouts_config.theme.buffer_cursor = "#f8bbd0ff"`

Color of the cursor, and the anchor end of a selection, in the buffer view.

<Spacer size="12"/>

#### `theme.buffer_goalpost`

`global.layouts_config.theme.buffer_goalpost = "#f8bbd080"`

Color of the active end of a selection in the buffer view.

<Spacer size="12"/>

#### `theme.buffer_goalpost_ends`

`global.layouts_config.theme.buffer_goalpost_ends = "#ce93d8ff"`

Color of the pins on the ends of the active end's cursor in the buffer view.

<Spacer size="12"/>

#### `theme.buffer_highlight`

`global.layouts_config.theme.buffer_highlight = "#673ab755"`

Color of the selection range in the buffer view.

<Spacer size="12"/>

#### `theme.buffer_unfocused_scrim`

`global.layouts_config.theme.buffer_unfocused_scrim = "#0e141c66"`

Scrim color displayed over the buffer UI while the buffer is not the active target.

<Spacer size="12"/>

### Overlay

```toml
[global.layouts_config.overlay]
position = [0.6, 0.6, 0.95, 0.95]
```

Settings for the in-keyboard overlay.

<Spacer size="12"/>

#### `overlay.position`

`global.layouts_config.overlay.position = [0.6, 0.6, 0.95, 0.95]`

Coordinates of the in-keyboard overlay box, as `[x1, y1, x2, y2]`. `(x1,y1)` is
the top left and `(x2,y2)` is the bottom right.

<Spacer size="12"/>

### Notifier

```toml
[global.layouts_config.notifier]
position = [0.0, 0.75, 1.0, 1.0]
timeout = 2000
```

Settings for the in-keyboard notification.

<Spacer size="12"/>

#### `notifier.position`

`global.layouts_config.notifier.position = [0.0, 0.75, 1.0, 1.0]`

Coordinates of the in-keyboard notification box, as `[x1, y1, x2, y2]`.
`(x1,y1)` is the top left and `(x2,y2)` is the bottom right.

<Spacer size="12"/>

#### `notifier.timeout`

`global.layouts_config.notifier.timeout = 2000`

Notification duration in milliseconds before dismissal.

<Spacer size="12"/>

## Layout settings

The layout name is determined by the key path: `layouts.az` is named `az`.

<Spacer size="12"/>

### `layouts.NAME.config`

Overrides [Global layout settings](#global-layout-settings) for this layout.

<Spacer size="12"/>

### `layouts.NAME.grid_weights`

```toml
[layouts.NAME.config.grid_weights]
rows = [0.42, 0.42, 0.16]
cols = [0.42, 0.42, 0.16]
```

Optional. If given, defines the number of rows and columns in the grid, as well
as the size distribution between cells.

- `rows = [0.3, 0.7]` means the first row is 30% tall, the second row is 70%
- `cols = [0.2, 0.2, 0.2, 0.2, 0.2]` means 5 columns of equal width.

If not given, the keyboard row+column count is determined by [layout
cells](#layoutsnamecells).

<Spacer size="12"/>

### `layouts.NAME.cells`

```toml
[layouts.NAME.cells.r0c0]
label = "LABEL"
center = "COMMAND"
```

Defines the labels and actions for the given cell. The cell location is
determined by the key path: `r0c0` is the first row and first column which is
the top left. `r2c1` is row 2 cell 1 which is the third row and second column
(0-based index).

<Spacer size="12"/>

#### `layouts.NAME.cells.rRcC.label`

`layouts.az.cells.r0c0.label = "h"`

The label that appears on the key cell.

<Spacer size="12"/>

#### `layouts.NAME.cells.rRcC.name`

`layouts.az.cells.r2c0.name = "space"`

Optional name for the cell.

<Spacer size="12"/>

#### `layouts.NAME.cells.rRcC.GESTURE`

Keys are any of these recognized gesture paths, underscore-separated (`_`) if
multiple are provided:

- `center`
- `hold`
- `left`
- `right`
- `up`
- `down`

Examples:

- `center`: a tap.
- `up_down`: swiping up then down.
- `hold_right`: holding then swiping right

A long hold on a cell is only detected if the cell defines `hold`, meaning the
`center` action is performed even after a long hold. In this case `center`
means a non-swipe interaction.

Values can be:

- A raw text string to insert. Also used as the label in the in-keyboard overlay.
- A string representing a [Command](commands).
- A table containing `command` with optional `label` (label to show in the in-keyboard overlay) and `repeat` fields (see [Repeat](#repeat)).

<Spacer size="12"/>

#### `layouts.NAME.buffer`

```toml
[layouts.NAME.buffer]
view = [[0, 0], [0, 1]]
```

A special flag that allows the layout to display the [draft
buffer](intro#in-keyboard-draft-buffer) UI over the given keys.

<Spacer size="12"/>

#### `layouts.NAME.buffer.view`

`layouts.az_buffer.buffer.view = [[0, 0], [0, 1]]`

A list of coordinates `[[cellStartRow, cellStartCol], [cellEndRow,
cellEndCol]]` which define the top-left cell (start) and bottom-right cell
(end) that the UI displays over.
