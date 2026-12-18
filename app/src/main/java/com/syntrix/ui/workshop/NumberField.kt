package com.syntrix.ui.workshop

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import java.util.Locale
import kotlin.math.abs

fun formatNumber(value: Float): String {
    val text = String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
    return if (text == "-0" || text.isEmpty()) "0" else text
}

/**
 * Numeric input that commits when the user taps Done or leaves the field.
 * Invalid text is flagged and never applied; out-of-range values are clamped.
 */
@Composable
fun NumberField(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown = remember(value) { formatNumber(value) }
    var text by remember(value) { mutableStateOf(shown) }
    var invalid by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current

    fun commit() {
        if (text == shown) return
        val parsed = text.trim().replace(',', '.').toFloatOrNull()
        if (parsed == null || parsed.isNaN() || parsed.isInfinite()) {
            invalid = true
            return
        }
        invalid = false
        val clamped = parsed.coerceIn(range.start, range.endInclusive)
        text = formatNumber(clamped)
        if (abs(clamped - value) > 0.0005f) onCommit(clamped)
    }

    OutlinedTextField(
        value = text,
        onValueChange = { text = it; invalid = false },
        label = { Text(label) },
        singleLine = true,
        isError = invalid,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { commit(); focus.clearFocus() }),
        modifier = modifier.onFocusChanged { if (!it.isFocused) commit() },
    )
}
