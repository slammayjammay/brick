package io.scottmckenzie.brick.key

enum class ModifierKeyType(val family: ModifierFamilyType) {
    ControlLeft(ModifierFamilyType.Control), ControlRight(ModifierFamilyType.Control),
    AltLeft(ModifierFamilyType.Alt), AltRight(ModifierFamilyType.Alt),
    MetaLeft(ModifierFamilyType.Meta), MetaRight(ModifierFamilyType.Meta),
    ShiftLeft(ModifierFamilyType.Shift), ShiftRight(ModifierFamilyType.Shift),
}
