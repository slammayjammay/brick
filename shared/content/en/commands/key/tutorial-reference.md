<Spacer size="12"/>

%HEADING_LEVEL% $Key:@%key%@:@%modifiers%@

<%RenderContent path="commands/key/short.md"%>

- @%key%@: the key name (label on a physical keyboard's key). Special cases: @%$colon%@, @%$tab%@, @%$newline%@, @%$space%@
- @%modifiers%@: optional list of modifiers (control, shift, alt, meta). If not provided, picks up on any active modifiers.

This specifically sends a key event, which may not be interpreted by devices well. [KeyOrInsert](#keyorinsertkeymodifiers) is more compatible when entering a letter with no modifiers.
