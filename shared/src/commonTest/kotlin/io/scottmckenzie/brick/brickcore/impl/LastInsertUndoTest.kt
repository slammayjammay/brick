package io.scottmckenzie.brick.brickcore.impl

import kotlin.test.Test
import kotlin.test.assertEquals

class LastInsertUndoTest {

    @Test fun `consume returns zero with nothing inserted`() {
        val logic = LastInsertUndo()
        assertEquals(0, logic.consume())
    }

    @Test fun `consume returns the count from the last insert`() {
        val logic = LastInsertUndo()
        logic.onInsert(3)
        assertEquals(3, logic.consume())
    }

    @Test fun `consume clears the count so a second call is a no-op`() {
        val logic = LastInsertUndo()
        logic.onInsert(3)
        logic.consume()
        assertEquals(0, logic.consume())
    }

    @Test fun `a later insert overwrites the earlier one, not accumulates`() {
        val logic = LastInsertUndo()
        logic.onInsert(3)
        logic.onInsert(2)
        assertEquals(2, logic.consume())
    }

    @Test fun `reset clears a pending count`() {
        val logic = LastInsertUndo()
        logic.onInsert(3)
        logic.reset()
        assertEquals(0, logic.consume())
    }

    @Test fun `reset is a no-op with nothing pending`() {
        val logic = LastInsertUndo()
        logic.reset()
        assertEquals(0, logic.consume())
    }
}
