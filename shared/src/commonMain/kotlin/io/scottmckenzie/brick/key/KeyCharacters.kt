package io.scottmckenzie.brick.key

// Every character key except the letters, and what Shift turns it into on a
// US layout.
private val SHIFTED_NON_LETTERS: Map<Char, Char> = mapOf(
    '1' to '!', '2' to '@', '3' to '#', '4' to '$', '5' to '%',
    '6' to '^', '7' to '&', '8' to '*', '9' to '(', '0' to ')',
    '`' to '~', '-' to '_', '=' to '+', '[' to '{', ']' to '}',
    '\\' to '|', ';' to ':', '\'' to '"', ',' to '<', '.' to '>', '/' to '?',
    ' ' to ' ',
)

fun isCharacterKey(char: Char): Boolean = char in 'a'..'z' || char in SHIFTED_NON_LETTERS

val KeyType.Character.shiftedChar: Char
    get() = if (char in 'a'..'z') char.uppercaseChar() else SHIFTED_NON_LETTERS.getValue(char)

// The character a key stands for, or null when it stands for none.
val KeyType.textChar: Char?
    get() = when (this) {
        is KeyType.Character -> char
        is KeyType.Named -> when (key) {
            NamedKeyType.Tab -> '\t'
            NamedKeyType.Enter -> '\n'
            NamedKeyType.Space -> ' '
            else -> null
        }
        is KeyType.Modifier -> null
    }
