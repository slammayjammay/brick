package io.scottmckenzie.brick.key

sealed interface KeyType {
    data class Character(val char: Char) : KeyType {
        init {
            require(isCharacterKey(char)) { "Not a character key: '$char'" }
        }
    }

    data class Named(val key: NamedKeyType) : KeyType

    data class Modifier(val modifier: ModifierKeyType) : KeyType
}
