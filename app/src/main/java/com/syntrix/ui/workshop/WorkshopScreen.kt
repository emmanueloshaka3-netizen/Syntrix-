package com.syntrix.ui.workshop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.syntrix.model.PrimitiveType
import com.syntrix.model.SceneObject
import com.syntrix.render.SceneViewport
import com.syntrix.ui.theme.Teal
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkshopScreen(
    projectId: String,
    onBack: () -> Unit,
    vm: WorkshopViewModel = viewModel(key = projectId, factory = WorkshopViewModel.factory(projectId)),
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.events.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(state.project?.name ?: "Workshop") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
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
                            modifier = Modifier.fillMaxSize(),
                        )
                        Text(
                            state.sceneError
                                ?: "Drag to orbit \u00B7 pinch to zoom \u00B7 two-finger drag to pan",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.sceneError != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                        )
                    }
                    ObjectPanel(
                        objects = state.scene.objects,
                        selectedId = state.selectedId,
                        canEdit = state.sceneReady,
                        onAdd = vm::addObject,
                        onSelect = vm::select,
                    )
                }
            }
        }
    }
}

@Composable
private fun ObjectPanel(
    objects: List<SceneObject>,
    selectedId: String?,
    canEdit: Boolean,
    onAdd: (PrimitiveType) -> Unit,
    onSelect: (String?) -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimitiveType.entries.forEach { type ->
                    FilledTonalButton(
                        onClick = { onAdd(type) },
                        enabled = canEdit,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(type.label)
                    }
                }
            }
            if (objects.isEmpty()) {
                Text(
                    "No objects yet. Add a shape to begin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(objects, key = { it.id }) { obj ->
                        FilterChip(
                            selected = obj.id == selectedId,
                            onClick = { onSelect(if (obj.id == selectedId) null else obj.id) },
                            label = { Text(obj.name) },
                        )
                    }
                }
                val selected = objects.firstOrNull { it.id == selectedId }
                if (selected != null) {
                    Text(
                        "${selected.name} \u00B7 position ${f(selected.position.x)}, ${f(selected.position.y)}, ${f(selected.position.z)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun f(value: Float): String = String.format(Locale.US, "%.2f", value)
