package com.syntrix.ui.workshop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.syntrix.data.ProjectRepository
import com.syntrix.model.Project
import com.syntrix.syntrixContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class WorkshopUiState(val loading: Boolean = true, val project: Project? = null)

class WorkshopViewModel(repository: ProjectRepository, projectId: String) : ViewModel() {
    val uiState: StateFlow<WorkshopUiState> = repository.observeProject(projectId)
        .map { WorkshopUiState(loading = false, project = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkshopUiState())

    companion object {
        fun factory(projectId: String) = viewModelFactory {
            initializer { WorkshopViewModel(syntrixContainer().projectRepository, projectId) }
        }
    }
}
