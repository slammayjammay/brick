@@ button_apply
Apply

@@ button_back
Back

@@ button_cancel
Cancel

@@ button_close
Close

@@ button_delete
Delete

@@ button_edit
Edit

@@ button_remove
Remove

@@ button_save
Save


@@ colorpicker_hex
Hex


@@ command_find_char_flag # unknown findChar flag: "x"
unknown findChar flag: "%1$s"

@@ command_find_char_target # findChar target must be exactly one character: "ab"
findChar target must be exactly one character: "%1$s"

@@ command_move_x_invalid # CursorMove has an invalid x value: abc
%1$s has an invalid x value: %2$s

@@ command_move_y_invalid # CursorMove has an invalid y value: 1:abc
%1$s has an invalid y value: %2$s

@@ command_set_target_invalid # SetTarget has an invalid target: hots
SetTarget has an invalid target: %1$s

@@ command_switch_layout_n_invalid # SwitchLayout has an invalid revert after count: az:x
SwitchLayout has an invalid revert after count: %1$s

@@ command_unknown_key # Unknown key name: Escap
Unknown key name: %1$s

@@ command_unknown_modifier # Unknown modifier: Super
Unknown modifier: %1$s


@@ config_binding_repeat_hold
this gesture repeats when held, so the cell may not also have a hold version of it

@@ config_buffer_out_of_bounds # buffer view is outside the grid: grid is 3x3 (rows x columns), view is [[0,0],[3,2]]
buffer view is outside the grid: grid is %1$sx%2$s (rows x columns), view is %3$s

@@ config_buffer_unordered # buffer view is not ordered: start must be the top-left cell and end the bottom-right, view is [[2,2],[0,0]]
buffer view is not ordered: start must be the top-left cell and end the bottom-right, view is %1$s

@@ config_geometry_height # geometry height must be between 0.01 and 0.9
geometry height must be between %1$s and %2$s

@@ config_geometry_height_lift # geometry height + lift must not exceed 0.9
geometry height + lift must not exceed %1$s

@@ config_geometry_left
geometry left must be between 0.0 and 1.0

@@ config_geometry_left_width
geometry left + width must not exceed 1.0

@@ config_geometry_lift # geometry lift must be between 0.0 and 0.9
geometry lift must be between 0.0 and %1$s

@@ config_geometry_width # geometry width must be between 0.01 and 1.0
geometry width must be between %1$s and 1.0

@@ config_gesture_threshold
gesture threshold must be more than 0

@@ config_global_grid_weights
grid weights can only be set on a layout

@@ config_grid_column_weights_count # grid column weights must match the grid: grid has 3 columns, weights have 2
@one grid column weights must match the grid: grid has %1$s column, weights have %2$s
@other grid column weights must match the grid: grid has %1$s columns, weights have %2$s

@@ config_grid_column_weights_range
grid column weights must each be between 0.0 and 1.0

@@ config_grid_column_weights_sum
grid column weights must add up to 1.0

@@ config_grid_row_weights_count # grid row weights must match the grid: grid has 3 rows, weights have 2
@one grid row weights must match the grid: grid has %1$s row, weights have %2$s
@other grid row weights must match the grid: grid has %1$s rows, weights have %2$s

@@ config_grid_row_weights_range
grid row weights must each be between 0.0 and 1.0

@@ config_grid_row_weights_sum
grid row weights must add up to 1.0

@@ config_hold_delay_negative
hold delay must not be negative

@@ config_layout_name_blank
layout name must not be blank

@@ config_layout_name_chars # layout name may only use letters, digits, '-' and '_': my layout
layout name may only use letters, digits, '-' and '_': %1$s

@@ config_layout_names_repeated # layout names used more than once: az, num
layout names used more than once: %1$s

@@ config_layout_no_cells
layout has no cells

@@ config_layout_rows_uneven
layout rows must all have the same number of cells

@@ config_no_layouts
config has no layouts

@@ config_notifier_timeout_negative
notifier timeout must not be negative

@@ config_position_edges # every value in overlay.position must be between 0.0 and 1.0
every value in %1$s.position must be between 0.0 and 1.0

@@ config_position_left_right # in overlay.position, the left edge must be less than the right edge
in %1$s.position, the left edge must be less than the right edge

@@ config_position_top_bottom # in overlay.position, the top edge must be less than the bottom edge
in %1$s.position, the top edge must be less than the bottom edge

@@ config_repeat_delay_negative
repeat delay must not be negative

@@ config_repeat_rate
repeat rate must be more than 0

@@ config_rule_name_blank
host field rule name must not be blank

@@ config_rule_names_repeated # host field rule names used more than once: password, any_field
host field rule names used more than once: %1$s


@@ dropdown_none
(none)


@@ editor_action_delay_ms # Delay in ms (default 400)
Delay in ms (default %1$s)

@@ editor_action_label
Label

@@ editor_action_rate_ms # Rate in ms (default 40)
Rate in ms (default %1$s)

@@ editor_action_repeat
Repeat

@@ editor_add_layout
Add new layout

@@ editor_add_layout_blank
Blank

@@ editor_add_layout_copy_from
Copy from

@@ editor_add_layout_create
Create

@@ editor_add_layout_title
Add new layout

@@ editor_buffer_end # End r1c2
End %1$s

@@ editor_buffer_help
The buffer view is an in-keyboard editor that allows you to draft text before applying it to the host field.

@@ editor_buffer_remove
Unset

@@ editor_buffer_start # Start r1c2
Start %1$s

@@ editor_buffer_title
Edit buffer view

@@ editor_cell_add_action
Add new action

@@ editor_cell_copy
Copy from another cell

@@ editor_cell_copy_cell
Cell

@@ editor_cell_copy_confirm
Copy

@@ editor_cell_copy_label # Label: h
Label: %1$s

@@ editor_cell_copy_layout
Layout

@@ editor_cell_copy_name # Name: Shift
Name: %1$s

@@ editor_cell_copy_option # (r0c1) h
(%1$s) %2$s

@@ editor_cell_delete_action_text # This will delete the action for gesture "down_up".
This will delete the action for gesture "%1$s".

@@ editor_cell_delete_action_title
Delete action?

@@ editor_cell_label
Label

@@ editor_cell_name
Name (optional)

@@ editor_cell_title # Cell r0c1
Cell %1$s

@@ editor_command_add_title
Add command

@@ editor_command_field_character
Character

@@ editor_command_field_character_placeholder
Character to find

@@ editor_command_field_flags
Flags

@@ editor_command_field_key
Key

@@ editor_command_field_key_placeholder
Key (letter, digit, symbol, or name)

@@ editor_command_field_layout_name
Layout name

@@ editor_command_field_message
Message

@@ editor_command_field_message_placeholder
Notification message

@@ editor_command_field_modifier
Modifier

@@ editor_command_field_modifiers
Modifiers

@@ editor_command_field_modifiers_toggle
Override active modifiers

@@ editor_command_field_optional # Revert after (optional)
%1$s (optional)

@@ editor_command_field_required # Layout name*
%1$s*

@@ editor_command_field_revert_after
Revert after

@@ editor_command_field_revert_after_placeholder
Switch to previous layout after this count

@@ editor_command_field_target
Target

@@ editor_command_field_text
Text

@@ editor_command_field_text_placeholder
Text to insert

@@ editor_command_field_x
X

@@ editor_command_field_y
Y

@@ editor_command_group_basic_editing
Basic editing

@@ editor_command_group_buffer
Buffer

@@ editor_command_group_find_char
FindChar

@@ editor_command_group_keys_with_modifiers
Keys with modifiers

@@ editor_command_group_misc
Misc

@@ editor_command_help # What does SwitchLayout do?
What does %1$s do?

@@ editor_command_list_add
Add

@@ editor_command_list_remove
Remove command

@@ editor_command_list_title
Command(s)

@@ editor_command_pick
Command

@@ editor_currently_editing
Currently editing

@@ editor_edit_buffer
Edit buffer view

@@ editor_edit_grid
Edit grid

@@ editor_edit_other_config
Edit other config

@@ editor_edit_overrides
Edit overrides

@@ editor_edit_raw_toml
Edit raw TOML

@@ editor_edit_theme
Edit theme

@@ editor_edits_applied
Edits applied.

@@ editor_exit
Exit editor

@@ editor_exit_confirm_exit
Exit

@@ editor_exit_confirm_text
You have unsaved changes. They will be lost if you exit now.

@@ editor_exit_confirm_title
Exit without saving?

@@ editor_field_gesture_threshold
Gesture threshold

@@ editor_field_hold_delay
Hold delay

@@ editor_field_notifier_bottom
Notifier bottom

@@ editor_field_notifier_left
Notifier left

@@ editor_field_notifier_right
Notifier right

@@ editor_field_notifier_timeout
Notifier timeout

@@ editor_field_notifier_top
Notifier top

@@ editor_field_overlay_bottom
Overlay bottom

@@ editor_field_overlay_left
Overlay left

@@ editor_field_overlay_right
Overlay right

@@ editor_field_overlay_top
Overlay top

@@ editor_field_repeat_delay
Repeat delay

@@ editor_field_repeat_rate
Repeat rate

@@ editor_find_char_target_invalid # Character must be exactly one character: ab
Character must be exactly one character: %1$s

@@ editor_gesture_continue
Continue

@@ editor_gesture_hold
Hold

@@ editor_gesture_perform
Perform gesture

@@ editor_global_config
Global config

@@ editor_grid_add_column
Add column

@@ editor_grid_add_row
Add row

@@ editor_grid_columns # Columns: 3
Columns: %1$s

@@ editor_grid_remove_column
Remove column

@@ editor_grid_remove_row
Remove row

@@ editor_grid_rows # Rows: 3
Rows: %1$s

@@ editor_grid_title
Edit grid

@@ editor_grid_weights_override_removed
Removed grid_weights from this layout's overrides, as they no longer fit the grid.

@@ editor_host_field_detect
Host field detect

@@ editor_invalid_input
Invalid input

@@ editor_layout_delete_text # This will delete layout "az" and its config.
This will delete layout "%1$s" and its config.

@@ editor_layout_delete_title
Delete layout?

@@ editor_layout_name
Layout name

@@ editor_layout_rename
Rename

@@ editor_layout_rename_title
Rename layout

@@ editor_layout_section
Layouts

@@ editor_layout_title # Keyboard layout "az"
Keyboard layout "%1$s"

@@ editor_none
(none)

@@ editor_notifier_incomplete
Fill all four notifier edges, or none

@@ editor_number_invalid # Notifier left must be a number: abc
%1$s must be a number: %2$s

@@ editor_open_failed_help # Exit the editor, then choose "Select saved" then "Default" to restore a working config.
Exit the editor, then choose "%1$s" then "%2$s" to restore a working config.

@@ editor_open_failed_title
Could not open config

@@ editor_other_action_cancel
Action Cancel

@@ editor_other_action_choose
Action Choose

@@ editor_other_action_start
Action Start

@@ editor_other_bottom
Bottom

@@ editor_other_delay_ms
Delay (ms)

@@ editor_other_display_mode
Display Mode

@@ editor_other_gesture_threshold
Gesture Threshold

@@ editor_other_global_title
Global other

@@ editor_other_hold
Hold

@@ editor_other_layout_title # "az" config
"%1$s" config

@@ editor_other_left
Left

@@ editor_other_mode
Mode

@@ editor_other_notifier
Notifier

@@ editor_other_off
OFF

@@ editor_other_overlay
Overlay

@@ editor_other_rate_ms
Rate (ms)

@@ editor_other_repeat
Repeat

@@ editor_other_right
Right

@@ editor_other_threshold_dp
Threshold (dp)

@@ editor_other_timeout_ms
Timeout (ms)

@@ editor_other_top
Top

@@ editor_other_vibrate
Vibrate

@@ editor_overlay_incomplete
Fill all four overlay edges, or none

@@ editor_overrides_dialog_title
Overrides

@@ editor_overrides_global_title
Global overrides

@@ editor_overrides_help
Extend this layout's config under specific circumstances. These settings will take priority when applicable.

@@ editor_overrides_layout_title # "az" overrides
"%1$s" overrides

@@ editor_overrides_none
Nothing is overridden.

@@ editor_overrides_pick
Override

@@ editor_overrides_see
See overrides

@@ editor_preview_clear
Clear preview

@@ editor_preview_start_failed # Failed to start preview: could not write preview.toml
Failed to start preview: %1$s

@@ editor_preview_start_failed_no_config
Failed to start preview: no config is open

@@ editor_preview_stop_failed # Failed to stop preview: could not remove savedconfig.preview
Failed to stop preview: %1$s

@@ editor_preview_text
Your keyboard will use this preview across all apps until you clear it or exit the editor.

@@ editor_preview_title
Preview enabled

@@ editor_raw_toml_copy
Copy

@@ editor_raw_toml_placeholder
Enter/paste raw TOML string

@@ editor_raw_toml_title
Raw TOML

@@ editor_resize_geometry
Resize geometry

@@ editor_rule_any
(any)

@@ editor_rule_capitalization
Capitalization

@@ editor_rule_capitalization_help
Capitalization hints (only partially enforced by Brick)

@@ editor_rule_commands_help
Commands to run when this rule is matched.

@@ editor_rule_enter
Enter

@@ editor_rule_enter_help
The enter key action (inserts newline, submits, etc.).

@@ editor_rule_kind
Kind

@@ editor_rule_kind_help
The type of field (text, numbers, etc.).

@@ editor_rule_lines
Lines

@@ editor_rule_lines_help
Single-line or multi-line.

@@ editor_rule_name
Rule name

@@ editor_rule_name_help
Name must be unique.

@@ editor_rule_platform_extras
Platform extras

@@ editor_rule_platform_extras_help
Extra field hints provided by specific platforms.

@@ editor_rule_title
Host field rule

@@ editor_rule_visibility
Visibility

@@ editor_rule_visibility_help
Whether field is visible or password.

@@ editor_rules_add
Add rule

@@ editor_rules_delete_text # This will delete the rule "password".
This will delete the rule "%1$s".

@@ editor_rules_delete_title
Delete rule?

@@ editor_rules_help
Text fields provide hints about their purpose. For example some fields expect number input while some expect passwords. Use this info to run Commands after focusing a text field.

@@ editor_save_as_name
Config name

@@ editor_save_as_title
Save config as

@@ editor_save_failed # Failed to save config: could not write user-my_config.toml
Failed to save config: %1$s

@@ editor_save_failed_no_config
Failed to save config: no config is open

@@ editor_saved_as # Saved as "my_config".
Saved as "%1$s".

@@ editor_theme_buffer_cursor
Buffer cursor

@@ editor_theme_buffer_goalpost
Buffer goalpost

@@ editor_theme_buffer_goalpost_ends
Buffer goalpost ends

@@ editor_theme_buffer_highlight
Buffer highlight

@@ editor_theme_buffer_unfocused_scrim
Buffer unfocused scrim

@@ editor_theme_container_bg
Container background

@@ editor_theme_demo_notification
Notification

@@ editor_theme_global_title
Global theme

@@ editor_theme_key_bg
Key background

@@ editor_theme_key_fg
Key foreground

@@ editor_theme_key_pressed_bg
Key pressed background

@@ editor_theme_key_pressed_fg
Key pressed foreground

@@ editor_theme_keyboard_border
Keyboard border

@@ editor_theme_layout_title # Layout "az" theme
Layout "%1$s" theme

@@ editor_theme_no_buffer_global
No layout has buffer view

@@ editor_theme_no_buffer_layout
This layout has no buffer view

@@ editor_theme_notifier_bg
Notifier background

@@ editor_theme_notifier_fg
Notifier foreground

@@ editor_theme_overlay_bg
Overlay background

@@ editor_theme_overlay_fg
Overlay foreground

@@ editor_theme_selected # Selected: #ff0000ff
Selected: %1$s

@@ editor_theme_unset
Unset

@@ editor_theme_unset_value
(unset)

@@ editor_try_out
Try out

@@ editor_unknown_cell # unknown cell: r5c0
unknown cell: %1$s

@@ editor_unknown_layout # unknown layout: az
unknown layout: %1$s

@@ editor_unknown_rule # unknown rule position: 3
unknown rule position: %1$s

@@ editor_whole_number_invalid # Hold delay must be a whole number: 1.5
%1$s must be a whole number: %2$s


@@ home_edit_keyboard_config
Edit keyboard config

@@ home_localize
Localize

@@ home_title
Brick

@@ home_try_out
Try out

@@ home_tutorial
Tutorial


@@ keyboard_config_default
Default

@@ keyboard_config_delete_failed # Failed to delete "my_config": could not delete user-my_config.toml
Failed to delete "%1$s": %2$s

@@ keyboard_config_delete_named # Delete "my_config"
Delete "%1$s"

@@ keyboard_config_delete_text # This will delete the saved config "my_config".
This will delete the saved config "%1$s".

@@ keyboard_config_delete_title
Delete config?

@@ keyboard_config_deleted # Deleted "my_config".
Deleted "%1$s".

@@ keyboard_config_editor
Config Editor

@@ keyboard_config_editor_help
Preview how a TOML config renders as a keyboard.

@@ keyboard_config_export
Export to file

@@ keyboard_config_export_failed # Failed to export config file: Could not write file
Failed to export config file: %1$s

@@ keyboard_config_export_help
Save the config file to a location on your device.

@@ keyboard_config_exported
Config file exported.

@@ keyboard_config_import
Import from file

@@ keyboard_config_import_failed # Failed to load config: layouts.az.cells.r0c0: label must be a string, not an array
Failed to load config: %1$s

@@ keyboard_config_import_help
Import a config file from your device into this app. Once imported, you can select it to be loaded.

@@ keyboard_config_import_too_large # Failed to load config: File too large. Limit is 512 KB.
Failed to load config: File too large. Limit is %1$s KB.

@@ keyboard_config_imported # Imported "my_config".
Imported "%1$s".

@@ keyboard_config_list_failed # Failed to list saved configs: could not list files
Failed to list saved configs: %1$s

@@ keyboard_config_load_failed # Failed to load "my_config": layout has no cells
Failed to load "%1$s": %2$s

@@ keyboard_config_load_missing # Failed to load "my_config": config is missing
Failed to load "%1$s": config is missing

@@ keyboard_config_loaded # Loaded "my_config".
Loaded "%1$s".

@@ keyboard_config_read_active_failed # Failed to read the active config: could not read user-my_config.toml
Failed to read the active config: %1$s

@@ keyboard_config_reset
Reset to default config.

@@ keyboard_config_reset_failed # Failed to reset: could not save savedconfig.active
Failed to reset: %1$s

@@ keyboard_config_select_saved
Select saved

@@ keyboard_config_select_title
Select config

@@ keyboard_config_title
Keyboard config


@@ keyboard_notice_load_failed # Could not load the keyboard config: layout has no cells
Could not load the keyboard config: %1$s

@@ keyboard_notice_no_layout # No layout "num"
No layout "%1$s"

@@ keyboard_notice_read_failed
Could not read the editor's text.

@@ keyboard_notice_resizer_failed # Could not open the resizer: config "my_config" is larger than 512 KB
Could not open the resizer: %1$s

@@ keyboard_notice_resizer_layout_changed # Could not open the resizer: layout "az" changed
Could not open the resizer: layout "%1$s" changed

@@ keyboard_notice_size_save_failed # Keyboard size failed to save: could not save savedconfig.sizes_version
Keyboard size failed to save: %1$s


@@ localize_default
Default

@@ localize_default_select_failed # Failed to switch to the app language: could not remove savedtranslation.active
Failed to switch to the app language: %1$s

@@ localize_default_selected
Switched to the app language.

@@ localize_delete_failed # Failed to delete "de": could not delete translation-de.locale.md
Failed to delete "%1$s": %2$s

@@ localize_delete_named # Delete "de"
Delete "%1$s"

@@ localize_delete_text # This will delete the imported translation "de".
This will delete the imported translation "%1$s".

@@ localize_delete_title
Delete translation?

@@ localize_deleted # Deleted "de".
Deleted "%1$s".

@@ localize_export
Export translation

@@ localize_export_failed # Failed to export translation file: Could not write file
Failed to export translation file: %1$s

@@ localize_export_help
Export the English translatable file.

@@ localize_exported
Translation file exported.

@@ localize_file_missing
The app's translation file is missing.

@@ localize_import
Import translation

@@ localize_import_failed # Failed to import translation file: The file has no @@ language entry.
Failed to import translation file: %1$s

@@ localize_import_help
Import a translated file to use as this app's language.

@@ localize_imported
Translation file imported.

@@ localize_intro
Brick officially only supports English but allows users to replace English with user-translated text. Export the English text as a file, translate it to another language, then import it back into the app.

Lines beginning with "@@" mark text ids and may show a example sentence English uses. All lines beneath it, until the next "@@" line, is the text that will be used.

Some text have plurality rules and can start with @zero, @one, @two, @few, @many, or @other. Don't translate the "@" prefixed keywords.

Don't translate any line beginning with "@@" or code-like syntax.

@@ localize_list_failed # Failed to list imported translations: could not list files
Failed to list imported translations: %1$s

@@ localize_no_language
The file has no @@ language entry.

@@ localize_problem_duplicate_key # Line 12: "button_apply" appears more than once.
Line %1$s: "%2$s" appears more than once.

@@ localize_problem_duplicate_plural_form # Line 40: "config_grid_row_weights_count" has more than one @one form.
Line %1$s: "%2$s" has more than one @%3$s form.

@@ localize_problem_empty_key # Line 12: a @@ line has no key.
Line %1$s: a @@ line has no key.

@@ localize_problem_loop # tutorial/intro.md: <%RenderContent path="tutorial/intro.md"%> includes tutorial/intro.md inside itself.
%1$s: %2$s includes %3$s inside itself.

@@ localize_problem_missing_path # tutorial/intro.md: <%RenderContent%> has no path.
%1$s: %2$s has no path.

@@ localize_problem_plural_without_other # Line 40: "config_grid_row_weights_count" has plural forms but no @other form.
Line %1$s: "%2$s" has plural forms but no @other form.

@@ localize_problem_unknown_directive # tutorial/intro.md: unknown directive <%Nope%>
%1$s: unknown directive %2$s

@@ localize_problem_unknown_page # tutorial/intro.md: <%RenderContent path="nope.md"%> names a page that doesn't exist: nope.md
%1$s: %2$s names a page that doesn't exist: %3$s

@@ localize_problems_text
These parts of the file couldn't be used:

@@ localize_problems_title
Translation file imported

@@ localize_select_failed # Failed to select "de": translation "de" is missing
Failed to select "%1$s": %2$s

@@ localize_select_imported
Select saved

@@ localize_select_title
Select translation

@@ localize_selected # Switched to "de".
Switched to "%1$s".

@@ localize_title
Localize

@@ localize_too_large # The file is larger than 1024 KB.
The file is larger than %1$s KB.


@@ reorder_drag
Drag to reorder

@@ reorder_open
Reorder

@@ reorder_title
Reorder


@@ resizer_close
close

@@ resizer_save
save


@@ saved_config_active_invalid
active config setting is invalid

@@ saved_config_active_missing # active config "my_config" is missing
active config "%1$s" is missing

@@ saved_config_active_reset
The active config setting was invalid, so the default config was selected

@@ saved_config_default_invalid # default config is invalid: layout has no cells
default config is invalid: %1$s

@@ saved_config_default_missing
config.toml is not in the app bundle

@@ saved_config_load_fallback # Custom layout failed to load: layout has no cells
Custom layout failed to load: %1$s

@@ saved_config_name_missing # no saved config named "my_config"
no saved config named "%1$s"

@@ saved_config_preview_missing
preview config is missing

@@ saved_config_preview_too_large # preview config is larger than 512 KB
preview config is larger than %1$s KB

@@ saved_config_sizes_unreadable
Saved keyboard sizes failed to load

@@ saved_config_too_large # config "my_config" is larger than 512 KB
config "%1$s" is larger than %2$s KB

@@ saved_translation_missing # translation "de" is missing
translation "%1$s" is missing


@@ setup_enable
Enable in settings

@@ setup_open_settings
Open settings

@@ setup_steps
1. Enable Brick in system settings.
2. Switch to it.

@@ setup_steps_ios
1. Enable Brick in system settings.
2. Switch to it.
3. (Optional) turn on setting "Allow Full Access" for things like vibrations, copy, and paste.

@@ setup_switch
Select keyboard


@@ storage_app_group_unavailable
the App Group folder is not available

@@ storage_delete_failed # could not delete file user-my_config.toml
could not delete file %1$s

@@ storage_error # storage error: java.io.IOException: No space left on device
storage error: %1$s

@@ storage_list_failed
could not list files

@@ storage_not_a_file # not a file: user-my_config.toml
not a file: %1$s

@@ storage_not_plain_name # not a plain file name: ../config.toml
not a plain file name: %1$s

@@ storage_read_failed # could not read file user-my_config.toml
could not read file %1$s

@@ storage_remove_key_failed # could not remove setting savedconfig.active
could not remove setting %1$s

@@ storage_replace_failed # could not replace file user-my_config.toml
could not replace file %1$s

@@ storage_save_key_failed # could not save setting savedconfig.active
could not save setting %1$s

@@ storage_write_failed # could not write file user-my_config.toml
could not write file %1$s


@@ toml_binding_invalid # layouts.az.cells.r0c0.center must be a command, a list of commands, or a table
%1$s must be a command, a list of commands, or a table

@@ toml_buffer_cell # layouts.az.buffer.view[0] must be 2 integers: [row, col]
%1$s must be 2 integers: [row, col]

@@ toml_buffer_cells # layouts.az.buffer.view must be exactly 2 cells: [[startRow, startCol], [endRow, endCol]]
%1$s must be exactly 2 cells: [[startRow, startCol], [endRow, endCol]]

@@ toml_cell_name_invalid # layouts.az.cells.cell1 is not a cell name like r1c2, or its index is too large
%1$s is not a cell name like r1c2, or its index is too large

@@ toml_color_format # global.layouts_config.theme.key_bg must be a color in #RRGGBBAA format: red
%1$s must be a color in #RRGGBBAA format: %2$s

@@ toml_command_invalid # layouts.az.cells.r0c0.center has an invalid command: Unknown key name: Escap
%1$s has an invalid command: %2$s

@@ toml_gesture_key_invalid # layouts.az.cells.r0c0.sideways is not a gesture key
%1$s is not a gesture key

@@ toml_gesture_repeated # layouts.az.cells.r0c0.left is a gesture already bound in this cell
%1$s is a gesture already bound in this cell

@@ toml_item_unsupported # layouts.az.config.grid_weights.rows[0] is not supported
%1$s is not supported

@@ toml_listed_twice # config.on_host_field_detect.date.platform_extras[1] is listed twice: android_date
%1$s is listed twice: %2$s

@@ toml_missing_key # config.on_host_field_detect.password is missing the commands key
%1$s is missing the %2$s key

@@ toml_must_be_array # layouts.az.config.grid_weights.rows must be an array, not "0.5"
%1$s must be an array, not %2$s

@@ toml_must_be_bool # layouts.az.cells.r0c0.center.repeat must be true or false, not "yes"
%1$s must be true or false, not %2$s

@@ toml_must_be_finite # global.layouts_config.gesture_threshold must be a finite number, not inf
%1$s must be a finite number, not %2$s

@@ toml_must_be_number # global.layouts_config.gesture_threshold must be a number, not "big"
%1$s must be a number, not %2$s

@@ toml_must_be_string # layouts.az.cells.r0c0.label must be a string, not an array
%1$s must be a string, not %2$s

@@ toml_must_be_table # layouts.az.cells must be a table
%1$s must be a table

@@ toml_must_be_whole # global.layouts_config.hold.delay must be a whole number, not 1.5
%1$s must be a whole number, not %2$s

@@ toml_no_value # layouts.az.cells.r0c0.label has no value
%1$s has no value

@@ toml_node_unsupported # layouts.az uses a TOML feature Brick does not support
%1$s uses a TOML feature Brick does not support

@@ toml_path_for_orientation # layouts.az when orientation_landscape applies
%1$s when %2$s applies

@@ toml_position_size # global.layouts_config.overlay.position must have exactly 4 values
%1$s must have exactly 4 values

@@ toml_problem_at # layouts.az.config: grid row weights must add up to 1.0
%1$s: %2$s

@@ toml_shown_array # layouts.az.cells.r0c0.label must be a string, not an array
an array

@@ toml_shown_table # layouts.az.cells.r0c0.label must be a string, not a table
a table

@@ toml_syntax_error # TOML parse error: expected a value on line 12
TOML parse error: %1$s

@@ toml_syntax_error_at # TOML parse error at layouts.az.config.grid_weights.rows: expected a value
TOML parse error at %1$s: %2$s

@@ toml_too_large # global.layouts_config.hold.delay is too large: 99999999999
%1$s is too large: %2$s

@@ toml_top_level # the top level uses a TOML feature Brick does not support
the top level

@@ toml_unknown_key # global.layouts_config.colour is not a known key
%1$s is not a known key

@@ toml_unknown_value # global.layouts_config.display_mode has an unknown value: big
%1$s has an unknown value: %2$s

@@ toml_unknown_vibration # global.layouts_config.vibrate.action_start has an unknown vibration: buzz
%1$s has an unknown vibration: %2$s

@@ toml_value_unsupported # global.layouts_config.notifier.timeout is not supported: 1979-05-27
%1$s is not supported: %2$s


@@ tutorial_exit
Exit tutorial

@@ tutorial_load_failed # Could not load the tutorial config: layout has no cells
Could not load the tutorial config: %1$s

@@ tutorial_section
Section

@@ tutorial_section_commands
Commands

@@ tutorial_section_config
Config

@@ tutorial_section_explainer
Explainer

@@ tutorial_section_intro
Intro

@@ tutorial_section_try_out
Try out

@@ tutorial_section_walkthroughs
Walkthroughs

@@ tutorial_try_out_mode # Mode: Typing
Mode: %1$s

@@ tutorial_try_out_mode_info
Info

@@ tutorial_try_out_mode_typing
Typing

@@ tutorial_typing_done
Done


@@ user_files_open_destination_failed
Could not open destination

@@ user_files_not_plain_name # Not a plain file name: ../config.toml
Not a plain file name: %1$s

@@ user_files_read_error # Could not read file: permission denied
Could not read file: %1$s

@@ user_files_read_failed
Could not read file

@@ user_files_write_error # Could not write file: permission denied
Could not write file: %1$s

@@ user_files_write_failed
Could not write file
