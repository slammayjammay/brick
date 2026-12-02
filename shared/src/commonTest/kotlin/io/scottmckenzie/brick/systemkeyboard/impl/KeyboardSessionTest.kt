package io.scottmckenzie.brick.systemkeyboard.impl

import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.brickcore.BrickKeyboard
import io.scottmckenzie.brick.brickcore.SystemActionsFake
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.savedconfig.ConfigLoadResultType
import io.scottmckenzie.brick.savedconfig.ConfigSourceType
import io.scottmckenzie.brick.textfield.FakeTextEditor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

private val CONFIG = parseAndResolveOrThrow(
    """
    [layouts.az.config.geometry]
    height = 0.5

    [layouts.az.config_when.orientation_landscape.geometry]
    height = 0.6

    [layouts.az.cells.r0c0]
    center = "a"
    """,
)

private val LOADED = ConfigLoadResultType.Loaded(CONFIG, ConfigSourceType.Default, notices = emptyList())

class KeyboardSessionTest {
    // The result of the next load.
    private var next: ConfigLoadResultType = LOADED

    private fun session() = KeyboardSession(
        loadConfig = { next },
        createKeyboard = { config ->
            BrickKeyboard(
                config,
                CoroutineScope(Dispatchers.Unconfined),
                textEditor = FakeTextEditor(),
                systemActions = SystemActionsFake(),
            )
        },
    )

    @Test fun `a failed first load shows why`() {
        next = ConfigLoadResultType.Failed(DisplayText.Plain("broken"))
        val state = assertIs<SessionStateType.Failed>(session().state)
        assertEquals(DisplayText.Resource("keyboard_notice_load_failed", listOf(DisplayText.Plain("broken"))), state.message)
    }

    @Test fun `a good load after a failed one makes a keyboard`() {
        next = ConfigLoadResultType.Failed(DisplayText.Plain("broken"))
        val session = session()
        next = LOADED
        session.start(OrientationType.PORTRAIT)
        assertIs<SessionStateType.Ready>(session.state)
    }

    @Test fun `a failed load keeps the running keyboard and shows a notice`() {
        val session = session()
        val keyboard = session.keyboard
        next = ConfigLoadResultType.Failed(DisplayText.Plain("broken"))
        session.start(OrientationType.PORTRAIT)
        assertSame(keyboard, session.keyboard)
        assertEquals(
            DisplayText.Resource("keyboard_notice_load_failed", listOf(DisplayText.Plain("broken"))),
            keyboard?.state?.value?.notification?.message,
        )
    }

    @Test fun `the first load shows its fallback message`() {
        next = ConfigLoadResultType.Loaded(CONFIG, ConfigSourceType.Default, notices = listOf(DisplayText.Plain("fell back")))
        assertEquals(DisplayText.Plain("fell back"), session().keyboard?.state?.value?.notification?.message)
    }

    @Test fun `start and rotation follow the device orientation`() {
        val session = session()
        session.start(OrientationType.LANDSCAPE)
        assertEquals(0.6f, session.keyboard?.state?.value?.activeLayout?.geometry?.height)

        session.setOrientation(OrientationType.PORTRAIT)
        assertEquals(0.5f, session.keyboard?.state?.value?.activeLayout?.geometry?.height)
    }

    @Test fun `no orientation uses the base config`() {
        val session = session()
        session.start(OrientationType.LANDSCAPE)
        session.setOrientation(null)
        assertEquals(0.5f, session.keyboard?.state?.value?.activeLayout?.geometry?.height)
    }
}
