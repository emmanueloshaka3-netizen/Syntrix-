package com.syntrix.core

import com.syntrix.model.SceneData
import com.syntrix.model.SceneObject

/** Pure scene editing operations. Every function returns a new [SceneData]. */
object SceneEditor {
    const val MAX_NAME = 40
    val POSITION_RANGE = -1000f..1000f
    val ROTATION_RANGE = -360f..360f
    val DIMENSION_RANGE = 0.01f..1000f

    fun nameError(raw: String): String? {
        val name = raw.trim()
        return when {
            name.isEmpty() -> "Name is required"
            name.length > MAX_NAME -> "Name must be at most $MAX_NAME characters"
            else -> null
        }
    }

    fun update(scene: SceneData, id: String, change: (SceneObject) -> SceneObject): SceneData {
        if (scene.objects.none { it.id == id }) return scene
        return SceneData(scene.objects.map { if (it.id == id) change(it) else it })
    }

    /**
     * Copies an object together with everything parented under it. Returns the new scene and the
     * id of the copied root, or null if [id] does not exist.
     */
    fun duplicate(scene: SceneData, id: String, newId: () -> String): Pair<SceneData, String>? {
        if (scene.objects.none { it.id == id }) return null
        val subtreeIds = SceneHierarchy.descendantIds(scene.objects, id) + id
        val idMap = subtreeIds.associateWith { newId() }
        val copies = scene.objects.filter { it.id in subtreeIds }.map { o ->
            val isRoot = o.id == id
            o.copy(
                id = idMap.getValue(o.id),
                name = if (isRoot) "${o.name} copy".take(MAX_NAME) else o.name,
                parentId = if (isRoot) o.parentId else o.parentId?.let { idMap[it] },
                position = if (isRoot) {
                    o.position.copy(
                        x = (o.position.x + 0.5f).coerceIn(POSITION_RANGE),
                        z = (o.position.z + 0.5f).coerceIn(POSITION_RANGE),
                    )
                } else {
                    o.position
                },
            )
        }
        return SceneData(scene.objects + copies) to idMap.getValue(id)
    }

    /** Removes an object and anything parented under it. */
    fun delete(scene: SceneData, id: String): SceneData {
        val doomed = HashSet<String>().apply { add(id) }
        var changed = true
        while (changed) {
            changed = false
            for (o in scene.objects) {
                if (o.id !in doomed && o.parentId?.let { it in doomed } == true) {
                    doomed += o.id
                    changed = true
                }
            }
        }
        return SceneData(scene.objects.filterNot { it.id in doomed })
    }
}
