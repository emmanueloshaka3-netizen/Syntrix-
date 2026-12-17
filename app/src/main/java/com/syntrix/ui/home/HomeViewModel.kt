package com.syntrix.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.syntrix.data.ProjectRepository
import com.syntrix.data.SettingsStore
import com.syntrix.model.Project
import com.syntrix.syntrixContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val projects: List<Project> = emptyList(),
    val recent: List<Project> = emptyList(),
)

class HomeViewModel(
    private val repository: ProjectRepository,
    settings: SettingsStore,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> =
        combine(repository.observeProjects(), settings.recentCount) { all, recentCount ->
            HomeUiState(loading = false, projects = all, recent = all.take(recentCount))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private val _events = Channel<String>(Channel.BUFFERED)
    val events: Flow<String> = _events.receiveAsFlow()

    fun createProject(name: String, description: String, onCreated: (String) -> Unit) {
        launchSafely {
            val project = repository.create(name, description)
            onCreated(project.id)
        }
    }

    fun updateProject(id: String, name: String, description: String) {
        launchSafely { repository.updateDetails(id, name, description) }
    }

    fun deleteProject(id: String) {
        launchSafely { repository.delete(id) }
    }

    private fun launchSafely(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val known = e is IllegalArgumentException || e is NoSuchElementException
                _events.send(if (known) e.message.orEmpty() else "Something went wrong. Please try again.")
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = syntrixContainer()
                HomeViewModel(container.projectRepository, container.settingsStore)
            }
        }
    }
}
