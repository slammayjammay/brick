package io.scottmckenzie.brick.systemkeyboard.impl

import io.scottmckenzie.brick.config.GeometryType
import io.scottmckenzie.brick.config.GridWeightsType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.brickcore.BrickKeyboard
import io.scottmckenzie.brick.brickcore.SystemActionsFake
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.savedconfig.ConfigLoader
import io.scottmckenzie.brick.savedconfig.ConfigSourceType
import io.scottmckenzie.brick.savedconfig.DefaultConfigTextResultType
import io.scottmckenzie.brick.savedconfig.SavedConfigs
import io.scottmckenzie.brick.storage.FileStorageFake
import io.scottmckenzie.brick.storage.KeyValueStorageFake
import io.scottmckenzie.brick.textfield.FakeTextEditor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// az is 0.5 tall, or 0.6 in landscape. Both layouts are a 1x2 grid.
private fun configToml(withNumbers: Boolean = true) = """
    [layouts.az.config.geometry]
    height = 0.5

    [layouts.az.config_when.orientation_landscape.geometry]
    height = 0.6

    [layouts.az.cells.r0c0]
    center = "a"
    [layouts.az.cells.r0c1]
    center = "b"
""" + if (withNumbers) {
    """
    [layouts.numbers.cells.r0c0]
    center = "1"
    [layouts.numbers.cells.r0c1]
    center = "2"
"""
} else {
    ""
}

private val GEOMETRY = GeometryType(left = 0.1f, width = 0.8f, height = 0.3f, lift = 0.1f)
private val WEIGHTS = GridWeightsType(rowWeights = listOf(1f), colWeights = listOf(0.25f, 0.75f))

class KeyboardResizerTest {
    private val keyValueStorage = KeyValueStorageFake()
    private val configs = SavedConfigs(
        FileStorageFake(),
        keyValueStorage,
        readDefault = { DefaultConfigTextResultType.Found(configToml()) },
    )
    private val loader = ConfigLoader(configs)
    private val session = KeyboardSession(
        loadConfig = { runBlocking { loader.load() } },
        createKeyboard = { config ->
            BrickKeyboard(
                config,
                CoroutineScope(Dispatchers.Unconfined),
                textEditor = FakeTextEditor(),
                systemActions = SystemActionsFake(),
            )
        },
    )
    private var openChanges = 0
    private val resizer = KeyboardResizer(loader, configs, session) { openChanges++ }

    private val keyboard get() = assertNotNull(session.keyboard)
    private val notice get() = keyboard.state.value.notification?.message

    private fun started(orientation: OrientationType = OrientationType.PORTRAIT) {
        session.start(orientation)
    }

    @Test fun `opening shows the layout showing, with the config's own size to reset to`() {
        started()
        runBlocking { configs.saveSize(ConfigSourceType.Default, OrientationType.PORTRAIT, "az", GEOMETRY, WEIGHTS) }
        session.reload()
        resizer.open()
        val open = assertNotNull(resizer.state)
        assertEquals("az", open.layout.name)
        assertEquals(GEOMETRY.height, open.layout.geometry.height)
        assertEquals(0.5f, open.resetGeometry.height)
        assertEquals(listOf(0.5f, 0.5f), open.resetGridWeights.colWeights)
    }

    @Test fun `saving shows the new size and keeps the layout picked`() {
        started()
        keyboard.switchLayout("numbers")
        resizer.open()
        resizer.save(GEOMETRY, WEIGHTS)
        assertNull(resizer.state)
        assertEquals("numbers", keyboard.state.value.activeLayout.name)
        assertEquals(GEOMETRY, keyboard.state.value.activeLayout.geometry)
        assertEquals(WEIGHTS, keyboard.state.value.activeLayout.gridWeights)
    }

    @Test fun `saving applies only to the orientation it was saved in`() {
        started(OrientationType.LANDSCAPE)
        resizer.open()
        resizer.save(GEOMETRY, WEIGHTS)
        session.setOrientation(OrientationType.PORTRAIT)
        assertEquals(0.5f, keyboard.state.value.activeLayout.geometry.height)
        session.setOrientation(OrientationType.LANDSCAPE)
        assertEquals(GEOMETRY, keyboard.state.value.activeLayout.geometry)
    }

    @Test fun `saving the reset size deletes the saved size`() {
        started()
        resizer.open()
        resizer.save(GEOMETRY, WEIGHTS)
        resizer.open()
        val open = assertNotNull(resizer.state)
        resizer.save(open.resetGeometry, open.resetGridWeights)
        assertEquals(0.5f, keyboard.state.value.activeLayout.geometry.height)
        assertEquals(emptyList(), keyValueStorage.values.keys.filter { it.startsWith("savedconfig.size.") })
    }

    @Test fun `closing saves nothing`() {
        started()
        resizer.open()
        resizer.close()
        assertNull(resizer.state)
        assertEquals(0.5f, keyboard.state.value.activeLayout.geometry.height)
        assertEquals(emptyMap(), keyValueStorage.values)
    }

    @Test fun `opening and closing each report the change once`() {
        started()
        resizer.open()
        assertEquals(1, openChanges)
        resizer.close()
        resizer.close()
        assertEquals(2, openChanges)
    }

    @Test fun `a layout the saved config no longer has does not open and shows a notice`() {
        started()
        keyboard.switchLayout("numbers")
        runBlocking { configs.saveAsActive("work", configToml(withNumbers = false)) }
        resizer.open()
        assertNull(resizer.state)
        assertEquals(0, openChanges)
        assertEquals(DisplayText.Resource("keyboard_notice_resizer_layout_changed", listOf("numbers")), notice)
    }

    @Test fun `a failed save shows a notice and closes`() {
        started()
        resizer.open()
        keyValueStorage.failWrites = true
        resizer.save(GEOMETRY, WEIGHTS)
        assertNull(resizer.state)
        assertEquals(DisplayText.Resource("keyboard_notice_size_save_failed", listOf(DisplayText.Plain("fake failure"))), notice)
    }
}
