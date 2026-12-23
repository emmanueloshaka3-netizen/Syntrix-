package com.syntrix.ui.workshop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.syntrix.core.SceneEditor
import com.syntrix.core.SceneHierarchy
import com.syntrix.model.PrimitiveType
import com.syntrix.model.SceneObject
import com.syntrix.ui.theme.Teal
import java.util.Locale

private val PALETTE = listOf(
    0xFF9FB3C8, 0xFFEF4444, 0xFFF97316, 0xFFFACC15, 0xFF22C55E,
    0xFF2DD4BF, 0xFF3B82F6, 0xFFA855F7, 0xFFF1F5F9, 0xFF334155,
).map { it.toInt() }

private val TABS = listOf("Objects", "Transform", "Material")

@Composable
fun WorkshopPanel(state: WorkshopUiState, vm: WorkshopViewModel) {
    var tab by rememberSaveable { mutableStateOf(0) }
    val selected = state.selected

    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Column(Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
            TabRow(
                selectedTabIndex = tab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = Teal,
            ) {
                TABS.forEachIndexed { index, title ->
                    Tab(selected = tab == index, onClick = { tab = index }, text = { Text(title) })
                }
            }
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (tab) {
                    0 -> ObjectsTab(state, selected, vm)
                    1 -> if (selected == null) NoSelectionHint() else TransformTab(selected, vm)
                    else -> if (selected == null) NoSelectionHint() else MaterialTab(selected, vm)
                }
            }
        }
    }
}

@Composable
private fun NoSelectionHint() {
    Text(
        "Select an object first: tap it in the viewport or pick it on the Objects tab.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ObjectsTab(state: WorkshopUiState, selected: SceneObject?, vm: WorkshopViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PrimitiveType.entries.forEach { type ->
            FilledTonalButton(
                onClick = { vm.addObject(type) },
                enabled = state.sceneReady,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(type.label)
            }
        }
    }
    val objects = state.scene.objects
    if (objects.isEmpty()) {
        Text(
            "No objects yet. Add a shape to begin.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val ordered = remember(objects) { SceneHierarchy.treeOrder(objects) }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ordered, key = { it.first.id }) { (obj, depth) ->
            FilterChip(
                selected = obj.id == state.selectedId,
                onClick = { vm.select(if (obj.id == state.selectedId) null else obj.id) },
                label = { Text("\u2192 ".repeat(minOf(depth, 3)) + obj.name) },
            )
        }
    }
    if (selected != null) {
        NameField(selected.name, selected.id) { vm.renameSelected(it) }
        ParentPicker(selected, objects) { vm.setParentOfSelected(it) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = vm::duplicateSelected, modifier = Modifier.weight(1f)) {
                Text("Duplicate")
            }
            OutlinedButton(
                onClick = vm::deleteSelected,
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            ) {
                Icon(
                    Icons.Default.Delete, contentDescription = null,
                    tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                val childCount = SceneHierarchy.descendantIds(objects, selected.id).size
                Text(
                    if (childCount > 0) "Delete (+$childCount)" else "Delete",
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun NameField(name: String, objectId: String, onCommit: (String) -> Unit) {
    // Keyed on both so switching selection or undoing resets the text.
    var text by remember(name, objectId) { mutableStateOf(name) }
    val focus = LocalFocusManager.current
    fun commit() {
        if (text != name) onCommit(text)
    }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text("Name") },
        singleLine = true,
        isError = SceneEditor.nameError(text) != null,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { commit(); focus.clearFocus() }),
        modifier = Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused) commit() },
    )
}

@Composable
private fun TransformTab(o: SceneObject, vm: WorkshopViewModel) {
    val p = o.position
    val r = o.rotationDeg
    val d = o.dimensions
    VectorRow(if (o.parentId != null) "Position (m, relative to parent)" else "Position (m)", p.x, p.y, p.z, SceneEditor.POSITION_RANGE) { x, y, z -> vm.setPosition(x, y, z) }
    VectorRow("Rotation (degrees)", r.x, r.y, r.z, SceneEditor.ROTATION_RANGE) { x, y, z -> vm.setRotation(x, y, z) }
    VectorRow("Size (m)", d.x, d.y, d.z, SceneEditor.DIMENSION_RANGE) { x, y, z -> vm.setDimensions(x, y, z) }
}

@Composable
private fun VectorRow(
    title: String,
    x: Float,
    y: Float,
    z: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float, Float, Float) -> Unit,
) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField("X", x, range, { onChange(it, y, z) }, Modifier.weight(1f))
        NumberField("Y", y, range, { onChange(x, it, z) }, Modifier.weight(1f))
        NumberField("Z", z, range, { onChange(x, y, it) }, Modifier.weight(1f))
    }
}

@Composable
private fun MaterialTab(o: SceneObject, vm: WorkshopViewModel) {
    Text("Colour", style = MaterialTheme.typography.titleMedium)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(PALETTE) { argb ->
            val isCurrent = argb == o.colorArgb
            Spacer(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(
                        width = if (isCurrent) 3.dp else 1.dp,
                        color = if (isCurrent) Teal else MaterialTheme.colorScheme.outline,
                        shape = CircleShape,
                    )
                    .clickable { vm.setColor(argb) }
            )
        }
    }
    SliderRow("Metallic", o.metallic, o.id) { vm.setMetallic(it) }
    SliderRow("Roughness", o.roughness, o.id) { vm.setRoughness(it) }
    Text(
        "The selected object is tinted cyan in the viewport. Deselect it to see its true colour.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SliderRow(label: String, value: Float, objectId: String, onCommit: (Float) -> Unit) {
    var current by remember(value, objectId) { mutableFloatStateOf(value) }
    Column {
        Text(
            "$label  ${String.format(Locale.US, "%.2f", current)}",
            style = MaterialTheme.typography.bodyMedium,
        )
        Slider(
            value = current,
            onValueChange = { current = it },
            valueRange = 0f..1f,
            onValueChangeFinished = { onCommit(current) },
        )
    }
}

@Composable
private fun ParentPicker(selected: SceneObject, objects: List<SceneObject>, onPick: (String?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val parentName = objects.firstOrNull { it.id == selected.parentId }?.name ?: "None (top level)"
    val candidates = remember(objects, selected.id) {
        objects.filter { SceneHierarchy.canParent(objects, selected.id, it.id) }
    }
    Box {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Parent: $parentName", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("None (top level)") },
                onClick = { open = false; onPick(null) },
            )
            candidates.forEach { candidate ->
                DropdownMenuItem(
                    text = { Text(candidate.name) },
                    onClick = { open = false; onPick(candidate.id) },
                )
            }
        }
    }
}
