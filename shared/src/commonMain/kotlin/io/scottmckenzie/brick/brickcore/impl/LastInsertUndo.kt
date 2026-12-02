package io.scottmckenzie.brick.brickcore.impl

internal class LastInsertUndo {
    private var pendingCount = 0

    fun onInsert(count: Int) {
        pendingCount = count
    }

    fun reset() {
        pendingCount = 0
    }

    fun consume(): Int {
        val count = pendingCount
        pendingCount = 0
        return count
    }
}
