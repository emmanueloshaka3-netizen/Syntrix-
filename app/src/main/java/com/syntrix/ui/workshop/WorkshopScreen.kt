package com.syntrix.ui.workshop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.syntrix.render.SceneViewport
import com.syntrix.ui.theme.Teal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkshopScreen(
    projectId: String,
    onBack: () -> Unit,
    vm: WorkshopViewModel = viewModel(key = projectId, factory = WorkshopViewModel.factory(projectId)),
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var renderError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { vm.events.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(state.project?.name ?: "Workshop", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = vm::undo, enabled = state.canUndo) { Text("Undo") }
                    TextButton(onClick = vm::redo, enabled = state.canRedo) { Text("Redo") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            val project = state.project
            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Teal)
                }
                project == null -> Column(
                    Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text("This project no longer exists.", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = onBack) { Text("Back to dashboard") }
                }
                else -> {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        SceneViewport(
                            objects = state.scene.objects,
                            selectedId = state.selectedId,
                            onTapObject = vm::select,
                            onRenderError = { renderError = it },
                            modifier = Modifier.fillMaxSize(),
                        )
                        val problem = state.sceneError ?: renderError?.let { "Render error \u2013 $it" }
                        Text(
                            problem ?: "Drag to orbit \u00B7 pinch to zoom \u00B7 two-finger drag to pan",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (problem != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                        )
                    }
                    WorkshopPanel(state, vm)
                }
            }
        }
    }
}
