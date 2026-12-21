package com.syntrix.render

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import com.syntrix.model.SceneObject
import io.github.sceneview.Scene
import io.github.sceneview.math.Position
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberOnGestureListener

/**
 * The interactive 3D viewport. Default SceneView camera manipulator gives orbit / zoom / pan,
 * and SceneView's default sun light lights the scene.
 *
 * This is the only composable that touches the rendering engine.
 */
@Composable
fun SceneViewport(
    objects: List<SceneObject>,
    selectedId: String?,
    onTapObject: (String?) -> Unit,
    onRenderError: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val materialLoader = rememberMaterialLoader(engine)
    val cameraNode = rememberCameraNode(engine) {
        position = Position(5f, 4f, 7f)
    }

    val registry = remember(engine, materialLoader) { SceneNodeRegistry(engine, materialLoader) }
    // Declared before Scene(), so it is disposed before the engine is destroyed.
    DisposableEffect(registry) { onDispose { registry.destroy() } }

    val childNodes = remember(registry, objects) { registry.sync(objects) }
    SideEffect {
        registry.applyMaterials(objects, selectedId)
        onRenderError(registry.lastError)
    }

    val latestTap by rememberUpdatedState(onTapObject)

    Scene(
        modifier = modifier,
        engine = engine,
        modelLoader = modelLoader,
        cameraNode = cameraNode,
        childNodes = childNodes,
        onGestureListener = rememberOnGestureListener(
            onSingleTapConfirmed = { _, node ->
                latestTap(node?.let { registry.idOf(it) })
            }
        ),
    )
}
