package com.vibi.shared.domain.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UndoRedoManagerTest {
    @Test
    fun replacingASourceKeepsBothUndoAndRedoHistory() {
        val history = UndoRedoManager<Pair<String, Int>>()
        history.pushState("missing" to 1)
        history.pushState("missing" to 2)
        history.pushState("another" to 3)
        history.undo()
        history.transformStates { (uri, trim) ->
            (if (uri == "missing") "recovered" else uri) to trim
        }
        assertTrue(history.canRedo)
        assertEquals("recovered" to 1, history.undo())
        assertEquals("recovered" to 2, history.redo())
        assertEquals("another" to 3, history.redo())
    }
}
