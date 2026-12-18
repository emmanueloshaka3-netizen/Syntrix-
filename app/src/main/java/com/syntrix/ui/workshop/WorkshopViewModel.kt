package com.syntrix.ui.workshop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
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
)

class WorkshopViewModel(
    private val repository: ProjectRepository,
    private val projectId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(WorkshopUiState())
    val uiState: StateFlow<WorkshopUiState> = _state.asStateFlow()

    private val _events = Channel<String>(Channel.BUFFERED)
    val events: Flow<String> = _events.receiveAsFlow()

    private val saveMutex = Mutex()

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

    fun select(id: String?) {
        _state.update { state ->
            val valid = id != null && state.scene.objects.any { it.id == id }
            state.copy(selectedId = if (valid) id else null)
        }
    }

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
        val scene = SceneData(state.scene.objects + obj)
        _state.update { it.copy(scene = scene, selectedId = obj.id) }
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
