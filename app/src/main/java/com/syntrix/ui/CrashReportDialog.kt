package com.syntrix.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syntrix.core.CrashReporter

/** Shows details of a crash from the previous run, so it can be copied and reported. */
@Composable
fun CrashReportDialog() {
    val context = LocalContext.current.applicationContext
    var report by rememberSaveable { mutableStateOf(CrashReporter.collect(context)) }
    val clipboard = LocalClipboardManager.current
    val text = report ?: return

    AlertDialog(
        onDismissRequest = { report = null },
        title = { Text("SYNTRIX closed unexpectedly last time") },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                SelectionContainer {
                    Text(text, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { clipboard.setText(AnnotatedString(text)) }) { Text("Copy") }
        },
        dismissButton = { TextButton(onClick = { report = null }) { Text("Dismiss") } },
    )
}
