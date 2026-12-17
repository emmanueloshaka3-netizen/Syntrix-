package com.syntrix.ui.workshop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.syntrix.ui.formatTimestamp
import com.syntrix.ui.theme.Teal

/**
 * Workshop shell. The real 3D viewport is the next build step; this screen only opens the
 * saved project and shows its details. It deliberately renders no fake 3D.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkshopScreen(
    projectId: String,
    onBack: () -> Unit,
    vm: WorkshopViewModel = viewModel(key = projectId, factory = WorkshopViewModel.factory(projectId)),
) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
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
        Column(
            Modifier.padding(padding).padding(20.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val project = state.project
            when {
                state.loading -> CircularProgressIndicator(
                    color = Teal, modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                project == null -> {
                    Text("This project no longer exists.", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = onBack) { Text("Back to dashboard") }
                }
                else -> {
                    if (project.description.isNotBlank()) {
                        Text(project.description, style = MaterialTheme.typography.bodyLarge)
                    }
                    Text(
                        "Created ${formatTimestamp(project.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Modified ${formatTimestamp(project.modifiedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("3D viewport: not built yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "The interactive 3D workshop is the next build step. Your project is saved and will open here once it is added.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
