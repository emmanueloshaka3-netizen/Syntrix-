package com.syntrix.ui.workshop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.syntrix.core.SceneEditor
import com.syntrix.core.SceneHierarchy
import com.syntrix.core.SceneHistory
import com.syntrix.data.ProjectRepository
import com.syntrix.model.PrimitiveType
import com.syntrix.model.Project
import com.syntrix.model.SceneData
import com.syntrix.model.SceneObject
import com.syntrix.model.Vec3
import com.syntrix.syntrixContainer
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class WorkshopUiState(
    val loading: Boolean = true,
    val project: Project? = null,
    val scene: SceneData = SceneData(),
    /** True once the saved scene was read; editing stays disabled until then. */
    val sceneReady: Boolean = false,
    val sceneError: String? = null,
    val selectedId: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
) {
    val selected: SceneObject? get() = scene.objects.firstOrNull { it.id == selectedId }
}

class WorkshopViewModel(
    private val repository: ProjectRepository,
    private val projectId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(WorkshopUiState())
    val uiState: StateFlow<WorkshopUiState> = _state.asStateFlow()

    private val _events = Channel<String>(Channel.BUFFERED)
    val events: Flow<String> = _events.receiveAsFlow()

    private val saveMutex = Mutex()
    private val history = SceneHistory()

    init {
        viewModelScope.launch {
            repository.observeProject(projectId).collect { project ->
                _state.update { it.copy(loading = false, project = project) }
            }
        }
        viewModelScope.launch {
            try {
                val scene = repository.loadScene(projectId)
                _state.update { it.copy(scene = scene, sceneReady = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val known = e is IllegalArgumentException || e is NoSuchElementException
                val message = if (known) e.message.orEmpty() else "Could not load this project's scene."
                _state.update { it.copy(sceneError = message) }
            }
        }
    }

    // ---- selection ----

    fun select(id: String?) {
        _state.update { state ->
            val valid = id != null && state.scene.objects.any { it.id == id }
            state.copy(selectedId = if (valid) id else null)
        }
    }

    // ---- editing (each call is one undo step) ----

    fun addObject(type: PrimitiveType) {
        val state = _state.value
        if (!state.sceneReady) return
        val index = state.scene.objects.size
        val count = state.scene.objects.count { it.type == type } + 1
        val obj = SceneObject(
            id = UUID.randomUUID().toString(),
            name = "${type.label} $count",
            type = type,
            // Spread new objects out on the grid so they do not overlap.
            position = Vec3(((index % 5) - 2) * 1.5f, 0.5f, -(index / 5) * 1.5f),
        )
        applyEdit(SceneData(state.scene.objects + obj), obj.id)
    }

    fun renameSelected(name: String) {
        val error = SceneEditor.nameError(name)
        if (error != null) {
            _events.trySend(error)
            return
        }
        editSelected { it.copy(name = name.trim()) }
    }

    fun setPosition(x: Float, y: Float, z: Float) = editSelected {
        it.copy(position = Vec3(x.limit(SceneEditor.POSITION_RANGE), y.limit(SceneEditor.POSITION_RANGE), z.limit(SceneEditor.POSITION_RANGE)))
    }

    fun setRotation(x: Float, y: Float, z: Float) = editSelected {
        it.copy(rotationDeg = Vec3(x.limit(SceneEditor.ROTATION_RANGE), y.limit(SceneEditor.ROTATION_RANGE), z.limit(SceneEditor.ROTATION_RANGE)))
    }

    fun setDimensions(x: Float, y: Float, z: Float) = editSelected {
        it.copy(dimensions = Vec3(x.limit(SceneEditor.DIMENSION_RANGE), y.limit(SceneEditor.DIMENSION_RANGE), z.limit(SceneEditor.DIMENSION_RANGE)))
    }

    fun setColor(argb: Int) = editSelected { it.copy(colorArgb = argb) }

    fun setMetallic(value: Float) = editSelected { it.copy(metallic = value.coerceIn(0f, 1f)) }

    fun setRoughness(value: Float) = editSelected { it.copy(roughness = value.coerceIn(0f, 1f)) }

    fun duplicateSelected() {
        val state = _state.value
        val id = state.selectedId ?: return
        val (scene, newRootId) = SceneEditor.duplicate(state.scene, id) { UUID.randomUUID().toString() } ?: return
        applyEdit(scene, newRootId)
    }

    /** Re-parents the selected object (null = top level). Invalid choices are ignored. */
    fun setParentOfSelected(parentId: String?) {
        val state = _state.value
        val id = state.selectedId ?: return
        applyEdit(SceneHierarchy.setParent(state.scene, id, parentId))
    }

    fun deleteSelected() {
        val state = _state.value
        val id = state.selectedId ?: return
        applyEdit(SceneEditor.delete(state.scene, id), null)
    }

    // ---- undo / redo ----

    fun undo() {
        val state = _state.value
        if (!state.sceneReady) return
        history.undo(state.scene)?.let { restore(it) }
    }

    fun redo() {
        val state = _state.value
        if (!state.sceneReady) return
        history.redo(state.scene)?.let { restore(it) }
    }

    // ---- internals ----

    private fun Float.limit(range: ClosedFloatingPointRange<Float>): Float =
        if (isNaN()) range.start else coerceIn(range.start, range.endInclusive)

    private fun editSelected(change: (SceneObject) -> SceneObject) {
        val state = _state.value
        val id = state.selectedId ?: return
        applyEdit(SceneEditor.update(state.scene, id, change))
    }

    /** Records history, publishes the new scene and saves it. No-op if nothing changed. */
    private fun applyEdit(newScene: SceneData, newSelection: String? = _state.value.selectedId) {
        val state = _state.value
        if (!state.sceneReady || newScene == state.scene) return
        history.record(state.scene)
        _state.update {
            it.copy(
                scene = newScene,
                selectedId = newSelection,
                canUndo = history.canUndo,
                canRedo = history.canRedo,
            )
        }
        persist(newScene)
    }

    private fun restore(scene: SceneData) {
        _state.update { state ->
            state.copy(
                scene = scene,
                selectedId = state.selectedId?.takeIf { id -> scene.objects.any { it.id == id } },
                canUndo = history.canUndo,
                canRedo = history.canRedo,
            )
        }
        persist(scene)
    }

    /** Saves immediately; writes are serialised so the newest scene is always the last one stored. */
    private fun persist(scene: SceneData) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                saveMutex.withLock {
                    try {
                        repository.saveScene(projectId, scene)
                    } catch (e: Exception) {
                        _events.send("Could not save your changes. Please try again.")
                    }
                }
            }
        }
    }

    companion object {
        fun factory(projectId: String) = viewModelFactory {
            initializer { WorkshopViewModel(syntrixContainer().projectRepository, projectId) }
        }
    }
}
