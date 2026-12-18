package com.syntrix.core

import com.syntrix.model.SceneData

/**
 * Undo/redo by snapshot. Scenes are immutable, so a snapshot is just a reference
 * and every editing operation is automatically undoable.
 */
class SceneHistory(private val limit: Int = 100) {
    private val undoStack = ArrayDeque<SceneData>()
    private val redoStack = ArrayDeque<SceneData>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    /** Call with the scene as it was BEFORE an edit. */
    fun record(before: SceneData) {
        undoStack.addLast(before)
        if (undoStack.size > limit) undoStack.removeFirst()
        redoStack.clear()
    }

    fun undo(current: SceneData): SceneData? {
        val previous = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(current)
        return previous
    }

    fun redo(current: SceneData): SceneData? {
        val next = redoStack.removeLastOrNull() ?: return null
        undoStack.addLast(current)
        return next
    }
}
