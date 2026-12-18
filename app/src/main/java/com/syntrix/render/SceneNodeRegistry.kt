package com.syntrix.render

import androidx.compose.ui.graphics.Color
import com.google.android.filament.Colors
import com.google.android.filament.Engine
import com.google.android.filament.MaterialInstance
import com.syntrix.model.PrimitiveType
import com.syntrix.model.SceneObject
import io.github.sceneview.loaders.MaterialLoader
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.math.Size
import io.github.sceneview.node.CubeNode
import io.github.sceneview.node.CylinderNode
import io.github.sceneview.node.Node
import io.github.sceneview.node.SphereNode
import java.util.IdentityHashMap

/**
 * Turns editable [SceneObject]s into SceneView nodes and keeps them in sync.
 * Geometry is created at unit size; object dimensions are applied as node scale.
 */
class SceneNodeRegistry(
    private val engine: Engine,
    private val materials: MaterialLoader,
) {
    private class Entry(val node: Node, val material: MaterialInstance) {
        var appliedColor: Int? = null
    }

    private val entries = LinkedHashMap<String, Entry>()
    private val nodeToId = IdentityHashMap<Node, String>()
    private val retired = mutableListOf<Node>()
    private var grid: List<Node>? = null

    /** Creates, updates and retires nodes so they match [objects]; returns every node to render. */
    fun sync(objects: List<SceneObject>): List<Node> {
        val liveIds = objects.mapTo(HashSet()) { it.id }
        val iterator = entries.entries.iterator()
        while (iterator.hasNext()) {
            val (id, entry) = iterator.next()
            if (id !in liveIds) {
                retired += entry.node
                nodeToId.remove(entry.node)
                iterator.remove()
            }
        }
        for (o in objects) {
            val entry = entries.getOrPut(o.id) {
                createEntry(o).also { nodeToId[it.node] = o.id }
            }
            entry.node.position = Position(o.position.x, o.position.y, o.position.z)
            entry.node.rotation = Rotation(o.rotationDeg.x, o.rotationDeg.y, o.rotationDeg.z)
            entry.node.scale = Scale(o.dimensions.x, o.dimensions.y, o.dimensions.z)
        }
        val gridNodes = grid ?: buildGrid().also { grid = it }
        return gridNodes + objects.mapNotNull { entries[it.id]?.node }
    }

    /** Selected object is drawn in the highlight colour; others use their own colour. */
    fun applyColors(objects: List<SceneObject>, selectedId: String?) {
        for (o in objects) {
            val entry = entries[o.id] ?: continue
            val argb = if (o.id == selectedId) HIGHLIGHT_ARGB else o.colorArgb
            if (entry.appliedColor == argb) continue
            entry.material.setParameter(
                "baseColor",
                Colors.RgbaType.SRGB,
                ((argb shr 16) and 0xFF) / 255f,
                ((argb shr 8) and 0xFF) / 255f,
                (argb and 0xFF) / 255f,
                ((argb ushr 24) and 0xFF) / 255f,
            )
            entry.appliedColor = argb
        }
    }

    fun idOf(node: Node): String? = nodeToId[node]

    /** Releases every node this registry created. Call before the engine is destroyed. */
    fun destroy() {
        val all = entries.values.map { it.node } + retired + (grid ?: emptyList())
        all.forEach { runCatching { it.destroy() } }
        entries.clear()
        nodeToId.clear()
        retired.clear()
        grid = null
    }

    private fun createEntry(o: SceneObject): Entry {
        val material = materials.createColorInstance(Color(o.colorArgb))
        val center = Position(0f, 0f, 0f)
        val node: Node = when (o.type) {
            PrimitiveType.CUBE -> CubeNode(
                engine, size = Size(1f, 1f, 1f), center = center, materialInstance = material,
            )
            PrimitiveType.SPHERE -> SphereNode(
                engine, radius = 0.5f, center = center, materialInstance = material,
            )
            PrimitiveType.CYLINDER -> CylinderNode(
                engine, radius = 0.5f, height = 1f, center = center, materialInstance = material,
            )
        }
        return Entry(node, material)
    }

    /** A 20 x 20 unit ground grid built from thin boxes, plus coloured X / Y / Z axes. */
    private fun buildGrid(): List<Node> {
        val lineColor = materials.createColorInstance(Color(0xFF3A444E))
        val xColor = materials.createColorInstance(Color(0xFFEF4444))
        val yColor = materials.createColorInstance(Color(0xFF22C55E))
        val zColor = materials.createColorInstance(Color(0xFF3B82F6))
        val half = GRID_HALF
        val length = half * 2f
        val t = 0.02f
        val nodes = mutableListOf<Node>()
        for (i in -half.toInt()..half.toInt()) {
            if (i == 0) continue
            nodes += line(Size(length, t, t), Position(0f, 0f, i.toFloat()), lineColor)
            nodes += line(Size(t, t, length), Position(i.toFloat(), 0f, 0f), lineColor)
        }
        nodes += line(Size(length, t * 2, t * 2), Position(0f, 0f, 0f), xColor)
        nodes += line(Size(t * 2, t * 2, length), Position(0f, 0f, 0f), zColor)
        nodes += line(Size(t * 2, 2f, t * 2), Position(0f, 1f, 0f), yColor)
        return nodes
    }

    private fun line(size: Size, at: Position, material: MaterialInstance): Node =
        CubeNode(engine, size = size, center = Position(0f, 0f, 0f), materialInstance = material)
            .also { it.position = at }

    companion object {
        const val HIGHLIGHT_ARGB: Int = 0xFF22D3EE.toInt()
        private const val GRID_HALF = 10f
    }
}
