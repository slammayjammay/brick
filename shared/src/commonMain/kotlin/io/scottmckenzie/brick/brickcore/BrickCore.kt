package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.gesture.GestureType
import io.scottmckenzie.brick.key.ModifierKeyType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update


// TODO: the layers extend each other and override the same events, so the
// order things run in depends on where each override calls super. Look for a
// cleaner way than class extension, such as one owner per event that lists
// its steps in order.
open class BrickCore(config: ConfigType) {
    protected var config = config
        private set

    private val _state = MutableStateFlow(BrickStateType(activeLayout = config.layouts.first()))
    val state: StateFlow<BrickStateType> = _state.asStateFlow()

    // Which of [config]'s orientations the layouts come from. Null uses the
    // layouts with no orientation override applied. Kept across loads.
    protected var orientation: OrientationType? = null
        private set

    // The config entry the core picked and is showing. Null after a load,
    // while the first layout is shown unpicked.
    protected var currentLayout: LayoutType? = null
        private set
    // The config entry shown before [currentLayout].
    protected var previousLayout: LayoutType? = null
        private set

    private class PressRecord {
        // Whether this press has chosen an action yet (on a repeat tick).
        var fired = false
        // The path a repeat fired on since the last path change.
        var repeatedPath: GestureType? = null
    }
    private val presses = mutableMapOf<Pair<Int, Int>, PressRecord>()


    open fun load(config: ConfigType) {
        this.config = config
        currentLayout = null
        previousLayout = null
        repick()
    }

    // Loads [config] and keeps the same layouts picked. Picks none, as load
    // does, when [config] has no layout named after a picked one.
    fun loadKeepingLayouts(config: ConfigType) {
        val layouts = config.layoutsByNameFor(orientation)
        val picked = listOfNotNull(currentLayout, previousLayout)
        if (picked.all { it.name in layouts }) {
            this.config = config
            repick()
        } else {
            load(config)
        }
    }

    // Swaps the current and previous layouts for the same-named ones in
    // [orientation]. Not a switch: the same layouts stay picked.
    fun setOrientation(orientation: OrientationType?) {
        this.orientation = orientation
        repick()
    }

    // Points the current and previous layouts at the same-named entries in
    // [config] for [orientation], and shows the current one again, or the
    // first one when none is picked.
    private fun repick() {
        val layouts = config.layoutsByNameFor(orientation)
        currentLayout = currentLayout?.let { layouts.getValue(it.name) }
        previousLayout = previousLayout?.let { layouts.getValue(it.name) }
        show(currentLayout ?: layouts.values.first())
    }

    // Returns false, changing nothing, when the config has no layout called
    // [name].
    open fun switchLayout(name: String): Boolean {
        val layout = config.layoutsByNameFor(orientation)[name] ?: return false
        if (name != currentLayout?.name) previousLayout = currentLayout
        currentLayout = layout
        show(layout)
        return true
    }


    // A layout with the name already showing, such as one rebuilt for a new
    // orientation, keeps the presses.
    private fun show(layout: LayoutType) {
        if (layout.name == _state.value.activeLayout.name) {
            _state.update { it.copy(activeLayout = layout) }
        } else {
            presses.clear()
            _state.update { it.copy(activeLayout = layout, tracker = BrickTracker()) }
        }
    }

    open fun setNotification(notification: NotifierType?) {
        _state.update { it.copy(notification = notification) }
    }

    protected fun armModifier(modifier: ModifierKeyType) {
        _state.update { it.copy(armedModifiers = it.armedModifiers + modifier) }
    }

    protected fun disarmModifier(modifier: ModifierKeyType) {
        _state.update { it.copy(armedModifiers = it.armedModifiers - modifier) }
    }

    protected fun clearArmedModifiers() {
        _state.update { it.copy(armedModifiers = emptySet()) }
    }

    // Turns one press message for the key at ([row], [col]) into an answer,
    // and updates the pressed keys. Bindings are looked up in the active
    // layout at the moment the message arrives, never kept from when the
    // press started. A message for a press the core is not tracking, such as
    // one dropped by a layout switch, answers None and changes nothing.

    // a press that ends having chosen nothing answers Cancel, so the user can
    // feel that nothing happened.
    open fun onInput(row: Int, col: Int, input: GestureEventType): KeyInputResultType {
        val key = row to col
        return when (input) {
            GestureEventType.Started -> {
                presses[key] = PressRecord()
                track(row, col, emptyList())
                KeyInputResultType.None
            }
            is GestureEventType.PathChanged -> {
                val record = presses[key] ?: return KeyInputResultType.None
                record.repeatedPath = null
                track(row, col, input.path)
                KeyInputResultType.None
            }
            is GestureEventType.RepeatTick -> {
                val record = presses[key] ?: return KeyInputResultType.None
                val binding = _state.value.gesturesAt(row, col)[input.path]
                    ?: return KeyInputResultType.None
                record.fired = true
                record.repeatedPath = input.path
                KeyInputResultType.Action(binding.action)
            }
            is GestureEventType.Released -> {
                val record = endPress(row, col) ?: return KeyInputResultType.None
                // The repeat already chose this path; letting go adds nothing.
                if (input.path == record.repeatedPath) return KeyInputResultType.None
                val binding = _state.value.gesturesAt(row, col)[input.path]
                when {
                    binding != null -> KeyInputResultType.Action(binding.action)
                    record.fired -> KeyInputResultType.None
                    else -> KeyInputResultType.Cancel
                }
            }
            GestureEventType.Cancelled -> {
                val record = endPress(row, col) ?: return KeyInputResultType.None
                if (record.fired) KeyInputResultType.None else KeyInputResultType.Cancel
            }
        }
    }

    private fun endPress(row: Int, col: Int): PressRecord? {
        val record = presses.remove(row to col) ?: return null
        _state.update { it.copy(tracker = it.tracker.without(row, col)) }
        return record
    }

    // Whether the core is tracking a press on the key at ([row], [col]).
    protected fun isPressing(row: Int, col: Int): Boolean = (row to col) in presses

    // The bindings are kept with the path so the swipe popup can show them.
    private fun track(row: Int, col: Int, path: GestureType) {
        _state.update { it.copy(tracker = it.tracker.withPath(row, col, path, it.gesturesAt(row, col))) }
    }
}
