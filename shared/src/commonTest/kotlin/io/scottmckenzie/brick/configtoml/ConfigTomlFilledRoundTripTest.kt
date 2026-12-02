package io.scottmckenzie.brick.configtoml

import io.scottmckenzie.brick.color.ColorType
import io.scottmckenzie.brick.command.BrickCommandSequenceType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.DisplayModeType
import io.scottmckenzie.brick.config.HostFieldRuleType
import io.scottmckenzie.brick.config.LayoutBufferType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.config.PartialConfigType
import io.scottmckenzie.brick.config.PartialGeometryType
import io.scottmckenzie.brick.config.PartialGridWeightsType
import io.scottmckenzie.brick.config.PartialHoldType
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialKeybindingType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.config.PartialLayoutNotifierType
import io.scottmckenzie.brick.config.PartialLayoutOverlayType
import io.scottmckenzie.brick.config.PartialLayoutThemeType
import io.scottmckenzie.brick.config.PartialLayoutType
import io.scottmckenzie.brick.config.PartialLayoutVibrateType
import io.scottmckenzie.brick.config.PartialRepeatType
import io.scottmckenzie.brick.config.PositionType
import io.scottmckenzie.brick.config.VibrationSettingType
import io.scottmckenzie.brick.config.VibrationType
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.fieldtraits.FieldCapitalizationType
import io.scottmckenzie.brick.fieldtraits.FieldEnterType
import io.scottmckenzie.brick.fieldtraits.FieldTraitsFilterType
import io.scottmckenzie.brick.fieldtraits.FieldKindType
import io.scottmckenzie.brick.fieldtraits.FieldLinesType
import io.scottmckenzie.brick.fieldtraits.FieldPlatformExtraType
import io.scottmckenzie.brick.fieldtraits.FieldVisibilityType
import kotlin.test.Test
import kotlin.test.assertEquals

// Every field set, so a key that only one direction knows about is caught.
class ConfigTomlFilledRoundTripTest {

    private fun color(n: Int) = ColorType(0x10203000u + n.toUInt())

    private val filledBlock = PartialLayoutConfigType(
        displayMode = DisplayModeType.Docked,
        gestureThreshold = 30,
        hold = PartialHoldType(delay = 300),
        repeat = PartialRepeatType(delayMs = 400, rateMs = 40),
        gridWeights = PartialGridWeightsType(listOf(0.25f, 0.75f), listOf(0.5f, 0.5f)),
        geometry = PartialGeometryType(left = 0.1f, width = 0.8f, height = 0.4f, lift = 0.05f),
        notifier = PartialLayoutNotifierType(PositionType(0.1f, 0.2f, 0.9f, 0.3f), timeout = 1500),
        overlay = PartialLayoutOverlayType(PositionType(0.2f, 0.3f, 0.8f, 0.7f)),
        theme = PartialLayoutThemeType(
            containerBg = color(1),
            keyboardBorder = color(2),
            keyBg = color(3),
            keyFg = color(4),
            keyPressedBg = color(5),
            keyPressedFg = color(6),
            overlayBg = color(7),
            overlayFg = color(8),
            notifierBg = color(9),
            notifierFg = color(10),
            bufferCursor = color(11),
            bufferGoalpost = color(12),
            bufferGoalpostEnds = color(13),
            bufferHighlight = color(14),
            bufferUnfocusedScrim = color(15),
        ),
        vibrate = PartialLayoutVibrateType(
            actionStart = VibrationSettingType.On(VibrationType.Confirm),
            actionCancel = VibrationSettingType.Off,
            actionChoose = VibrationSettingType.On(VibrationType.GestureEnd),
        ),
    )

    private val filledConfig = PartialConfigType(
        globalLayoutsConfig = filledBlock,
        globalLayoutsConfigWhen = OrientationType.entries.associateWith { filledBlock },
        hostFieldRules = listOf(
            HostFieldRuleType(
                name = "rule",
                filter = FieldTraitsFilterType(
                    kind = FieldKindType.entries.last(),
                    enter = FieldEnterType.entries.last(),
                    capitalization = FieldCapitalizationType.entries.last(),
                    lines = FieldLinesType.entries.last(),
                    visibility = FieldVisibilityType.entries.last(),
                    platformExtras = FieldPlatformExtraType.entries.toSet(),
                ),
                command = BrickCommandSequenceType(listOf(ImeCommandType.Backspace, ImeCommandType.Enter)),
            ),
        ),
        layouts = listOf(
            PartialLayoutType(
                name = "az",
                config = filledBlock,
                configWhen = OrientationType.entries.associateWith { filledBlock },
                buffer = LayoutBufferType(CellPositionType(0, 1), CellPositionType(1, 1)),
                cells = listOf(
                    listOf(
                        PartialKeyCellType(
                            mapOf(
                                emptyList<DirectionType>() to PartialKeybindingType("a", ImeCommandType.Insert("a")),
                                listOf(DirectionType.Up) to PartialKeybindingType(
                                    "up",
                                    ImeCommandType.Backspace,
                                    PartialRepeatType(delayMs = 200, rateMs = 20),
                                ),
                                listOf(DirectionType.Down, DirectionType.Hold) to PartialKeybindingType(
                                    "",
                                    BrickCommandSequenceType(listOf(ImeCommandType.Copy, ImeCommandType.Paste)),
                                    PartialRepeatType(),
                                ),
                            ),
                            label = "cell",
                            name = "first",
                        ),
                        PartialKeyCellType(),
                    ),
                    listOf(PartialKeyCellType(), PartialKeyCellType()),
                ),
            ),
        ),
    )

    @Test fun `a config with every field set survives a round trip`() {
        val emitted = ConfigToml.emit(filledConfig)
        assertEquals(filledConfig, parseOrThrow(emitted), emitted)
    }
}
