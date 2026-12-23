package com.syntrix.core

import com.syntrix.model.SceneData
import com.syntrix.model.SceneObject
import com.syntrix.model.Vec3

/**
 * Parent/child relationships between scene objects.
 *
 * Alpha 0.1 semantics: a child's position is relative to its parent, so moving a parent moves
 * its children. Rotation and scale are NOT inherited yet.
 */
object SceneHierarchy {
    private const val MAX_DEPTH = 64

    /** World position of every object (own position plus the positions of its ancestors). */
    fun worldPositions(objects: List<SceneObject>): Map<String, Vec3> {
        val byId = objects.associateBy { it.id }
        val result = HashMap<String, Vec3>(objects.size)
        for (o in objects) {
            var x = o.position.x
            var y = o.position.y
            var z = o.position.z
            var parentId = o.parentId
            var depth = 0
            while (parentId != null && depth < MAX_DEPTH) {
                val parent = byId[parentId] ?: break
                x += parent.position.x
                y += parent.position.y
                z += parent.position.z
                parentId = parent.parentId
                depth++
            }
            result[o.id] = Vec3(x, y, z)
        }
        return result
    }

    /** Objects in display order: each parent followed by its children, with nesting depth. */
    fun treeOrder(objects: List<SceneObject>): List<Pair<SceneObject, Int>> {
        val ids = objects.mapTo(HashSet()) { it.id }
        val childrenOf = objects.groupBy { o -> o.parentId?.takeIf { it in ids } }
        val out = ArrayList<Pair<SceneObject, Int>>(objects.size)
        val seen = HashSet<String>()
        fun visit(o: SceneObject, depth: Int) {
            if (!seen.add(o.id)) return
            out += o to depth
            childrenOf[o.id]?.forEach { visit(it, depth + 1) }
        }
        childrenOf[null]?.forEach { visit(it, 0) }
        // Anything unreachable (a corrupt cycle) is still listed so it can be selected and fixed.
        objects.forEach { if (it.id !in seen) visit(it, 0) }
        return out
    }

    /** Everything below [id], not including [id] itself. */
    fun descendantIds(objects: List<SceneObject>, id: String): Set<String> {
        val found = HashSet<String>()
        var changed = true
        while (changed) {
            changed = false
            for (o in objects) {
                val parent = o.parentId
                if (parent != null && o.id !in found && o.id != id && (parent == id || parent in found)) {
                    found += o.id
                    changed = true
                }
            }
        }
        return found
    }

    /** An object cannot be parented to itself or to anything below it. */
    fun canParent(objects: List<SceneObject>, childId: String, newParentId: String?): Boolean {
        if (newParentId == null) return true
        if (newParentId == childId) return false
        if (objects.none { it.id == newParentId }) return false
        return newParentId !in descendantIds(objects, childId)
    }

    /** Re-parents [id] while keeping it in the same place in the world. */
    fun setParent(scene: SceneData, id: String, parentId: String?): SceneData {
        if (!canParent(scene.objects, id, parentId)) return scene
        val child = scene.objects.firstOrNull { it.id == id } ?: return scene
        if (child.parentId == parentId) return scene
        val world = worldPositions(scene.objects)
        val childWorld = world.getValue(id)
        val parentWorld = parentId?.let { world.getValue(it) } ?: Vec3.ZERO
        val range = SceneEditor.POSITION_RANGE
        val local = Vec3(
            (childWorld.x - parentWorld.x).coerceIn(range),
            (childWorld.y - parentWorld.y).coerceIn(range),
            (childWorld.z - parentWorld.z).coerceIn(range),
        )
        return SceneEditor.update(scene, id) { it.copy(parentId = parentId, position = local) }
    }
}
