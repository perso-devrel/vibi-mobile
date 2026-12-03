package com.vibi.shared.domain.util

class UndoRedoManager<T>(private val maxHistory: Int = 50) {

    private val undoStack = ArrayDeque<T>()
    private val redoStack = ArrayDeque<T>()

    val canUndo: Boolean get() = undoStack.size > 1
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun pushState(state: T) {
        undoStack.addLast(state)
        if (undoStack.size > maxHistory) {
            undoStack.removeFirst()
        }
        redoStack.clear()
    }

    fun undo(): T? {
        if (!canUndo) return null
        val current = undoStack.removeLast()
        redoStack.addLast(current)
        return undoStack.last()
    }

    fun redo(): T? {
        if (!canRedo) return null
        val state = redoStack.removeLast()
        undoStack.addLast(state)
        return state
    }

    /** 파일 경로처럼 과거 편집에도 동일하게 적용해야 하는 외부 참조를 갱신한다. */
    fun transformStates(transform: (T) -> T) {
        for (i in undoStack.indices) undoStack[i] = transform(undoStack[i])
        for (i in redoStack.indices) redoStack[i] = transform(redoStack[i])
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }
}
