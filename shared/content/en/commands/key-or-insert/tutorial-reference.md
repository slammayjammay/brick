<Spacer size="12"/>

%HEADING_LEVEL% $KeyOrInsert:@%key%@:@%modifiers%@

<%RenderContent path="commands/key-or-insert/short.md"%>

- @%key%@: the key name (label on a physical keyboard's key). Special cases: @%$colon%@, @%$tab%@, @%$newline%@, @%$space%@
- @%modifiers%@: optional list of modifiers (control, shift, alt, meta). If not provided, picks up on any active modifiers.

Same as [Key](#keykeymodifiers) but more compatible with devices.
