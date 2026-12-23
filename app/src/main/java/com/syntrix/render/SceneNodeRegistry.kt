package com.syntrix.render

import androidx.compose.ui.graphics.Color
import com.google.android.filament.Engine
import com.syntrix.core.SceneHierarchy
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
import kotlin.math.roundToInt

/**
 * Turns editable [SceneObject]s into SceneView nodes and keeps them in sync.
 * Geometry is created at unit size; object dimensions are applied as node scale.
 *
 * Materials are never edited by parameter name. SceneView builds each colour material itself
 * ([MaterialLoader.createColorInstance]) and it is swapped onto the node's renderable.
 */
class SceneNodeRegistry(
    private val engine: Engine,
    private val materials: MaterialLoader,
) {
    /** Colour (ARGB), metallic x100, roughness x100. */
    private data class MaterialKey(val argb: Int, val metallic: Int, val roughness: Int)

    private class Entry(val node: Node, var appliedKey: MaterialKey)

    private val entries = LinkedHashMap<String, Entry>()
    private val nodeToId = IdentityHashMap<Node, String>()
    private val retired = mutableListOf<Node>()
    private val materialCache = HashMap<MaterialKey, MaterialInstance>()
    private var grid: List<Node>? = null

    /** Most recent problem while building or updating nodes, for on-screen diagnostics. */
    var lastError: String? = null
        private set

    /** Creates, updates and retires nodes so they match [objects]; returns every node to render. */
    fun sync(objects: List<SceneObject>): List<Node> {
        lastError = null
        val liveIds = objects.mapTo(HashSet()) { it.id }
        val iterator = entries.entries.iterator()
        while (iterator.hasNext()) {
            val (id, entry) = iterator.next()
            if (id !in liveIds) {
                // Deleted objects are parked far away at near-zero size so they cannot be seen
                // or hit, whatever the Scene does with its node list. They are destroyed in destroy().
                entry.node.scale = Scale(0.0001f, 0.0001f, 0.0001f)
                entry.node.position = Position(0f, -10000f, 0f)
                retired += entry.node
                nodeToId.remove(entry.node)
                iterator.remove()
            }
        }
        val worldPositions = SceneHierarchy.worldPositions(objects)
        for (o in objects) {
            try {
                val entry = entries.getOrPut(o.id) {
                    createEntry(o).also { nodeToId[it.node] = o.id }
                }
                val at = worldPositions[o.id] ?: o.position
                entry.node.position = Position(at.x, at.y, at.z)
                entry.node.rotation = Rotation(o.rotationDeg.x, o.rotationDeg.y, o.rotationDeg.z)
                entry.node.scale = Scale(o.dimensions.x, o.dimensions.y, o.dimensions.z)
            } catch (t: Throwable) {
                lastError = describe(o, t)
            }
        }
        val gridNodes = grid ?: buildGrid().also { grid = it }
        return gridNodes + objects.mapNotNull { entries[it.id]?.node } + retired
    }

    /**
     * Applies colour, metallic and roughness. The selected object is tinted toward the
     * highlight colour so the selection is visible while its own colour still shows through.
     */
    fun applyMaterials(objects: List<SceneObject>, selectedId: String?) {
        for (o in objects) {
            val entry = entries[o.id] ?: continue
            try {
                val argb = if (o.id == selectedId) mix(o.colorArgb, HIGHLIGHT_ARGB, 0.45f) else o.colorArgb
                val key = keyOf(argb, o.metallic, o.roughness)
                if (entry.appliedKey == key) continue
                val renderables = engine.renderableManager
                check(renderables.hasComponent(entry.node.entity)) { "shape has no renderable" }
                renderables.setMaterialInstanceAt(
                    renderables.getInstance(entry.node.entity), 0, materialFor(key),
                )
                entry.appliedKey = key
            } catch (t: Throwable) {
                lastError = describe(o, t)
            }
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
        materialCache.clear()
        grid = null
    }

    private fun describe(o: SceneObject, t: Throwable): String =
        "${o.name}: ${t.javaClass.simpleName}: ${t.message}"

    private fun keyOf(argb: Int, metallic: Float, roughness: Float) =
        MaterialKey(argb, (metallic * 100).roundToInt(), (roughness * 100).roundToInt())

    /** Material instances are reused per distinct look; they are released with the engine. */
    private fun materialFor(key: MaterialKey): MaterialInstance =
        materialCache.getOrPut(key) {
            materials.createColorInstance(Color(key.argb), key.metallic / 100f, key.roughness / 100f)
        }

    private fun mix(from: Int, to: Int, amount: Float): Int {
        fun channel(shift: Int): Int {
            val a = (from shr shift) and 0xFF
            val b = (to shr shift) and 0xFF
            return (a + (b - a) * amount).toInt().coerceIn(0, 255)
        }
        return (0xFF shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }

    private fun createEntry(o: SceneObject): Entry {
        val key = keyOf(o.colorArgb, o.metallic, o.roughness)
        val material = materialFor(key)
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
        return Entry(node, key)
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
